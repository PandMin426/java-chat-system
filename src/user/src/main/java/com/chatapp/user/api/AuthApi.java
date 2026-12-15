package com.chatapp.user.api;

import com.chatapp.user.AppSession;
import com.chatapp.user.net.ServerConnection;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

/**
 * Account commands for S01, S02 and logout (UC-01..03). Screens call only this class.
 * The records below stand in for Minh's {@code AuthDto} until it exists in {@code common}; when it does,
 * only this class and {@code MockAuth} change.
 */
public final class AuthApi {

    public record LoginRequest(String username, String password) {
    }

    public record LoginResult(long userId, String username, String fullName, String email,
                              boolean mustChangePassword) {
    }

    /** Answer of {@code LOGIN}: {@code {profile}}; profile fields not in {@link LoginResult} are ignored. */
    public record ProfileResult(LoginResult profile) {
    }

    /** {@code birthDate}, {@code gender} and {@code address} are optional ({@code null}). */
    public record RegisterRequest(String username, String fullName, String email, String password,
                                  LocalDate birthDate, String gender, String address) {
    }

    private AuthApi() {
    }

    public static CompletableFuture<ProfileResult> login(String username, String password) {
        return AppSession.connection().send("LOGIN", new LoginRequest(username, password), ProfileResult.class);
    }

    public static CompletableFuture<Void> register(RegisterRequest request) {
        return AppSession.connection().send("REGISTER", request, Void.class);
    }

    /** Ends the session at once; {@code LOGOUT} goes out on the session's connection, if there is one. */
    public static CompletableFuture<Void> logout() {
        ServerConnection session = AppSession.logout();
        return session == null ? CompletableFuture.completedFuture(null) : session.send("LOGOUT", null, Void.class);
    }
}
