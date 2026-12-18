package com.chatapp.server.service;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.repository.GroupKeyRepository;
import com.chatapp.server.repository.GroupRepository;
import com.chatapp.server.repository.UserRepository;
import com.chatapp.server.service.ChatService.Rejected;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.security.GeneralSecurityException;
import java.security.interfaces.RSAPublicKey;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The server binds public keys. Only a member's device can prepare the group's key grants. */
@Service
public class GroupKeyService {
    private final GroupKeyRepository keys;
    private final UserRepository users;
    private final FriendService friends;
    private final GroupRepository groups;

    public GroupKeyService(GroupKeyRepository keys, UserRepository users, FriendService friends, GroupRepository groups) {
        this.groups = groups;
        this.keys = keys;
        this.users = users;
        this.friends = friends;
    }

    public record Registration(Device device, List<Long> changedGroups) {
    }

    @Transactional
    public Registration register(ClientSession session, long actor, UUID uid, String encoded, int version) {
        byte[] publicKey;
        try {
            publicKey = Base64.getDecoder().decode(encoded);
            RSAPublicKey rsa = (RSAPublicKey) CryptoUtil.decodePublicKey(publicKey);
            if (rsa.getModulus().bitLength() != 2048
                    || !Arrays.equals(publicKey, rsa.getEncoded())) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException | GeneralSecurityException invalid) {
            throw Rejected.validation("publicKey", "Khóa công khai không hợp lệ.");
        }

        users.lockById(actor);
        friends.requireCaller(session);
        var current = keys.current(actor).orElse(null);
        if (current != null && current.device().deviceUid().equals(uid)) {
            if (current.device().keyFormatVersion() != version || !Arrays.equals(publicKey, current.publicKey())) {
                throw new Rejected(ErrorCode.CONFLICT, "Thiết bị đã đăng ký khóa khác.", "publicKey");
            }
            return new Registration(current.device(), List.of());
        }
        if (version != CryptoUtil.KEY_FORMAT_VERSION) {
            throw Rejected.validation("keyFormatVersion", "Phiên bản khóa không được hỗ trợ.");
        }
        List<Long> groups = keys.lockOpenGroups(actor);
        OffsetDateTime time = keys.cutover();
        Device device = keys.replace(actor, uid, publicKey, version, time);
        for (long group : groups) {
            keys.startPending(group, time);
        }
        return new Registration(device, groups);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public MemberKeys pending(ClientSession session, long actor, long group) {
        var epoch = keys.epoch(group).orElseThrow(GroupKeyService::missing);
        var recipients = keys.recipients(group, epoch.id());
        requireRecipient(session, actor, recipients);
        if (!"PENDING".equals(epoch.status())) {
            throw conflict();
        }
        return new MemberKeys(epoch.id(), epoch.startsAt(), recipients);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DeviceGrant fetch(ClientSession session, long actor, long group, long epoch) {
        if (session.deviceId() == null) {
            throw missing();
        }
        return keys.grant(group, epoch, actor, session.deviceId()).orElseThrow(GroupKeyService::missing);
    }

    public record Accepted(Activation activation, boolean changed) {
    }

    @Transactional
    public Accepted upload(ClientSession session, long actor, Batch batch) {
        long group = batch.conversationId();
        users.lockById(actor);
        friends.requireCaller(session);
        if (!groups.lockOpen(group) || groups.role(group, actor) == null) {
            throw missing();
        }
        var epoch = keys.epoch(group).orElseThrow(GroupKeyService::missing);
        if (epoch.id() != batch.epochId()) {
            throw conflict();
        }
        var recipients = keys.recipients(group, epoch.id());
        requireRecipient(session, actor, recipients);
        Map<Long, Grant> byDevice = new HashMap<>();
        for (Grant grant : batch.grants()) {
            if (byDevice.put(grant.deviceId(), grant) != null) {
                throw Rejected.validation("grants", "Thiết bị bị trùng.");
            }
        }
        if (byDevice.size() != recipients.size()) {
            throw conflict();
        }
        for (Recipient target : recipients) {
            Grant grant = byDevice.get(target.deviceId());
            if (grant == null || grant.periodId() != target.periodId()) {
                throw conflict();
            }
        }
        if ("ACTIVE".equals(epoch.status())) {
            var stored = keys.accepted(epoch.id());
            if (stored.size() != byDevice.size()) {
                throw conflict();
            }
            for (Grant saved : stored) {
                Grant retry = byDevice.get(saved.deviceId());
                if (retry == null || retry.periodId() != saved.periodId()
                        || retry.envelopeVersion() != saved.envelopeVersion()
                        || !Arrays.equals(saved.wrappedKey(), retry.wrappedKey())) {
                    throw conflict();
                }
            }
            return new Accepted(new Activation(epoch.id(), "ACTIVE", epoch.activatedAt()), false);
        }
        for (Recipient target : recipients) {
            keys.insertGrant(group, epoch.id(), target.userId(), byDevice.get(target.deviceId()));
        }
        return new Accepted(new Activation(epoch.id(), "ACTIVE", keys.activate(group, epoch.id())), true);
    }

    private static void requireRecipient(ClientSession session, long actor, List<Recipient> recipients) {
        Long device = session.deviceId();
        if (device == null || recipients.stream().noneMatch(r -> r.userId() == actor && r.deviceId() == device)) {
            throw missing();
        }
    }

    private static Rejected missing() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy khóa phù hợp cho thiết bị.", null);
    }

    private static Rejected conflict() {
        return new Rejected(ErrorCode.CONFLICT, "Khóa nhóm đã thay đổi. Hãy tải lại nhóm.", "epochId");
    }
}
