package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.ErrorInfo;
import com.chatapp.common.protocol.dto.AuthDto;
import com.chatapp.common.security.Passwords;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.repository.LoginHistoryRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+",
            Pattern.UNICODE_CHARACTER_CLASS);
    private static final Set<String> GENDERS = Set.of("Nam", "Nữ", "Khác");

    private final UserRepository users;
    private final LoginHistoryRepository history;

    public AuthService(UserRepository users, LoginHistoryRepository history) {
        this.users = users;
        this.history = history;
    }

    @Transactional
    public AuthDto.Profile register(AuthDto.RegisterRequest request) {
        validateRegistration(request);
        return users.insert(request, Passwords.hash(request.password()))
                .orElseThrow(() -> conflict(request)).profile();
    }

    @Transactional
    public AuthDto.Profile login(AuthDto.LoginRequest request, String remoteAddress) {
        UserAccount candidate = users.findByUsername(request.username()).orElseThrow(AuthService::badCredentials);
        if (!Passwords.matches(request.password(), candidate.passwordHash())) {
            throw badCredentials();
        }

        UserAccount account = users.lockById(candidate.userId()).orElseThrow(AuthService::badCredentials);
        if (account.deletedAt() != null || !account.passwordHash().equals(candidate.passwordHash())) {
            throw badCredentials();
        }
        if (!"USER".equals(account.systemRole())) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Tài khoản không có quyền đăng nhập UserApp.", null);
        }
        if ("LOCKED".equals(account.accountStatus())) {
            throw new Rejected(ErrorCode.LOCKED, "Tài khoản đã bị khóa. Liên hệ quản trị viên.", null);
        }

        history.record(account, remoteAddress);
        return account.profile();
    }

    private static void validateRegistration(AuthDto.RegisterRequest request) {
        if (!USERNAME.matcher(request.username()).matches()) {
            throw new Rejected(ErrorCode.VALIDATION, "Tên đăng nhập cần 3–30 chữ cái ASCII, số hoặc dấu _.", "username");
        }
        if (!EMAIL.matcher(request.email()).matches()) {
            throw new Rejected(ErrorCode.VALIDATION, "Email không đúng định dạng.", "email");
        }
        String password = request.password();
        if (!Passwords.fitsBcrypt(password)) {
            throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu phải hợp lệ và tối đa 72 byte UTF-8.", "password");
        }
        if (password.codePointCount(0, password.length()) < 8
                || password.codePoints().noneMatch(Character::isLetter)
                || password.codePoints().noneMatch(Character::isDigit)) {
            throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu cần ít nhất 8 ký tự, có cả chữ và số.", "password");
        }
        if (request.gender() != null && !GENDERS.contains(request.gender())) {
            throw new Rejected(ErrorCode.VALIDATION, "Giới tính không hợp lệ.", "gender");
        }
    }

    private Rejected conflict(AuthDto.RegisterRequest request) {
        String field = users.conflictingField(request.username(), request.email());
        String message = switch (field == null ? "" : field) {
            case "username" -> "Tên đăng nhập đã tồn tại.";
            case "email" -> "Email đã tồn tại.";
            default -> "Tài khoản bị trùng dữ liệu.";
        };
        return new Rejected(ErrorCode.CONFLICT, message, field);
    }

    private static Rejected badCredentials() {
        return new Rejected(ErrorCode.UNAUTHENTICATED, "Tên đăng nhập hoặc mật khẩu không đúng.", null);
    }

    public static final class Rejected extends RuntimeException {
        private final ErrorInfo error;

        public Rejected(ErrorCode code, String message, String field) {
            super(message);
            this.error = new ErrorInfo(code, message, field);
        }

        public ErrorInfo error() {
            return error;
        }
    }
}
