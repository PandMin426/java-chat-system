package com.chatapp.admin.model;

import java.time.LocalDateTime;

/** One successful UserApp login; names are the snapshots taken at login time. */
public record LoginRow(LocalDateTime time, long userId, String username, String fullName) {
}
