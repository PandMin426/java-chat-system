package com.chatapp.server;

import com.chatapp.common.security.Passwords;
import com.chatapp.server.net.ChatServer;
import com.chatapp.server.service.LlmClient;
import com.chatapp.server.service.PasswordMailer;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** M7 commands over TCP and PostgreSQL, with SMTP and the LLM replaced by in-memory fakes. */
class ResetAiSpamFlowTest {
    private static final String PREFIX = "m7_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "ResetAiSpam2026";
    private static final String OWN_USERS = "SELECT user_id FROM users WHERE starts_with(username, ?)";
    private static final String OWN_CHATS =
            "SELECT conversation_id FROM conversations WHERE created_by_user_id IN (" + OWN_USERS + ")";

    private static final FakeMailer MAILER = new FakeMailer();
    private static final FakeLlm LLM = new FakeLlm();

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static int port;
    private static String passwordHash;

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to an integration config backed by a disposable PostgreSQL database");
        context = new SpringApplicationBuilder(ServerApp.class)
                .initializers(context -> {
                    GenericApplicationContext beans = (GenericApplicationContext) context;
                    beans.registerBean(FakeMailer.class, () -> MAILER, bean -> bean.setPrimary(true));
                    beans.registerBean(FakeLlm.class, () -> LLM, bean -> bean.setPrimary(true));
                })
                .run("--spring.main.banner-mode=off");
        jdbc = context.getBean(JdbcTemplate.class);
        port = context.getBean(ChatServer.class).boundPort();
        passwordHash = Passwords.hash(PASSWORD);
    }

    @BeforeEach
    void resetFakes() {
        MAILER.sent.clear();
        MAILER.fail = false;
        LLM.inputs.clear();
        LLM.reply = "ok";
        LLM.fail = false;
    }

    @AfterAll
    static void cleanFixtures() {
        if (context == null) {
            return;
        }
        try {
            jdbc.update("DELETE FROM spam_reports WHERE reporter_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM user_blocks WHERE blocker_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM friendships WHERE user_low_id IN (" + OWN_USERS + ")", PREFIX);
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
    void resetMailsANewPasswordAndRequiresAChangeOnNextLogin() throws Exception {
        User user = user("reset");
        try (TestClient guest = new TestClient(port)) {
            JsonNode result = ok(guest.request("RESET_PASSWORD", Map.of("email", user.email().toUpperCase())));
            assertEquals("Mật khẩu mới đã được gửi qua email.", result.path("message").asText());
        }
        assertEquals(1, MAILER.sent.size());
        Mail mail = MAILER.sent.getFirst();
        assertEquals(user.email(), mail.email());
        assertEquals(user.username(), mail.username());
        assertTrue(mail.password().matches("[A-Za-z0-9]{10}"), mail.password());
        assertTrue(Passwords.matches(mail.password(), hashOf(user)));

        try (TestClient client = new TestClient(port)) {
            assertError(client.request("LOGIN", Map.of("username", user.username(), "password", PASSWORD)),
                    "UNAUTHENTICATED", null);
            JsonNode profile = ok(client.request("LOGIN", Map.of("username", user.username(),
                    "password", mail.password()))).path("profile");
            assertTrue(profile.path("mustChangePassword").asBoolean());
            ok(client.request("CHANGE_PASSWORD", Map.of("currentPassword", mail.password(),
                    "newPassword", "ChangedAgain2026")));
        }
        assertFalse(jdbc.queryForObject("SELECT must_change_password FROM users WHERE user_id = ?",
                Boolean.class, user.id()));
    }

    @Test
    void resetRejectsUnknownOrLockedEmailsAndKeepsThePasswordWhenMailFails() throws Exception {
        User locked = user("reset_locked");
        jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", locked.id());
        User unlucky = user("reset_mail_down");
        try (TestClient guest = new TestClient(port)) {
            assertError(guest.request("RESET_PASSWORD", Map.of("email", "not-an-email")), "VALIDATION", "email");
            assertError(guest.request("RESET_PASSWORD", Map.of("email", PREFIX + "nobody@example.test")),
                    "VALIDATION", "email");
            assertError(guest.request("RESET_PASSWORD", Map.of("email", locked.email())), "VALIDATION", "email");
            assertTrue(MAILER.sent.isEmpty());

            MAILER.fail = true;
            JsonNode failed = guest.request("RESET_PASSWORD", Map.of("email", unlucky.email()));
            assertError(failed, "UNAVAILABLE", null);
            assertEquals("Không gửi được email, thử lại sau", failed.at("/error/message").asText());
            assertEquals(passwordHash, hashOf(unlucky));
            assertFalse(jdbc.queryForObject("SELECT must_change_password FROM users WHERE user_id = ?",
                    Boolean.class, unlucky.id()));
        }
        try (TestClient client = login(unlucky)) {
            assertError(client.request("RESET_PASSWORD", Map.of("email", unlucky.email())), "FORBIDDEN", null);
        }
    }

    @Test
    void rewriteSendsTheDraftWithTheChosenStyleAndRejectsBadInput() throws Exception {
        User a = user("rewrite_a");
        User b = user("rewrite_b");
        User c = user("rewrite_c");
        try (TestClient first = login(a); TestClient third = login(c)) {
            long conversation = open(first, b);
            LLM.reply = "\"Bạn gửi lại tệp giúp mình nhé?\"";
            JsonNode result = ok(first.request("LLM_REWRITE", Map.of("conversationId", conversation,
                    "draft", "gửi lại file nhé", "style", "POLITE")));
            assertEquals("Bạn gửi lại tệp giúp mình nhé?", result.path("text").asText());
            assertEquals("gửi lại file nhé", LLM.inputs.getFirst().input());
            assertTrue(LLM.inputs.getFirst().instruction().contains("lịch sự"));

            assertError(first.request("LLM_REWRITE", Map.of("conversationId", conversation, "draft", "   ",
                    "style", "POLITE")), "VALIDATION", "draft");
            assertError(first.request("LLM_REWRITE", Map.of("conversationId", conversation,
                    "draft", "x".repeat(2001), "style", "POLITE")), "VALIDATION", "draft");
            assertError(first.request("LLM_REWRITE", Map.of("conversationId", conversation, "draft", "hi",
                    "style", "FUNNY")), "VALIDATION", "style");
            assertError(third.request("LLM_REWRITE", Map.of("conversationId", conversation, "draft", "hi",
                    "style", "SHORTER")), "NOT_FOUND", null);
            assertEquals(1, LLM.inputs.size());

            LLM.fail = true;
            assertError(first.request("LLM_REWRITE", Map.of("conversationId", conversation, "draft", "hi",
                    "style", "SPELLING")), "UNAVAILABLE", null);
        }
    }

    @Test
    void suggestUsesTheTenNewestVisibleMessagesOldestFirst() throws Exception {
        User a = user("suggest_a");
        User b = user("suggest_b");
        try (TestClient first = login(a); TestClient second = login(b)) {
            long conversation = open(first, b);
            send(second, conversation, "hidden from A");
            long hidden = latestId(first, conversation);
            ok(first.request("HIDE_MESSAGES", Map.of("conversationId", conversation, "messageIds", List.of(hidden))));
            for (int index = 1; index <= 11; index++) {
                send(index % 2 == 0 ? first : second, conversation, "tin " + index);
            }

            LLM.reply = "1. Mình xem lại ngay.\n- Cảm ơn bạn đã gửi.\n\n\"Bạn gửi bản mới nhất nhé?\"\nThừa ra";
            JsonNode result = ok(first.request("LLM_SUGGEST", Map.of("conversationId", conversation)));
            assertEquals(List.of("Mình xem lại ngay.", "Cảm ơn bạn đã gửi.", "Bạn gửi bản mới nhất nhé?"),
                    texts(result.path("suggestions")));
            List<String> lines = List.of(LLM.inputs.getFirst().input().split("\n"));
            assertEquals(10, lines.size());
            assertEquals("Tôi: tin 2", lines.getFirst());
            assertEquals(b.username() + ": tin 11", lines.getLast());

            LLM.reply = "   ";
            assertError(first.request("LLM_SUGGEST", Map.of("conversationId", conversation)), "UNAVAILABLE", null);
            assertError(first.request("LLM_SUGGEST", Map.of("conversationId", conversation + 1_000_000)),
                    "NOT_FOUND", null);
        }
    }

    @Test
    void reportNeedsAnIncomingMessageAndAllowsOnePendingReportPerDirection() throws Exception {
        User a = user("report_a");
        User b = user("report_b");
        try (TestClient first = login(a); TestClient second = login(b)) {
            long conversation = open(first, b);
            send(first, conversation, "A wrote first");
            assertError(first.request("REPORT_SPAM", Map.of("conversationId", conversation)),
                    "VALIDATION", "conversationId");

            send(second, conversation, "Mua ngay");
            ok(first.request("CLEAR_HISTORY", Map.of("conversationId", conversation)));
            assertError(first.request("REPORT_SPAM", Map.of("conversationId", conversation,
                    "reasons", List.of("FRAUD", "FRAUD"))), "VALIDATION", "reasons");
            assertError(first.request("REPORT_SPAM", Map.of("conversationId", conversation,
                    "reasons", List.of("SCAM"))), "VALIDATION", "reasons");
            assertError(first.request("REPORT_SPAM", Map.of("conversationId", conversation,
                    "blockUser", "yes")), "VALIDATION", "blockUser");

            JsonNode report = ok(first.request("REPORT_SPAM", Map.of("conversationId", conversation,
                    "reasons", List.of("BULK_MESSAGES", "ADVERTISING")))).path("report");
            assertEquals("Quảng cáo, bán hàng; Gửi tin nhắn hàng loạt", report.path("reason").asText());
            assertEquals("PENDING", report.path("status").asText());
            assertEquals(a.id(), report.at("/reporter/userId").asLong());
            assertEquals(b.id(), report.at("/reportedUser/userId").asLong());
            assertNotNull(Instant.parse(report.path("reportedAt").asText()));
            assertTrue(report.path("resolvedAt").isNull());

            assertError(first.request("REPORT_SPAM", Map.of("conversationId", conversation)), "CONFLICT", null);
            JsonNode reverse = ok(second.request("REPORT_SPAM", Map.of("conversationId", conversation))).path("report");
            assertTrue(reverse.path("reason").isNull());
            assertEquals(0, rowCount("SELECT COUNT(*) FROM user_blocks WHERE blocker_id IN (?, ?)", a.id(), b.id()));
        }
    }

    @Test
    void reportWithBlockRemovesTheFriendshipAndPushesTheListChange() throws Exception {
        User a = user("block_a");
        User b = user("block_b");
        jdbc.update("INSERT INTO friendships (user_low_id, user_high_id) VALUES (?, ?)",
                Math.min(a.id(), b.id()), Math.max(a.id(), b.id()));
        try (TestClient first = login(a); TestClient second = login(b)) {
            long conversation = open(first, b);
            send(second, conversation, "spam");
            ok(first.request("REPORT_SPAM", Map.of("conversationId", conversation,
                    "reasons", List.of("HARASSMENT"), "blockUser", true)));
            assertEquals(1, rowCount("SELECT COUNT(*) FROM user_blocks WHERE blocker_id = ? AND blocked_id = ?",
                    a.id(), b.id()));
            assertEquals(0, rowCount("SELECT COUNT(*) FROM friendships WHERE user_low_id = ? AND user_high_id = ?",
                    Math.min(a.id(), b.id()), Math.max(a.id(), b.id())));
            assertPush(first, "FRIEND_LIST_CHANGED", b.id());
            assertPush(second, "FRIEND_LIST_CHANGED", a.id());
            assertError(second.request("SEND_MESSAGE", Map.of("conversationId", conversation,
                    "conversationType", "PRIVATE", "text", "still there?")), "BLOCKED", null);
        }
    }

    private static User user(String suffix) {
        String username = PREFIX + suffix;
        String email = username + "@example.test";
        long id = jdbc.queryForObject("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES (?, ?, ?, ?, 'SELF_REGISTERED') RETURNING user_id
                """, Long.class, username, email, passwordHash, username);
        return new User(id, username, email);
    }

    private static String hashOf(User user) {
        return jdbc.queryForObject("SELECT password_hash FROM users WHERE user_id = ?", String.class, user.id());
    }

    private static int rowCount(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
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

    private static void send(TestClient client, long conversation, String text) throws IOException {
        ok(client.request("SEND_MESSAGE", Map.of("conversationId", conversation,
                "conversationType", "PRIVATE", "text", text)));
    }

    private static long latestId(TestClient client, long conversation) throws IOException {
        return ok(client.request("LOAD_HISTORY", Map.of("conversationId", conversation, "limit", 1)))
                .at("/items/0/messageId").asLong();
    }

    private static void assertPush(TestClient client, String type, long peer) throws IOException {
        JsonNode push;
        do {
            push = client.readWithin(2_000);
        } while (push != null && !type.equals(push.path("type").asText()));
        assertNotNull(push, "Expected " + type);
        assertEquals(peer, push.at("/payload/peerUserId").asLong(), push::toString);
    }

    private static List<String> texts(JsonNode array) {
        return StreamSupport.stream(array.spliterator(), false).map(JsonNode::asText).toList();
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

    private record User(long id, String username, String email) {
    }

    private record Mail(String email, String fullName, String username, String password) {
    }

    private record Prompt(String instruction, String input) {
    }

    static final class FakeMailer implements PasswordMailer {
        final List<Mail> sent = new ArrayList<>();
        volatile boolean fail;

        @Override
        public synchronized void sendNewPassword(String email, String fullName, String username, String password) {
            if (fail) {
                throw new Unavailable("fake SMTP is down", null);
            }
            sent.add(new Mail(email, fullName, username, password));
        }
    }

    static final class FakeLlm implements LlmClient {
        final List<Prompt> inputs = new ArrayList<>();
        volatile String reply;
        volatile boolean fail;

        @Override
        public synchronized String complete(String instruction, String input) {
            if (fail) {
                throw new Unavailable("fake LLM timed out", null);
            }
            inputs.add(new Prompt(instruction, input));
            return reply;
        }
    }
}
