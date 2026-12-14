package com.chatapp.server.model;

import com.chatapp.common.protocol.dto.AuthDto;

import java.time.Instant;
import java.time.LocalDate;

public record UserAccount(long userId, String username, String email, String passwordHash,
                          String fullName, String address, LocalDate birthDate, String gender,
                          String systemRole, String accountStatus, boolean mustChangePassword,
                          Instant createdAt, Instant deletedAt) {
    public AuthDto.Profile profile() {
        return new AuthDto.Profile(userId, username, fullName, email, address, birthDate, gender,
                createdAt, mustChangePassword);
    }
}
