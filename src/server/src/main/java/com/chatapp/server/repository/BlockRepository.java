package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.FriendDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class BlockRepository {
    private final JdbcTemplate jdbc;

    public BlockRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<FriendDto.BlockedUser> findBlockedBy(long actorId) {
        return jdbc.query("""
                SELECT u.user_id,
                       CASE WHEN u.deleted_at IS NULL THEN u.username END AS username,
                       CASE WHEN u.deleted_at IS NULL THEN u.full_name ELSE 'Người dùng đã bị xóa' END AS full_name,
                       b.created_at AS blocked_at
                FROM user_blocks b JOIN users u ON u.user_id = b.blocked_id
                WHERE b.blocker_id = ?
                ORDER BY b.created_at DESC, u.user_id DESC
                """, (row, index) -> new FriendDto.BlockedUser(
                row.getLong("user_id"), row.getString("username"), row.getString("full_name"),
                row.getObject("blocked_at", OffsetDateTime.class).toInstant()), actorId);
    }

    public boolean existsBetween(long firstId, long secondId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM user_blocks
                    WHERE (blocker_id = ? AND blocked_id = ?) OR (blocker_id = ? AND blocked_id = ?)
                )
                """, Boolean.class, firstId, secondId, secondId, firstId));
    }

    public boolean add(long actorId, long targetId) {
        return jdbc.update("""
                INSERT INTO user_blocks (blocker_id, blocked_id) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """, actorId, targetId) != 0;
    }

    public boolean remove(long actorId, long targetId) {
        return jdbc.update("""
                DELETE FROM user_blocks WHERE blocker_id = ? AND blocked_id = ?
                """, actorId, targetId) != 0;
    }
}
