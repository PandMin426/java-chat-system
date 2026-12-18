package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.ErrorInfo;
import com.chatapp.common.protocol.dto.AuthDto;
import com.chatapp.common.security.Passwords;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.LoginHistoryRepository;
import com.chatapp.server.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

@Service
public class AuthService {
    private static final Logger LOG = LoggerFactory.getLogger(AuthService.class);
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+",
            Pattern.UNICODE_CHARACTER_CLASS);
    private static final Set<String> GENDERS = Set.of("Nam", "Nữ", "Khác");
    // No 0/O, 1/l/I so the mailed password is easy to type.
    private static final String RESET_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int RESET_LENGTH = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final LoginHistoryRepository history;
    private final SessionRegistry sessions;
    private final TransactionTemplate transactions;
    private final PasswordMailer mailer;

    // Keep credential changes and login publication ordered without holding another socket's monitor.
    private final Object[] credentialLocks = IntStream.range(0, 64).mapToObj(index -> new Object()).toArray();

    public AuthService(UserRepository users, LoginHistoryRepository history, SessionRegistry sessions,
                       TransactionTemplate transactions, PasswordMailer mailer) {
        this.users = users;
        this.history = history;
        this.sessions = sessions;
        this.transactions = transactions;
        this.mailer = mailer;
    }

    @Transactional
    public AuthDto.Profile register(AuthDto.RegisterRequest request) {
        validateRegistration(request);
        return users.insert(request, Passwords.hash(request.password()))
                .orElseThrow(() -> conflict(request)).profile();
    }

    public AuthDto.Profile login(AuthDto.LoginRequest request, ClientSession session) {
        UserAccount candidate = users.findByUsername(request.username()).orElseThrow(AuthService::badCredentials);
        if (!Passwords.matches(request.password(), candidate.passwordHash())) {
            throw badCredentials();
        }

        synchronized (credentialLock(candidate.userId())) {
            AuthDto.Profile profile = transactions.execute(status -> finishLogin(candidate, session.remoteAddress()));
            sessions.replace(candidate.userId(), session);
            return profile;
        }
    }

    private AuthDto.Profile finishLogin(UserAccount candidate, String remoteAddress) {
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

    @Transactional
    public AuthDto.Profile updateProfile(ClientSession session, AuthDto.ProfilePatch patch) {
        UserAccount account = lockCurrentUser(session);
        if (patch.email() != null) {
            validateEmail(patch.email());
        }
        validateGender(patch.gender());
        try {
            return users.updateProfile(account.userId(), patch).profile();
        } catch (DuplicateKeyException duplicateEmail) {
            // Email is the only unique field that a profile PATCH can change.
            throw new Rejected(ErrorCode.CONFLICT, "Email đã tồn tại.", "email");
        }
    }

    public void changePassword(ClientSession session, String currentPassword, String newPassword) {
        long userId = requireCurrent(session);
        synchronized (credentialLock(userId)) {
            transactions.executeWithoutResult(status -> {
                UserAccount account = lockCurrentUser(session);
                if (!Passwords.matches(currentPassword, account.passwordHash())) {
                    throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu hiện tại không đúng.", "currentPassword");
                }
                validatePassword(newPassword, "newPassword");
                if (newPassword.equals(currentPassword)) {
                    throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu mới phải khác mật khẩu hiện tại.", "newPassword");
                }
                users.changePassword(userId, Passwords.hash(newPassword));
            });
            sessions.logout(session);
        }
    }

    /** Mails a random password first; only a mail accepted by SMTP changes the stored hash. */
    public void resetPassword(String email) {
        if (!EMAIL.matcher(email).matches()) {
            throw invalidResetEmail();
        }
        UserAccount account = users.findByEmail(email).filter(AuthService::resettable)
                .orElseThrow(AuthService::invalidResetEmail);
        String password = randomPassword();
        try {
            mailer.sendNewPassword(account.email(), account.fullName(), account.username(), password);
        } catch (PasswordMailer.Unavailable unavailable) {
            LOG.warn("Password reset mail for user {} failed: {}", account.userId(), unavailable.getMessage(),
                    unavailable.getCause());
            throw new Rejected(ErrorCode.UNAVAILABLE, "Không gửi được email, thử lại sau", null);
        }

        String hash = Passwords.hash(password);
        synchronized (credentialLock(account.userId())) {
            boolean updated;
            try {
                updated = Boolean.TRUE.equals(transactions.execute(status -> {
                    UserAccount locked = users.lockById(account.userId()).orElse(null);
                    if (locked == null || !resettable(locked) || !locked.email().equalsIgnoreCase(account.email())) {
                        return false;
                    }
                    users.resetPassword(locked.userId(), hash);
                    return true;
                }));
            } catch (DataAccessException | TransactionException failure) {
                LOG.error("Password reset for user {} was mailed but not saved", account.userId(), failure);
                throw new Rejected(ErrorCode.INTERNAL, "Máy chủ gặp lỗi.", null);
            }
            if (!updated) {
                throw invalidResetEmail();
            }
        }
    }

    public long requireCurrent(ClientSession session) {
        Long userId = session.userId();
        if (userId == null || sessions.currentSession(userId) != session) {
            throw invalidSession();
        }
        return userId;
    }

    private UserAccount lockCurrentUser(ClientSession session) {
        UserAccount account = users.lockById(requireCurrent(session)).orElseThrow(AuthService::invalidSession);
        requireCurrent(session);
        if (account.deletedAt() != null || !"ACTIVE".equals(account.accountStatus())) {
            throw invalidSession();
        }
        if (!"USER".equals(account.systemRole())) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Tài khoản không có quyền đăng nhập UserApp.", null);
        }
        return account;
    }

    private Object credentialLock(long userId) {
        return credentialLocks[Math.floorMod(userId, credentialLocks.length)];
    }

    private static boolean resettable(UserAccount account) {
        return account.deletedAt() == null && "ACTIVE".equals(account.accountStatus())
                && "USER".equals(account.systemRole());
    }

    private static String randomPassword() {
        while (true) {
            StringBuilder password = new StringBuilder(RESET_LENGTH);
            for (int index = 0; index < RESET_LENGTH; index++) {
                password.append(RESET_ALPHABET.charAt(RANDOM.nextInt(RESET_ALPHABET.length())));
            }
            String value = password.toString();
            if (value.chars().anyMatch(Character::isLetter) && value.chars().anyMatch(Character::isDigit)) {
                return value;
            }
        }
    }

    private static void validateRegistration(AuthDto.RegisterRequest request) {
        if (!USERNAME.matcher(request.username()).matches()) {
            throw new Rejected(ErrorCode.VALIDATION, "Tên đăng nhập cần 3–30 chữ cái ASCII, số hoặc dấu _.", "username");
        }
        validateEmail(request.email());
        validatePassword(request.password(), "password");
        validateGender(request.gender());
    }

    private static void validateEmail(String email) {
        if (!EMAIL.matcher(email).matches()) {
            throw new Rejected(ErrorCode.VALIDATION, "Email không đúng định dạng.", "email");
        }
    }

    private static void validatePassword(String password, String field) {
        if (!Passwords.fitsBcrypt(password)) {
            throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu phải hợp lệ và tối đa 72 byte UTF-8.", field);
        }
        if (password.codePointCount(0, password.length()) < 8
                || password.codePoints().noneMatch(Character::isLetter)
                || password.codePoints().noneMatch(Character::isDigit)) {
            throw new Rejected(ErrorCode.VALIDATION, "Mật khẩu cần ít nhất 8 ký tự, có cả chữ và số.", field);
        }
    }

    private static void validateGender(String gender) {
        if (gender != null && !GENDERS.contains(gender)) {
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

    private static Rejected invalidResetEmail() {
        return new Rejected(ErrorCode.VALIDATION, "Email không hợp lệ", "email");
    }

    private static Rejected invalidSession() {
        return new Rejected(ErrorCode.UNAUTHENTICATED, "Phiên đăng nhập không còn hiệu lực.", null);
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
