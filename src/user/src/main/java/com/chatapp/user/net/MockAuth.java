package com.chatapp.user.net;

import com.chatapp.user.api.AuthApi.ChangePasswordRequest;
import com.chatapp.user.api.AuthApi.LoginRequest;
import com.chatapp.user.api.AuthApi.Profile;
import com.chatapp.user.api.AuthApi.ProfileResult;
import com.chatapp.user.api.AuthApi.RegisterRequest;
import com.chatapp.user.api.AuthApi.ResetRequest;
import com.chatapp.user.api.AuthApi.ResetResult;
import com.chatapp.user.api.AuthApi.UpdateProfileRequest;
import com.chatapp.user.api.AuthRules;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Mock answers for LOGIN, REGISTER, LOGOUT, UPDATE_PROFILE, CHANGE_PASSWORD and RESET_PASSWORD. Demo accounts,
 * all with password {@code matkhau123}: {@code an_nguyen} (active), {@code cuong_le} (locked) and {@code reset_demo}
 * (must change its password, D9). RESET_PASSWORD sends no mail: the new password is always {@link #RESET_PASSWORD}.
 * Changes live only while the app runs.
 */
public final class MockAuth {

    /** The password every mock reset sets, since there is no mailbox to read it from. */
    public static final String RESET_PASSWORD = "matkhaumoi1";

    private record Account(Profile profile, String password, boolean locked) {
    }

    // Key = lower-case username (BR-01). Handlers all run on the mock's single thread, so a plain map is enough.
    private final Map<String, Account> accounts = new HashMap<>();
    /** Key of the account that logged in last; the two profile commands act on it. */
    private String loggedIn;

    private MockAuth() {
    }

    public static void install(MockServerConnection mock) {
        MockAuth auth = new MockAuth();
        auth.add(new Profile(1, "an_nguyen", "Nguyễn Văn An", "an.nguyen@gmail.com",
                "227 Nguyễn Văn Cừ, Quận 5, TP.HCM", LocalDate.of(2004, 5, 12), "Nam",
                Instant.parse("2026-09-12T02:00:00Z"), false), "matkhau123", false);
        auth.add(new Profile(2, "cuong_le", "Lê Văn Cường", "cuong.le@gmail.com", null, null, null,
                Instant.parse("2026-09-20T02:00:00Z"), false), "matkhau123", true);
        auth.add(new Profile(3, "reset_demo", "Tài khoản thử đặt lại", "reset.demo@gmail.com", null, null, null,
                Instant.parse("2026-10-01T02:00:00Z"), true), "matkhau123", false);

        mock.handle("LOGIN", payload -> auth.login((LoginRequest) payload));
        mock.handle("REGISTER", payload -> auth.register((RegisterRequest) payload));
        mock.handle("LOGOUT", payload -> {
            auth.loggedIn = null;
            return null;
        });
        mock.handle("UPDATE_PROFILE", payload -> auth.updateProfile((UpdateProfileRequest) payload));
        mock.handle("CHANGE_PASSWORD", payload -> auth.changePassword((ChangePasswordRequest) payload));
        mock.handle("RESET_PASSWORD", payload -> auth.resetPassword((ResetRequest) payload));
    }

    private ProfileResult login(LoginRequest request) {
        Account account = accounts.get(key(request.username()));
        if (account == null || !account.password().equals(request.password())) {
            throw new ServerException("UNAUTHENTICATED", "Tên đăng nhập hoặc mật khẩu không đúng.");
        }
        if (account.locked()) {
            throw new ServerException("LOCKED", "Tài khoản đang bị khóa.");
        }
        loggedIn = key(request.username());
        return new ProfileResult(account.profile());
    }

    private Void register(RegisterRequest request) {
        if (accounts.containsKey(key(request.username()))) {
            throw new ServerException("CONFLICT", "Tên đăng nhập đã được sử dụng.", "username");
        }
        if (emailTaken(request.email(), null)) {
            throw new ServerException("CONFLICT", "Email đã được sử dụng.", "email");
        }
        checkBirthDate(request.birthDate());
        add(new Profile(accounts.size() + 1L, request.username(), request.fullName(), request.email(),
                request.address(), request.birthDate(), request.gender(), Instant.now(), false),
                request.password(), false);
        return null;
    }

    private ProfileResult updateProfile(UpdateProfileRequest request) {
        Account account = current();
        if (emailTaken(request.email(), loggedIn)) {
            throw new ServerException("CONFLICT", "Email đã được sử dụng.", "email");
        }
        checkBirthDate(request.birthDate());
        Profile p = account.profile();
        Profile updated = new Profile(p.userId(), p.username(), request.fullName(), request.email(),
                request.address(), request.birthDate(), request.gender(), p.createdAt(), p.mustChangePassword());
        accounts.put(loggedIn, new Account(updated, account.password(), account.locked()));
        return new ProfileResult(updated);
    }

    /** A birth date after today (Việt Nam time) is refused before anything is saved, as the server does. */
    private static void checkBirthDate(LocalDate birthDate) {
        if (AuthRules.birthDateError(birthDate) != null) {
            throw new ServerException("VALIDATION", "Ngày sinh không hợp lệ.", "birthDate");
        }
    }

    /** Wrong current password and a new password equal to it are named by field, as the server does. */
    private Void changePassword(ChangePasswordRequest request) {
        Account account = current();
        if (!account.password().equals(request.currentPassword())) {
            throw new ServerException("VALIDATION", "Mật khẩu hiện tại không đúng.", "currentPassword");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new ServerException("VALIDATION", "Mật khẩu mới phải khác mật khẩu hiện tại.", "newPassword");
        }
        Profile p = account.profile();
        Profile cleared = new Profile(p.userId(), p.username(), p.fullName(), p.email(), p.address(),
                p.birthDate(), p.gender(), p.createdAt(), false);
        accounts.put(loggedIn, new Account(cleared, request.newPassword(), account.locked()));
        return null;
    }

    /** Unknown and locked accounts get the same answer as a bad format, as the server does (UC-04, D9). */
    private ResetResult resetPassword(ResetRequest request) {
        String key = accounts.entrySet().stream()
                .filter(e -> !e.getValue().locked() && e.getValue().profile().email().equalsIgnoreCase(request.email()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElseThrow(() -> new ServerException("VALIDATION", "Email không hợp lệ", "email"));
        Profile p = accounts.get(key).profile();
        Profile flagged = new Profile(p.userId(), p.username(), p.fullName(), p.email(), p.address(),
                p.birthDate(), p.gender(), p.createdAt(), true);
        accounts.put(key, new Account(flagged, RESET_PASSWORD, false));
        return new ResetResult("Mật khẩu mới đã được gửi qua email.");
    }

    private Account current() {
        Account account = loggedIn == null ? null : accounts.get(loggedIn);
        if (account == null) {
            throw new ServerException("UNAUTHENTICATED", "Bạn chưa đăng nhập.");
        }
        return account;
    }

    private boolean emailTaken(String email, String exceptKey) {
        return accounts.entrySet().stream().anyMatch(e -> !e.getKey().equals(exceptKey)
                && e.getValue().profile().email().equalsIgnoreCase(email));
    }

    private void add(Profile profile, String password, boolean locked) {
        accounts.put(key(profile.username()), new Account(profile, password, locked));
    }

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
