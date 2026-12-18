package com.chatapp.server.handler;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.GroupDto.Batch;
import com.chatapp.common.protocol.dto.GroupDto.Grant;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.ChatService.Rejected;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.GroupKeyService;
import com.chatapp.server.service.GroupService;
import com.chatapp.server.service.PushService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static com.chatapp.server.handler.ChatHandler.*;

@Component
public class GroupHandler implements CommandHandler {
    private final FriendService friends;
    private final GroupService groups;
    private final GroupKeyService keys;

    private final PushService pushes;

    public GroupHandler(FriendService friends, GroupService groups, GroupKeyService keys, PushService pushes) {
        this.pushes = pushes;
        this.friends = friends;
        this.groups = groups;
        this.keys = keys;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of("GROUP_CREATE", "GROUP_ADD_MEMBER", "GROUP_RENAME", "GET_GROUP_MEMBERS",
                "GROUP_SET_ADMIN", "GROUP_REMOVE_MEMBER", "UPLOAD_PUBLIC_KEY",
                "GET_MEMBER_KEYS", "UPLOAD_KEY_GRANTS", "GET_KEY_GRANTS");
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actor = friends.requireCaller(session);
            JsonNode body = request.payload();
            return switch (MessageType.valueOf(request.type())) {
                case GROUP_CREATE -> {
                    checkFields(body, Set.of("groupName", "memberUserIds"));
                    var created = groups.create(session, actor, name(body), invited(body));
                    session.afterResponse(() -> pushes.rotation(created.group().conversationId()));
                    yield Response.success(request, created);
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
                    var added = groups.add(session, actor, id(body, "conversationId"), invited(body));
                    session.afterResponse(() -> pushes.rotation(added.group().conversationId()));
                    yield Response.success(request, added);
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
                    long group = groups.remove(session, actor, id(body, "conversationId"), id(body, "userId"));
                    session.afterResponse(() -> pushes.rotation(group));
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
                    var registration = keys.register(session, actor, deviceUid, body.path("publicKey").textValue(),
                            body.path("keyFormatVersion").intValue());
                    session.bindDevice(registration.device().deviceId());
                    session.afterResponse(() -> registration.changedGroups().forEach(pushes::rotation));
                    yield Response.success(request, registration.device());
                }
                case GET_MEMBER_KEYS -> {
                    checkFields(body, Set.of("conversationId"));
                    yield Response.success(request, keys.pending(session, actor, id(body, "conversationId")));
                }
                case GET_KEY_GRANTS -> {
                    checkFields(body, Set.of("conversationId", "epochId"));
                    yield Response.success(request, keys.fetch(session, actor, id(body, "conversationId"), id(body, "epochId")));
                }
                case UPLOAD_KEY_GRANTS -> {
                    Batch batch = batch(body);
                    var result = keys.upload(session, actor, batch);
                    if (result.changed()) {
                        session.afterResponse(() -> pushes.rotation(batch.conversationId()));
                    }
                    yield Response.success(request, result.activation());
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

    private static Batch batch(JsonNode body) {
        checkFields(body, Set.of("conversationId", "epochId", "grants"));
        JsonNode array = body.path("grants");
        if (!array.isArray() || array.isEmpty()) {
            throw Rejected.validation("grants", "Thiếu danh sách khóa.");
        }
        var grants = new ArrayList<Grant>();
        for (JsonNode row : array) {
            checkFields(row, Set.of("deviceId", "periodId", "wrappedKey", "envelopeVersion"));
            if (id(row, "envelopeVersion") != CryptoUtil.GROUP_VERSION) {
                throw Rejected.validation("envelopeVersion", "Phiên bản khóa không hợp lệ.");
            }
            grants.add(new Grant(id(row, "deviceId"), id(row, "periodId"),
                    bytes(row, "wrappedKey", CryptoUtil.WRAPPED_BYTES, CryptoUtil.WRAPPED_BYTES),
                    CryptoUtil.GROUP_VERSION));
        }
        return new Batch(id(body, "conversationId"), id(body, "epochId"), grants);
    }
}
