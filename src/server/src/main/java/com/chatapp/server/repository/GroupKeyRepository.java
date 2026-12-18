package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.GroupDto.Device;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class GroupKeyRepository {
    private final JdbcTemplate jdbc;

    public GroupKeyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Registration(Device device, byte[] publicKey) {
    }

    public Optional<Registration> current(long actor) {
        return jdbc.query("""
                SELECT * FROM e2ee_devices WHERE user_id = ? AND revoked_at IS NULL
                """, (r, i) -> new Registration(new Device(r.getLong("device_id"),
                r.getObject("device_uid", UUID.class), r.getObject("authorized_at", OffsetDateTime.class).toInstant(),
                r.getInt("key_format_version")), r.getBytes("public_key")), actor).stream().findFirst();
    }

    public List<Long> lockOpenGroups(long actor) {
        return jdbc.queryForList("""
                SELECT c.conversation_id FROM conversations c JOIN membership_periods p USING (conversation_id)
                WHERE p.user_id = ? AND p.left_at IS NULL AND c.conversation_type = 'GROUP' AND c.closed_at IS NULL
                ORDER BY c.conversation_id FOR NO KEY UPDATE OF c
                """, Long.class, actor);
    }

    public Device replace(long actor, UUID uid, byte[] key, int version, OffsetDateTime time) {
        jdbc.update("UPDATE e2ee_devices SET revoked_at = ? WHERE user_id = ? AND revoked_at IS NULL", time, actor);
        long id = jdbc.queryForObject("""
                INSERT INTO e2ee_devices (user_id, device_uid, public_key, key_format_version, authorized_at)
                VALUES (?, ?, ?, ?, ?) RETURNING device_id
                """, Long.class, actor, uid, key, version, time);
        return new Device(id, uid, time.toInstant(), version);
    }

    /** Get the cutover after acquiring all locks, even if the transaction waited for another writer. */
    public OffsetDateTime cutover() {
        return jdbc.queryForObject("SELECT clock_timestamp()", OffsetDateTime.class);
    }

    public void startPending(long group, OffsetDateTime time) {
        jdbc.update("""
                UPDATE group_key_epochs SET epoch_status = 'CLOSED', ends_at = ?
                WHERE conversation_id = ? AND ends_at IS NULL
                """, time, group);
        jdbc.update("""
                INSERT INTO group_key_epochs (conversation_id, epoch_status, starts_at) VALUES (?, 'PENDING', ?)
                """, group, time);
    }
}
