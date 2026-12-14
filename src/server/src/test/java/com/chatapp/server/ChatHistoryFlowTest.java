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

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ChatHistoryFlowTest {
    private static final String PREFIX = "hist_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "HistoryFlow2026";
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
            String conversations = " WHERE conversation_id IN (" + OWN_CHATS + ")";
            jdbc.update("DELETE FROM message_hidden" + conversations, PREFIX);
            jdbc.update("UPDATE conversation_members SET last_read_message_id = NULL, "
                    + "cleared_through_message_id = NULL" + conversations, PREFIX);
            for (String table : List.of("messages", "membership_periods", "conversation_members", "conversations")) {
                jdbc.update("DELETE FROM " + table + conversations, PREFIX);
            }
            jdbc.update("DELETE FROM login_history WHERE user_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM users WHERE starts_with(username, ?)", PREFIX);
        } finally {
            context.close();
        }
    }

    @Test
    void hidesOnlyForTheCallerAndRejectsAnEntireUnauthorizedBatch() throws Exception {
        User a = user("hide_a");
        User b = user("hide_b");
        User c = user("hide_c");
        try (TestClient first = login(a); TestClient second = login(b); TestClient guest = new TestClient(port)) {
            long conversation = open(first, b);
            long older = send(second, conversation, "kept");
            long middle = send(second, conversation, "middle");
            long latest = send(second, conversation, "latest");
            long other = open(second, c);
            long foreign = send(second, other, "foreign");
            assertError(guest.request("HIDE_MESSAGES", hidePayload(conversation, List.of(latest))),
                    "UNAUTHENTICATED", null);
            assertError(first.request("HIDE_MESSAGES", hidePayload(conversation, List.of())), "VALIDATION", "messageIds");
            assertError(first.request("HIDE_MESSAGES", hidePayload(conversation, List.of(latest, latest))),
                    "VALIDATION", "messageIds");
            assertError(first.request("HIDE_MESSAGES", hidePayload(conversation, List.of(latest, "1"))),
                    "VALIDATION", "messageIds");
            assertError(first.request("HIDE_MESSAGES", hidePayload(conversation, List.of(latest, foreign))),
                    "NOT_FOUND", null);
            assertEquals(0L, jdbc.queryForObject(
                    "SELECT count(*) FROM message_hidden WHERE conversation_id = ?", Long.class, conversation));

            hide(first, conversation, List.of(middle, latest));
            hide(first, conversation, List.of(middle, latest));
            assertEquals(List.of(older), history(first, conversation));
            assertEquals(List.of(latest, middle, older), history(second, conversation));
            assertEquals(older, summary(first, conversation).path("lastMessageId").asLong());
            assertEquals(1, summary(first, conversation).path("unreadCount").asLong());
            assertError(first.request("MARK_READ", Map.of("conversationId", conversation, "messageId", latest)),
                    "NOT_FOUND", null);
            assertEquals(2L, jdbc.queryForObject(
                    "SELECT count(*) FROM message_hidden WHERE conversation_id = ?", Long.class, conversation));
        }
    }

    @Test
    void clearsAnEmptyOrNonemptyChatAndRetainsMessagesSentAfterTheCutoff() throws Exception {
        User a = user("clear_a");
        User b = user("clear_b");
        try (TestClient first = login(a); TestClient second = login(b)) {
            long conversation = open(first, b);
            JsonNode empty = clear(first, conversation);
            assertTrue(empty.path("clearedThroughMessageId").isNull());
            assertNotNull(Instant.parse(empty.path("clearedAt").asText()));

            long old = send(first, conversation, "kept by B");
            long newest = send(second, conversation, "already hidden");
            hide(first, conversation, List.of(newest));
            JsonNode result = clear(first, conversation);
            assertEquals(newest, result.path("clearedThroughMessageId").asLong());
            hide(first, conversation, List.of(old, newest));
            assertTrue(history(first, conversation).isEmpty());
            assertEquals(List.of(newest, old), history(second, conversation));
            JsonNode emptySidebar = summary(first, conversation);
            assertTrue(emptySidebar.path("lastMessageId").isNull());
            assertTrue(emptySidebar.path("privatePreviewText").isNull());
            assertEquals(0, emptySidebar.path("unreadCount").asLong());
            assertTrue(ok(first.request("SEARCH_MESSAGES", Map.of("q", "hidden"))).path("items").isEmpty());

            long fresh = send(second, conversation, "new message");
            assertEquals(List.of(fresh), history(first, conversation));
            assertEquals(1, summary(first, conversation).path("unreadCount").asLong());
            assertEquals("new message", summary(first, conversation).path("privatePreviewText").asText());
            assertEquals(List.of(fresh, newest, old), history(second, conversation));
        }
    }

    @Test
    void searchesLiteralUnicodeAcrossVisiblePrivateChatsWithStableTotals() throws Exception {
        User a = user("search_a");
        User b = user("search_b");
        User c = user("search_c");
        try (TestClient first = login(a); TestClient second = login(b)) {
            long ab = open(first, b);
            long ac = open(first, c);
            long bc = open(second, c);
            long cleared = send(first, ac, "BÁO CÁO 100%_X");
            clear(first, ac);
            long outgoing = send(first, ab, "BÁO CÁO 100%_X");
            long incoming = send(second, ab, "báo cáo 100%_x");
            long hidden = send(second, ab, "báo cáo 100%_x hidden");
            hide(first, ab, List.of(hidden));
            long foreign = send(second, bc, "báo cáo 100%_x foreign");
            long another = send(first, ac, "Báo cáo 100%_x new");
            long different = send(first, ab, "báo cáo 100AAx should not match");

            String query = "  BÁO CÁO 100%_X  ";
            JsonNode page = ok(first.request("SEARCH_MESSAGES", Map.of("q", query, "limit", 1)));
            assertEquals(3, page.path("totalMatches").asLong());
            assertEquals(another, page.path("nextBeforeMessageId").asLong());
            assertEquals(another, page.at("/items/0/message/messageId").asLong());
            assertEquals(c.id(), page.at("/items/0/peer/userId").asLong());
            assertEquals(a.id(), page.at("/items/0/message/sender/userId").asLong());
            JsonNode rest = ok(first.request("SEARCH_MESSAGES",
                    Map.of("q", query, "beforeMessageId", another, "limit", 2)));
            assertEquals(List.of(incoming, outgoing), matchIds(rest));
            assertEquals(3, rest.path("totalMatches").asLong());
            assertTrue(rest.path("nextBeforeMessageId").isNull());
            assertEquals(b.id(), rest.at("/items/0/peer/userId").asLong());
            assertEquals(b.id(), rest.at("/items/0/message/sender/userId").asLong());
            assertEquals(b.id(), rest.at("/items/1/peer/userId").asLong());

            JsonNode scoped = ok(first.request("SEARCH_MESSAGES", Map.of("q", query, "conversationId", ab)));
            assertEquals(List.of(incoming, outgoing), matchIds(scoped));
            assertEquals(2, scoped.path("totalMatches").asLong());
            for (long invalid : List.of(cleared, hidden, foreign, different)) {
                assertError(first.request("SEARCH_MESSAGES", Map.of("q", query, "beforeMessageId", invalid)),
                        "NOT_FOUND", null);
            }
            assertError(first.request("SEARCH_MESSAGES",
                    Map.of("q", query, "conversationId", ab, "beforeMessageId", another)), "NOT_FOUND", null);
            assertError(first.request("SEARCH_MESSAGES", Map.of("q", query, "conversationId", bc)), "NOT_FOUND", null);
            assertError(first.request("SEARCH_MESSAGES", Map.of("q", "   ")), "VALIDATION", "q");
            assertError(first.request("SEARCH_MESSAGES", Map.of("q", query, "limit", 51)), "VALIDATION", "limit");
        }
    }

    @Test
    void jumpsToAVisibleAnchorAndPagesBothDirectionsWithoutRepeatingIt() throws Exception {
        User a = user("around_a");
        User b = user("around_b");
        User c = user("around_c");
        try (TestClient first = login(a); TestClient second = login(b)) {
            long conversation = open(first, b);
            long earliest = send(first, conversation, "earliest");
            long older = send(first, conversation, "older");
            long hidden = send(first, conversation, "hidden");
            long anchor = send(first, conversation, "anchor");
            long newer = send(first, conversation, "newer");
            long secondNewer = send(first, conversation, "second newer");
            long latest = send(first, conversation, "latest");
            long foreign = send(first, open(first, c), "foreign");
            hide(first, conversation, List.of(hidden));

            long found = matchIds(ok(first.request("SEARCH_MESSAGES",
                    Map.of("q", "anchor", "conversationId", conversation)))).getFirst();
            assertEquals(anchor, found);
            JsonNode around = ok(first.request("LOAD_AROUND",
                    Map.of("conversationId", conversation, "messageId", found, "limit", 4)));
            assertEquals(anchor, around.path("anchorMessageId").asLong());
            List<Long> window = messageIds(around);
            assertEquals(List.of(older, anchor, newer, secondNewer), window);

            assertEquals(List.of(earliest), messageIds(ok(first.request("LOAD_HISTORY",
                    Map.of("conversationId", conversation, "beforeMessageId", window.getFirst())))));
            assertEquals(List.of(latest), messageIds(ok(first.request("LOAD_HISTORY",
                    Map.of("conversationId", conversation, "afterMessageId", window.getLast())))));
            assertEquals(List.of(earliest, older, anchor), messageIds(ok(first.request("LOAD_AROUND",
                    Map.of("conversationId", conversation, "messageId", earliest, "limit", 4)))));
            assertEquals(List.of(anchor), messageIds(ok(first.request("LOAD_AROUND",
                    Map.of("conversationId", conversation, "messageId", anchor, "limit", 1)))));
            for (long invalid : List.of(hidden, foreign)) {
                assertError(first.request("LOAD_AROUND",
                        Map.of("conversationId", conversation, "messageId", invalid)), "NOT_FOUND", null);
            }
            clear(first, conversation);
            assertError(first.request("LOAD_AROUND", Map.of("conversationId", conversation, "messageId", anchor)),
                    "NOT_FOUND", null);
            assertEquals(List.of(latest, secondNewer, newer, anchor, hidden, older, earliest),
                    history(second, conversation));
            long next = send(second, conversation, "after clearing");
            assertEquals(List.of(next), history(first, conversation));
            assertEquals(next, history(second, conversation).getFirst());
        }
    }

    @Test
    void includesASendThatHasAcquiredTheSharedUserLockBeforeClear() throws Exception {
        checkSendClearOrder(true);
    }

    @Test
    void preservesASendThatWaitsForTheClearToFinish() throws Exception {
        checkSendClearOrder(false);
    }

    private static void checkSendClearOrder(boolean sendFirst) throws Exception {
        User a = user(sendFirst ? "send_first_a" : "clear_first_a");
        User b = user(sendFirst ? "send_first_b" : "clear_first_b");
        try (TestClient first = login(a); TestClient second = login(b);
             Connection gate = context.getBean(DataSource.class).getConnection();
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            long conversation = open(first, b);
            long old = send(second, conversation, "old");
            gate.setAutoCommit(false);
            try {
                String lockedRow = sendFirst
                        ? "SELECT period_id FROM membership_periods WHERE conversation_id = ? AND user_id = ? FOR UPDATE"
                        : "SELECT user_id FROM conversation_members WHERE conversation_id = ? AND user_id = ? FOR UPDATE";
                try (PreparedStatement lock = gate.prepareStatement(lockedRow)) {
                    lock.setLong(1, conversation);
                    lock.setLong(2, sendFirst ? b.id() : a.id());
                    lock.executeQuery().close();
                }
                var sent = sendFirst ? workers.submit(() -> send(second, conversation, "racing")) : null;
                var cleared = sendFirst ? null : workers.submit(() -> clear(first, conversation));
                awaitBlocked(sendFirst ? "INSERT INTO messages%" : "UPDATE conversation_members own%");
                if (sendFirst) {
                    cleared = workers.submit(() -> clear(first, conversation));
                } else {
                    sent = workers.submit(() -> send(second, conversation, "racing"));
                }
                awaitBlocked("SELECT * FROM users WHERE user_id = % FOR UPDATE%");
                gate.commit();

                long racing = sent.get(7, TimeUnit.SECONDS);
                long cutoff = cleared.get(7, TimeUnit.SECONDS).path("clearedThroughMessageId").asLong();
                assertEquals(sendFirst ? racing : old, cutoff);
                assertEquals(sendFirst ? List.of() : List.of(racing), history(first, conversation));
                assertEquals(List.of(racing, old), history(second, conversation));
            } finally {
                gate.rollback();
            }
        }
    }

    private static void awaitBlocked(String query) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1 FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock' AND ltrim(query) LIKE ?
                    )
                    """, Boolean.class, query))) {
                return;
            }
            Thread.sleep(15);
        }
        fail("Expected a PostgreSQL lock wait for " + query);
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

    private static long open(TestClient client, User peer) throws IOException {
        return ok(client.request("OPEN_CONVERSATION", Map.of("peerUserId", peer.id())))
                .at("/conversation/conversationId").asLong();
    }

    private static long send(TestClient client, long conversation, String text) throws IOException {
        return ok(client.request("SEND_MESSAGE", Map.of("conversationId", conversation,
                "conversationType", "PRIVATE", "text", text))).at("/message/messageId").asLong();
    }

    private static Map<String, Object> hidePayload(long conversation, List<?> ids) {
        return Map.of("conversationId", conversation, "messageIds", ids);
    }

    private static void hide(TestClient client, long conversation, List<Long> ids) throws IOException {
        assertTrue(ok(client.request("HIDE_MESSAGES", hidePayload(conversation, ids))).isEmpty());
    }

    private static JsonNode clear(TestClient client, long conversation) throws IOException {
        return ok(client.request("CLEAR_HISTORY", Map.of("conversationId", conversation)));
    }

    private static List<Long> history(TestClient client, long conversation) throws IOException {
        return messageIds(ok(client.request("LOAD_HISTORY", Map.of("conversationId", conversation))));
    }

    private static JsonNode summary(TestClient client, long conversation) throws IOException {
        return ok(client.request("GET_CONVERSATIONS", Map.of("conversationId", conversation))).at("/items/0");
    }

    private static List<Long> messageIds(JsonNode payload) {
        return StreamSupport.stream(payload.path("items").spliterator(), false)
                .map(item -> item.path("messageId").asLong()).toList();
    }

    private static List<Long> matchIds(JsonNode payload) {
        return StreamSupport.stream(payload.path("items").spliterator(), false)
                .map(item -> item.at("/message/messageId").asLong()).toList();
    }

    private static JsonNode ok(JsonNode response) {
        assertTrue(response.path("ok").asBoolean(), response::toString);
        return response.path("payload");
    }

    private static void assertError(JsonNode response, String code, String field) {
        assertFalse(response.path("ok").asBoolean(), response::toString);
        assertEquals(code, response.at("/error/code").asText(), response::toString);
        assertEquals(field, response.at("/error/field").textValue(), response::toString);
    }

    private record User(long id, String username) {
    }
}
