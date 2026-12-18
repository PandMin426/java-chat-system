package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.ChatDto.ConversationType;
import com.chatapp.common.protocol.dto.FriendDto.PublicUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public class ChatRepository {
    private static final String PEER_ID = """
            CASE WHEN c.private_user_low_id = own.user_id THEN c.private_user_high_id
                 ELSE c.private_user_low_id END
            """;
    private static final String PRIVATE_MEMBERSHIP = """
            FROM conversation_members own
            JOIN conversations c USING (conversation_id)
            WHERE own.user_id = ? AND c.conversation_type = 'PRIVATE'
              AND own.user_id IN (c.private_user_low_id, c.private_user_high_id)
            """;
    // Private-message visibility follows Q01 in script/queries.sql.
    private static final String VISIBLE = """
              AND m.message_id > COALESCE(own.cleared_through_message_id, 0)
              AND NOT EXISTS (
                SELECT 1 FROM message_hidden h
                WHERE h.conversation_id = m.conversation_id AND h.message_id = m.message_id
                  AND h.user_id = own.user_id
              )
            """;
    // Q01. Both previews and history must use the grant for this session's exact device generation.
    private static final String AUTHORIZED = """
              AND (c.closed_at IS NULL OR m.sent_at < c.closed_at)
              AND (m.conversation_type = 'PRIVATE' OR EXISTS (
                  SELECT 1 FROM group_key_grants g
                  JOIN e2ee_devices d ON d.device_id = g.device_id AND d.user_id = g.user_id
                  JOIN group_key_epochs e USING (conversation_id, key_epoch_id)
                  JOIN membership_periods p ON p.period_id = g.period_id AND p.user_id = g.user_id
                  WHERE g.conversation_id = m.conversation_id AND g.key_epoch_id = m.key_epoch_id
                    AND g.user_id = own.user_id AND g.device_id = ? AND d.revoked_at IS NULL
                    AND e.activated_at IS NOT NULL AND e.starts_at >= p.joined_at
                    AND e.starts_at >= d.authorized_at AND g.granted_at BETWEEN e.starts_at AND e.activated_at
                    AND m.sent_at >= e.activated_at AND (e.ends_at IS NULL OR m.sent_at < e.ends_at)
                    AND m.sent_at >= p.joined_at AND (p.left_at IS NULL OR m.sent_at < p.left_at)
              ))
            """;
    private static final String VISIBLE_MESSAGES = """
            FROM messages m JOIN conversation_members own USING (conversation_id)
            JOIN conversations c USING (conversation_id)
            WHERE own.user_id = ? AND m.conversation_id = ?
            """ + VISIBLE + AUTHORIZED;
    private static final String SEARCH_MATCHES = """
            FROM messages m
            JOIN conversations c USING (conversation_id)
            JOIN conversation_members own USING (conversation_id)
            WHERE own.user_id = ?
              AND own.user_id IN (c.private_user_low_id, c.private_user_high_id)
              AND m.conversation_type = 'PRIVATE'
              AND (?::bigint IS NULL OR m.conversation_id = ?)
              AND strpos(lower(m.text_content COLLATE pg_catalog.pg_c_utf8),
                         lower(? COLLATE pg_catalog.pg_c_utf8)) > 0
            """ + VISIBLE;
    private static final String UNREAD = """
            m.sender_user_id <> own.user_id AND m.message_id > COALESCE(own.last_read_message_id, 0)
            """;
    private static final String SUMMARIES = """
            SELECT c.conversation_id, c.created_at, c.conversation_type, c.group_name, c.closed_at,
                   p.group_role, p.period_id, e.epoch_status, e.key_epoch_id,
                   EXISTS (SELECT 1 FROM group_key_grants g JOIN e2ee_devices d USING (user_id, device_id)
                           WHERE g.key_epoch_id=e.key_epoch_id AND g.period_id=p.period_id AND d.device_id=?
                             AND d.revoked_at IS NULL AND g.envelope_version=2
                             AND e.epoch_status='ACTIVE' AND c.closed_at IS NULL
                             AND g.granted_at BETWEEN e.starts_at AND e.activated_at
                             AND e.starts_at >= d.authorized_at AND e.starts_at >= p.joined_at) AS can_send,
                   peer.user_id, peer.username, peer.full_name, peer.deleted_at,
                   peer.account_status, latest.message_id, latest.sent_at, latest.text_content,
                   COALESCE(latest.unread_count, 0) AS unread_count,
                   (SELECT COUNT(*) FROM membership_periods mp JOIN users u USING (user_id)
                    WHERE mp.conversation_id = c.conversation_id AND mp.left_at IS NULL
                      AND u.deleted_at IS NULL) AS member_count,
                   EXISTS (SELECT 1 FROM friendships f WHERE f.user_low_id = c.private_user_low_id
                           AND f.user_high_id = c.private_user_high_id) AND peer.deleted_at IS NULL AS is_friend,
                   EXISTS (SELECT 1 FROM user_blocks b WHERE b.blocker_id = own.user_id
                           AND b.blocked_id = peer.user_id) AS blocked_by_me,
                   EXISTS (SELECT 1 FROM messages m WHERE m.conversation_id = c.conversation_id
                           AND m.sender_user_id = peer.user_id) AS can_report
            FROM conversation_members own
            JOIN conversations c USING (conversation_id)
            LEFT JOIN users peer ON peer.user_id =
            """ + PEER_ID + """
            LEFT JOIN membership_periods p ON p.conversation_id = c.conversation_id
                 AND p.user_id = own.user_id AND p.left_at IS NULL
            LEFT JOIN group_key_epochs e ON e.conversation_id = c.conversation_id AND e.ends_at IS NULL
            LEFT JOIN LATERAL (
                SELECT m.message_id, m.sent_at, m.text_content, count(*) FILTER (WHERE
            """ + UNREAD + """
                ) OVER () AS unread_count FROM messages m WHERE m.conversation_id = c.conversation_id
            """ + VISIBLE + AUTHORIZED + """
                ORDER BY m.message_id DESC LIMIT 1
            ) latest ON true
            WHERE own.user_id = ? AND (?::bigint IS NULL OR c.conversation_id = ?)
              AND (?::text IS NULL OR c.conversation_type = ?)
              AND (own.user_id IN (c.private_user_low_id, c.private_user_high_id)
                   OR (c.conversation_type = 'GROUP' AND (
                       (p.period_id IS NOT NULL AND c.closed_at IS NULL)
                       OR (latest.message_id IS NOT NULL AND (c.closed_at IS NOT NULL OR ?::bigint IS NOT NULL)))))
            """;

    private final JdbcTemplate jdbc;

    public ChatRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> findPair(long low, long high) {
        return jdbc.queryForList("""
                SELECT conversation_id FROM conversations WHERE conversation_type = 'PRIVATE'
                  AND private_user_low_id = ? AND private_user_high_id = ?
                """, Long.class, low, high).stream().findFirst();
    }

    public long createPair(long actor, long low, long high) {
        long conversation = jdbc.queryForObject("""
                INSERT INTO conversations (conversation_type, created_by_user_id, private_user_low_id, private_user_high_id)
                VALUES ('PRIVATE', ?, ?, ?) RETURNING conversation_id
                """, Long.class, actor, low, high);
        jdbc.update("INSERT INTO conversation_members (conversation_id, user_id) VALUES (?, ?), (?, ?)",
                conversation, low, conversation, high);
        jdbc.update("""
                INSERT INTO membership_periods (conversation_id, user_id, conversation_type)
                VALUES (?, ?, 'PRIVATE'), (?, ?, 'PRIVATE')
                """, conversation, low, conversation, high);
        return conversation;
    }

    public Optional<Long> findPeer(long actor, long conversation) {
        return jdbc.queryForList("SELECT " + PEER_ID + PRIVATE_MEMBERSHIP + " AND c.conversation_id = ?",
                Long.class, actor, conversation).stream().findFirst();
    }

    public long countConversations(long actor, Long device, String type) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM (" + SUMMARIES + ") summaries", Long.class,
                device, device, actor, null, null, type, type, null);
    }

    public List<ChatDto.Conversation> conversations(long actor, Long device, Long conversation, String type,
                                                    int limit, long offset, Set<Long> onlineUsers) {
        return jdbc.query(SUMMARIES + """
                ORDER BY COALESCE(latest.sent_at, c.created_at) DESC, c.conversation_id DESC LIMIT ? OFFSET ?
                """, (row, index) -> {
            if ("GROUP".equals(row.getString("conversation_type"))) {
                return new ChatDto.Conversation(row.getLong("conversation_id"), ConversationType.GROUP, null,
                        instant(row, "created_at"), row.getObject("message_id", Long.class), instant(row, "sent_at"),
                        null, row.getLong("unread_count"), false, null, false, false, row.getString("group_name"),
                        instant(row, "closed_at"), row.getString("group_role"), row.getInt("member_count"),
                        row.getString("epoch_status"), row.getBoolean("can_send"),
                        row.getObject("key_epoch_id", Long.class), row.getObject("period_id", Long.class));
            }
            PublicUser peer = publicUser(row, "");
            boolean friend = row.getBoolean("is_friend");
            Boolean online = friend ? "ACTIVE".equals(row.getString("account_status"))
                    && onlineUsers.contains(peer.userId()) : null;
            return new ChatDto.Conversation(row.getLong("conversation_id"), ConversationType.PRIVATE, peer,
                    instant(row, "created_at"), row.getObject("message_id", Long.class), instant(row, "sent_at"),
                    row.getString("text_content"), row.getLong("unread_count"), friend, online,
                    row.getBoolean("blocked_by_me"), row.getBoolean("can_report"));
        }, device, device, actor, conversation, conversation, type, type, conversation, limit, offset);
    }

    public Optional<Long> openPeriod(long actor, long conversation, ConversationType type) {
        return jdbc.queryForList("""
                SELECT period_id FROM membership_periods
                WHERE conversation_id = ? AND user_id = ? AND conversation_type = ? AND left_at IS NULL
                """, Long.class, conversation, actor, type.name()).stream().findFirst();
    }

    public ChatDto.Message insertMessage(long conversation, long period, PublicUser sender, String text) {
        return jdbc.queryForObject("""
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id,
                                      sent_at, text_content)
                VALUES (?, 'PRIVATE', ?, ?, clock_timestamp(), ?)
                RETURNING message_id, sent_at
                """, (row, index) -> new ChatDto.Message(row.getLong("message_id"), conversation,
                ConversationType.PRIVATE, sender, instant(row, "sent_at"), text),
                conversation, sender.userId(), period, text);
    }

    public boolean isVisible(long actor, Long device, long conversation, long message) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 " + VISIBLE_MESSAGES
                + " AND m.message_id = ?)", Boolean.class, actor, conversation, device, message));
    }

    public boolean hasMessagesBeyond(long actor, Long device, long conversation, long message, boolean newer) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 " + VISIBLE_MESSAGES
                + (newer ? " AND m.message_id > ?)" : " AND m.message_id < ?)"),
                Boolean.class, actor, conversation, device, message));
    }

    public List<ChatDto.Message> history(long actor, Long device, long conversation, Long before, Long after, int limit) {
        String order = after == null ? " DESC" : " ASC";
        return jdbc.query("""
                SELECT page.*, sender.user_id, sender.username, sender.full_name, sender.deleted_at
                FROM (
                    SELECT m.message_id, m.conversation_id, m.sent_at, m.text_content, m.sender_user_id,
                           m.conversation_type, m.ciphertext, m.payload_version, m.key_epoch_id,
                           m.sender_device_id, m.sender_period_id
                """ + VISIBLE_MESSAGES + """
                      AND (?::bigint IS NULL OR m.message_id < ?)
                      AND (?::bigint IS NULL OR m.message_id > ?)
                    ORDER BY m.message_id
                """ + order + " LIMIT ?) page JOIN users sender ON sender.user_id = page.sender_user_id"
                + " ORDER BY page.message_id" + order,
                (row, index) -> "PRIVATE".equals(row.getString("conversation_type")) ? MESSAGE.mapRow(row, index)
                        : new ChatDto.Message(row.getLong("message_id"), conversation, ConversationType.GROUP,
                        publicUser(row, ""), instant(row, "sent_at"), null, row.getBytes("ciphertext"),
                        row.getInt("payload_version"), row.getLong("key_epoch_id"),
                        row.getLong("sender_device_id"), row.getLong("sender_period_id")),
                actor, conversation, device, before, before, after, after, limit);
    }

    public boolean hideMessages(long actor, long conversation, Set<Long> ids) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                WITH selected AS (
                    SELECT message_id, conversation_id FROM messages
                    WHERE conversation_id = ? AND conversation_type = 'PRIVATE'
                      AND message_id = ANY (?::bigint[])
                ), allowed AS (
                    SELECT COUNT(*) = ? AS complete FROM selected
                ), inserted AS (
                    INSERT INTO message_hidden (message_id, conversation_id, user_id)
                    SELECT message_id, conversation_id, ? FROM selected CROSS JOIN allowed
                    WHERE allowed.complete
                    ON CONFLICT (message_id, user_id) DO NOTHING
                )
                SELECT complete FROM allowed
                """, Boolean.class, conversation, new SqlArrayValue("int8", ids.toArray()),
                ids.size(), actor));
    }

    public ChatDto.ClearedHistory clearHistory(long actor, long conversation) {
        return jdbc.queryForObject("""
                UPDATE conversation_members own
                SET cleared_at = clock_timestamp(), cleared_through_message_id = (
                    SELECT MAX(m.message_id) FROM messages m
                    WHERE m.conversation_id = own.conversation_id AND m.conversation_type = 'PRIVATE'
                )
                WHERE own.user_id = ? AND own.conversation_id = ?
                RETURNING cleared_at, cleared_through_message_id
                """, (row, index) -> new ChatDto.ClearedHistory(instant(row, "cleared_at"),
                row.getObject("cleared_through_message_id", Long.class)), actor, conversation);
    }

    public SearchCount countSearchMatches(long actor, Long conversation, String query, Long cursor) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) AS total, COALESCE(BOOL_OR(m.message_id = ?), false) AS cursor_found
                """ + SEARCH_MATCHES,
                (row, index) -> new SearchCount(row.getLong("total"), row.getBoolean("cursor_found")),
                cursor, actor, conversation, conversation, query);
    }

    public List<ChatDto.SearchMatch> search(long actor, Long conversation, String query, Long before, int limit) {
        return jdbc.query("""
                WITH page AS (
                    SELECT m.message_id, m.conversation_id, m.sent_at, m.text_content, m.sender_user_id,
                """ + PEER_ID + " AS peer_id\n" + SEARCH_MATCHES + """
                      AND (?::bigint IS NULL OR m.message_id < ?)
                    ORDER BY m.message_id DESC
                    LIMIT ?
                )
                SELECT page.*, sender.user_id, sender.username, sender.full_name, sender.deleted_at,
                       peer.user_id AS peer_user_id, peer.username AS peer_username,
                       peer.full_name AS peer_full_name, peer.deleted_at AS peer_deleted_at
                FROM page
                JOIN users sender ON sender.user_id = page.sender_user_id
                JOIN users peer ON peer.user_id = page.peer_id
                ORDER BY page.message_id DESC
                """, (row, index) -> new ChatDto.SearchMatch(MESSAGE.mapRow(row, index), publicUser(row, "peer_")),
                actor, conversation, conversation, query, before, before, limit);
    }

    public Optional<ChatDto.Message> visibleMessage(long actor, long conversation, long message) {
        return jdbc.query("""
                SELECT m.message_id, m.conversation_id, m.sent_at, m.text_content,
                       sender.user_id, sender.username, sender.full_name, sender.deleted_at
                FROM messages m
                JOIN users sender ON sender.user_id = m.sender_user_id
                JOIN conversation_members own ON own.conversation_id = m.conversation_id
                WHERE own.user_id = ? AND m.conversation_id = ? AND m.conversation_type = 'PRIVATE'
                  AND m.message_id = ?
                """ + VISIBLE, MESSAGE, actor, conversation, message).stream().findFirst();
    }

    public long unreadCount(long actor, Long device, long conversation) {
        return jdbc.queryForObject("SELECT COUNT(*) " + VISIBLE_MESSAGES + " AND " + UNREAD,
                Long.class, actor, conversation, device);
    }

    public Optional<Long> markRead(long actor, Long device, long conversation, long message) {
        return jdbc.queryForList("""
                UPDATE conversation_members own
                SET last_read_message_id = GREATEST(own.last_read_message_id, ?)
                WHERE own.user_id = ? AND own.conversation_id = ?
                  AND EXISTS (
                    SELECT 1 FROM messages m JOIN conversations c USING (conversation_id)
                    WHERE m.conversation_id = own.conversation_id AND m.message_id = ?
                      AND (c.conversation_type = 'GROUP'
                           OR own.user_id IN (c.private_user_low_id, c.private_user_high_id))
                """ + VISIBLE + AUTHORIZED + ") RETURNING own.last_read_message_id",
                Long.class, message, actor, conversation, message, device).stream().findFirst();
    }

    public record SearchCount(long total, boolean cursorFound) {
    }

    private static final RowMapper<ChatDto.Message> MESSAGE = (row, index) ->
            new ChatDto.Message(row.getLong("message_id"), row.getLong("conversation_id"),
                    ConversationType.PRIVATE, publicUser(row, ""), instant(row, "sent_at"),
                    row.getString("text_content"));

    private static Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static PublicUser publicUser(ResultSet row, String prefix) throws SQLException {
        long id = row.getLong(prefix + "user_id");
        return row.getObject(prefix + "deleted_at") == null
                ? new PublicUser(id, row.getString(prefix + "username"), row.getString(prefix + "full_name"))
                : new PublicUser(id, null, "Người dùng đã bị xóa");
    }

    public ChatDto.Message insertGroup(long group, long epoch, long device, long period, PublicUser sender,
                                       byte[] ciphertext, int version) {
        return jdbc.queryForObject("""
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id,
                                      sent_at, ciphertext, payload_version, key_epoch_id, sender_device_id)
                VALUES (?, 'GROUP', ?, ?, clock_timestamp(), ?, ?, ?, ?)
                RETURNING message_id, sent_at
                """, (row, i) -> new ChatDto.Message(row.getLong(1), group, ConversationType.GROUP, sender,
                instant(row, "sent_at"), null, ciphertext, version, epoch, device, period),
                group, sender.userId(), period, ciphertext, version, epoch, device);
    }
}
