package com.chatapp.user.api;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.user.AppSession;
import com.chatapp.user.crypto.DeviceKeyStore.Identity;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerConnection;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public final class GroupApi {
    private GroupApi() {
    }

    public static CompletableFuture<Device> register(ServerConnection connection, Identity identity) {
        return connection.send("UPLOAD_PUBLIC_KEY", Map.of("deviceUid", identity.uid(),
                "publicKey", CryptoUtil.encodePublicKey(identity.keys().getPublic()),
                "keyFormatVersion", CryptoUtil.KEY_FORMAT_VERSION), Device.class);
    }

    public static CompletableFuture<GroupResult> create(String name, List<Long> users) {
        return AppSession.connection().send("GROUP_CREATE", Map.of("groupName", name, "memberUserIds", users),
                GroupResult.class);
    }

    public static CompletableFuture<Roster> members(long id) {
        return AppSession.connection().send("GET_GROUP_MEMBERS", Map.of("conversationId", id), Roster.class);
    }

    public static CompletableFuture<GroupResult> add(long id, List<Long> users) {
        return AppSession.connection().send("GROUP_ADD_MEMBER", Map.of("conversationId", id, "memberUserIds", users),
                GroupResult.class);
    }

    public static CompletableFuture<GroupResult> rename(long id, String name) {
        return AppSession.connection().send("GROUP_RENAME", Map.of("conversationId", id, "groupName", name),
                GroupResult.class);
    }

    public static CompletableFuture<MemberResult> setAdmin(long id, long user, boolean admin) {
        return AppSession.connection().send("GROUP_SET_ADMIN", Map.of("conversationId", id, "userId", user,
                "groupRole", admin ? "ADMIN" : "MEMBER"), MemberResult.class);
    }

    public static CompletableFuture<Void> remove(long id, long user) {
        return AppSession.connection().send("GROUP_REMOVE_MEMBER", Map.of("conversationId", id, "userId", user),
                Void.class);
    }

    public static String error(Throwable failure) {
        var server = ErrorText.server(failure);
        return server == null || server.getMessage() == null ? ErrorText.of(failure) : server.getMessage();
    }

    public static CompletableFuture<MemberKeys> recipients(ServerConnection socket, long group) {
        return socket.send("GET_MEMBER_KEYS", Map.of("conversationId", group), MemberKeys.class);
    }

    public static CompletableFuture<Activation> upload(ServerConnection socket, Batch batch) {
        // Include the outer request and the largest possible ID in the frame budget.
        if (JsonCodec.encode(Map.of("type", "UPLOAD_KEY_GRANTS", "reqId", Long.MAX_VALUE,
                "payload", batch)).length > 1024 * 1024) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Grant frame exceeds 1 MiB"));
        }
        return socket.send("UPLOAD_KEY_GRANTS", batch, Activation.class);
    }

    public static CompletableFuture<DeviceGrant> grant(ServerConnection socket, long group, long epoch) {
        return socket.send("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", epoch), DeviceGrant.class);
    }
}
