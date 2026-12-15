package com.chatapp.admin.model;

import java.time.LocalDate;

/**
 * A person listed in a detail tab: a group member ({@code admin} = group role ADMIN, {@code since} = joined)
 * or a friend of the selected user ({@code since} = friendship date).
 * A soft-deleted account has a null username and the name "Người dùng đã bị xóa" (D11).
 */
public record GroupMember(String fullName, String username, boolean admin, LocalDate since) {
}
