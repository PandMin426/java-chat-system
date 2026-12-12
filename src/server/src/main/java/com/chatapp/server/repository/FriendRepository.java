package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.FriendDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FriendRepository {
    private static final String INVITATIONS = """
            SELECT r.request_id, r.status, r.requested_at, r.resolved_at,
                   s.user_id AS sender_id, s.username AS sender_username, s.full_name AS sender_name,
                   s.deleted_at IS NOT NULL AS sender_deleted,
                   t.user_id AS recipient_id, t.username AS recipient_username, t.full_name AS recipient_name,
                   t.deleted_at IS NOT NULL AS recipient_deleted
            FROM friend_requests r
            JOIN users s ON s.user_id = r.sender_id
            JOIN users t ON t.user_id = r.recipient_id
            """;

    private static final RowMapper<FriendDto.Invitation> INVITATION = (row, index) -> new FriendDto.Invitation(
            row.getLong("request_id"), invitationUser(row, "sender"), invitationUser(row, "recipient"),
            FriendDto.InvitationStatus.valueOf(row.getString("status")),
            instant(row, "requested_at"), instant(row, "resolved_at"));

    private final JdbcTemplate jdbc;

    public FriendRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<FriendRow> findFriends(long actorId) {
        return jdbc.query("""
                SELECT u.user_id, u.username, u.full_name, u.account_status, f.created_at AS friends_since
                FROM friendships f
                JOIN users u ON u.user_id = CASE WHEN f.user_low_id = ? THEN f.user_high_id ELSE f.user_low_id END
                WHERE (f.user_low_id = ? OR f.user_high_id = ?) AND u.deleted_at IS NULL
                """, (row, index) -> new FriendRow(
                new FriendDto.PublicUser(row.getLong("user_id"), row.getString("username"), row.getString("full_name")),
                "ACTIVE".equals(row.getString("account_status")), instant(row, "friends_since")),
                actorId, actorId, actorId);
    }

    public List<FriendDto.SearchResult> searchCandidates(long actorId) {
        return jdbc.query("""
                WITH actor(id) AS (VALUES (CAST(? AS bigint)))
                SELECT u.user_id, u.username, u.full_name, f.user_low_id IS NOT NULL AS friend,
                       r.request_id, r.sender_id = actor.id AS sent, b.blocked_id IS NOT NULL AS blocked_by_me
                FROM actor CROSS JOIN users u
                LEFT JOIN friendships f
                  ON f.user_low_id = LEAST(actor.id, u.user_id) AND f.user_high_id = GREATEST(actor.id, u.user_id)
                LEFT JOIN friend_requests r ON r.status = 'PENDING'
                  AND LEAST(r.sender_id, r.recipient_id) = LEAST(actor.id, u.user_id)
                  AND GREATEST(r.sender_id, r.recipient_id) = GREATEST(actor.id, u.user_id)
                LEFT JOIN user_blocks b ON b.blocker_id = actor.id AND b.blocked_id = u.user_id
                WHERE u.user_id <> actor.id AND u.system_role = 'USER'
                  AND u.account_status = 'ACTIVE' AND u.deleted_at IS NULL
                  AND NOT EXISTS (
                      SELECT 1 FROM user_blocks reverse_block
                      WHERE reverse_block.blocker_id = u.user_id AND reverse_block.blocked_id = actor.id
                  )
                ORDER BY u.user_id
                """, (row, index) -> {
            boolean blockedByMe = row.getBoolean("blocked_by_me");
            Long pendingId = row.getObject("request_id", Long.class);
            FriendDto.Relation relation;
            if (row.getBoolean("friend")) {
                relation = FriendDto.Relation.FRIEND;
                pendingId = null;
            } else if (pendingId == null) {
                relation = FriendDto.Relation.NONE;
            } else {
                relation = row.getBoolean("sent") ? FriendDto.Relation.SENT : FriendDto.Relation.INCOMING;
            }
            return new FriendDto.SearchResult(row.getLong("user_id"), row.getString("username"),
                    row.getString("full_name"), relation, pendingId, blockedByMe, !blockedByMe);
        }, actorId);
    }

    public List<FriendDto.Invitation> findPendingFor(long actorId, FriendDto.Direction direction) {
        boolean incoming = direction == FriendDto.Direction.INCOMING;
        String ownerColumn = incoming ? "r.recipient_id" : "r.sender_id";
        String peer = incoming ? "s" : "t";
        return jdbc.query(INVITATIONS + " WHERE r.status = 'PENDING' AND " + ownerColumn + " = ?"
                + " AND " + peer + ".account_status = 'ACTIVE' AND " + peer + ".deleted_at IS NULL"
                + " ORDER BY r.requested_at DESC, r.request_id DESC", INVITATION, actorId);
    }

    public Optional<FriendDto.Invitation> findInvitation(long requestId) {
        return jdbc.query(INVITATIONS + " WHERE r.request_id = ?", INVITATION, requestId).stream().findFirst();
    }

    public Optional<FriendDto.Invitation> findPendingBetween(long firstId, long secondId) {
        return jdbc.query(INVITATIONS + """
                WHERE r.status = 'PENDING'
                  AND LEAST(r.sender_id, r.recipient_id) = ? AND GREATEST(r.sender_id, r.recipient_id) = ?
                """, INVITATION, Math.min(firstId, secondId), Math.max(firstId, secondId)).stream().findFirst();
    }

    public long insertInvitation(long senderId, long recipientId) {
        return jdbc.queryForObject("""
                INSERT INTO friend_requests (sender_id, recipient_id)
                VALUES (?, ?) RETURNING request_id
                """, Long.class, senderId, recipientId);
    }

    public boolean resolveInvitation(long requestId, FriendDto.InvitationStatus status) {
        return jdbc.update("""
                UPDATE friend_requests SET status = ?, resolved_at = GREATEST(clock_timestamp(), requested_at)
                WHERE request_id = ? AND status = 'PENDING'
                """, status.name(), requestId) == 1;
    }

    public boolean cancelPendingBetween(long firstId, long secondId) {
        return jdbc.update("""
                UPDATE friend_requests SET status = 'CANCELLED', resolved_at = GREATEST(clock_timestamp(), requested_at)
                WHERE status = 'PENDING'
                  AND LEAST(sender_id, recipient_id) = ? AND GREATEST(sender_id, recipient_id) = ?
                """, Math.min(firstId, secondId), Math.max(firstId, secondId)) > 0;
    }

    public boolean areFriends(long firstId, long secondId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM friendships WHERE user_low_id = ? AND user_high_id = ?)
                """, Boolean.class, Math.min(firstId, secondId), Math.max(firstId, secondId)));
    }

    public void addFriendship(long firstId, long secondId) {
        jdbc.update("""
                INSERT INTO friendships (user_low_id, user_high_id) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """, Math.min(firstId, secondId), Math.max(firstId, secondId));
    }

    public boolean removeFriendship(long firstId, long secondId) {
        return jdbc.update("""
                DELETE FROM friendships WHERE user_low_id = ? AND user_high_id = ?
                """, Math.min(firstId, secondId), Math.max(firstId, secondId)) != 0;
    }

    private static FriendDto.PublicUser invitationUser(ResultSet row, String prefix) throws SQLException {
        long userId = row.getLong(prefix + "_id");
        if (row.getBoolean(prefix + "_deleted")) {
            return new FriendDto.PublicUser(userId, null, "Người dùng đã bị xóa");
        }
        return new FriendDto.PublicUser(userId, row.getString(prefix + "_username"), row.getString(prefix + "_name"));
    }

    private static Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    public record FriendRow(FriendDto.PublicUser user, boolean active, Instant friendsSince) {
    }
}
