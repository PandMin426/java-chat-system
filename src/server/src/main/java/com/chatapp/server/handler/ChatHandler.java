package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.ChatDto.ConversationType;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.ChatService;
import com.chatapp.server.service.ChatService.Rejected;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.PushService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.Set;

@Component
public class ChatHandler implements CommandHandler {
    private static final Set<String> COMMANDS = Set.of(
            MessageType.OPEN_CONVERSATION.name(), MessageType.GET_CONVERSATIONS.name(),
            MessageType.SEND_MESSAGE.name(), MessageType.LOAD_HISTORY.name(), MessageType.MARK_READ.name());

    private final FriendService friends;
    private final ChatService chat;
    private final PushService pushes;

    public ChatHandler(FriendService friends, ChatService chat, PushService pushes) {
        this.friends = friends;
        this.chat = chat;
        this.pushes = pushes;
    }

    @Override
    public Set<String> commandTypes() {
        return COMMANDS;
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actor = friends.requireCaller(session);
            JsonNode body = request.payload();
            return switch (MessageType.valueOf(request.type())) {
                case OPEN_CONVERSATION -> {
                    checkFields(body, Set.of("peerUserId"));
                    yield Response.success(request, chat.open(session, actor, id(body, "peerUserId")));
                }
                case GET_CONVERSATIONS -> {
                    checkFields(body, Set.of("conversationId", "conversationType", "page", "pageSize"));
                    Long page = optionalId(body, "page");
                    yield Response.success(request, chat.list(actor, optionalId(body, "conversationId"),
                            type(body, false), page == null ? 1 : page, size(body, "pageSize")));
                }
                case SEND_MESSAGE -> send(session, request, actor, body);
                case LOAD_HISTORY -> {
                    checkFields(body, Set.of("conversationId", "beforeMessageId", "afterMessageId", "limit"));
                    Long before = optionalId(body, "beforeMessageId");
                    Long after = optionalId(body, "afterMessageId");
                    if (before != null && after != null) {
                        throw Rejected.validation(null, "Chỉ chọn một mốc tải lịch sử.");
                    }
                    yield Response.success(request, chat.history(actor, id(body, "conversationId"),
                            before, after, size(body, "limit")));
                }
                case MARK_READ -> {
                    checkFields(body, Set.of("conversationId", "messageId"));
                    yield Response.success(request, chat.markRead(actor, id(body, "conversationId"),
                            id(body, "messageId")));
                }
                default -> throw new IllegalStateException("Not a chat command");
            };
        } catch (Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (FriendService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private Response send(ClientSession session, Request request, long actor, JsonNode body) {
        if (type(body, true) != ConversationType.PRIVATE) {
            throw Rejected.validation("conversationType", "Lệnh gửi tin hiện hỗ trợ hội thoại riêng.");
        }
        checkFields(body, Set.of("conversationId", "conversationType", "text"));
        JsonNode value = body.path("text");
        String message = value.textValue();
        if (message == null || message.isBlank() || message.indexOf(0) >= 0
                || message.codePointCount(0, message.length()) > 2000
                || message.codePoints().anyMatch(codePoint -> codePoint >= 0xD800 && codePoint <= 0xDFFF)) {
            throw Rejected.validation("text", "Tin nhắn cần từ 1 đến 2000 ký tự hợp lệ và có nội dung.");
        }
        ChatService.Sent sent = chat.send(session, actor, id(body, "conversationId"), message);
        ChatDto.MessageResult result = new ChatDto.MessageResult(sent.message());
        session.afterResponse(() -> pushes.deliver(sent.recipientId(), new Push(MessageType.MESSAGE_NEW.name(), result)));
        return Response.success(request, result);
    }

    private static ConversationType type(JsonNode body, boolean required) {
        JsonNode field = body.path("conversationType");
        if (!required && (field.isMissingNode() || field.isNull())) {
            return null;
        }
        if (field.isTextual()) {
            for (ConversationType type : ConversationType.values()) {
                if (type.name().equals(field.textValue())) {
                    return type;
                }
            }
        }
        throw Rejected.validation("conversationType", "Loại hội thoại không hợp lệ.");
    }

    private static void checkFields(JsonNode body, Set<String> allowed) {
        if (body.properties().stream().anyMatch(field -> !allowed.contains(field.getKey()))) {
            throw Rejected.validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
        }
    }

    private static Long optionalId(JsonNode body, String field) {
        JsonNode value = body.path(field);
        return value.isMissingNode() || value.isNull() ? null : id(body, field);
    }

    private static long id(JsonNode body, String field) {
        JsonNode value = body.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0) {
            throw Rejected.validation(field, "Giá trị phải là số nguyên dương.");
        }
        return value.longValue();
    }

    private static int size(JsonNode body, String field) {
        Long value = optionalId(body, field);
        if (value == null) {
            return 50;
        }
        if (value > 50) {
            throw Rejected.validation(field, "Kích thước trang phải từ 1 đến 50.");
        }
        return value.intValue();
    }
}
