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

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ProfileFlowTest {
    private static final String PREFIX = "prof_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "ProfileOnly2026";
    private static final String NEW_PASSWORD = "ChangedOnly2026";

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static SessionRegistry sessions;
    private static String passwordHash;
    private static int port;

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to an integration config backed by a disposable PostgreSQL database");
        context = new SpringApplicationBuilder(ServerApp.class).run("--spring.main.banner-mode=off");
        jdbc = context.getBean(JdbcTemplate.class);
        sessions = context.getBean(SessionRegistry.class);
        port = context.getBean(ChatServer.class).boundPort();
        passwordHash = Passwords.hash(PASSWORD);
    }

    @AfterAll
    static void cleanFixtures() {
        if (context == null) {
            return;
        }
        try {
            jdbc.update("""
                    DELETE FROM login_history USING users
                    WHERE login_history.user_id = users.user_id AND starts_with(users.username, ?)
                    """, PREFIX);
            jdbc.update("DELETE FROM users WHERE starts_with(username, ?)", PREFIX);
        } finally {
            context.close();
        }
    }

    @Test
    void patchesOnlySuppliedFieldsAndPersistsExplicitNulls() throws Exception {
        User user = user("patch");
        jdbc.update("UPDATE users SET gender = 'legacy label' WHERE user_id = ?", user.id());
        try (TestClient client = login(user, PASSWORD)) {
            JsonNode partial = profile(client, Map.of("fullName", "  Nguyễn Minh  "));
            assertEquals("Nguyễn Minh", partial.path("fullName").asText());
            assertEquals(user.username(), partial.path("username").asText());
            assertEquals("legacy label", partial.path("gender").asText());
            assertEquals("2004-05-12", partial.path("birthDate").asText());
            assertEquals("Cần Thơ", partial.path("address").asText());
            assertTrue(partial.path("mustChangePassword").asBoolean());

            Map<String, Object> clear = new HashMap<>();
            clear.put("address", null);
            clear.put("birthDate", null);
            clear.put("gender", null);
            JsonNode cleared = profile(client, clear);
            for (String field : clear.keySet()) {
                assertTrue(cleared.path(field).isNull(), field);
            }
            JsonNode restoredDate = profile(client, Map.of("birthDate", "2000-02-29"));
            assertEquals("2000-02-29", restoredDate.path("birthDate").asText());
            ok(client.request("LOGOUT", Map.of()));
        }
        try (TestClient reconnected = new TestClient(port)) {
            JsonNode persisted = ok(reconnected.request("LOGIN", credentials(user, PASSWORD))).path("profile");
            assertEquals("Nguyễn Minh", persisted.path("fullName").asText());
            assertEquals("2000-02-29", persisted.path("birthDate").asText());
            assertTrue(persisted.path("address").isNull());
            assertTrue(persisted.path("gender").isNull());
        }
    }

    @Test
    void rejectsFutureBirthDateWithoutWritingOtherFieldsAndAcceptsToday() throws Exception {
        User user = user("birthday");
        try (TestClient client = login(user, PASSWORD)) {
            LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
            assertError(client.request("UPDATE_PROFILE", Map.of(
                    "birthDate", today.plusDays(1).toString(), "fullName", "Rejected edit")),
                    "VALIDATION", "birthDate");
            assertEquals("2004-05-12", storedField(user, "birth_date"));
            assertEquals("Initial name", storedField(user, "full_name"));

            JsonNode updated = profile(client, Map.of("birthDate", today.toString()));
            assertEquals(today.toString(), updated.path("birthDate").asText());
            assertEquals(today.toString(), storedField(user, "birth_date"));
        }
    }

    @Test
    void rejectsInvalidUpdatesAndInactiveOrDisplacedSessions() throws Exception {
        User user = user("auth");
        try (TestClient guest = new TestClient(port); TestClient client = login(user, PASSWORD)) {
            assertError(guest.request("UPDATE_PROFILE", Map.of("fullName", "Guest")), "UNAUTHENTICATED", null);
            assertError(guest.request("CHANGE_PASSWORD", change(PASSWORD, NEW_PASSWORD)), "UNAUTHENTICATED", null);
            assertError(client.request("UPDATE_PROFILE", Map.of()), "VALIDATION", null);
            assertError(client.request("UPDATE_PROFILE", Map.of("username", "renamed")), "VALIDATION", "username");
            assertError(client.request("UPDATE_PROFILE", Map.of("userId", user.id())), "VALIDATION", null);
            assertError(client.request("UPDATE_PROFILE", Map.of("fullName", "  ")), "VALIDATION", "fullName");
            assertError(client.request("UPDATE_PROFILE", Map.of("email", "wrong")), "VALIDATION", "email");
            assertError(client.request("UPDATE_PROFILE", Map.of("birthDate", "2025-02-29")), "VALIDATION", "birthDate");
            assertError(client.request("UPDATE_PROFILE", Map.of("address", 10)), "VALIDATION", "address");
            assertError(client.request("UPDATE_PROFILE", Map.of("gender", "invalid")), "VALIDATION", "gender");
            Map<String, Object> nullEmail = new HashMap<>();
            nullEmail.put("email", null);
            assertError(client.request("UPDATE_PROFILE", nullEmail), "VALIDATION", "email");

            try (TestClient replacement = login(user, PASSWORD)) {
                assertEquals("FORCE_LOGOUT", client.read().path("type").asText());
                assertNull(client.read());
                jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", user.id());
                assertError(replacement.request("UPDATE_PROFILE", Map.of("fullName", "Locked")), "UNAUTHENTICATED", null);
                jdbc.update("UPDATE users SET account_status = 'ACTIVE', deleted_at = clock_timestamp() WHERE user_id = ?",
                        user.id());
                assertError(replacement.request("CHANGE_PASSWORD", change(PASSWORD, NEW_PASSWORD)), "UNAUTHENTICATED", null);
            }
            assertEquals("Initial name", storedField(user, "full_name"));
        }
    }

    @Test
    void mapsConcurrentCaseInsensitiveEmailConflictsToTheEmailField() throws Exception {
        User first = user("first");
        User second = user("second");
        String email = PREFIX + "claim@example.test";
        try (TestClient a = login(first, PASSWORD); TestClient b = login(second, PASSWORD);
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch start = new CountDownLatch(1);
            var claimA = workers.submit(() -> {
                start.await();
                return a.request("UPDATE_PROFILE", Map.of("email", email, "fullName", "Winner A"));
            });
            var claimB = workers.submit(() -> {
                start.await();
                return b.request("UPDATE_PROFILE", Map.of("email", email.toUpperCase(Locale.ROOT),
                        "fullName", "Winner B"));
            });
            start.countDown();
            JsonNode responseA = claimA.get(7, TimeUnit.SECONDS);
            JsonNode responseB = claimB.get(7, TimeUnit.SECONDS);
            boolean aWon = responseA.path("ok").asBoolean();
            assertNotEquals(aWon, responseB.path("ok").asBoolean());
            assertError(aWon ? responseB : responseA, "CONFLICT", "email");
            User loser = aWon ? second : first;
            assertEquals("Initial name", storedField(loser, "full_name"));
            assertEquals(loser.username() + "@example.test", storedField(loser, "email"));
        }
    }

    @Test
    void changesPasswordAndClearsReminderBeforeClosingTheSocket() throws Exception {
        User user = user("password");
        try (TestClient client = login(user, PASSWORD)) {
            assertError(client.request("CHANGE_PASSWORD", change("WrongPass2026", NEW_PASSWORD)),
                    "VALIDATION", "currentPassword");
            assertError(client.request("CHANGE_PASSWORD", change(PASSWORD, PASSWORD)), "VALIDATION", "newPassword");
            assertError(client.request("CHANGE_PASSWORD", change(PASSWORD, "short1")), "VALIDATION", "newPassword");
            assertError(client.request("CHANGE_PASSWORD", change(PASSWORD, "é".repeat(36) + "1")),
                    "VALIDATION", "newPassword");
            assertEquals(passwordHash, storedField(user, "password_hash"));
            assertTrue(profile(client, Map.of("fullName", "Still online")).path("mustChangePassword").asBoolean());

            assertTrue(ok(client.request("CHANGE_PASSWORD", change(PASSWORD, NEW_PASSWORD))).isEmpty());
            assertNull(client.read(), "The success response must be followed by EOF");
            assertNull(sessions.currentSession(user.id()));
            String hash = storedField(user, "password_hash");
            assertTrue(Passwords.matches(NEW_PASSWORD, hash));
            assertFalse(Passwords.matches(PASSWORD, hash));
        }
        try (TestClient relogin = new TestClient(port)) {
            assertError(relogin.request("LOGIN", credentials(user, PASSWORD)), "UNAUTHENTICATED", null);
            JsonNode profile = ok(relogin.request("LOGIN", credentials(user, NEW_PASSWORD))).path("profile");
            assertFalse(profile.path("mustChangePassword").asBoolean());
            assertEquals(user.id(), profile.path("userId").asLong());
        }
    }

    @Test
    void preservesSessionAndHashWhenThePasswordWriteRollsBack() throws Exception {
        User user = user("rollback");
        String constraint = PREFIX + "rollback";
        try (TestClient client = login(user, PASSWORD)) {
            jdbc.execute("ALTER TABLE users ADD CONSTRAINT " + constraint
                    + " CHECK (user_id <> " + user.id() + " OR must_change_password) NOT VALID");
            try {
                assertError(client.request("CHANGE_PASSWORD", change(PASSWORD, NEW_PASSWORD)), "INTERNAL", null);
                assertEquals(passwordHash, storedField(user, "password_hash"));
                assertTrue(profile(client, Map.of("address", "Still connected")).path("mustChangePassword").asBoolean());
            } finally {
                jdbc.execute("ALTER TABLE users DROP CONSTRAINT " + constraint);
            }
        }
    }

    @Test
    void rejectsAnOldPasswordLoginRacingTheChangeAndKeepsTheFreshSession() throws Exception {
        User user = user("race");
        try (TestClient changing = login(user, PASSWORD);
             TestClient oldLogin = new TestClient(port);
             Connection dbLock = context.getBean(DataSource.class).getConnection();
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            dbLock.setAutoCommit(false);
            try {
                try (PreparedStatement lock = dbLock.prepareStatement("SELECT user_id FROM users WHERE user_id = ? FOR UPDATE")) {
                    lock.setLong(1, user.id());
                    lock.executeQuery().close();
                }
                var changingResponse = workers.submit(
                        () -> changing.request("CHANGE_PASSWORD", change(PASSWORD, NEW_PASSWORD)));
                awaitBlockedUserLookup();
                var loginResponse = workers.submit(() -> oldLogin.request("LOGIN", credentials(user, PASSWORD)));
                dbLock.commit();

                ok(changingResponse.get(7, TimeUnit.SECONDS));
                assertError(loginResponse.get(7, TimeUnit.SECONDS), "UNAUTHENTICATED", null);
                try (TestClient fresh = login(user, NEW_PASSWORD)) {
                    assertNull(changing.read());
                    assertEquals("Fresh session", profile(fresh, Map.of("fullName", "Fresh session"))
                            .path("fullName").asText());
                }
            } finally {
                dbLock.rollback();
            }
        }
    }

    private static void awaitBlockedUserLookup() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (
                        SELECT 1 FROM pg_stat_activity
                        WHERE datname = current_database() AND wait_event_type = 'Lock'
                          AND query LIKE 'SELECT * FROM users WHERE user_id = % FOR UPDATE%'
                    )
                    """, Boolean.class))) {
                return;
            }
            Thread.sleep(20);
        }
        fail("Password change did not reach its user row lock");
    }

    private static User user(String suffix) {
        String username = PREFIX + suffix;
        long id = jdbc.queryForObject("""
                INSERT INTO users (username, email, full_name, address, birth_date, gender, password_hash,
                                   registration_source, must_change_password)
                VALUES (?, ?, 'Initial name', 'Cần Thơ', DATE '2004-05-12', 'Nam', ?, 'SELF_REGISTERED', true)
                RETURNING user_id
                """, Long.class, username, username + "@example.test", passwordHash);
        return new User(id, username);
    }

    private static String storedField(User user, String column) {
        return jdbc.queryForObject("SELECT " + column + " FROM users WHERE user_id = ?", String.class, user.id());
    }

    private static TestClient login(User user, String password) throws IOException {
        TestClient client = new TestClient(port);
        try {
            ok(client.request("LOGIN", credentials(user, password)));
            return client;
        } catch (IOException | AssertionError failure) {
            client.close();
            throw failure;
        }
    }

    private static JsonNode profile(TestClient client, Map<String, ?> patch) throws IOException {
        return ok(client.request("UPDATE_PROFILE", patch)).path("profile");
    }

    private static Map<String, String> credentials(User user, String password) {
        return Map.of("username", user.username(), "password", password);
    }

    private static Map<String, String> change(String oldPassword, String newPassword) {
        return Map.of("currentPassword", oldPassword, "newPassword", newPassword);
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
