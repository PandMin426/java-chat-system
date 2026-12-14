package com.chatapp.server;

import com.chatapp.common.security.Passwords;
import com.chatapp.server.net.ChatServer;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ChatFlowTest {
    private static final String PREFIX = "chat_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "ChatFlow2026";
    private static final String OWN_USERS = "SELECT user_id FROM users WHERE starts_with(username, ?)";
    private static final String OWN_CHATS =
            "SELECT conversation_id FROM conversations WHERE created_by_user_id IN (" + OWN_USERS + ")";

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static int port;
    private static String passwordHash;

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to an integration config backed by a disposable PostgreSQL database");
        context = new SpringApplicationBuilder(ServerApp.class).run("--spring.main.banner-mode=off");
        jdbc = context.getBean(JdbcTemplate.class);
        port = context.getBean(ChatServer.class).boundPort();
        passwordHash = Passwords.hash(PASSWORD);
    }

    @AfterAll
    static void cleanFixtures() {
        if (context == null) {
            return;
        }
        try {
            String inOwnChat = " WHERE conversation_id IN (" + OWN_CHATS + ")";
            jdbc.update("DELETE FROM message_hidden" + inOwnChat, PREFIX);
            jdbc.update("UPDATE conversation_members SET last_read_message_id = NULL, "
                    + "cleared_through_message_id = NULL" + inOwnChat, PREFIX);
            for (String table : new String[]{"messages", "membership_periods", "conversation_members", "conversations"}) {
                jdbc.update("DELETE FROM " + table + inOwnChat, PREFIX);
            }
            jdbc.update("DELETE FROM friendships WHERE user_low_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM user_blocks WHERE blocker_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM login_history WHERE user_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM users WHERE starts_with(username, ?)", PREFIX);
        } finally {
            context.close();
        }
    }

    @Test
    void opensOneConversationAndDeliversSimultaneousMessages() throws Exception {
        User a = user("race_a");
        User b = user("race_b");
        try (TestClient first = login(a); TestClient second = login(b);
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch open = new CountDownLatch(1);
            var firstOpen = workers.submit(() -> {
                open.await();
                return open(first, b);
            });
            var secondOpen = workers.submit(() -> {
                open.await();
                return open(second, a);
            });
            open.countDown();
            JsonNode openedA = firstOpen.get(6, TimeUnit.SECONDS);
            JsonNode openedB = secondOpen.get(6, TimeUnit.SECONDS);
            long conversation = openedA.at("/conversation/conversationId").asLong();
            assertEquals(conversation, openedB.at("/conversation/conversationId").asLong());
            assertNotEquals(openedA.path("created").asBoolean(), openedB.path("created").asBoolean());
            assertEquals(2L, count("SELECT COUNT(*) FROM conversation_members WHERE conversation_id = ?", conversation));
            assertEquals(2L, count("SELECT COUNT(*) FROM membership_periods WHERE conversation_id = ? "
                    + "AND group_role = 'MEMBER' AND left_at IS NULL", conversation));

            CountDownLatch send = new CountDownLatch(1);
            var firstSend = workers.submit(() -> {
                send.await();
                return send(first, conversation, " từ A ");
            });
            var secondSend = workers.submit(() -> {
                send.await();
                return send(second, conversation, "từ B");
            });
            send.countDown();
            JsonNode fromA = firstSend.get(6, TimeUnit.SECONDS);
            JsonNode fromB = secondSend.get(6, TimeUnit.SECONDS);
            assertEquals(" từ A ", fromA.path("text").asText());
            assertEquals(a.id(), fromA.at("/sender/userId").asLong());
            assertPush(first, fromB);
            assertPush(second, fromA);
            assertEquals(2L, count("SELECT COUNT(*) FROM messages WHERE conversation_id = ?", conversation));
        }
    }

    @Test
    void deliversMessageWhileRecipientIsLoadingHistory() throws Exception {
        User a = user("busy_a");
        User b = user("busy_b");
        try (TestClient sender = login(a); TestClient receiver = login(b);
             var lock = jdbc.getDataSource().getConnection(); var sql = lock.createStatement()) {
            long conversation = conversationId(sender, b);
            long requestId;
            lock.setAutoCommit(false);
            try {
                // History checks hidden messages. Sending a new message does not need this table.
                sql.execute("LOCK TABLE message_hidden IN ACCESS EXCLUSIVE MODE");
                requestId = receiver.sendRequest("LOAD_HISTORY", Map.of("conversationId", conversation));
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(4);
                while (true) {
                    try (var waiting = sql.executeQuery("""
                            SELECT 1 FROM pg_locks WHERE relation = 'message_hidden'::regclass
                              AND NOT granted AND pg_backend_pid() = ANY(pg_blocking_pids(pid))
                            """)) {
                        if (waiting.next()) {
                            break;
                        }
                    }
                    assertTrue(System.nanoTime() < deadline, "LOAD_HISTORY did not reach the database lock");
                    Thread.sleep(10);
                }
                assertPush(receiver, send(sender, conversation, "during history"));
            } finally {
                lock.rollback();
            }
            JsonNode response = receiver.read();
            assertEquals("LOAD_HISTORY", response.path("type").asText());
            assertEquals(requestId, response.path("reqId").asLong());
            ok(response);
        }
    }

    @Test
    void recoversOfflineMessagesAndUpdatesOnlyTheReadersBadge() throws Exception {
        User a = user("offline_a");
        User b = user("offline_b");
        try (TestClient sender = login(a)) {
            long conversation = conversationId(sender, b);
            long first;
            try (TestClient receiver = login(b)) {
                JsonNode online = send(sender, conversation, "online");
                assertPush(receiver, online);
                first = online.path("messageId").asLong();
                assertEquals(0, mark(receiver, conversation, first).path("unreadCount").asLong());
                ok(receiver.request("LOGOUT", Map.of()));
            }
            long second = send(sender, conversation, "offline 1").path("messageId").asLong();
            long third = send(sender, conversation, "offline 2").path("messageId").asLong();
            try (TestClient receiver = login(b)) {
                assertEquals(2, summary(receiver, conversation).path("unreadCount").asLong());
                JsonNode history = ok(receiver.request("LOAD_HISTORY", Map.of(
                        "conversationId", conversation, "afterMessageId", first, "limit", 1)));
                assertEquals(second, history.at("/items/0/messageId").asLong());
                assertEquals(second, history.path("nextBeforeMessageId").asLong());
                assertEquals(second, history.path("nextAfterMessageId").asLong());
                JsonNode lastPage = ok(receiver.request("LOAD_HISTORY", Map.of(
                        "conversationId", conversation, "afterMessageId", second)));
                assertEquals(third, lastPage.at("/items/0/messageId").asLong());
                assertTrue(lastPage.path("nextAfterMessageId").isNull());
                assertEquals(1, mark(receiver, conversation, second).path("unreadCount").asLong());
                assertEquals(0, mark(receiver, conversation, third).path("unreadCount").asLong());
                assertEquals(third, mark(receiver, conversation, second).path("lastReadMessageId").asLong());
                assertEquals(0, summary(receiver, conversation).path("unreadCount").asLong());
                assertEquals(0, count("SELECT COUNT(*) FROM conversation_members WHERE conversation_id = ? "
                        + "AND user_id = ? AND last_read_message_id IS NOT NULL", conversation, a.id()));
            }
        }
    }

    @Test
    void rejectsInvalidRequestsAndRetainsHistoryWhenBlockedOrDeleted() throws Exception {
        User a = user("access_a");
        User b = user("access_b");
        User outsider = user("outsider");
        User admin = user("admin");
        jdbc.update("UPDATE users SET system_role = 'ADMIN', registration_source = 'INTERNAL' WHERE user_id = ?", admin.id());
        try (TestClient guest = new TestClient(port); TestClient first = login(a);
             TestClient second = login(b); TestClient third = login(outsider)) {
            assertError(guest.request("GET_CONVERSATIONS", Map.of()), "UNAUTHENTICATED");
            assertError(first.request("OPEN_CONVERSATION", Map.of("peerUserId", a.id())), "VALIDATION");
            assertError(first.request("OPEN_CONVERSATION", Map.of("peerUserId", admin.id())), "NOT_FOUND");
            ok(third.request("BLOCK_USER", Map.of("userId", a.id())));
            assertError(first.request("OPEN_CONVERSATION", Map.of("peerUserId", outsider.id())), "BLOCKED");

            long conversation = conversationId(first, b);
            assertError(third.request("GET_CONVERSATIONS", Map.of("conversationId", conversation)), "NOT_FOUND");
            assertError(third.request("LOAD_HISTORY", Map.of("conversationId", conversation)), "NOT_FOUND");
            assertError(third.request("SEND_MESSAGE", message(conversation, "unauthorized")), "NOT_FOUND");
            assertError(first.request("SEND_MESSAGE", message(conversation, " \t\n")), "VALIDATION");
            assertError(first.request("SEND_MESSAGE", message(conversation, "x".repeat(2001))), "VALIDATION");
            assertError(first.request("SEND_MESSAGE", Map.of("conversationId", conversation,
                    "conversationType", "PRIVATE", "text", "x", "senderUserId", b.id())), "VALIDATION");

            JsonNode stored = send(first, conversation, "🙂".repeat(2000));
            long id = stored.path("messageId").asLong();
            assertPush(second, stored);
            ok(second.request("BLOCK_USER", Map.of("userId", a.id())));
            assertError(first.request("SEND_MESSAGE", message(conversation, "blocked")), "BLOCKED");
            assertError(second.request("SEND_MESSAGE", message(conversation, "blocked")), "BLOCKED");
            assertFalse(open(first, b).path("created").asBoolean());
            assertEquals(id, ok(second.request("LOAD_HISTORY", Map.of("conversationId", conversation)))
                    .at("/items/0/messageId").asLong());
            assertEquals(1, count("SELECT COUNT(*) FROM messages WHERE conversation_id = ?", conversation));

            ok(second.request("UNBLOCK_USER", Map.of("userId", a.id())));
            jdbc.update("UPDATE users SET deleted_at = clock_timestamp() WHERE user_id = ?", b.id());
            assertError(first.request("SEND_MESSAGE", message(conversation, "deleted")), "FORBIDDEN");
            assertTrue(summary(first, conversation).at("/peer/username").isNull());
            assertEquals("Người dùng đã bị xóa", summary(first, conversation).at("/peer/fullName").asText());
        }
    }

    @Test
    void usesVisibleMessagesForBothCursorDirectionsAndUnreadCounts() throws Exception {
        User a = user("visibility_a");
        User b = user("visibility_b");
        User c = user("visibility_c");
        try (TestClient sender = login(a); TestClient receiver = login(b)) {
            long conversation = conversationId(sender, b);
            long other = conversationId(receiver, c);
            long foreign = send(receiver, other, "other").path("messageId").asLong();
            long old = send(sender, conversation, "cleared").path("messageId").asLong();
            long visible = send(sender, conversation, "visible").path("messageId").asLong();
            long hidden = send(sender, conversation, "hidden").path("messageId").asLong();
            long own = send(receiver, conversation, "mine").path("messageId").asLong();
            jdbc.update("""
                    UPDATE conversation_members SET cleared_at = clock_timestamp(), cleared_through_message_id = ?
                    WHERE conversation_id = ? AND user_id = ?
                    """, old, conversation, b.id());
            jdbc.update("INSERT INTO message_hidden (conversation_id, message_id, user_id) VALUES (?, ?, ?)",
                    conversation, hidden, b.id());

            JsonNode summary = summary(receiver, conversation);
            assertEquals("mine", summary.path("privatePreviewText").asText());
            assertEquals(1, summary.path("unreadCount").asLong());
            assertTrue(summary.path("canReportSpam").asBoolean());
            assertTrue(summary.path("peerOnline").isNull());
            assertEquals(1, summary(sender, conversation).path("unreadCount").asLong());
            assertEquals(conversation, ok(receiver.request("GET_CONVERSATIONS", Map.of("pageSize", 1)))
                    .at("/items/0/conversationId").asLong());
            assertEquals(other, ok(receiver.request("GET_CONVERSATIONS", Map.of("pageSize", 1, "page", 2)))
                    .at("/items/0/conversationId").asLong());

            for (long unavailable : new long[]{foreign, hidden, old}) {
                assertError(receiver.request("MARK_READ",
                        Map.of("conversationId", conversation, "messageId", unavailable)), "NOT_FOUND");
                assertError(receiver.request("LOAD_HISTORY",
                        Map.of("conversationId", conversation, "afterMessageId", unavailable)), "NOT_FOUND");
            }
            assertError(receiver.request("LOAD_HISTORY", Map.of("conversationId", conversation,
                    "afterMessageId", visible, "beforeMessageId", own)), "VALIDATION");
            JsonNode previous = ok(receiver.request("LOAD_HISTORY",
                    Map.of("conversationId", conversation, "beforeMessageId", own, "limit", 1)));
            assertEquals(visible, previous.at("/items/0/messageId").asLong());
            assertTrue(previous.path("nextBeforeMessageId").isNull());
            assertEquals(visible, previous.path("nextAfterMessageId").asLong());

            jdbc.update("""
                    INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id, text_content)
                    SELECT p.conversation_id, p.conversation_type, p.user_id, p.period_id, 'fixture'
                    FROM membership_periods p CROSS JOIN generate_series(1, 51)
                    WHERE p.conversation_id = ? AND p.user_id = ?
                    """, conversation, a.id());
            JsonNode latest = ok(receiver.request("LOAD_HISTORY", Map.of("conversationId", conversation)));
            assertEquals(50, latest.path("items").size());
            assertEquals(52, latest.path("unreadCount").asLong());
            assertTrue(latest.path("nextAfterMessageId").isNull());
            assertEquals(latest.at("/items/49/messageId").asLong(), latest.path("nextBeforeMessageId").asLong());
            assertError(receiver.request("LOAD_HISTORY", Map.of("conversationId", conversation, "limit", 51)),
                    "VALIDATION");
            JsonNode empty = ok(receiver.request("LOAD_HISTORY", Map.of("conversationId", conversation,
                    "afterMessageId", latest.at("/items/0/messageId").asLong())));
            assertTrue(empty.path("items").isEmpty());
            assertTrue(empty.path("nextBeforeMessageId").isNull());
            assertTrue(empty.path("nextAfterMessageId").isNull());
        }
    }

    @Test
    void publishesOnlyAfterTheMessageCommits() throws Exception {
        User a = user("rollback_a");
        User b = user("rollback_b");
        try (TestClient sender = login(a); TestClient receiver = login(b)) {
            long conversation = conversationId(sender, b);
            String constraint = PREFIX + "rollback";
            jdbc.execute("ALTER TABLE messages ADD CONSTRAINT " + constraint
                    + " CHECK (text_content IS DISTINCT FROM '" + constraint + "') NOT VALID");
            try {
                assertError(sender.request("SEND_MESSAGE", message(conversation, constraint)), "INTERNAL");
                assertEquals(0, count("SELECT COUNT(*) FROM messages WHERE conversation_id = ?", conversation));
                assertThrows(SocketTimeoutException.class, () -> receiver.readWithin(250));
                assertPush(receiver, send(sender, conversation, "committed"));
            } finally {
                jdbc.execute("ALTER TABLE messages DROP CONSTRAINT " + constraint);
            }
        }
    }

    private static User user(String suffix) {
        String username = PREFIX + suffix;
        long id = jdbc.queryForObject("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES (?, ?, ?, ?, 'SELF_REGISTERED') RETURNING user_id
                """, Long.class, username, username + "@example.test", passwordHash, username);
        return new User(id, username);
    }

    private static TestClient login(User user) throws IOException {
        TestClient client = new TestClient(port);
        try {
            ok(client.request("LOGIN", Map.of("username", user.username(), "password", PASSWORD)));
            return client;
        } catch (IOException | AssertionError failure) {
            client.close();
            throw failure;
        }
    }

    private static JsonNode ok(JsonNode response) {
        assertTrue(response.path("ok").asBoolean(), response::toString);
        return response.path("payload");
    }

    private static void assertError(JsonNode response, String code) {
        assertFalse(response.path("ok").asBoolean(), response::toString);
        assertEquals(code, response.at("/error/code").asText(), response::toString);
    }

    private static JsonNode open(TestClient client, User peer) throws IOException {
        return ok(client.request("OPEN_CONVERSATION", Map.of("peerUserId", peer.id())));
    }

    private static long conversationId(TestClient client, User peer) throws IOException {
        return open(client, peer).at("/conversation/conversationId").asLong();
    }

    private static JsonNode summary(TestClient client, long conversation) throws IOException {
        return ok(client.request("GET_CONVERSATIONS", Map.of("conversationId", conversation))).at("/items/0");
    }

    private static Map<String, Object> message(long conversation, String text) {
        return Map.of("conversationId", conversation, "conversationType", "PRIVATE", "text", text);
    }

    private static JsonNode send(TestClient client, long conversation, String text) throws IOException {
        return ok(client.request("SEND_MESSAGE", message(conversation, text))).path("message");
    }

    private static JsonNode mark(TestClient client, long conversation, long message) throws IOException {
        return ok(client.request("MARK_READ", Map.of("conversationId", conversation, "messageId", message)));
    }

    private static void assertPush(TestClient recipient, JsonNode message) throws IOException {
        JsonNode push = recipient.read();
        assertNotNull(push);
        assertEquals("MESSAGE_NEW", push.path("type").asText());
        assertEquals(message, push.at("/payload/message"));
    }

    private static long count(String sql, Object... parameters) {
        return jdbc.queryForObject(sql, Long.class, parameters);
    }

    private record User(long id, String username) {
    }
}
