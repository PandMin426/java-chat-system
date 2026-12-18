package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.ChatService.Rejected;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.GroupKeyService;
import com.chatapp.server.service.GroupService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.chatapp.server.handler.ChatHandler.*;

@Component
public class GroupHandler implements CommandHandler {
    private final FriendService friends;
    private final GroupService groups;
    private final GroupKeyService keys;

    public GroupHandler(FriendService friends, GroupService groups, GroupKeyService keys) {
        this.friends = friends;
        this.groups = groups;
        this.keys = keys;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of("GROUP_CREATE", "GROUP_ADD_MEMBER", "GROUP_RENAME", "GET_GROUP_MEMBERS",
                "GROUP_SET_ADMIN", "GROUP_REMOVE_MEMBER", "UPLOAD_PUBLIC_KEY");
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actor = friends.requireCaller(session);
            JsonNode body = request.payload();
            return switch (MessageType.valueOf(request.type())) {
                case GROUP_CREATE -> {
                    checkFields(body, Set.of("groupName", "memberUserIds"));
                    yield Response.success(request, groups.create(session, actor, name(body), invited(body)));
                }
                case GET_GROUP_MEMBERS -> {
                    checkFields(body, Set.of("conversationId"));
                    yield Response.success(request, groups.roster(session, actor, id(body, "conversationId")));
                }
                case GROUP_RENAME -> {
                    checkFields(body, Set.of("conversationId", "groupName"));
                    yield Response.success(request, groups.rename(session, actor, id(body, "conversationId"), name(body)));
                }
                case GROUP_ADD_MEMBER -> {
                    checkFields(body, Set.of("conversationId", "memberUserIds"));
                    yield Response.success(request, groups.add(session, actor, id(body, "conversationId"), invited(body)));
                }
                case GROUP_SET_ADMIN -> {
                    checkFields(body, Set.of("conversationId", "userId", "groupRole"));
                    String role = body.path("groupRole").textValue();
                    if (!"ADMIN".equals(role) && !"MEMBER".equals(role)) {
                        throw Rejected.validation("groupRole", "Vai trò không hợp lệ.");
                    }
                    yield Response.success(request, groups.setRole(session, actor, id(body, "conversationId"),
                            id(body, "userId"), role));
                }
                case GROUP_REMOVE_MEMBER -> {
                    checkFields(body, Set.of("conversationId", "userId"));
                    groups.remove(session, actor, id(body, "conversationId"), id(body, "userId"));
                    yield Response.success(request);
                }
                case UPLOAD_PUBLIC_KEY -> {
                    checkFields(body, Set.of("deviceUid", "publicKey", "keyFormatVersion"));
                    String uid = body.path("deviceUid").asText("");
                    if (uid.length() != 36 || !body.path("publicKey").isTextual()
                            || id(body, "keyFormatVersion") > Short.MAX_VALUE) {
                        throw Rejected.validation("deviceUid", "Thông tin thiết bị không hợp lệ.");
                    }
                    UUID deviceUid;
                    try {
                        deviceUid = UUID.fromString(uid);
                    } catch (IllegalArgumentException invalid) {
                        throw Rejected.validation("deviceUid", "Mã thiết bị không hợp lệ.");
                    }
                    var device = keys.register(session, actor, deviceUid, body.path("publicKey").textValue(),
                            body.path("keyFormatVersion").intValue());
                    session.bindDevice(device.deviceId());
                    yield Response.success(request, device);
                }
                default -> throw new IllegalStateException("Unknown group command");
            };
        } catch (Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (FriendService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private static String name(JsonNode body) {
        String value = body.path("groupName").textValue();
        if (!validText(value) || value.strip().codePoints().count() > 50) {
            throw Rejected.validation("groupName", "Tên nhóm cần từ 1 đến 50 ký tự.");
        }
        return value.strip();
    }

    private static Set<Long> invited(JsonNode body) {
        JsonNode values = body.path("memberUserIds");
        if (!values.isArray() || values.isEmpty()) {
            throw Rejected.validation("memberUserIds", "Cần chọn ít nhất một người khác.");
        }
        Set<Long> ids = new HashSet<>();
        for (JsonNode value : values) {
            if (!ids.add(positiveId(value, "memberUserIds"))) {
                throw Rejected.validation("memberUserIds", "Thành viên không được trùng.");
            }
        }
        return ids;
    }
}
