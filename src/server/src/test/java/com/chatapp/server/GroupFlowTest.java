package com.chatapp.server;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.dto.GroupDto.Grant;
import javax.crypto.SecretKey;
import java.security.KeyPair;
import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.security.Passwords;
import com.chatapp.server.handler.AdminKickHandler;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ChatServer;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.GroupKeyRepository;
import com.chatapp.server.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class GroupFlowTest {
    private static final String PREFIX = "grp_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String TOKEN = UUID.randomUUID().toString();
    private static final String PASSWORD = "ChatFlow2026";
    private static final String OWN_USERS = "SELECT user_id FROM users WHERE starts_with(username, ?)";
    private static final String OWN_CHATS =
            "SELECT conversation_id FROM conversations WHERE created_by_user_id IN (" + OWN_USERS + ")";

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static int port;
    private static String passwordHash;

    // Inject after the INSERT to exercise real transaction rollback without altering the schema.
    @Primary
    static class FailingKeys extends GroupKeyRepository {
        private static volatile long failGroup;
        private static volatile long failActivation;

        @Override
        public java.time.Instant activate(long group, long epoch) {
            if (group == failActivation) {
                throw new IllegalStateException("Simulated activation failure");
            }
            return super.activate(group, epoch);
        }

        FailingKeys(JdbcTemplate jdbc) {
            super(jdbc);
        }

        @Override
        public void startPending(long group, OffsetDateTime time) {
            super.startPending(group, time);
            if (group == failGroup) {
                throw new IllegalStateException("Simulated epoch failure");
            }
        }
    }

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to an integration config backed by a disposable PostgreSQL database");
        context = new SpringApplicationBuilder(ServerApp.class, FailingKeys.class).run("--spring.main.banner-mode=off", "--admin.token=" + TOKEN);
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
            for (String table : new String[]{"messages", "group_key_grants", "group_key_epochs",
                    "membership_periods", "conversation_members", "conversations"}) {
                jdbc.update("DELETE FROM " + table + inOwnChat, PREFIX);
            }
            jdbc.update("DELETE FROM e2ee_devices WHERE user_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM friendships WHERE user_low_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM user_blocks WHERE blocker_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM login_history WHERE user_id IN (" + OWN_USERS + ")", PREFIX);
            jdbc.update("DELETE FROM users WHERE starts_with(username, ?)", PREFIX);
        } finally {
            context.close();
        }
    }

    @Test
    void createsOnlyWithEligibleDistinctInviteesAndRollsBackFailedEpoch() throws Exception {
        User a = user("create_a"), b = user("create_b"), c = user("create_c"), d = user("create_d");
        try (TestClient client = login(a); TestClient guest = new TestClient(port)) {
            assertError(guest.request("GROUP_CREATE", create(b, c)), "UNAUTHENTICATED");
            for (var ids : List.of(List.of(), List.of(a.id()), List.of(b.id(), b.id()), List.of(a.id(), b.id()))) {
                assertError(client.request("GROUP_CREATE", Map.of("groupName", "G", "memberUserIds", ids)), "VALIDATION");
            }
            for (String name : List.of(" ", "x".repeat(51))) {
                assertError(client.request("GROUP_CREATE", Map.of("groupName", name,
                        "memberUserIds", List.of(b.id(), c.id()))), "VALIDATION");
            }
            jdbc.update("INSERT INTO user_blocks (blocker_id, blocked_id) VALUES (?, ?)", d.id(), a.id());
            assertError(client.request("GROUP_CREATE", create(b, d)), "BLOCKED");
            jdbc.update("UPDATE users SET account_status='LOCKED' WHERE user_id=?", d.id());
            assertError(client.request("GROUP_CREATE", create(b, d)), "NOT_FOUND");
            jdbc.update("UPDATE users SET deleted_at=clock_timestamp() WHERE user_id=?", d.id());
            assertError(client.request("GROUP_CREATE", create(b, d)), "NOT_FOUND");
            assertError(client.request("GROUP_CREATE", create(b, new User(Long.MAX_VALUE, "missing"))), "NOT_FOUND");
            assertEquals(0, count("SELECT count(*) FROM conversations WHERE created_by_user_id=?", a.id()));
            var summary = ok(client.request("GROUP_CREATE", create(b, c))).path("group");
            assertEquals("Đồ án", summary.path("groupName").asText());
            assertEquals("ADMIN", summary.path("myGroupRole").asText());
            assertEquals(3, summary.path("memberCount").asInt());
            assertEquals("PENDING", summary.path("epochStatus").asText());
            assertFalse(summary.path("canSend").asBoolean(true));
            long group = summary.path("conversationId").asLong();
            assertEquals(3, count("SELECT count(*) FROM membership_periods WHERE conversation_id=?", group));
            assertEquals(0, count("SELECT count(*) FROM group_key_grants WHERE conversation_id=?", group));
            assertError(client.request("SEND_MESSAGE", Map.of("conversationId", group,
                    "conversationType", "GROUP", "text", "plain")), "VALIDATION");
            assertError(client.request("SEND_MESSAGE", Map.of("conversationId", group,
                    "conversationType", "GROUP", "epochId", pending(group), "ciphertext", "AQ==")), "VALIDATION");

            long old = pending(group);
            FailingKeys.failGroup = group;
            try {
                assertError(client.request("GROUP_REMOVE_MEMBER", target(group, b)), "INTERNAL");
                assertEquals(3, roster(client, group).size());
                assertEquals(old, pending(group));
                assertError(client.request("UPLOAD_PUBLIC_KEY", upload()), "INTERNAL");
                assertEquals(0, count("SELECT count(*) FROM e2ee_devices WHERE user_id=?", a.id()));
                assertEquals(old, pending(group));
            } finally {
                FailingKeys.failGroup = 0;
            }
        }
    }

    @Test
    void singleInviteeGroupCoexistsWithPrivateChatAndCanGrow() throws Exception {
        User a = user("pair_a"), b = user("pair_b"), c = user("pair_c");
        try (TestClient creator = login(a); TestClient member = login(b)) {
            long privateId = conversationId(creator, b);
            var group = ok(creator.request("GROUP_CREATE", Map.of(
                    "groupName", "Java", "memberUserIds", List.of(b.id())))).path("group");
            long id = group.path("conversationId").asLong();
            assertNotEquals(privateId, id);
            assertEquals("GROUP", group.path("conversationType").asText());
            assertEquals(2, group.path("memberCount").asInt());
            assertEquals("ADMIN", group.path("myGroupRole").asText());
            assertEquals("MEMBER", summary(member, id).path("myGroupRole").asText());
            assertEquals("PENDING", group.path("epochStatus").asText());
            assertFalse(group.path("canSend").asBoolean(true));
            long epoch = pending(id);

            ok(member.request("GROUP_ADD_MEMBER", Map.of("conversationId", id, "memberUserIds", List.of(c.id()))));
            assertEquals(3, roster(creator, id).size());
            assertNotEquals(epoch, pending(id));
            assertEquals(privateId, conversationId(creator, b));
        }
    }

    @Test
    void serializesCompetingAddsAndEnforcesRoleChanges() throws Exception {
        User a = user("role_a"), b = user("role_b"), c = user("role_c"), d = user("role_d");
        try (TestClient first = login(a); TestClient second = login(b); TestClient outsider = login(d);
             var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            long g = createGroup(first, b, c);
            long original = pending(g);
            var rename = Map.of("conversationId", g, "groupName", "x".repeat(50));
            assertError(second.request("GROUP_RENAME", rename), "FORBIDDEN");
            assertError(outsider.request("GET_GROUP_MEMBERS", id(g)), "NOT_FOUND");
            assertError(outsider.request("GROUP_RENAME", rename), "NOT_FOUND");
            ok(first.request("GROUP_RENAME", rename));
            assertEquals("x".repeat(50), summary(second, g).path("groupName").asText());
            assertError(second.request("GROUP_SET_ADMIN", role(g, b, "ADMIN")), "FORBIDDEN");
            assertError(first.request("GROUP_SET_ADMIN", role(g, a, "MEMBER")), "CONFLICT");
            assertError(first.request("GROUP_SET_ADMIN", role(g, b, "OWNER")), "VALIDATION");
            assertError(first.request("GROUP_REMOVE_MEMBER", target(g, a)), "VALIDATION");
            assertError(second.request("GROUP_REMOVE_MEMBER", target(g, c)), "FORBIDDEN");
            assertEquals(original, pending(g));
            var add = Map.of("conversationId", g, "memberUserIds", List.of(d.id()));
            var badBatch = Map.of("conversationId", g, "memberUserIds", List.of(d.id(), c.id()));
            assertError(second.request("GROUP_ADD_MEMBER", badBatch), "CONFLICT");
            User blocked = user("blocked");
            jdbc.update("INSERT INTO user_blocks (blocker_id, blocked_id) VALUES (?, ?)", b.id(), blocked.id());
            var blockedBatch = Map.of("conversationId", g, "memberUserIds", List.of(d.id(), blocked.id()));
            assertError(second.request("GROUP_ADD_MEMBER", blockedBatch), "BLOCKED");
            assertEquals(original, pending(g));
            assertEquals(3, roster(first, g).size());
            var r1 = workers.submit(() -> first.request("GROUP_ADD_MEMBER", add));
            var r2 = workers.submit(() -> second.request("GROUP_ADD_MEMBER", add));
            var results = List.of(r1.get(6, TimeUnit.SECONDS), r2.get(6, TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter(r -> r.path("ok").asBoolean()).count());
            assertError(results.stream().filter(r -> !r.path("ok").asBoolean()).findFirst().orElseThrow(), "CONFLICT");
            assertEquals(4, roster(outsider, g).size());
            assertEquals(2, count("SELECT count(*) FROM group_key_epochs WHERE conversation_id=?", g));
            long afterAdd = pending(g);
            assertEquals("ADMIN", ok(first.request("GROUP_SET_ADMIN", role(g, b, "ADMIN")))
                    .at("/member/groupRole").asText());
            assertEquals(afterAdd, pending(g));
            ok(second.request("GROUP_REMOVE_MEMBER", target(g, d)));
            assertError(outsider.request("GET_GROUP_MEMBERS", id(g)), "NOT_FOUND");
            assertTrue(ok(outsider.request("GET_CONVERSATIONS", Map.of())).path("items").isEmpty());
            assertNotEquals(afterAdd, pending(g));
            ok(second.request("GROUP_ADD_MEMBER", add));
            assertEquals(2, count("SELECT count(*) FROM membership_periods WHERE conversation_id=? AND user_id=?", g, d.id()));
            assertEquals(1, count("SELECT count(*) FROM conversation_members WHERE conversation_id=? AND user_id=?", g, d.id()));
            long beforeDemotion = pending(g);
            var left = workers.submit(() -> first.request("GROUP_SET_ADMIN", role(g, a, "MEMBER")));
            var right = workers.submit(() -> second.request("GROUP_SET_ADMIN", role(g, b, "MEMBER")));
            var demotions = List.of(left.get(6, TimeUnit.SECONDS), right.get(6, TimeUnit.SECONDS));
            assertEquals(1, demotions.stream().filter(r -> r.path("ok").asBoolean()).count());
            assertError(demotions.stream().filter(r -> !r.path("ok").asBoolean()).findFirst().orElseThrow(), "CONFLICT");
            assertEquals(1, count("SELECT count(*) FROM membership_periods WHERE conversation_id=? "
                    + "AND left_at IS NULL AND group_role='ADMIN'", g));
            assertEquals(beforeDemotion, pending(g));
        }
    }

    @Test
    void tiedEmptyGroupsPageByDescendingId() throws Exception {
        User a = user("page_a"), b = user("page_b"), c = user("page_c");
        try (TestClient client = login(a)) {
            long first = createGroup(client, b, c);
            long last = createGroup(client, b, c);
            jdbc.update("UPDATE conversations SET created_at=(SELECT created_at FROM conversations "
                    + "WHERE conversation_id=?) WHERE conversation_id=?", first, last);
            assertEquals(last, ok(client.request("GET_CONVERSATIONS", Map.of("pageSize", 1)))
                    .at("/items/0/conversationId").asLong());
            assertEquals(first, ok(client.request("GET_CONVERSATIONS", Map.of("pageSize", 1, "page", 2)))
                    .at("/items/0/conversationId").asLong());
        }
    }

    @Test
    void scopesHistoryToDevicePeriodAndVisibleCursors() throws Exception {
        User a = user("key_a"), b = user("key_b"), c = user("key_c");
        var installation = upload();
        try (TestClient sender = login(a); TestClient reader = login(b); TestClient third = login(c)) {
            ok(sender.request("UPLOAD_PUBLIC_KEY", upload()));
            long g = createGroup(sender, b, c);
            long before = pending(g);
            var registered = ok(reader.request("UPLOAD_PUBLIC_KEY", installation));
            assertNotEquals(before, pending(g));
            long epoch = pending(g);
            assertEquals(registered, ok(reader.request("UPLOAD_PUBLIC_KEY", installation)));
            assertEquals(epoch, pending(g));
            var mismatch = new java.util.HashMap<>(upload());
            mismatch.put("deviceUid", installation.get("deviceUid"));
            assertError(reader.request("UPLOAD_PUBLIC_KEY", mismatch), "CONFLICT");
            mismatch.putAll(installation);
            mismatch.put("keyFormatVersion", 2);
            assertError(reader.request("UPLOAD_PUBLIC_KEY", mismatch), "CONFLICT");
            assertError(reader.request("UPLOAD_PUBLIC_KEY", Map.of("deviceUid", UUID.randomUUID(),
                    "publicKey", "AQID", "keyFormatVersion", 1)), "VALIDATION");
            seedEncrypted(g, a);
            long first = count("SELECT min(message_id) FROM messages WHERE conversation_id=?", g);
            long last = count("SELECT max(message_id) FROM messages WHERE conversation_id=?", g);
            JsonNode page = ok(reader.request("LOAD_HISTORY", Map.of("conversationId", g, "limit", 1)));
            assertEquals(last, page.at("/items/0/messageId").asLong());
            assertFalse(page.at("/items/0").has("text"));
            assertTrue(page.at("/items/0/ciphertext").isTextual());
            assertEquals(2, page.path("unreadCount").asLong());
            assertEquals(last, page.path("nextBeforeMessageId").asLong());
            assertEquals(first, ok(reader.request("LOAD_HISTORY", Map.of("conversationId", g,
                    "beforeMessageId", last))).at("/items/0/messageId").asLong());
            assertEquals(last, ok(reader.request("LOAD_HISTORY", Map.of("conversationId", g,
                    "afterMessageId", first))).at("/items/0/messageId").asLong());
            assertTrue(summary(third, g).path("lastMessageId").isNull());
            assertError(third.request("LOAD_HISTORY", Map.of("conversationId", g, "beforeMessageId", last)), "NOT_FOUND");
            long priv = conversationId(reader, c);
            var list = ok(reader.request("GET_CONVERSATIONS", Map.of("pageSize", 1)));
            assertEquals(2, list.path("totalItems").asLong());
            assertEquals(priv, list.at("/items/0/conversationId").asLong());
            assertEquals(g, ok(reader.request("GET_CONVERSATIONS", Map.of("pageSize", 1, "page", 2)))
                    .at("/items/0/conversationId").asLong());
            assertEquals(1, ok(reader.request("GET_CONVERSATIONS", Map.of("conversationType", "GROUP")))
                    .path("totalItems").asLong());
            jdbc.update("UPDATE conversation_members SET last_read_message_id=? WHERE conversation_id=? AND user_id=?",
                    first, g, b.id());
            ok(sender.request("GROUP_REMOVE_MEMBER", target(g, b)));
            assertError(sender.request("SEND_MESSAGE", Map.of("conversationId", g, "conversationType", "GROUP",
                    "epochId", epoch, "payloadVersion", 1, "ciphertext", "AQ==")), "VALIDATION");
            assertEquals(2, ok(reader.request("LOAD_HISTORY", id(g))).path("items").size());
            seedEncrypted(g, a);
            ok(sender.request("GROUP_ADD_MEMBER", Map.of("conversationId", g, "memberUserIds", List.of(b.id()))));
            assertEquals(2, ok(reader.request("LOAD_HISTORY", id(g))).path("items").size());
            assertEquals(1, summary(reader, g).path("unreadCount").asLong());
            assertEquals(first, count("SELECT last_read_message_id FROM conversation_members "
                    + "WHERE conversation_id=? AND user_id=?", g, b.id()));
            ok(reader.request("UPLOAD_PUBLIC_KEY", upload()));
            assertEquals(0, ok(reader.request("LOAD_HISTORY", id(g))).path("items").size());
            assertEquals(1, count("SELECT count(*) FROM e2ee_devices WHERE user_id=? AND revoked_at IS NULL", b.id()));
            assertEquals(0, count("SELECT count(*) FROM group_key_grants WHERE key_epoch_id=?", pending(g)));
        }
    }

    // Historical v1 fixtures remain visible to the correct device even though new writes require v2.
    private static void seedEncrypted(long g, User sender) {
        long epoch = pending(g);
        jdbc.update("""
                INSERT INTO group_key_grants (key_epoch_id, device_id, conversation_id, user_id, period_id, wrapped_key)
                SELECT ?, d.device_id, p.conversation_id, p.user_id, p.period_id, decode('aabb','hex')
                FROM membership_periods p JOIN e2ee_devices d USING (user_id)
                WHERE p.conversation_id=? AND p.left_at IS NULL AND d.revoked_at IS NULL
                """, epoch, g);
        jdbc.update("UPDATE group_key_epochs SET activated_at=clock_timestamp(), epoch_status='ACTIVE' WHERE key_epoch_id=?", epoch);
        jdbc.update("""
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id,
                                      ciphertext, payload_version, key_epoch_id, sender_device_id)
                SELECT conversation_id, 'GROUP', user_id, period_id, decode('ccdd','hex'), 1, key_epoch_id, device_id
                FROM group_key_grants CROSS JOIN generate_series(1,2)
                WHERE key_epoch_id=? AND user_id=?
                """, epoch, sender.id());
    }

    @Test
    void kickFailsClosedWhenAccountStatusCannotBeVerified() {
        var unavailable = new UserRepository(null) {
            @Override
            public Optional<UserAccount> findById(long userId) {
                throw new DataAccessResourceFailureException("Database unavailable");
            }
        };
        var request = new Request("ADMIN_KICK", 1, JsonNodeFactory.instance.objectNode()
                .put("adminToken", TOKEN).put("userId", 1));
        var registry = context.getBean(SessionRegistry.class);
        assertEquals(ErrorCode.UNAVAILABLE, new AdminKickHandler(registry, unavailable, TOKEN)
                .handle(null, request).error().code());
        assertEquals(ErrorCode.FORBIDDEN, new AdminKickHandler(registry, unavailable, "")
                .handle(null, request).error().code());
    }

    @Test
    void kickChecksCommittedStatusAndPreservesANewSession() throws Exception {
        User a = user("kick");
        var kick = Map.of("adminToken", TOKEN, "userId", a.id());
        try (TestClient admin = new TestClient(port); TestClient client = login(a)) {
            assertError(admin.request("ADMIN_KICK", Map.of("adminToken", "", "userId", a.id())), "FORBIDDEN");
            assertError(admin.request("ADMIN_KICK", Map.of("adminToken", "bad", "userId", a.id())), "FORBIDDEN");
            assertError(admin.request("ADMIN_KICK", Map.of("adminToken", TOKEN, "userId", Long.MAX_VALUE)), "NOT_FOUND");
            assertError(admin.request("ADMIN_KICK", kick), "CONFLICT");
            jdbc.update("UPDATE users SET account_status='LOCKED' WHERE user_id=?", a.id());
            ok(admin.request("ADMIN_KICK", kick));
            assertEquals("LOCKED", client.read().at("/payload/reason").asText());
            assertNull(client.read());
            ok(admin.request("ADMIN_KICK", kick));
            jdbc.update("UPDATE users SET account_status='ACTIVE' WHERE user_id=?", a.id());
            try (TestClient fresh = login(a)) {
                assertError(admin.request("ADMIN_KICK", kick), "CONFLICT");
                ok(fresh.request("GET_CONVERSATIONS", Map.of()));
                jdbc.update("UPDATE users SET deleted_at=clock_timestamp() WHERE user_id=?", a.id());
                ok(admin.request("ADMIN_KICK", kick));
                assertEquals("DELETED", fresh.read().at("/payload/reason").asText());
            }
        }
    }

    private static Map<String, Object> upload() {
        return Map.of("deviceUid", UUID.randomUUID(), "keyFormatVersion", 1,
                "publicKey", CryptoUtil.encodePublicKey(CryptoUtil.generateDeviceKeyPair().getPublic()));
    }

    private static long pending(long g) {
        return jdbc.queryForObject("""
                SELECT key_epoch_id FROM group_key_epochs WHERE conversation_id=? AND epoch_status='PENDING'
                """, Long.class, g);
    }

    private static Map<String, Long> id(long g) {
        return Map.of("conversationId", g);
    }

    private static Map<String, Object> role(long g, User user, String role) {
        return Map.of("conversationId", g, "userId", user.id(), "groupRole", role);
    }

    private static Map<String, Long> target(long g, User user) {
        return Map.of("conversationId", g, "userId", user.id());
    }

    private static Map<String, Object> create(User b, User c) {
        return Map.of("groupName", " Đồ án ", "memberUserIds", List.of(b.id(), c.id()));
    }

    private static long createGroup(TestClient client, User b, User c) throws IOException {
        return ok(client.request("GROUP_CREATE", create(b, c))).at("/group/conversationId").asLong();
    }

    private static JsonNode roster(TestClient client, long g) throws IOException {
        return ok(client.request("GET_GROUP_MEMBERS", id(g))).path("items");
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

    private static long count(String sql, Object... parameters) {
        return jdbc.queryForObject(sql, Long.class, parameters);
    }

    private record User(long id, String username) {
    }

    @Test
    void atomicIssuanceOfflineHistoryAndCutover() throws Exception {
        User a = user("e_a"), b = user("e_b"), c = user("e_c"), d = user("e_d");
        var aKey = CryptoUtil.generateDeviceKeyPair();
        var bKey = CryptoUtil.generateDeviceKeyPair();
        var cKey = CryptoUtil.generateDeviceKeyPair();
        var cLogin = registration(cKey);
        try (TestClient alice = login(a); TestClient bob = login(b); TestClient outside = login(d);
             var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            long group = createGroup(alice, b, c);
            assertError(outside.request("GET_MEMBER_KEYS", id(group)), "NOT_FOUND");
            assertError(alice.request("GET_MEMBER_KEYS", id(group)), "NOT_FOUND");
            long device = ok(alice.request("UPLOAD_PUBLIC_KEY", registration(aKey))).path("deviceId").asLong();
            long bDevice = ok(bob.request("UPLOAD_PUBLIC_KEY", registration(bKey))).path("deviceId").asLong();
            try (TestClient third = login(c)) {
                ok(third.request("UPLOAD_PUBLIC_KEY", cLogin));
                ok(third.request("LOGOUT", Map.of()));
            }
            var directory = ok(alice.request("GET_MEMBER_KEYS", id(group)));
            long epoch = directory.path("epochId").asLong();
            long period = summary(alice, group).path("myPeriodId").asLong();
            assertEquals(3, directory.path("recipients").size());
            assertEquals(epoch, summary(bob, group).path("epochId").asLong());
            var lookup = Map.of("conversationId", group, "epochId", epoch);
            var ctx = new CryptoUtil.Context(group, epoch, a.id(), device, period);
            var firstKey = CryptoUtil.generateGroupKey();
            var first = wrap(group, directory, firstKey);
            var second = wrap(group, directory, CryptoUtil.generateGroupKey());
            var firstBatch = batch(group, epoch, first);
            var secondBatch = batch(group, epoch, second);
            var early = encrypted(ctx, firstKey, "early");
            assertError(alice.request("SEND_MESSAGE", early), "CONFLICT");
            assertError(outside.request("UPLOAD_KEY_GRANTS", firstBatch), "NOT_FOUND");
            assertError(alice.request("UPLOAD_KEY_GRANTS", batch(group, epoch, first.subList(1, 3))), "CONFLICT");
            assertError(alice.request("UPLOAD_KEY_GRANTS", batch(group, epoch,
                    List.of(first.getFirst(), first.getFirst(), first.getLast()))), "VALIDATION");
            var extra = new java.util.ArrayList<>(first);
            extra.add(new Grant(Long.MAX_VALUE, period, new byte[256], 2));
            assertError(alice.request("UPLOAD_KEY_GRANTS", batch(group, epoch, extra)), "CONFLICT");
            assertError(alice.request("UPLOAD_KEY_GRANTS", batch(group, epoch + 1, first)), "CONFLICT");
            for (Grant invalid : List.of(new Grant(device, period, new byte[256], 1),
                    new Grant(device, period, new byte[255], 2))) {
                assertError(alice.request("UPLOAD_KEY_GRANTS", batch(group, epoch, List.of(invalid))), "VALIDATION");
            }
            FailingKeys.failActivation = group;
            try {
                assertError(alice.request("UPLOAD_KEY_GRANTS", firstBatch), "INTERNAL");
                assertEquals(0, count("SELECT count(*) FROM group_key_grants WHERE key_epoch_id=?", epoch));
                assertEquals(epoch, pending(group));
            } finally {
                FailingKeys.failActivation = 0;
            }
            var one = pool.submit(() -> alice.request("UPLOAD_KEY_GRANTS", firstBatch));
            var two = pool.submit(() -> bob.request("UPLOAD_KEY_GRANTS", secondBatch));
            JsonNode r1 = one.get(8, TimeUnit.SECONDS), r2 = two.get(8, TimeUnit.SECONDS);
            boolean won = r1.path("ok").asBoolean();
            var accepted = ok(won ? r1 : r2);
            assertError(won ? r2 : r1, "CONFLICT");
            assertEquals(accepted, ok(alice.request("UPLOAD_KEY_GRANTS", won ? firstBatch : secondBatch)));
            assertEquals(3, count("SELECT count(*) FROM group_key_grants WHERE key_epoch_id=?", epoch));
            assertTrue(summary(alice, group).path("canSend").asBoolean());
            assertError(alice.request("GET_MEMBER_KEYS", id(group)), "CONFLICT");
            assertError(outside.request("GET_KEY_GRANTS", lookup), "NOT_FOUND");
            var key = fetch(alice, group, epoch, a, aKey);
            assertEquals(key, fetch(bob, group, epoch, b, bKey));
            var body = encrypted(ctx, key, "Tin nhóm thử 🐳");
            for (String bad : List.of("not-base64", "AQ==", "A".repeat(8040))) {
                var invalid = new java.util.HashMap<>(body);
                invalid.put("ciphertext", bad);
                assertError(alice.request("SEND_MESSAGE", invalid), "VALIDATION");
            }
            for (String field : List.of("payloadVersion", "epochId", "senderDeviceId", "senderPeriodId")) {
                var invalid = new java.util.HashMap<>(body);
                invalid.put(field, field.equals("payloadVersion") ? 1 : 0);
                assertError(alice.request("SEND_MESSAGE", invalid), "VALIDATION");
            }
            var mixed = new java.util.HashMap<>(body);
            mixed.put("text", "no plaintext");
            assertError(alice.request("SEND_MESSAGE", mixed), "VALIDATION");
            assertError(bob.request("SEND_MESSAGE", body), "FORBIDDEN");
            var forged = new java.util.HashMap<>(body);
            forged.put("senderPeriodId", Long.MAX_VALUE);
            assertError(alice.request("SEND_MESSAGE", forged), "FORBIDDEN");
            var receipt = ok(alice.request("SEND_MESSAGE", body)).path("message");
            assertFalse(receipt.has("text"));
            JsonNode push = bob.read();
            while (push.path("type").asText().equals("GROUP_KEY_ROTATED")) {
                push = bob.read();
            }
            assertEquals(receipt, push.at("/payload/message"));
            assertEquals("Tin nhóm thử 🐳", CryptoUtil.decrypt(receipt.path("ciphertext").binaryValue(), key, ctx));
            assertEquals(1, count("SELECT count(*) FROM messages WHERE conversation_id=? AND text_content IS NULL "
                    + "AND ciphertext=?", group, receipt.path("ciphertext").binaryValue()));
            assertEquals(1, summary(bob, group).path("unreadCount").asInt());
            var read = Map.of("conversationId", group, "messageId", receipt.path("messageId").asLong());
            assertEquals(0, ok(bob.request("MARK_READ", read)).path("unreadCount").asInt());
            assertError(outside.request("MARK_READ", read), "NOT_FOUND");
            try (TestClient third = login(c)) {
                ok(third.request("UPLOAD_PUBLIC_KEY", cLogin));
                assertEquals(key, fetch(third, group, epoch, c, cKey));
                assertEquals(receipt, ok(third.request("LOAD_HISTORY", id(group))).at("/items/0"));
            }
            for (int i = 0; i < 50; i++) {
                ok(alice.request("SEND_MESSAGE", encrypted(ctx, key, "page " + i)));
            }
            var page = ok(bob.request("LOAD_HISTORY", id(group)));
            assertEquals(50, page.path("items").size());
            assertEquals(receipt, ok(bob.request("LOAD_HISTORY", Map.of("conversationId", group,
                    "beforeMessageId", page.path("nextBeforeMessageId").asLong()))).at("/items/0"));
            var removal = pool.submit(() -> alice.request("GROUP_REMOVE_MEMBER", target(group, b)));
            long bPeriod = summaryPeriod(directory, bDevice);
            var lastSend = bob.request("SEND_MESSAGE", encrypted(
                    new CryptoUtil.Context(group, epoch, b.id(), bDevice, bPeriod), key, "cutover"));
            ok(removal.get(8, TimeUnit.SECONDS));
            if (!lastSend.path("ok").asBoolean()) {
                assertError(lastSend, "NOT_FOUND");
            }
            assertEquals(0, count("SELECT count(*) FROM messages m JOIN membership_periods p "
                    + "ON p.period_id=m.sender_period_id WHERE m.conversation_id=? AND m.sent_at>=p.left_at", group));
            assertError(alice.request("SEND_MESSAGE", body), "CONFLICT");
            assertEquals(key, fetch(bob, group, epoch, b, bKey));
            assertError(bob.request("GET_MEMBER_KEYS", id(group)), "NOT_FOUND");
            var rotated = ok(alice.request("GET_MEMBER_KEYS", id(group)));
            long nextEpoch = rotated.path("epochId").asLong();
            var nextKey = CryptoUtil.generateGroupKey();
            ok(alice.request("UPLOAD_KEY_GRANTS", batch(group, nextEpoch, wrap(group, rotated, nextKey))));
            var nextContext = new CryptoUtil.Context(group, nextEpoch, a.id(), device, period);
            ok(alice.request("SEND_MESSAGE", encrypted(nextContext, nextKey, "ệ".repeat(2000))));
            var mixedPage = ok(alice.request("LOAD_HISTORY", id(group)));
            assertEquals(nextEpoch, mixedPage.at("/items/0/epochId").asLong());
            assertEquals(epoch, mixedPage.at("/items/1/epochId").asLong());
            assertTrue(ok(alice.request("LOAD_HISTORY", Map.of("conversationId", group, "beforeMessageId",
                    mixedPage.path("nextBeforeMessageId").asLong()))).path("items").size() >= 2);
            assertError(bob.request("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", nextEpoch)),
                    "NOT_FOUND");
            ok(bob.request("UPLOAD_PUBLIC_KEY", upload()));
            assertError(bob.request("GET_KEY_GRANTS", lookup), "NOT_FOUND");
        }
    }

    private static long summaryPeriod(JsonNode directory, long device) {
        for (var row : directory.path("recipients")) {
            if (row.path("deviceId").asLong() == device) {
                return row.path("periodId").asLong();
            }
        }
        throw new AssertionError("Device missing");
    }

    private static Map<String, Object> registration(KeyPair keys) {
        return Map.of("deviceUid", UUID.randomUUID(), "keyFormatVersion", 1, "publicKey", keys.getPublic().getEncoded());
    }

    private static Map<String, Object> batch(long group, long epoch, List<Grant> grants) {
        return Map.of("conversationId", group, "epochId", epoch, "grants", grants);
    }

    private static List<Grant> wrap(long group, JsonNode directory, SecretKey key) throws Exception {
        var result = new java.util.ArrayList<Grant>();
        for (var row : directory.path("recipients")) {
            var ctx = new CryptoUtil.Context(group, directory.path("epochId").asLong(), row.path("userId").asLong(),
                    row.path("deviceId").asLong(), row.path("periodId").asLong());
            var publicKey = CryptoUtil.decodePublicKey(row.path("publicKey").binaryValue());
            result.add(new Grant(ctx.deviceId(), ctx.periodId(), CryptoUtil.wrapGroupKey(key, publicKey, ctx), 2));
        }
        return result;
    }

    private static SecretKey fetch(TestClient client, long group, long epoch, User user, KeyPair keys) throws Exception {
        var data = ok(client.request("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", epoch)));
        var ctx = new CryptoUtil.Context(group, epoch, user.id(), data.path("deviceId").asLong(),
                data.path("periodId").asLong());
        return CryptoUtil.unwrapGroupKey(data.path("wrappedKey").binaryValue(), keys.getPrivate(), ctx);
    }

    private static Map<String, Object> encrypted(CryptoUtil.Context ctx, SecretKey key, String text) {
        return Map.of("conversationId", ctx.conversationId(), "conversationType", "GROUP", "payloadVersion", 2,
                "ciphertext", CryptoUtil.encrypt(text, key, ctx), "epochId", ctx.epochId(),
                "senderDeviceId", ctx.deviceId(), "senderPeriodId", ctx.periodId());
    }

    @Test
    void anotherDeviceRecoversPendingAndCommittedEpochsWithoutPushOrAck() throws Exception {
        User a = user("recover_a"), b = user("recover_b"), c = user("recover_c");
        var aKey = CryptoUtil.generateDeviceKeyPair();
        var bKey = CryptoUtil.generateDeviceKeyPair();
        var cKey = CryptoUtil.generateDeviceKeyPair();
        var old = registration(bKey);
        try (TestClient bob = login(b); TestClient guest = new TestClient(port)) {
            var thirdLogin = registration(cKey);
            try (TestClient initial = login(c)) {
                ok(initial.request("UPLOAD_PUBLIC_KEY", thirdLogin));
                ok(initial.request("LOGOUT", Map.of()));
            }
            long group;
            long original = ok(bob.request("UPLOAD_PUBLIC_KEY", old)).path("deviceId").asLong();
            try (TestClient alice = login(a)) {
                ok(alice.request("UPLOAD_PUBLIC_KEY", registration(aKey)));
                group = createGroup(alice, b, c);
                ok(alice.request("GET_MEMBER_KEYS", id(group)));
                // The first issuer closes before uploading.
            }
            long epoch = pending(group);
            var key = CryptoUtil.generateGroupKey();
            try (TestClient third = login(c)) {
                ok(third.request("UPLOAD_PUBLIC_KEY", thirdLogin));
                var directory = ok(third.request("GET_MEMBER_KEYS", id(group)));
                assertEquals(epoch, directory.path("epochId").asLong());
                var batch = batch(group, epoch, wrap(group, directory, key));
                assertError(guest.request("GET_MEMBER_KEYS", id(group)), "UNAUTHENTICATED");
                assertError(guest.request("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", epoch)),
                        "UNAUTHENTICATED");
                assertError(guest.request("UPLOAD_KEY_GRANTS", batch), "UNAUTHENTICATED");
                third.sendRequest("UPLOAD_KEY_GRANTS", batch);
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (count("SELECT count(*) FROM group_key_epochs WHERE key_epoch_id=? AND epoch_status='ACTIVE'",
                        epoch) == 0 && System.nanoTime() < deadline) {
                    Thread.sleep(10);
                }
                assertEquals(3, count("SELECT count(*) FROM group_key_grants WHERE key_epoch_id=?", epoch));
                // Close without consuming the successful upload ACK.
            }
            // Ignore queued pushes, just as S05 does on a fresh load.
            assertTrue(summary(bob, group).path("canSend").asBoolean());
            assertEquals(key, fetch(bob, group, epoch, b, bKey));
            assertError(bob.request("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", epoch,
                    "deviceId", original + 1)), "VALIDATION");
            assertError(bob.request("GET_KEY_GRANTS", Map.of("conversationId", Long.MAX_VALUE,
                    "epochId", epoch)), "NOT_FOUND");
            var replacement = CryptoUtil.generateDeviceKeyPair();
            long changed = ok(bob.request("UPLOAD_PUBLIC_KEY", registration(replacement))).path("deviceId").asLong();
            assertNotEquals(original, changed);
            var oldGrant = Map.of("conversationId", group, "epochId", epoch);
            assertError(bob.request("GET_KEY_GRANTS", oldGrant), "NOT_FOUND");
            var directory = ok(bob.request("GET_MEMBER_KEYS", id(group)));
            long next = directory.path("epochId").asLong();
            assertNotEquals(epoch, next);
            for (var row : directory.path("recipients")) {
                assertNotEquals(original, row.path("deviceId").asLong());
            }
            var fresh = CryptoUtil.generateGroupKey();
            ok(bob.request("UPLOAD_KEY_GRANTS", batch(group, next, wrap(group, directory, fresh))));
            assertEquals(fresh, fetch(bob, group, next, b, replacement));
            long returning = ok(bob.request("UPLOAD_PUBLIC_KEY", old)).path("deviceId").asLong();
            assertNotEquals(original, returning);
            assertError(bob.request("GET_KEY_GRANTS", oldGrant), "NOT_FOUND");
            assertError(bob.request("GET_KEY_GRANTS", Map.of("conversationId", group, "epochId", next)), "NOT_FOUND");
        }
    }

}
