package com.chatapp.user.api;

import com.chatapp.user.AppSession;
import com.chatapp.user.net.ServerConnection;

import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

/**
 * Account commands for S01, S02, S03, S09 and logout (UC-01..06). Screens call only this class.
 * The records below stand in for Minh's {@code AuthDto} until it exists in {@code common}; when it does,
 * only this class and {@code MockAuth} change. Names follow the draft {@code protocol.md} (PR #10).
 */
public final class AuthApi {

    public record LoginRequest(String username, String password) {
    }

    /** The logged-in user's own profile; {@code address}, {@code birthDate} and {@code gender} may be {@code null}. */
    public record Profile(long userId, String username, String fullName, String email, String address,
                          LocalDate birthDate, String gender, Instant createdAt, boolean mustChangePassword) {
    }

    /** Answer of {@code LOGIN} and {@code UPDATE_PROFILE}: {@code {profile}}. */
    public record ProfileResult(Profile profile) {
    }

    /** {@code birthDate}, {@code gender} and {@code address} are optional ({@code null}). */
    public record RegisterRequest(String username, String fullName, String email, String password,
                                  LocalDate birthDate, String gender, String address) {
    }

    /** All editable fields are sent; {@code null} clears {@code address}, {@code birthDate} or {@code gender}. */
    public record UpdateProfileRequest(String fullName, String email, String address, LocalDate birthDate,
                                       String gender) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword) {
    }

    public record ResetRequest(String email) {
    }

    /** Answer of {@code RESET_PASSWORD}: the server's confirmation text. */
    public record ResetResult(String message) {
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

    public static CompletableFuture<ProfileResult> updateProfile(UpdateProfileRequest request) {
        return AppSession.connection().send("UPDATE_PROFILE", request, ProfileResult.class);
    }

    /**
     * UC-04, before login: the server mails a random password, then turns on {@code mustChangePassword}. Errors:
     * {@code VALIDATION email} for an unknown or locked account, {@code UNAVAILABLE} when the mail is not sent.
     */
    public static CompletableFuture<ResetResult> resetPassword(String email) {
        return AppSession.connection().send("RESET_PASSWORD", new ResetRequest(email), ResetResult.class);
    }

    /** Errors: {@code VALIDATION} naming {@code currentPassword} or {@code newPassword} (PR #10 point 3). */
    public static CompletableFuture<Void> changePassword(ChangePasswordRequest request) {
        return AppSession.connection().send("CHANGE_PASSWORD", request, Void.class);
    }
}
