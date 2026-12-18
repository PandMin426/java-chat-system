package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

/** Appends {@code admin_audit_log} rows inside the caller's transaction (design 9.6). */
public final class AuditDao {

    private AuditDao() {
    }

    /** One SUCCESS event with a fresh operation id; {@code targetUserId} and {@code detail} may be null. */
    public static void append(Connection connection, AdminUser actor, String eventType, Long targetUserId,
                              String detail) throws SQLException {
        append(connection, actor, eventType, targetUserId, null, detail);
    }

    /** Same, for a spam report event (SPAM_DISMISSED, SPAM_RESOLVED). */
    public static void append(Connection connection, AdminUser actor, String eventType, Long targetUserId,
                              Long targetReportId, String detail) throws SQLException {
        Db.update(connection, """
                INSERT INTO admin_audit_log (actor_user_id, actor_username_snapshot, actor_full_name_snapshot,
                                             operation_id, event_type, outcome, target_user_id, target_report_id,
                                             detail)
                VALUES (?, ?, ?, ?, ?, 'SUCCESS', ?, ?, ?)
                """, actor.userId(), actor.username(), actor.fullName(), UUID.randomUUID(), eventType,
                targetUserId, targetReportId, detail);
    }
}
