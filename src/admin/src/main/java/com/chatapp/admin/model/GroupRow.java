package com.chatapp.admin.model;

import java.time.LocalDate;

/**
 * Every group is end-to-end encrypted. S13 shows the current admins, not the creator.
 * {@code closed} is null while the group is open (D33: closed when no member can take over as admin).
 */
public record GroupRow(long conversationId, String name, int members, LocalDate created, int admins, LocalDate closed) {
}
