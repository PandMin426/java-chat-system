package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.common.protocol.dto.AuthDto;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.CannotCreateTransactionException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AuthHandler implements CommandHandler {
    private static final Set<String> REGISTER_FIELDS = Set.of(
            "username", "fullName", "email", "password", "address", "birthDate", "gender");
    private static final Set<String> LOGIN_FIELDS = Set.of("username", "password");
    private static final Set<String> PROFILE_FIELDS = Set.of("fullName", "email", "address", "birthDate", "gender");
    private static final Set<String> PASSWORD_FIELDS = Set.of("currentPassword", "newPassword");
    private static final Set<String> RESET_FIELDS = Set.of("email");

    private static final ZoneId BIRTH_DATE_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final AuthService auth;
    private final SessionRegistry sessions;

    public AuthHandler(AuthService auth, SessionRegistry sessions) {
        this.auth = auth;
        this.sessions = sessions;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of(MessageType.REGISTER.name(), MessageType.LOGIN.name(), MessageType.LOGOUT.name(),
                MessageType.UPDATE_PROFILE.name(), MessageType.CHANGE_PASSWORD.name(),
                MessageType.RESET_PASSWORD.name());
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        try {
            return switch (MessageType.valueOf(request.type())) {
                case REGISTER -> register(session, request);
                case LOGIN -> login(session, request);
                case LOGOUT -> logout(session, request);
                case UPDATE_PROFILE -> updateProfile(session, request);
                case CHANGE_PASSWORD -> changePassword(session, request);
                case RESET_PASSWORD -> resetPassword(session, request);
                default -> throw new IllegalStateException("Not an auth command");
            };
        } catch (AuthService.Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessResourceFailureException | CannotCreateTransactionException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Cơ sở dữ liệu tạm thời không khả dụng.");
        }
    }

    private Response register(ClientSession session, Request request) {
        requireGuest(session);
        JsonNode payload = request.payload();
        checkFields(payload, REGISTER_FIELDS);
        AuthDto.RegisterRequest input = new AuthDto.RegisterRequest(
                requiredText(payload, "username").strip(), requiredText(payload, "fullName").strip(),
                requiredText(payload, "email").strip(), requiredText(payload, "password"),
                optionalText(payload, "address"), birthDate(payload), optionalText(payload, "gender"));
        return Response.success(request, new AuthDto.Result(auth.register(input)));
    }

    private Response login(ClientSession session, Request request) {
        requireGuest(session);
        JsonNode payload = request.payload();
        checkFields(payload, LOGIN_FIELDS);
        AuthDto.LoginRequest input = new AuthDto.LoginRequest(
                requiredText(payload, "username").strip(), requiredText(payload, "password"));
        return Response.success(request, new AuthDto.Result(auth.login(input, session)));
    }

    private Response logout(ClientSession session, Request request) {
        checkFields(request.payload(), Set.of());
        if (!sessions.logout(session)) {
            return Response.failure(request, ErrorCode.UNAUTHENTICATED, "Phiên đăng nhập không còn hiệu lực.");
        }
        session.closeAfterResponse();
        return Response.success(request);
    }

    private Response updateProfile(ClientSession session, Request request) {
        auth.requireCurrent(session);
        JsonNode payload = request.payload();
        if (payload.has("username")) {
            throw validation("username", "Tên đăng nhập không thể thay đổi.");
        }
        checkFields(payload, PROFILE_FIELDS);
        if (payload.isEmpty()) {
            throw validation(null, "Cần gửi ít nhất một trường hồ sơ.");
        }
        Set<String> fields = payload.properties().stream().map(Map.Entry::getKey).collect(Collectors.toUnmodifiableSet());
        AuthDto.ProfilePatch patch = new AuthDto.ProfilePatch(
                payload.has("fullName") ? requiredText(payload, "fullName").strip() : null,
                payload.has("email") ? requiredText(payload, "email").strip() : null,
                optionalText(payload, "address"), birthDate(payload), optionalText(payload, "gender"), fields);
        return Response.success(request, new AuthDto.Result(auth.updateProfile(session, patch)));
    }

    private Response changePassword(ClientSession session, Request request) {
        auth.requireCurrent(session);
        JsonNode payload = request.payload();
        checkFields(payload, PASSWORD_FIELDS);
        auth.changePassword(session, requiredText(payload, "currentPassword"), requiredText(payload, "newPassword"));
        session.closeAfterResponse();
        return Response.success(request);
    }

    private Response resetPassword(ClientSession session, Request request) {
        requireGuest(session);
        JsonNode payload = request.payload();
        checkFields(payload, RESET_FIELDS);
        auth.resetPassword(requiredText(payload, "email").strip());
        return Response.success(request, new AuthDto.ResetResult("Mật khẩu mới đã được gửi qua email."));
    }

    private static void requireGuest(ClientSession session) {
        if (session.userId() != null) {
            throw new AuthService.Rejected(ErrorCode.FORBIDDEN, "Kết nối này đã đăng nhập.", null);
        }
    }

    private static void checkFields(JsonNode payload, Set<String> validFields) {
        if (payload.properties().stream().anyMatch(field -> !validFields.contains(field.getKey()))) {
            throw validation(null, "Yêu cầu chứa trường không được hỗ trợ.");
        }
    }

    private static String requiredText(JsonNode payload, String field) {
        String value = optionalText(payload, field);
        if (value == null || value.isBlank()) {
            throw validation(field, "Trường này là bắt buộc.");
        }
        return value;
    }

    private static String optionalText(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        if (!value.isTextual() || value.textValue().indexOf('\0') >= 0) {
            throw validation(field, "Giá trị không hợp lệ.");
        }
        return value.textValue();
    }

    private static LocalDate birthDate(JsonNode payload) {
        String value = optionalText(payload, "birthDate");
        if (value == null) {
            return null;
        }
        if (!value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw validation("birthDate", "Ngày sinh phải theo định dạng YYYY-MM-DD.");
        }
        try {
            LocalDate date = LocalDate.parse(value);
            if (date.getYear() > 0 && !date.isAfter(LocalDate.now(BIRTH_DATE_ZONE))) {
                return date;
            }
        } catch (DateTimeParseException ignored) {
            // Report the validation error on the birth date field below.
        }
        throw validation("birthDate", "Ngày sinh không hợp lệ.");
    }

    private static AuthService.Rejected validation(String field, String message) {
        return new AuthService.Rejected(ErrorCode.VALIDATION, message, field);
    }
}
