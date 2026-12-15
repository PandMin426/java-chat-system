package com.chatapp.user.net;

import com.chatapp.user.api.AuthApi.LoginRequest;
import com.chatapp.user.api.AuthApi.LoginResult;
import com.chatapp.user.api.AuthApi.ProfileResult;
import com.chatapp.user.api.AuthApi.RegisterRequest;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Mock answers for LOGIN, REGISTER and LOGOUT. Demo accounts: {@code an_nguyen} (active) and {@code cuong_le}
 * (locked), both with password {@code matkhau123}. New accounts live only while the app runs.
 */
public final class MockAuth {

    private record Account(long id, String username, String fullName, String email, String password,
                           boolean locked) {
    }

    private MockAuth() {
    }

    public static void install(MockServerConnection mock) {
        // Key = lower-case username (BR-01). Handlers all run on the mock's single thread, so a plain map is enough.
        Map<String, Account> accounts = new HashMap<>();
        add(accounts, new Account(1, "an_nguyen", "Nguyễn Văn An", "an.nguyen@gmail.com", "matkhau123", false));
        add(accounts, new Account(2, "cuong_le", "Lê Văn Cường", "cuong.le@gmail.com", "matkhau123", true));

        mock.handle("LOGIN", payload -> {
            LoginRequest request = (LoginRequest) payload;
            Account account = accounts.get(key(request.username()));
            if (account == null || !account.password().equals(request.password())) {
                throw new ServerException("UNAUTHENTICATED", "Tên đăng nhập hoặc mật khẩu không đúng.");
            }
            if (account.locked()) {
                throw new ServerException("LOCKED", "Tài khoản đang bị khóa.");
            }
            return new ProfileResult(
                    new LoginResult(account.id(), account.username(), account.fullName(), account.email(), false));
        });
        mock.handle("REGISTER", payload -> {
            RegisterRequest request = (RegisterRequest) payload;
            if (accounts.containsKey(key(request.username()))) {
                throw new ServerException("CONFLICT", "Tên đăng nhập đã được sử dụng.", "username");
            }
            if (accounts.values().stream().anyMatch(a -> a.email().equalsIgnoreCase(request.email()))) {
                throw new ServerException("CONFLICT", "Email đã được sử dụng.", "email");
            }
            add(accounts, new Account(accounts.size() + 1L, request.username(), request.fullName(), request.email(),
                    request.password(), false));
            return null;
        });
        mock.handle("LOGOUT", payload -> null);
    }

    private static void add(Map<String, Account> accounts, Account account) {
        accounts.put(key(account.username()), account);
    }

    private static String key(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
