package com.chatapp.common.protocol.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;

public final class AuthDto {
    private AuthDto() {
    }

    public record RegisterRequest(String username, String fullName, String email, String password,
                                  String address, LocalDate birthDate, String gender) {
    }

    public record LoginRequest(String username, String password) {
    }

    public record ProfilePatch(String fullName, String email, String address, LocalDate birthDate,
                               String gender, Set<String> fields) {
    }

    public record Profile(long userId, String username, String fullName, String email, String address,
                          LocalDate birthDate, String gender, Instant createdAt, boolean mustChangePassword) {
    }

    public record Result(Profile profile) {
    }

    public record ResetResult(String message) {
    }
}
