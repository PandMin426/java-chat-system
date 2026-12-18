package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.ChatDto.RewriteStyle;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.ChatService;
import com.chatapp.server.service.ChatService.Rejected;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.LlmClient;
import com.chatapp.server.service.LlmService;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.Set;

@Component
public class AssistHandler implements CommandHandler {
    private static final Logger LOG = LoggerFactory.getLogger(AssistHandler.class);

    private final FriendService friends;
    private final LlmService llm;

    public AssistHandler(FriendService friends, LlmService llm) {
        this.friends = friends;
        this.llm = llm;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of(MessageType.LLM_REWRITE.name(), MessageType.LLM_SUGGEST.name());
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actor = friends.requireCaller(session);
            JsonNode body = request.payload();
            return switch (MessageType.valueOf(request.type())) {
                case LLM_REWRITE -> {
                    checkFields(body, Set.of("conversationId", "draft", "style"));
                    yield Response.success(request, llm.rewrite(actor, id(body, "conversationId"),
                            draft(body), style(body)));
                }
                case LLM_SUGGEST -> {
                    checkFields(body, Set.of("conversationId"));
                    yield Response.success(request, llm.suggest(actor, id(body, "conversationId")));
                }
                default -> throw new IllegalStateException("Not an assist command");
            };
        } catch (Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (FriendService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (LlmClient.Unavailable unavailable) {
            LOG.warn("{} failed: {}", request.type(), unavailable.getMessage(), unavailable.getCause());
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Trợ lý AI chưa phản hồi, thử lại sau.");
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private static String draft(JsonNode body) {
        String value = body.path("draft").textValue();
        if (value == null || value.isBlank() || value.indexOf(0) >= 0
                || value.codePoints().anyMatch(codePoint -> codePoint >= 0xD800 && codePoint <= 0xDFFF)
                || value.codePointCount(0, value.length()) > 2000) {
            throw Rejected.validation("draft", "Bản nháp cần từ 1 đến 2000 ký tự hợp lệ và có nội dung.");
        }
        return value;
    }

    private static RewriteStyle style(JsonNode body) {
        JsonNode field = body.path("style");
        if (field.isTextual()) {
            for (RewriteStyle style : RewriteStyle.values()) {
                if (style.name().equals(field.textValue())) {
                    return style;
                }
            }
        }
        throw Rejected.validation("style", "Kiểu chỉnh câu không hợp lệ.");
    }

    private static void checkFields(JsonNode body, Set<String> allowed) {
        if (body.properties().stream().anyMatch(field -> !allowed.contains(field.getKey()))) {
            throw Rejected.validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
        }
    }

    private static long id(JsonNode body, String field) {
        JsonNode value = body.path(field);
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0) {
            throw Rejected.validation(field, "Giá trị phải là số nguyên dương.");
        }
        return value.longValue();
    }
}
