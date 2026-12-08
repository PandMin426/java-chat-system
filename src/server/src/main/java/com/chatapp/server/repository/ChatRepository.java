package com.chatapp.server.repository;

import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.ChatDto.ConversationType;
import com.chatapp.common.protocol.dto.FriendDto.PublicUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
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
    private static final String VISIBLE_MESSAGES = """
            FROM messages m JOIN conversation_members own USING (conversation_id)
            WHERE own.user_id = ? AND m.conversation_id = ? AND m.conversation_type = 'PRIVATE'
            """ + VISIBLE;
    private static final String UNREAD = """
            m.sender_user_id <> own.user_id AND m.message_id > COALESCE(own.last_read_message_id, 0)
            """;
    private static final String SUMMARIES = """
            WITH owned AS (
                SELECT c.conversation_id, c.created_at, own.user_id, own.last_read_message_id,
                       own.cleared_through_message_id, c.private_user_low_id, c.private_user_high_id,
            """ + PEER_ID + " AS peer_id\n" + PRIVATE_MEMBERSHIP + """
                  AND (?::bigint IS NULL OR c.conversation_id = ?)
            )
            SELECT own.conversation_id, own.created_at, peer.user_id, peer.username, peer.full_name,
                   peer.deleted_at, peer.account_status, latest.message_id, latest.sent_at, latest.text_content,
                   unread.total AS unread_count,
                   EXISTS (SELECT 1 FROM friendships f WHERE f.user_low_id = own.private_user_low_id
                           AND f.user_high_id = own.private_user_high_id) AND peer.deleted_at IS NULL AS is_friend,
                   EXISTS (SELECT 1 FROM user_blocks b WHERE b.blocker_id = own.user_id
                           AND b.blocked_id = peer.user_id) AS blocked_by_me,
                   EXISTS (SELECT 1 FROM messages m WHERE m.conversation_id = own.conversation_id
                           AND m.sender_user_id = peer.user_id) AS can_report
            FROM owned own
            JOIN users peer ON peer.user_id = own.peer_id
            LEFT JOIN LATERAL (
                SELECT m.message_id, m.sent_at, m.text_content FROM messages m
                WHERE m.conversation_id = own.conversation_id
            """ + VISIBLE + """
                ORDER BY m.message_id DESC LIMIT 1
            ) latest ON true
            CROSS JOIN LATERAL (
                SELECT COUNT(*) AS total FROM messages m
                WHERE m.conversation_id = own.conversation_id AND
            """ + UNREAD + VISIBLE + """
            ) unread
            ORDER BY COALESCE(latest.sent_at, own.created_at) DESC, own.conversation_id DESC
            LIMIT ? OFFSET ?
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

    public long countConversations(long actor) {
        return jdbc.queryForObject("SELECT COUNT(*) " + PRIVATE_MEMBERSHIP, Long.class, actor);
    }

    public List<ChatDto.Conversation> conversations(long actor, Long conversation, int limit, long offset,
                                                     Set<Long> onlineUsers) {
        return jdbc.query(SUMMARIES, (row, index) -> {
            PublicUser peer = publicUser(row);
            boolean friend = row.getBoolean("is_friend");
            Boolean online = friend ? "ACTIVE".equals(row.getString("account_status"))
                    && onlineUsers.contains(peer.userId()) : null;
            return new ChatDto.Conversation(row.getLong("conversation_id"), ConversationType.PRIVATE, peer,
                    instant(row, "created_at"), row.getObject("message_id", Long.class), instant(row, "sent_at"),
                    row.getString("text_content"), row.getLong("unread_count"), friend, online,
                    row.getBoolean("blocked_by_me"), row.getBoolean("can_report"));
        }, actor, conversation, conversation, limit, offset);
    }

    public Optional<Long> openPeriod(long actor, long conversation) {
        return jdbc.queryForList("""
                SELECT period_id FROM membership_periods
                WHERE conversation_id = ? AND user_id = ? AND conversation_type = 'PRIVATE' AND left_at IS NULL
                """, Long.class, conversation, actor).stream().findFirst();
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

    public boolean isVisible(long actor, long conversation, long message) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 " + VISIBLE_MESSAGES
                + " AND m.message_id = ?)", Boolean.class, actor, conversation, message));
    }

    public boolean hasMessagesBeyond(long actor, long conversation, long message, boolean newer) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 " + VISIBLE_MESSAGES
                + (newer ? " AND m.message_id > ?)" : " AND m.message_id < ?)"),
                Boolean.class, actor, conversation, message));
    }

    public List<ChatDto.Message> history(long actor, long conversation, Long before, Long after, int limit) {
        String order = after == null ? " DESC" : " ASC";
        return jdbc.query("""
                SELECT page.*, sender.user_id, sender.username, sender.full_name, sender.deleted_at
                FROM (
                    SELECT m.message_id, m.conversation_id, m.sent_at, m.text_content, m.sender_user_id
                """ + VISIBLE_MESSAGES + """
                      AND (?::bigint IS NULL OR m.message_id < ?)
                      AND (?::bigint IS NULL OR m.message_id > ?)
                    ORDER BY m.message_id
                """ + order + " LIMIT ?) page JOIN users sender ON sender.user_id = page.sender_user_id"
                + " ORDER BY page.message_id" + order,
                MESSAGE, actor, conversation, before, before, after, after, limit);
    }

    public long unreadCount(long actor, long conversation) {
        return jdbc.queryForObject("SELECT COUNT(*) " + VISIBLE_MESSAGES + " AND " + UNREAD,
                Long.class, actor, conversation);
    }

    public Optional<Long> markRead(long actor, long conversation, long message) {
        return jdbc.queryForList("""
                UPDATE conversation_members own
                SET last_read_message_id = GREATEST(own.last_read_message_id, ?)
                WHERE own.user_id = ? AND own.conversation_id = ?
                  AND EXISTS (
                    SELECT 1 FROM messages m
                    WHERE m.conversation_id = own.conversation_id AND m.message_id = ?
                      AND m.conversation_type = 'PRIVATE'
                """ + VISIBLE + ") RETURNING own.last_read_message_id",
                Long.class, message, actor, conversation, message).stream().findFirst();
    }

    private static final RowMapper<ChatDto.Message> MESSAGE = (row, index) ->
            new ChatDto.Message(row.getLong("message_id"), row.getLong("conversation_id"),
                    ConversationType.PRIVATE, publicUser(row), instant(row, "sent_at"),
                    row.getString("text_content"));

    private static Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static PublicUser publicUser(ResultSet row) throws SQLException {
        return row.getObject("deleted_at") == null
                ? new PublicUser(row.getLong("user_id"), row.getString("username"), row.getString("full_name"))
                : new PublicUser(row.getLong("user_id"), null, "Người dùng đã bị xóa");
    }
}
