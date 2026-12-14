package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.FriendDto;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.PushService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.Set;

@Component
public class FriendHandler implements CommandHandler {
    private static final Set<String> COMMANDS = Set.of(
            MessageType.GET_FRIENDS.name(), MessageType.SEARCH_USERS.name(),
            MessageType.FRIEND_REQUEST_SEND.name(), MessageType.FRIEND_REQUEST_RESPOND.name(),
            MessageType.GET_FRIEND_REQUESTS.name(), MessageType.FRIEND_REMOVE.name(),
            MessageType.BLOCK_USER.name(), MessageType.UNBLOCK_USER.name(), MessageType.GET_BLOCKED.name());

    private final FriendService friends;
    private final PushService pushes;

    public FriendHandler(FriendService friends, PushService pushes) {
        this.friends = friends;
        this.pushes = pushes;
    }

    @Override
    public Set<String> commandTypes() {
        return COMMANDS;
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actorId = friends.requireCaller(session);
            MessageType type = MessageType.valueOf(request.type());
            JsonNode payload = request.payload();
            checkFields(type, payload);
            return switch (type) {
                case GET_FRIENDS -> Response.success(request,
                        friends.listFriends(actorId, pageFilter(payload), onlineOnly(payload)));
                case SEARCH_USERS -> Response.success(request, friends.search(actorId, searchFilter(payload)));
                case GET_FRIEND_REQUESTS -> Response.success(request,
                        friends.listRequests(actorId, enumValue(payload, "direction", FriendDto.Direction.class),
                                pageFilter(payload)));
                case GET_BLOCKED -> Response.success(request, friends.listBlocked(actorId, pageFilter(payload)));
                case FRIEND_REQUEST_SEND -> committed(session, request,
                        friends.sendRequest(session, positiveId(payload, "recipientUserId")));
                case FRIEND_REQUEST_RESPOND -> committed(session, request,
                        friends.respond(session, positiveId(payload, "requestId"),
                                enumValue(payload, "action", FriendDto.InvitationAction.class)));
                case FRIEND_REMOVE -> committed(session, request,
                        friends.removeFriend(session, positiveId(payload, "userId")));
                case BLOCK_USER -> committed(session, request, friends.block(session, positiveId(payload, "userId")));
                case UNBLOCK_USER -> committed(session, request, friends.unblock(session, positiveId(payload, "userId")));
                default -> throw new IllegalStateException("Not a friend command");
            };
        } catch (FriendService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private Response committed(ClientSession session, Request request, FriendService.Mutation mutation) {
        if (!mutation.notices().isEmpty()) {
            session.afterResponse(() -> pushes.deliver(mutation.notices()));
        }
        return Response.success(request, mutation.payload());
    }

    private static void checkFields(MessageType type, JsonNode payload) {
        Set<String> allowed = switch (type) {
            case GET_FRIENDS -> Set.of("q", "onlineOnly", "page", "pageSize");
            case SEARCH_USERS, GET_BLOCKED -> Set.of("q", "page", "pageSize");
            case GET_FRIEND_REQUESTS -> Set.of("direction", "q", "page", "pageSize");
            case FRIEND_REQUEST_SEND -> Set.of("recipientUserId");
            case FRIEND_REQUEST_RESPOND -> Set.of("requestId", "action");
            case FRIEND_REMOVE, BLOCK_USER, UNBLOCK_USER -> Set.of("userId");
            default -> throw new IllegalStateException("Not a friend command");
        };
        if (payload.properties().stream().anyMatch(field -> !allowed.contains(field.getKey()))) {
            throw validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
        }
    }

    private static FriendDto.PageFilter pageFilter(JsonNode payload) {
        String query = optionalText(payload, "q");
        JsonNode page = payload.path("page");
        long pageNumber = page.isMissingNode() || page.isNull() ? 1 : positiveId(payload, "page");
        return new FriendDto.PageFilter(query == null ? "" : query.strip(),
                pageNumber, pageSize(payload));
    }

    private static FriendDto.PageFilter searchFilter(JsonNode payload) {
        FriendDto.PageFilter filter = pageFilter(payload);
        if (filter.q().codePointCount(0, filter.q().length()) < 2) {
            throw validation("q", "Từ khóa cần ít nhất 2 ký tự.");
        }
        return filter;
    }

    private static boolean onlineOnly(JsonNode payload) {
        JsonNode value = payload.path("onlineOnly");
        if (value.isMissingNode() || value.isNull()) {
            return false;
        }
        if (!value.isBoolean()) {
            throw validation("onlineOnly", "Giá trị phải là true hoặc false.");
        }
        return value.booleanValue();
    }

    private static long positiveId(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0) {
            throw validation(field, "ID phải là số nguyên dương.");
        }
        return value.longValue();
    }

    private static int pageSize(JsonNode payload) {
        JsonNode value = payload.path("pageSize");
        if (value.isMissingNode() || value.isNull()) {
            return 50;
        }
        if (!value.isIntegralNumber() || !value.canConvertToInt()
                || value.intValue() < 1 || value.intValue() > 50) {
            throw validation("pageSize", "Giá trị phải là số nguyên từ 1 đến 50.");
        }
        return value.intValue();
    }

    private static String optionalText(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (!value.isTextual() || value.textValue().indexOf('\0') >= 0) {
            throw validation(field, "Giá trị văn bản không hợp lệ.");
        }
        return value.textValue();
    }

    private static <T extends Enum<T>> T enumValue(JsonNode payload, String field, Class<T> type) {
        String value = optionalText(payload, field);
        if (value == null) {
            throw validation(field, "Trường này là bắt buộc.");
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException exception) {
            throw validation(field, "Giá trị không được hỗ trợ.");
        }
    }

    private static FriendService.Rejected validation(String field, String message) {
        return new FriendService.Rejected(ErrorCode.VALIDATION, message, field);
    }
}
