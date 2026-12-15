package com.chatapp.server.service;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.dto.GroupDto.Device;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.repository.GroupKeyRepository;
import com.chatapp.server.repository.UserRepository;
import com.chatapp.server.service.ChatService.Rejected;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.GeneralSecurityException;
import java.security.interfaces.RSAPublicKey;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/** The server binds public keys. Only a member's device can prepare the group's key grants. */
@Service
public class GroupKeyService {
    private final GroupKeyRepository keys;
    private final UserRepository users;
    private final FriendService friends;

    public GroupKeyService(GroupKeyRepository keys, UserRepository users, FriendService friends) {
        this.keys = keys;
        this.users = users;
        this.friends = friends;
    }

    @Transactional
    public Device register(ClientSession session, long actor, UUID uid, String encoded, int version) {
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
            return current.device();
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
        return device;
    }
}
