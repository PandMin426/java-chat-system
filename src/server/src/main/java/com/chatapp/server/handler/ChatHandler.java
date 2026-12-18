package com.chatapp.server.handler;

import com.chatapp.common.crypto.CryptoUtil;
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

import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

@Component
public class ChatHandler implements CommandHandler {
    private static final Set<String> COMMANDS = Set.of(
            MessageType.OPEN_CONVERSATION.name(), MessageType.GET_CONVERSATIONS.name(),
            MessageType.SEND_MESSAGE.name(), MessageType.LOAD_HISTORY.name(), MessageType.MARK_READ.name(),
            MessageType.HIDE_MESSAGES.name(), MessageType.CLEAR_HISTORY.name(),
            MessageType.SEARCH_MESSAGES.name(), MessageType.LOAD_AROUND.name());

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
                    yield Response.success(request, chat.list(session, actor, optionalId(body, "conversationId"),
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
                    yield Response.success(request, chat.history(session, actor, id(body, "conversationId"),
                            before, after, size(body, "limit")));
                }
                case MARK_READ -> {
                    checkFields(body, Set.of("conversationId", "messageId"));
                    yield Response.success(request, chat.markRead(session, actor, id(body, "conversationId"),
                            id(body, "messageId")));
                }
                case HIDE_MESSAGES -> {
                    checkFields(body, Set.of("conversationId", "messageIds"));
                    chat.hide(session, actor, id(body, "conversationId"), messageIds(body));
                    yield Response.success(request);
                }
                case CLEAR_HISTORY -> {
                    checkFields(body, Set.of("conversationId"));
                    yield Response.success(request, chat.clear(session, actor, id(body, "conversationId")));
                }
                case SEARCH_MESSAGES -> {
                    checkFields(body, Set.of("q", "conversationId", "beforeMessageId", "limit"));
                    yield Response.success(request, chat.search(actor, optionalId(body, "conversationId"),
                            searchText(body), optionalId(body, "beforeMessageId"), size(body, "limit")));
                }
                case LOAD_AROUND -> {
                    checkFields(body, Set.of("conversationId", "messageId", "limit"));
                    yield Response.success(request, chat.around(actor, id(body, "conversationId"),
                            id(body, "messageId"), size(body, "limit")));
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
        if (type(body, true) == ConversationType.GROUP) {
            checkFields(body, Set.of("conversationId", "conversationType", "ciphertext", "payloadVersion",
                    "epochId", "senderDeviceId", "senderPeriodId"));
            if (id(body, "payloadVersion") != CryptoUtil.GROUP_VERSION) {
                throw Rejected.validation("payloadVersion", "Phiên bản tin nhắn không hợp lệ.");
            }
            var message = chat.sendGroup(session, actor, id(body, "conversationId"), id(body, "epochId"),
                    id(body, "senderDeviceId"), id(body, "senderPeriodId"),
                    bytes(body, "ciphertext", CryptoUtil.MIN_PAYLOAD, CryptoUtil.MAX_PAYLOAD), CryptoUtil.GROUP_VERSION);
            session.afterResponse(() -> pushes.groupMessage(message));
            return Response.success(request, new ChatDto.MessageResult(message));
        }
        checkFields(body, Set.of("conversationId", "conversationType", "text"));
        JsonNode value = body.path("text");
        String message = value.textValue();
        if (!validText(message) || message.codePointCount(0, message.length()) > 2000) {
            throw Rejected.validation("text", "Tin nhắn cần từ 1 đến 2000 ký tự hợp lệ và có nội dung.");
        }
        ChatService.Sent sent = chat.send(session, actor, id(body, "conversationId"), message);
        ChatDto.MessageResult result = new ChatDto.MessageResult(sent.message());
        session.afterResponse(() -> pushes.deliver(sent.recipientId(), new Push(MessageType.MESSAGE_NEW.name(), result)));
        return Response.success(request, result);
    }

    private static Set<Long> messageIds(JsonNode body) {
        JsonNode values = body.path("messageIds");
        if (!values.isArray() || values.isEmpty()) {
            throw Rejected.validation("messageIds", "Cần chọn ít nhất một tin nhắn.");
        }
        Set<Long> ids = new HashSet<>();
        for (JsonNode value : values) {
            if (!ids.add(positiveId(value, "messageIds"))) {
                throw Rejected.validation("messageIds", "ID tin nhắn không được trùng.");
            }
        }
        return ids;
    }

    private static String searchText(JsonNode body) {
        String value = body.path("q").textValue();
        if (!validText(value)) {
            throw Rejected.validation("q", "Từ khóa tìm kiếm không hợp lệ.");
        }
        return value.strip();
    }

    static boolean validText(String value) {
        return value != null && !value.isBlank() && value.indexOf(0) < 0
                && value.codePoints().noneMatch(codePoint -> codePoint >= 0xD800 && codePoint <= 0xDFFF);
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

    static void checkFields(JsonNode body, Set<String> allowed) {
        if (body.properties().stream().anyMatch(field -> !allowed.contains(field.getKey()))) {
            throw Rejected.validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
        }
    }

    private static Long optionalId(JsonNode body, String field) {
        JsonNode value = body.path(field);
        return value.isMissingNode() || value.isNull() ? null : id(body, field);
    }

    static long id(JsonNode body, String field) {
        return positiveId(body.path(field), field);
    }

    static long positiveId(JsonNode value, String field) {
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

    static byte[] bytes(JsonNode body, String name, int min, int max) {
        String encoded = body.path(name).textValue();
        try {
            if (encoded != null && encoded.length() <= 4 * ((max + 2) / 3)) {
                byte[] data = Base64.getDecoder().decode(encoded);
                if (data.length >= min && data.length <= max && Base64.getEncoder().encodeToString(data).equals(encoded)) {
                    return data;
                }
            }
        } catch (IllegalArgumentException malformed) {
            // Return the same field error for malformed Base64 and invalid lengths.
        }
        throw Rejected.validation(name, "Dữ liệu mã hóa không hợp lệ.");
    }
}
