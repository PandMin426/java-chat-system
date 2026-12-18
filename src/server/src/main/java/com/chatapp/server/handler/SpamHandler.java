package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.SpamDto;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.service.FriendService;
import com.chatapp.server.service.PushService;
import com.chatapp.server.service.SpamService;
import com.chatapp.server.service.SpamService.Rejected;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.util.EnumSet;
import java.util.Set;

@Component
public class SpamHandler implements CommandHandler {
    private static final Set<String> FIELDS = Set.of("conversationId", "reasons", "blockUser");

    private final FriendService friends;
    private final SpamService spam;
    private final PushService pushes;

    public SpamHandler(FriendService friends, SpamService spam, PushService pushes) {
        this.friends = friends;
        this.spam = spam;
        this.pushes = pushes;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of(MessageType.REPORT_SPAM.name());
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            long actor = friends.requireCaller(session);
            JsonNode body = request.payload();
            if (body.properties().stream().anyMatch(field -> !FIELDS.contains(field.getKey()))) {
                throw validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
            }
            SpamService.Filed filed = spam.report(session, actor, conversationId(body), reasons(body),
                    blockUser(body));
            if (!filed.notices().isEmpty()) {
                session.afterResponse(() -> pushes.deliver(filed.notices()));
            }
            return Response.success(request, filed.result());
        } catch (Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (FriendService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private static long conversationId(JsonNode body) {
        JsonNode value = body.path("conversationId");
        if (!value.isIntegralNumber() || !value.canConvertToLong() || value.longValue() <= 0) {
            throw validation("conversationId", "Giá trị phải là số nguyên dương.");
        }
        return value.longValue();
    }

    private static Set<SpamDto.Reason> reasons(JsonNode body) {
        JsonNode values = body.path("reasons");
        Set<SpamDto.Reason> reasons = EnumSet.noneOf(SpamDto.Reason.class);
        if (values.isMissingNode() || values.isNull()) {
            return reasons;
        }
        if (!values.isArray()) {
            throw validation("reasons", "Danh sách lý do không hợp lệ.");
        }
        for (JsonNode value : values) {
            SpamDto.Reason reason = null;
            for (SpamDto.Reason candidate : SpamDto.Reason.values()) {
                if (value.isTextual() && candidate.name().equals(value.textValue())) {
                    reason = candidate;
                }
            }
            if (reason == null || !reasons.add(reason)) {
                throw validation("reasons", "Lý do báo cáo không hợp lệ hoặc bị trùng.");
            }
        }
        return reasons;
    }

    private static boolean blockUser(JsonNode body) {
        JsonNode value = body.path("blockUser");
        if (value.isMissingNode() || value.isNull()) {
            return false;
        }
        if (!value.isBoolean()) {
            throw validation("blockUser", "Giá trị phải là true hoặc false.");
        }
        return value.booleanValue();
    }

    private static Rejected validation(String field, String message) {
        return new Rejected(ErrorCode.VALIDATION, message, field);
    }
}
