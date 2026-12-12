package com.chatapp.server;

import com.chatapp.common.security.Passwords;
import com.chatapp.server.net.ChatServer;
import com.chatapp.server.net.SessionRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.SocketTimeoutException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AuthFlowTest {
    private static final String PREFIX = "auth_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "FlowOnly2026";
    private static final String FULL_NAME = "Nguyễn Kiểm Thử";

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static int port;

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to a local integration config backed by a disposable PostgreSQL schema");
        context = new SpringApplicationBuilder(ServerApp.class).run("--spring.main.banner-mode=off");
        jdbc = context.getBean(JdbcTemplate.class);
        port = context.getBean(ChatServer.class).boundPort();
    }

    @AfterAll
    static void clearFixtures() {
        try {
            if (jdbc != null) {
                jdbc.update("""
                        DELETE FROM login_history
                        USING users
                        WHERE login_history.user_id = users.user_id AND starts_with(lower(users.username), ?)
                        """, PREFIX);
                jdbc.update("DELETE FROM users WHERE starts_with(lower(username), ?)", PREFIX);
            }
        } finally {
            if (context != null) {
                context.close();
            }
        }
    }

    @Test
    void registersAndLogsInUsingCanonicalProfileAndLoginSnapshot() throws Exception {
        try (TestClient client = new TestClient(port)) {
            Map<String, Object> registration = registration("profile");
            registration.put("birthDate", "2004-05-12");
            long userId = register(client, registration);
            String storedHash = jdbc.queryForObject("SELECT password_hash FROM users WHERE user_id = ?",
                    String.class, userId);
            assertTrue(Passwords.matches(PASSWORD, storedHash));
            assertNotEquals(PASSWORD, storedHash);
            assertEquals(0, historyCount(userId));
            assertError(client.request("LOGOUT", Map.of()), "UNAUTHENTICATED", null);

            jdbc.update("UPDATE users SET must_change_password = true WHERE user_id = ?", userId);
            String username = registration.get("username").toString();
            JsonNode result = client.request("LOGIN", login(username.toUpperCase(Locale.ROOT), PASSWORD));
            JsonNode profile = profile(result);
            assertEquals(userId, profile.path("userId").asLong());
            assertEquals(username, profile.path("username").asText());
            assertEquals(FULL_NAME, profile.path("fullName").asText());
            assertEquals("2004-05-12", profile.path("birthDate").asText());
            assertTrue(profile.path("address").isNull());
            assertTrue(profile.path("gender").isNull());
            assertTrue(profile.path("mustChangePassword").asBoolean());
            assertEquals(9, profile.size());
            assertDoesNotThrow(() -> Instant.parse(profile.path("createdAt").asText()));

            Map<String, Object> snapshot = jdbc.queryForMap("""
                    SELECT username_snapshot, full_name_snapshot, host(remote_ip) AS address
                    FROM login_history WHERE user_id = ?
                    """, userId);
            assertEquals(username, snapshot.get("username_snapshot"));
            assertEquals(FULL_NAME, snapshot.get("full_name_snapshot"));
            assertEquals("127.0.0.1", snapshot.get("address"));
            assertTrue(client.request("LOGOUT", Map.of()).path("ok").asBoolean());
            assertNull(client.read());
        }
    }

    @Test
    void rejectsInvalidFieldsAndCaseInsensitiveConflictsIncludingDeletedAccounts() throws Exception {
        try (TestClient client = new TestClient(port)) {
            Map<String, Object> candidate = registration("invalid");
            candidate.put("password", "Demo1!" + "é".repeat(34));
            assertError(client.request("REGISTER", candidate), "VALIDATION", "password");
            candidate.put("password", PASSWORD);
            candidate.put("birthDate", "2026-02-29");
            assertError(client.request("REGISTER", candidate), "VALIDATION", "birthDate");
            candidate.put("birthDate", "2099-01-01");
            assertError(client.request("REGISTER", candidate), "VALIDATION", "birthDate");
            candidate.remove("birthDate");
            candidate.put("email", 123);
            assertError(client.request("REGISTER", candidate), "VALIDATION", "email");
            candidate.remove("email");
            assertError(client.request("REGISTER", candidate), "VALIDATION", "email");

            Map<String, Object> existing = registration("reserved");
            long id = register(client, existing);
            jdbc.update("UPDATE users SET deleted_at = CURRENT_TIMESTAMP WHERE user_id = ?", id);
            candidate.put("username", existing.get("username").toString().toUpperCase(Locale.ROOT));
            candidate.put("email", PREFIX + "fresh@example.test");
            assertError(client.request("REGISTER", candidate), "CONFLICT", "username");
            candidate.put("username", PREFIX + "fresh");
            candidate.put("email", existing.get("email").toString().toUpperCase(Locale.ROOT));
            assertError(client.request("REGISTER", candidate), "CONFLICT", "email");
        }
    }

    @Test
    void concurrentRegistrationsKeepOneCaseInsensitiveUsername() throws Exception {
        Map<String, Object> firstInput = registration("unique");
        Map<String, Object> secondInput = registration("other");
        secondInput.put("username", firstInput.get("username").toString().toUpperCase(Locale.ROOT));
        try (TestClient first = new TestClient(port); TestClient second = new TestClient(port);
             var workers = Executors.newFixedThreadPool(2)) {
            CountDownLatch start = new CountDownLatch(1);
            var one = workers.submit(() -> {
                start.await();
                return first.request("REGISTER", firstInput);
            });
            var two = workers.submit(() -> {
                start.await();
                return second.request("REGISTER", secondInput);
            });
            start.countDown();
            JsonNode firstResult = one.get(6, TimeUnit.SECONDS);
            JsonNode secondResult = two.get(6, TimeUnit.SECONDS);
            boolean firstWon = firstResult.path("ok").asBoolean();
            profile(firstWon ? firstResult : secondResult);
            assertError(firstWon ? secondResult : firstResult, "CONFLICT", "username");
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE lower(username) = ?",
                    Integer.class, firstInput.get("username")));
        }
    }

    @Test
    void rejectsWrongPasswordLockedDeletedAndAdminAccountsWithoutRecordingSuccess() throws Exception {
        try (TestClient client = new TestClient(port)) {
            long locked = register(client, registration("locked"));
            long deleted = register(client, registration("deleted"));
            long admin = register(client, registration("admin"));
            jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", locked);
            jdbc.update("UPDATE users SET deleted_at = CURRENT_TIMESTAMP WHERE user_id = ?", deleted);
            jdbc.update("""
                    UPDATE users SET system_role = 'ADMIN', registration_source = 'INTERNAL' WHERE user_id = ?
                    """, admin);

            assertError(client.request("LOGIN", login(PREFIX + "locked", "wrong")), "UNAUTHENTICATED", null);
            assertError(client.request("LOGIN", login(PREFIX + "locked", PASSWORD)), "LOCKED", null);
            assertError(client.request("LOGIN", login(PREFIX + "deleted", PASSWORD)), "UNAUTHENTICATED", null);
            assertError(client.request("LOGIN", login(PREFIX + "admin", PASSWORD)), "FORBIDDEN", null);
            assertEquals(0, historyCount(locked));
            assertEquals(0, historyCount(deleted));
            assertEquals(0, historyCount(admin));
        }
    }

    @Test
    void replacesTheOldSocketAndKeepsTheNewSessionThroughOldSocketCleanup() throws Exception {
        try (TestClient first = new TestClient(port); TestClient second = new TestClient(port)) {
            long id = register(first, registration("replace"));
            Map<String, String> credentials = login(PREFIX + "replace", PASSWORD);
            profile(first.request("LOGIN", credentials));
            profile(second.request("LOGIN", credentials));

            assertReplacement(first);
            assertTrue(second.request("LOGOUT", Map.of()).path("ok").asBoolean());
            assertNull(second.read());
            assertEquals(2, historyCount(id));
        }
    }

    @Test
    void concurrentLoginsLeaveOneOwnerAndDisconnectReleasesIt() throws Exception {
        long id;
        try (TestClient first = new TestClient(port); TestClient second = new TestClient(port);
             var workers = Executors.newFixedThreadPool(2)) {
            id = register(first, registration("race"));
            Map<String, String> credentials = login(PREFIX + "race", PASSWORD);
            CountDownLatch start = new CountDownLatch(1);
            var firstLogin = workers.submit(() -> {
                start.await();
                return first.request("LOGIN", credentials);
            });
            var secondLogin = workers.submit(() -> {
                start.await();
                return second.request("LOGIN", credentials);
            });
            start.countDown();
            profile(firstLogin.get(6, TimeUnit.SECONDS));
            profile(secondLogin.get(6, TimeUnit.SECONDS));

            TestClient displaced = first;
            JsonNode notification;
            try {
                notification = first.readWithin(350);
            } catch (SocketTimeoutException activeSocket) {
                displaced = second;
                notification = second.read();
            }
            assertReplacement(displaced, notification);
            assertNotNull(context.getBean(SessionRegistry.class).currentSession(id));
            assertEquals(2, historyCount(id));
        }

        SessionRegistry registry = context.getBean(SessionRegistry.class);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (registry.currentSession(id) != null && System.nanoTime() < deadline) {
            Thread.sleep(10);
        }
        assertNull(registry.currentSession(id));
    }

    private static Map<String, Object> registration(String suffix) {
        return new HashMap<>(Map.of("username", PREFIX + suffix, "fullName", FULL_NAME,
                "email", PREFIX + suffix + "@example.test", "password", PASSWORD));
    }

    private static Map<String, String> login(String username, String password) {
        return Map.of("username", username, "password", password);
    }

    private static long register(TestClient client, Map<String, Object> registration) throws Exception {
        return profile(client.request("REGISTER", registration)).path("userId").asLong();
    }

    private static JsonNode profile(JsonNode response) {
        assertTrue(response.path("ok").asBoolean(), response::toString);
        JsonNode profile = response.at("/payload/profile");
        assertTrue(profile.path("userId").asLong() > 0, response::toString);
        return profile;
    }

    private static void assertError(JsonNode response, String code, String field) {
        assertFalse(response.path("ok").asBoolean(), response::toString);
        assertEquals(code, response.at("/error/code").asText(), response::toString);
        if (field != null) {
            assertEquals(field, response.at("/error/field").asText(), response::toString);
        }
    }

    private static void assertReplacement(TestClient client) throws Exception {
        assertReplacement(client, client.read());
    }

    private static void assertReplacement(TestClient client, JsonNode notification) throws Exception {
        assertNotNull(notification);
        assertEquals("FORCE_LOGOUT", notification.path("type").asText());
        assertEquals("REPLACED", notification.at("/payload/reason").asText());
        assertFalse(notification.has("reqId"));
        assertNull(client.read());
    }

    private static int historyCount(long userId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM login_history WHERE user_id = ?", Integer.class, userId);
    }
}
