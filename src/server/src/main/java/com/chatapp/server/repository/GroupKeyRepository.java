package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.GroupDto.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;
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

    public record Epoch(long id, String status, Instant startsAt, Instant activatedAt) {
    }

    public Optional<Epoch> epoch(long group) {
        return jdbc.query("""
                SELECT e.key_epoch_id, e.epoch_status, e.starts_at, e.activated_at
                FROM group_key_epochs e JOIN conversations c USING (conversation_id)
                WHERE e.conversation_id=? AND c.closed_at IS NULL AND e.ends_at IS NULL
                """, (r, i) -> new Epoch(r.getLong(1), r.getString(2), r.getTimestamp(3).toInstant(),
                r.getTimestamp(4) == null ? null : r.getTimestamp(4).toInstant()), group).stream().findFirst();
    }

    public List<Recipient> recipients(long group, long epoch) {
        return jdbc.query("""
                SELECT p.user_id, d.device_id, p.period_id, d.public_key, d.key_format_version
                FROM membership_periods p JOIN e2ee_devices d USING (user_id)
                JOIN users u USING (user_id) JOIN group_key_epochs e USING (conversation_id)
                WHERE p.conversation_id=? AND e.key_epoch_id=? AND e.ends_at IS NULL
                  AND p.left_at IS NULL AND d.revoked_at IS NULL
                  AND u.deleted_at IS NULL AND u.account_status='ACTIVE'
                  AND e.starts_at >= p.joined_at AND e.starts_at >= d.authorized_at
                ORDER BY d.device_id
                """, (r, i) -> new Recipient(r.getLong(1), r.getLong(2), r.getLong(3), r.getBytes(4), r.getInt(5)),
                group, epoch);
    }

    public List<Grant> accepted(long epoch) {
        return jdbc.query("""
                SELECT device_id, period_id, wrapped_key, envelope_version
                FROM group_key_grants WHERE key_epoch_id=?
                """, (r, i) -> new Grant(r.getLong(1), r.getLong(2), r.getBytes(3), r.getInt(4)), epoch);
    }

    public void insertGrant(long group, long epoch, long user, Grant grant) {
        jdbc.update("""
                INSERT INTO group_key_grants (conversation_id, key_epoch_id, user_id, device_id, period_id,
                                              wrapped_key, envelope_version, granted_at)
                VALUES (?,?,?,?,?,?,?,clock_timestamp())
                """, group, epoch, user, grant.deviceId(), grant.periodId(), grant.wrappedKey(), grant.envelopeVersion());
    }

    public Instant activate(long group, long epoch) {
        return jdbc.queryForObject("""
                UPDATE group_key_epochs SET epoch_status='ACTIVE', activated_at=clock_timestamp()
                WHERE conversation_id=? AND key_epoch_id=? AND epoch_status='PENDING' AND ends_at IS NULL
                RETURNING activated_at
                """, OffsetDateTime.class, group, epoch).toInstant();
    }

    /** Q01 permits a closed epoch only for the original device and membership period. */
    public Optional<DeviceGrant> grant(long group, long epoch, long user, long device) {
        return jdbc.query("""
                SELECT g.period_id, g.wrapped_key, g.envelope_version
                FROM group_key_grants g JOIN group_key_epochs e USING (conversation_id, key_epoch_id)
                JOIN e2ee_devices d USING (user_id, device_id)
                JOIN membership_periods p USING (conversation_id, user_id, period_id)
                WHERE g.conversation_id=? AND g.key_epoch_id=? AND g.user_id=? AND g.device_id=?
                  AND d.revoked_at IS NULL AND e.starts_at >= d.authorized_at AND e.starts_at >= p.joined_at
                  AND g.granted_at BETWEEN e.starts_at AND e.activated_at
                  AND (p.left_at IS NULL OR e.activated_at < p.left_at)
                """, (r, i) -> new DeviceGrant(epoch, device, r.getLong(1), r.getBytes(2), r.getInt(3)),
                group, epoch, user, device).stream().findFirst();
    }
}
