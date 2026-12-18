package com.chatapp.user.crypto;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.crypto.CryptoUtil.Context;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.GroupApi;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.security.KeyPair;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GroupEncryptionTest {
    private static final Instant NOW = Instant.now();
    private static final KeyPair A = CryptoUtil.generateDeviceKeyPair();
    private static final KeyPair B = CryptoUtil.generateDeviceKeyPair();
    private static final Recipient SELF = new Recipient(1, 11, 21, A.getPublic().getEncoded(), 1);
    private static final Recipient OFFLINE = new Recipient(2, 12, 22, B.getPublic().getEncoded(), 1);
    private static final Context SENDER = new Context(7, 8, 1, 11, 21);
    private final MockServerConnection socket = new MockServerConnection();
    private final GroupEncryption client = new GroupEncryption(socket, 1, 11, A);
    private final SecretKey key = CryptoUtil.generateGroupKey();

    @AfterEach
    void close() {
        client.close();
        socket.close();
    }

    private static Roster roster(boolean active) {
        var group = new ChatDto.Conversation(7, ChatDto.ConversationType.GROUP, null, NOW, null, null,
                null, 0, false, null, false, false, "Java", null, "ADMIN", 3,
                active ? "ACTIVE" : "PENDING", active, 8L, 21L);
        return new Roster(group, List.of(new Member(1, "a", "A", "ADMIN", true),
                new Member(2, "b", "B", "MEMBER", false), new Member(3, "c", "C", "MEMBER", true)));
    }

    private DeviceGrant grant() throws Exception {
        return new DeviceGrant(8, 11, 21, CryptoUtil.wrapGroupKey(key, A.getPublic(), SENDER), 2);
    }

    private static ChatApi.ChatMessage message(byte[] ciphertext) {
        return new ChatApi.ChatMessage(5, 7, "GROUP", new ChatApi.PublicUser(1, "a", "A"), NOW,
                null, ciphertext, 2, 8L, 11L, 21L);
    }

    @Test
    void offlineDeviceGetsSameKeyAndIssuerReloadsCommittedGrant() throws Exception {
        var uploaded = new AtomicReference<Batch>();
        socket.handle("GET_MEMBER_KEYS", ignored -> new MemberKeys(8, NOW, List.of(SELF, OFFLINE)));
        socket.handle("UPLOAD_KEY_GRANTS", request -> {
            uploaded.set((Batch) request);
            return new Activation(8, "ACTIVE", NOW);
        });
        client.issue(roster(false)).join();
        var grants = uploaded.get().grants();
        assertEquals(2, grants.size());
        var candidate = CryptoUtil.unwrapGroupKey(grants.getFirst().wrappedKey(), A.getPrivate(), SENDER);
        assertEquals(candidate, CryptoUtil.unwrapGroupKey(grants.getLast().wrappedKey(), B.getPrivate(),
                new Context(7, 8, 2, 12, 22)));
        var accepted = grant();
        socket.handle("GET_KEY_GRANTS", ignored -> accepted);
        assertEquals("committed", client.decrypt(message(CryptoUtil.encrypt("committed", key, SENDER))).join());
    }

    @Test
    void inconsistentDirectoryAndOversizedFramesNeverReachUpload() {
        var uploads = new AtomicInteger();
        socket.handle("UPLOAD_KEY_GRANTS", ignored -> uploads.incrementAndGet());
        byte[] pub = OFFLINE.publicKey();
        for (var invalid : List.of(List.of(OFFLINE), List.of(SELF, SELF),
                List.of(new Recipient(1, 11, 21, pub, 1)),
                List.of(SELF, new Recipient(2, 12, 22, new byte[1], 1)),
                List.of(SELF, new Recipient(2, 11, 22, pub, 1)),
                List.of(SELF, new Recipient(2, 12, 21, pub, 1)),
                List.of(SELF, new Recipient(2, 12, 22, pub, 3)),
                List.of(SELF, new Recipient(4, 12, 22, pub, 1)))) {
            socket.handle("GET_MEMBER_KEYS", ignored -> new MemberKeys(8, NOW, invalid));
            assertThrows(CompletionException.class, () -> client.issue(roster(false)).join());
        }
        var large = new Batch(7, 8, Collections.nCopies(3100, new Grant(11, 21, new byte[256], 2)));
        assertThrows(CompletionException.class, () -> GroupApi.upload(socket, large).join());
        assertEquals(0, uploads.get());
    }

    @Test
    void retriesAfterConflictUseOneGrantPerLoginAndNeverCacheRejectedGrants() throws Exception {
        var valid = grant();
        socket.handle("GET_MEMBER_KEYS", ignored -> new MemberKeys(8, NOW, List.of(SELF, OFFLINE)));
        socket.handle("UPLOAD_KEY_GRANTS", ignored -> {
            throw new ServerException("CONFLICT", "Changed epoch");
        });
        assertThrows(CompletionException.class, () -> client.issue(roster(false)).join());
        var calls = new AtomicInteger();
        socket.handle("GET_KEY_GRANTS", ignored -> switch (calls.incrementAndGet()) {
            case 1 -> new DeviceGrant(8, 12, 21, valid.wrappedKey(), 2);
            case 2 -> new DeviceGrant(8, 11, 21, valid.wrappedKey(), 1);
            case 3 -> new DeviceGrant(8, 11, 22, valid.wrappedKey(), 2);
            default -> valid;
        });
        for (int i = 0; i < 3; i++) {
            assertThrows(CompletionException.class, () -> client.ready(roster(true)).join());
        }
        CompletableFuture.allOf(client.ready(roster(true)), client.ready(roster(true))).join();
        assertEquals(4, calls.get());
        client.close();
        assertThrows(CompletionException.class, () -> client.ready(roster(true)).join());
        try (var fresh = new GroupEncryption(socket, 1, 11, A)) {
            fresh.ready(roster(true)).join();
        }
        assertEquals(5, calls.get());
    }

    @Test
    void logoutStopsLateIssuanceBeforeUpload() {
        var lookup = new CompletableFuture<MemberKeys>();
        var calls = new AtomicInteger();
        socket.handle("GET_MEMBER_KEYS", ignored -> lookup.join());
        socket.handle("UPLOAD_KEY_GRANTS", ignored -> calls.incrementAndGet());
        var issued = client.issue(roster(false));
        assertSame(issued, client.issue(roster(false)));
        client.close();
        lookup.complete(new MemberKeys(8, NOW, List.of(SELF, OFFLINE)));
        assertThrows(CompletionException.class, issued::join);
        assertEquals(0, calls.get());
    }

    @Test
    void matchesPrivateComposerAndSendsOnlyAuthenticatedCiphertext() throws Exception {
        var valid = grant();
        socket.handle("GET_KEY_GRANTS", ignored -> valid);
        var sends = new AtomicInteger();
        socket.handle("SEND_MESSAGE", request -> {
            sends.incrementAndGet();
            return new ChatApi.Sent(message(((ChatApi.EncryptedSend) request).ciphertext()));
        });
        for (String invalid : List.of("    ", "x".repeat(2001), "🐳".repeat(1001))) {
            assertNotNull(ChatRules.textError(invalid));
            assertThrows(CompletionException.class, () -> client.send(roster(true), invalid).join());
        }
        assertThrows(CompletionException.class, () -> client.send(roster(false), "pending").join());
        assertEquals(0, sends.get());
        for (String text : List.of("  An  Bình  ", "x".repeat(2000), "ệ".repeat(2000), "🐳".repeat(1000))) {
            assertNull(ChatRules.textError(text));
            var sent = client.send(roster(true), text).join();
            assertNull(sent.text());
            assertEquals(text.strip(), client.decrypt(sent).join());
            sent.ciphertext()[0] ^= 1;
            assertThrows(CompletionException.class, () -> client.decrypt(sent).join());
        }
        assertEquals(4, sends.get());
    }
}
