package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.FriendDto.PublicUser;
import com.chatapp.common.protocol.dto.SpamDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public class SpamRepository {
    private final JdbcTemplate jdbc;

    public SpamRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Evidence for D38: hidden or cleared messages still count. */
    public boolean hasPrivateMessageFrom(long conversation, long sender) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM messages
                    WHERE conversation_id = ? AND conversation_type = 'PRIVATE' AND sender_user_id = ?
                )
                """, Boolean.class, conversation, sender));
    }

    /** Empty when this reporter already has a PENDING report against the same user. */
    public Optional<Long> insertPending(long reporter, long reported, String reason) {
        return jdbc.queryForList("""
                INSERT INTO spam_reports (reporter_id, reported_user_id, reason)
                VALUES (?, ?, ?)
                ON CONFLICT (reporter_id, reported_user_id) WHERE status = 'PENDING' DO NOTHING
                RETURNING report_id
                """, Long.class, reporter, reported, reason).stream().findFirst();
    }

    public SpamDto.Report find(long reportId) {
        return jdbc.queryForObject("""
                SELECT s.report_id, s.reason, s.status, s.reported_at, s.resolved_at,
                       r.user_id AS r_id, r.username AS r_username, r.full_name AS r_full_name,
                       t.user_id AS t_id, t.username AS t_username, t.full_name AS t_full_name
                FROM spam_reports s
                JOIN users r ON r.user_id = s.reporter_id
                JOIN users t ON t.user_id = s.reported_user_id
                WHERE s.report_id = ?
                """, (row, index) -> {
            OffsetDateTime resolvedAt = row.getObject("resolved_at", OffsetDateTime.class);
            return new SpamDto.Report(row.getLong("report_id"),
                    new PublicUser(row.getLong("r_id"), row.getString("r_username"), row.getString("r_full_name")),
                    new PublicUser(row.getLong("t_id"), row.getString("t_username"), row.getString("t_full_name")),
                    row.getString("reason"), SpamDto.Status.valueOf(row.getString("status")),
                    row.getObject("reported_at", OffsetDateTime.class).toInstant(),
                    resolvedAt == null ? null : resolvedAt.toInstant());
        }, reportId);
    }
}
