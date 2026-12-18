package com.chatapp.admin.model;

import java.time.LocalDateTime;

/** One S14 spam report (Q07); {@code reason} may be null, {@code status} is PENDING, RESOLVED or DISMISSED (D38). */
public record SpamRow(long reportId, LocalDateTime reportedAt, String reporterUsername, long reportedUserId,
                      String reportedUsername, String reportedFullName, String reportedEmail, String reason,
                      String status) {
}
