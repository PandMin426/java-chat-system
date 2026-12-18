package com.chatapp.user.crypto;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.crypto.CryptoUtil.Context;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.GroupApi;
import com.chatapp.user.crypto.GroupKeyCache.Epoch;
import com.chatapp.user.crypto.GroupKeyCache.Unwrapped;
import com.chatapp.user.net.ServerConnection;

import javax.crypto.SecretKey;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.chatapp.common.crypto.CryptoUtil.GROUP_VERSION;

/** Owned by a single login. All requests use the socket on which this device was registered. */
public final class GroupEncryption implements AutoCloseable {
    private final ServerConnection socket;
    private final long user;
    private final long device;
    private final KeyPair identity;
    private final GroupKeyCache cache = new GroupKeyCache();
    private final Map<Epoch, CompletableFuture<Activation>> uploads = new HashMap<>();
    private volatile boolean closed;

    public GroupEncryption(ServerConnection socket, long user, long device, KeyPair identity) {
        this.socket = socket;
        this.user = user;
        this.device = device;
        this.identity = identity;
    }

    /** The caller refreshes the roster after either a successful upload or a competing activation. */
    public synchronized CompletableFuture<Activation> issue(Roster roster) {
        var group = roster.group();
        if (closed || !"PENDING".equals(group.epochStatus()) || group.epochId() == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("No pending epoch"));
        }
        var epoch = new Epoch(group.conversationId(), group.epochId());
        var current = uploads.get(epoch);
        if (current != null && !current.isDone()) {
            return current;
        }
        var future = GroupApi.recipients(socket, epoch.group())
                .thenApplyAsync(keys -> wrap(roster, keys))
                .thenCompose(batch -> {
                    checkOpen();
                    return GroupApi.upload(socket, batch);
                });
        uploads.put(epoch, future);
        future.whenComplete((ignored, error) -> {
            synchronized (this) {
                uploads.remove(epoch, future);
            }
        });
        return future;
    }

    private Batch wrap(Roster roster, MemberKeys keys) {
        checkOpen();
        var group = roster.group();
        var members = roster.items().stream().map(Member::userId).collect(Collectors.toSet());
        var devices = new HashSet<Long>();
        var periods = new HashSet<Long>();
        if (keys.epochId() != group.epochId() || group.myPeriodId() == null) {
            throw new IllegalStateException("Stale group");
        }
        // Never retain an issuer's candidate. Even the winner must fetch its committed grant.
        var key = CryptoUtil.generateGroupKey();
        var grants = new ArrayList<Grant>();
        boolean self = false;
        try {
            for (Recipient r : keys.recipients()) {
                if (!members.remove(r.userId()) || !devices.add(r.deviceId()) || !periods.add(r.periodId())
                        || r.keyFormatVersion() != CryptoUtil.KEY_FORMAT_VERSION) {
                    throw new GeneralSecurityException("Invalid recipient");
                }
                var decoded = CryptoUtil.decodePublicKey(r.publicKey());
                if (!(decoded instanceof RSAPublicKey rsa) || rsa.getModulus().bitLength() != 2048
                        || !Arrays.equals(r.publicKey(), rsa.getEncoded())) {
                    throw new GeneralSecurityException("Invalid RSA key");
                }
                if (r.userId() == user) {
                    self = r.deviceId() == device && r.periodId() == group.myPeriodId()
                            && rsa.equals(identity.getPublic());
                    if (!self) {
                        throw new GeneralSecurityException("Device mismatch");
                    }
                }
                var target = new Context(group.conversationId(), keys.epochId(), r.userId(), r.deviceId(), r.periodId());
                grants.add(new Grant(r.deviceId(), r.periodId(), CryptoUtil.wrapGroupKey(key, rsa, target), GROUP_VERSION));
            }
            if (!self) {
                throw new GeneralSecurityException("Issuer missing");
            }
            return new Batch(group.conversationId(), keys.epochId(), grants);
        } catch (GeneralSecurityException invalid) {
            throw new CompletionException(invalid);
        }
    }

    private synchronized CompletableFuture<Unwrapped> key(long group, long epoch) {
        if (closed) {
            return CompletableFuture.failedFuture(new IllegalStateException("Login ended"));
        }
        return cache.get(new Epoch(group, epoch), () -> GroupApi.grant(socket, group, epoch).thenApplyAsync(grant -> {
            checkOpen();
            if (grant.epochId() != epoch || grant.deviceId() != device || grant.envelopeVersion() != GROUP_VERSION
                    || grant.wrappedKey().length != CryptoUtil.WRAPPED_BYTES) {
                throw new IllegalArgumentException("Invalid grant");
            }
            try {
                var target = new Context(group, epoch, user, device, grant.periodId());
                return new Unwrapped(grant.periodId(),
                        CryptoUtil.unwrapGroupKey(grant.wrappedKey(), identity.getPrivate(), target));
            } catch (GeneralSecurityException invalid) {
                throw new CompletionException(invalid);
            }
        }).orTimeout(15, TimeUnit.SECONDS));
    }

    public CompletableFuture<Void> ready(Roster roster) {
        return activeKey(roster).thenRun(this::checkOpen);
    }

    private CompletableFuture<SecretKey> activeKey(Roster roster) {
        var group = roster.group();
        if (!Boolean.TRUE.equals(group.canSend()) || !"ACTIVE".equals(group.epochStatus())
                || group.epochId() == null || group.myPeriodId() == null) {
            return CompletableFuture.failedFuture(new IllegalStateException("No active grant"));
        }
        return key(group.conversationId(), group.epochId()).thenApply(grant -> {
            if (grant.period() != group.myPeriodId()) {
                throw new IllegalStateException("Wrong membership period");
            }
            return grant.key();
        });
    }

    public CompletableFuture<ChatApi.ChatMessage> send(Roster roster, String draft) {
        if (ChatRules.textError(draft) != null || draft.indexOf(0) >= 0
                || draft.codePoints().anyMatch(cp -> cp >= 0xd800 && cp <= 0xdfff)) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid message"));
        }
        var group = roster.group();
        return activeKey(roster)
                .thenApplyAsync(key -> {
                    checkOpen();
                    var ctx = new Context(group.conversationId(), group.epochId(), user, device, group.myPeriodId());
                    return new ChatApi.EncryptedSend(group.conversationId(), ChatApi.GROUP,
                            CryptoUtil.encrypt(draft.strip(), key, ctx), GROUP_VERSION, group.epochId(),
                            device, group.myPeriodId());
                }).thenCompose(payload -> {
                    checkOpen();
                    return ChatApi.sendGroup(socket, payload);
                });
    }

    public CompletableFuture<String> decrypt(ChatApi.ChatMessage m) {
        if (!ChatApi.GROUP.equals(m.conversationType()) || m.text() != null || m.ciphertext() == null
                || !Integer.valueOf(GROUP_VERSION).equals(m.payloadVersion()) || m.epochId() == null
                || m.senderDeviceId() == null || m.senderPeriodId() == null || m.sender() == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid encrypted message"));
        }
        return key(m.conversationId(), m.epochId()).thenApplyAsync(grant -> {
            checkOpen();
            var sender = new Context(m.conversationId(), m.epochId(), m.sender().userId(),
                    m.senderDeviceId(), m.senderPeriodId());
            try {
                String text = CryptoUtil.decrypt(m.ciphertext(), grant.key(), sender);
                checkOpen();
                if (text.length() > ChatRules.MAX_LENGTH || text.isBlank() || text.indexOf(0) >= 0) {
                    throw new GeneralSecurityException("Invalid group text");
                }
                return text;
            } catch (GeneralSecurityException invalid) {
                throw new CompletionException(invalid);
            }
        });
    }

    private void checkOpen() {
        if (closed) {
            throw new IllegalStateException("Login ended");
        }
    }

    @Override
    public synchronized void close() {
        closed = true;
        uploads.clear();
        cache.clear();
    }
}
