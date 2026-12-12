package com.chatapp.admin.model;

import java.time.LocalDate;

/** One account in S11; also the input of the add / edit form ({@code userId} 0 and {@code created} null when adding). */
public record UserRow(long userId, String username, String fullName, String email, String gender,
                      LocalDate birthDate, String address, LocalDate created, boolean locked) {
}
