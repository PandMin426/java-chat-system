package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.GroupDto.Member;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Repository
public class GroupRepository {
    private final JdbcTemplate jdbc;

    public GroupRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(long actor, String name, OffsetDateTime time) {
        return jdbc.queryForObject("""
                INSERT INTO conversations (conversation_type, created_by_user_id, group_name, created_at)
                VALUES ('GROUP', ?, ?, ?) RETURNING conversation_id
                """, Long.class, actor, name, time);
    }

    public boolean lockOpen(long group) {
        return !jdbc.queryForList("""
                SELECT conversation_id FROM conversations WHERE conversation_id = ?
                  AND conversation_type = 'GROUP' AND closed_at IS NULL FOR NO KEY UPDATE
                """, Long.class, group).isEmpty();
    }

    public String role(long group, long user) {
        return jdbc.queryForList("""
                SELECT p.group_role FROM membership_periods p JOIN conversations c USING (conversation_id)
                WHERE p.conversation_id = ? AND p.user_id = ? AND p.left_at IS NULL
                  AND c.conversation_type = 'GROUP' AND c.closed_at IS NULL
                """, String.class, group, user).stream().findFirst().orElse(null);
    }

    public List<Member> members(long group, Set<Long> online) {
        return jdbc.query("""
                SELECT u.user_id, u.username, u.full_name, u.account_status, p.group_role
                FROM membership_periods p JOIN users u USING (user_id)
                WHERE p.conversation_id = ? AND p.left_at IS NULL AND u.deleted_at IS NULL
                ORDER BY p.group_role, p.joined_at, u.user_id
                """, (r, i) -> new Member(r.getLong("user_id"), r.getString("username"), r.getString("full_name"),
                r.getString("group_role"), "ACTIVE".equals(r.getString("account_status"))
                        && online.contains(r.getLong("user_id"))), group);
    }

    public void add(long group, long user, String role, OffsetDateTime time) {
        // Keep the personal read/clear pointers when a former member rejoins.
        jdbc.update("""
                INSERT INTO conversation_members (conversation_id, user_id, member_created_at)
                VALUES (?, ?, ?) ON CONFLICT DO NOTHING
                """, group, user, time);
        jdbc.update("""
                INSERT INTO membership_periods (conversation_id, user_id, conversation_type, group_role, joined_at)
                VALUES (?, ?, 'GROUP', ?, ?)
                """, group, user, role, time);
    }

    public void rename(long group, String name) {
        jdbc.update("UPDATE conversations SET group_name = ? WHERE conversation_id = ?", name, group);
    }

    public boolean hasOtherAdmin(long group, long user) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM membership_periods p JOIN users u USING (user_id)
                  WHERE p.conversation_id = ? AND p.left_at IS NULL AND p.group_role = 'ADMIN'
                    AND u.user_id <> ? AND u.deleted_at IS NULL AND u.account_status = 'ACTIVE')
                """, Boolean.class, group, user));
    }

    public void setRole(long group, long user, String role) {
        jdbc.update("""
                UPDATE membership_periods SET group_role = ?
                WHERE conversation_id = ? AND user_id = ? AND left_at IS NULL
                """, role, group, user);
    }

    public void remove(long group, long user, OffsetDateTime time) {
        jdbc.update("""
                UPDATE membership_periods SET left_at = ?
                WHERE conversation_id = ? AND user_id = ? AND left_at IS NULL
                """, time, group, user);
    }
}
