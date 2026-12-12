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
import java.net.SocketTimeoutException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class FriendFlowTest {
    private static final String PREFIX = "friend_" + UUID.randomUUID().toString().substring(0, 8) + "_";
    private static final String PASSWORD = "FriendFlow2026";
    private static final String OWN_USERS = "SELECT user_id FROM users WHERE starts_with(username, ?)";
    private static final String OWN_CONVERSATIONS =
            "SELECT conversation_id FROM conversations WHERE created_by_user_id IN (" + OWN_USERS + ")";

    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static int port;
    private static String passwordHash;

    @BeforeAll
    static void startServer() {
        String config = System.getProperty("chat.config");
        assumeTrue(config != null && !config.isBlank(),
                "Set -Dchat.config to a local integration config backed by a disposable PostgreSQL schema");
        context = new SpringApplicationBuilder(ServerApp.class).run("--spring.main.banner-mode=off", "--debug=false");
        jdbc = context.getBean(JdbcTemplate.class);
        port = context.getBean(ChatServer.class).boundPort();
        passwordHash = Passwords.hash(PASSWORD);
    }

    @AfterAll
    static void clearFixtures() {
        try {
            if (jdbc != null) {
                jdbc.update("DELETE FROM messages WHERE conversation_id IN (" + OWN_CONVERSATIONS + ")", PREFIX);
                jdbc.update("DELETE FROM membership_periods WHERE conversation_id IN (" + OWN_CONVERSATIONS + ")", PREFIX);
                jdbc.update("DELETE FROM conversation_members WHERE conversation_id IN (" + OWN_CONVERSATIONS + ")", PREFIX);
                jdbc.update("DELETE FROM conversations WHERE created_by_user_id IN (" + OWN_USERS + ")", PREFIX);
                deleteSocialRows("friend_requests", "sender_id", "recipient_id");
                deleteSocialRows("friendships", "user_low_id", "user_high_id");
                deleteSocialRows("user_blocks", "blocker_id", "blocked_id");
                jdbc.update("DELETE FROM login_history WHERE user_id IN (" + OWN_USERS + ")", PREFIX);
                jdbc.update("DELETE FROM users WHERE starts_with(username, ?)", PREFIX);
            }
        } finally {
            if (context != null) {
                context.close();
            }
        }
    }

    @Test
    void checksSessionOwnershipAndStrictPayloadFields() throws Exception {
        User actor = person("valid", "M3 validation");
        try (TestClient guest = new TestClient(port); TestClient client = login(actor)) {
            assertError(guest.request("GET_FRIENDS", Map.of()), "UNAUTHENTICATED");
            assertFieldError(client.request("GET_FRIENDS", Map.of("onlineOnly", "false")), "onlineOnly");
            assertFieldError(client.request("GET_FRIENDS", Map.of("page", 0)), "page");
            assertFieldError(client.request("GET_BLOCKED", Map.of("pageSize", 51)), "pageSize");
            assertFieldError(client.request("SEARCH_USERS", Map.of("q", " Á ")), "q");
            assertFieldError(client.request("GET_FRIEND_REQUESTS", Map.of("direction", "invalid")), "direction");
            assertFieldError(client.request("FRIEND_REQUEST_RESPOND", Map.of("requestId", 1, "action", "REMOVE")), "action");
            assertFieldError(client.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", actor.id())), "recipientUserId");
            assertFieldError(client.request("FRIEND_REMOVE", Map.of("userId", 1.5)), "userId");
            assertError(client.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", 1, "senderUserId", 2)), "VALIDATION");
            assertEquals(0, rowCount("SELECT COUNT(*) FROM friend_requests WHERE sender_id = ?", actor.id()));
            assertError(client.request("FRIEND_REMOVE", target(Long.MAX_VALUE)), "NOT_FOUND");
            assertTrue(ok(client.request("UNBLOCK_USER", target(Long.MAX_VALUE))).isEmpty());

            jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", actor.id());
            assertError(client.request("GET_FRIENDS", Map.of()), "UNAUTHENTICATED");
        }
    }

    @Test
    void listsApplyVietnameseSearchPagingAndApprovedAccountVisibility() throws Exception {
        User actor = person("list_actor", "M3 list owner");
        User locked = person("list_lock", "Đặng Như Ánh");
        User offline = person("list_off", "Đặng Như Ánh");
        User online = person("list_on", "Z Đặng Như Ánh");
        User deleted = person("list_del", "Đặng Như Ánh deleted");
        User hiddenBlocked = person("list_block", "Name retained only in storage");
        for (User friend : new User[] {locked, offline, online, deleted}) {
            seedFriendship(actor, friend);
        }
        jdbc.update("INSERT INTO user_blocks (blocker_id, blocked_id) VALUES (?, ?)", actor.id(), hiddenBlocked.id());
        jdbc.update("UPDATE users SET deleted_at = clock_timestamp() WHERE user_id IN (?, ?)", deleted.id(), hiddenBlocked.id());

        try (TestClient attachedLocked = login(locked); TestClient attachedOnline = login(online);
             TestClient client = login(actor)) {
            jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", locked.id());

            JsonNode all = ok(client.request("GET_FRIENDS", Map.of()));
            assertEquals(3, all.path("totalItems").asInt());
            assertEquals(online.id(), all.at("/items/0/userId").asLong());
            assertEquals(locked.id(), all.at("/items/1/userId").asLong());
            assertEquals(offline.id(), all.at("/items/2/userId").asLong());
            assertEquals(locked.name(), all.at("/items/1/fullName").asText());
            assertFalse(all.at("/items/1/online").asBoolean());
            assertTrue(all.at("/items/0/online").asBoolean());

            JsonNode filtered = ok(client.request("GET_FRIENDS", Map.of("q", "dang nhu", "page", 2, "pageSize", 1)));
            assertEquals(3, filtered.path("totalItems").asInt());
            assertEquals(2, filtered.path("page").asInt());
            assertEquals(1, filtered.path("pageSize").asInt());
            assertEquals(locked.id(), filtered.at("/items/0/userId").asLong());
            JsonNode exhausted = ok(client.request("GET_FRIENDS", Map.of("page", Long.MAX_VALUE)));
            assertEquals(Long.MAX_VALUE, exhausted.path("page").asLong());
            assertEquals(3, exhausted.path("totalItems").asInt());
            assertTrue(exhausted.path("items").isEmpty());

            JsonNode onlyOnline = ok(client.request("GET_FRIENDS", Map.of("onlineOnly", true)));
            assertEquals(1, onlyOnline.path("totalItems").asInt());
            assertEquals(online.id(), onlyOnline.at("/items/0/userId").asLong());
            assertTrue(ok(client.request("SEARCH_USERS", Map.of("q", "dang nhu"))).path("items").isEmpty());
            JsonNode search = ok(client.request("SEARCH_USERS", Map.of("q", "  ĐẶNG NHƯ  ", "pageSize", 1)));
            assertEquals(2, search.path("totalItems").asInt());
            assertEquals(offline.id(), search.at("/items/0/userId").asLong());
            assertEquals("FRIEND", search.at("/items/0/relation").asText());
            assertTrue(search.at("/items/0/pendingRequestId").isNull());
            assertTrue(search.at("/items/0/canStartPrivateChat").asBoolean());

            JsonNode blocked = ok(client.request("GET_BLOCKED", Map.of("q", "nguoi dung da bi xoa")));
            assertEquals(1, blocked.path("totalItems").asInt());
            assertEquals(hiddenBlocked.id(), blocked.at("/items/0/userId").asLong());
            assertTrue(blocked.at("/items/0/username").isNull());
            assertEquals("Người dùng đã bị xóa", blocked.at("/items/0/fullName").asText());
            assertAck(client.request("UNBLOCK_USER", target(hiddenBlocked.id())));
            assertListChange(client, hiddenBlocked.id());
            assertTrue(ok(client.request("GET_BLOCKED", Map.of())).path("items").isEmpty());
        }
    }

    @Test
    void adminIsNotSearchableOrEligibleForAnInvitation() throws Exception {
        User actor = person("role_actor", "M3 role sender");
        User admin = person("role_admin", "M3 role admin");
        User peer = person("role_peer", "M3 role user");
        jdbc.update("UPDATE users SET system_role = 'ADMIN', registration_source = 'INTERNAL' WHERE user_id = ?",
                admin.id());

        try (TestClient client = login(actor)) {
            JsonNode search = ok(client.request("SEARCH_USERS", Map.of("q", admin.username())));
            assertEquals(0, search.path("totalItems").asInt());
            assertTrue(search.path("items").isEmpty());
            assertError(client.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", admin.id())), "NOT_FOUND");
            assertEquals(0, rowCount("SELECT COUNT(*) FROM friend_requests WHERE sender_id = ?", actor.id()));

            assertEquals(peer.id(), searchFor(client, peer).path("userId").asLong());
            assertEquals("PENDING", invite(client, peer).path("status").asText());
        }
    }

    @Test
    void invitationResponsesAreActorScopedAndRetriesKeepHistory() throws Exception {
        User a = person("invite_a", "M3 Invite A");
        User b = person("invite_b", "M3 Invite B");
        User outsider = person("invite_other", "M3 Invite Other");
        try (TestClient sender = login(a); TestClient recipient = login(b); TestClient third = login(outsider)) {
            JsonNode first = invite(sender, b);
            long requestId = first.path("requestId").asLong();
            assertEquals("PENDING", first.path("status").asText());
            assertEquals(a.id(), first.at("/sender/userId").asLong());
            assertEquals(b.id(), first.at("/recipient/userId").asLong());
            assertTrue(first.path("resolvedAt").isNull());
            assertEquals(first, push(recipient, "FRIEND_REQUEST_NEW").path("request"));
            assertQuiet(sender);
            assertQuiet(third);

            JsonNode inbox = ok(recipient.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING", "q", "invite a")));
            assertEquals(1, inbox.path("totalItems").asInt());
            assertEquals(first, inbox.at("/items/0"));
            JsonNode outbox = ok(sender.request("GET_FRIEND_REQUESTS", Map.of("direction", "OUTGOING")));
            assertEquals(first, outbox.at("/items/0"));
            assertTrue(ok(sender.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING"))).path("items").isEmpty());
            assertEquals("SENT", searchFor(sender, b).path("relation").asText());
            assertEquals(requestId, searchFor(recipient, a).path("pendingRequestId").asLong());
            assertEquals("INCOMING", searchFor(recipient, a).path("relation").asText());

            assertError(third.request("FRIEND_REQUEST_RESPOND", action(requestId, "ACCEPT")), "NOT_FOUND");
            assertError(sender.request("FRIEND_REQUEST_RESPOND", action(requestId, "ACCEPT")), "NOT_FOUND");
            assertError(recipient.request("FRIEND_REQUEST_RESPOND", action(requestId, "CANCEL")), "NOT_FOUND");
            assertError(sender.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", b.id())), "CONFLICT");

            JsonNode rejected = status(recipient, requestId, "REJECT", "REJECTED");
            assertListChange(sender, b.id());
            assertListChange(recipient, a.id());
            assertEquals(rejected, status(recipient, requestId, "REJECT", "REJECTED"));
            assertError(recipient.request("FRIEND_REQUEST_RESPOND", action(requestId, "ACCEPT")), "CONFLICT");
            assertQuiet(sender);

            long secondId = invite(sender, b).path("requestId").asLong();
            assertNotEquals(requestId, secondId);
            push(recipient, "FRIEND_REQUEST_NEW");
            status(sender, secondId, "CANCEL", "CANCELLED");
            assertListChange(sender, b.id());
            assertListChange(recipient, a.id());

            long thirdId = invite(sender, b).path("requestId").asLong();
            push(recipient, "FRIEND_REQUEST_NEW");
            status(recipient, thirdId, "ACCEPT", "ACCEPTED");
            assertListChange(sender, b.id());
            assertListChange(recipient, a.id());
            assertEquals(1, relationshipCount(a, b));
            assertEquals(3, rowCount("SELECT COUNT(*) FROM friend_requests WHERE sender_id = ? AND recipient_id = ?",
                    a.id(), b.id()));
            assertTrue(ok(recipient.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING"))).path("items").isEmpty());
            assertAck(sender.request("FRIEND_REMOVE", target(b.id())));
            assertListChange(sender, b.id());
            assertListChange(recipient, a.id());
            assertAck(sender.request("FRIEND_REMOVE", target(b.id())));
            assertEquals(0, relationshipCount(a, b));
            assertQuiet(recipient);
        }
    }

    @Test
    void hidesInvitationsFromLockedOrDeletedPeersBeforeCountingAndPaging() throws Exception {
        User actor = person("vis_actor", "Invitation owner");
        User active = person("vis_active", "Active sender");
        User locked = person("vis_locked", "Locked sender");
        User deleted = person("vis_deleted", "Deleted recipient");
        try (TestClient caller = login(actor); TestClient activeSender = login(active);
             TestClient lockedSender = login(locked)) {
            long visibleId = invite(activeSender, actor).path("requestId").asLong();
            long lockedId = invite(lockedSender, actor).path("requestId").asLong();
            long deletedId = invite(caller, deleted).path("requestId").asLong();
            jdbc.update("UPDATE users SET account_status = 'LOCKED' WHERE user_id = ?", locked.id());
            jdbc.update("UPDATE users SET deleted_at = clock_timestamp() WHERE user_id = ?", deleted.id());

            JsonNode inbox = ok(caller.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING", "pageSize", 1)));
            assertEquals(1, inbox.path("totalItems").asInt());
            assertEquals(visibleId, inbox.at("/items/0/requestId").asLong());
            JsonNode outbox = ok(caller.request("GET_FRIEND_REQUESTS", Map.of("direction", "OUTGOING")));
            assertEquals(0, outbox.path("totalItems").asInt());
            assertTrue(outbox.path("items").isEmpty());
            assertError(caller.request("FRIEND_REQUEST_RESPOND", action(lockedId, "ACCEPT")), "CONFLICT");
            assertEquals(2, rowCount("SELECT COUNT(*) FROM friend_requests WHERE request_id IN (?, ?) AND status = 'PENDING'",
                    lockedId, deletedId));

            jdbc.update("UPDATE users SET account_status = 'ACTIVE' WHERE user_id = ?", locked.id());
            JsonNode restored = ok(caller.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING")));
            assertEquals(2, restored.path("totalItems").asInt());
            assertEquals(lockedId, restored.at("/items/0/requestId").asLong());
        }
    }

    @Test
    void blockIsDirectionalAndKeepsPrivateHistoryAndSharedGroup() throws Exception {
        User a = person("block_a", "M3 Block A");
        User b = person("block_b", "M3 Block B");
        User c = person("block_c", "M3 Group C");
        seedFriendship(a, b);
        long oldMessage = seedPrivateMessage(a, b);
        long group = jdbc.queryForObject("""
                INSERT INTO conversations (conversation_type, created_by_user_id, group_name)
                VALUES ('GROUP', ?, 'M3 Shared Group') RETURNING conversation_id
                """, Long.class, a.id());
        addMember(group, a, "GROUP", "ADMIN");
        addMember(group, b, "GROUP", "MEMBER");
        addMember(group, c, "GROUP", "MEMBER");

        try (TestClient blocker = login(a); TestClient blocked = login(b)) {
            assertPresence(blocker, b.id(), true);
            assertAck(blocker.request("BLOCK_USER", target(b.id())));
            assertListChange(blocker, b.id());
            assertListChange(blocked, a.id());
            assertEquals(0, relationshipCount(a, b));
            assertEquals(1, rowCount("SELECT COUNT(*) FROM messages WHERE message_id = ?", oldMessage));
            assertEquals(3, rowCount("SELECT COUNT(*) FROM conversation_members WHERE conversation_id = ?", group));
            assertTrue(ok(blocked.request("SEARCH_USERS", Map.of("q", a.username()))).path("items").isEmpty());
            JsonNode visibleToBlocker = searchFor(blocker, b);
            assertTrue(visibleToBlocker.path("blockedByMe").asBoolean());
            assertFalse(visibleToBlocker.path("canStartPrivateChat").asBoolean());
            assertEquals("NONE", visibleToBlocker.path("relation").asText());

            JsonNode deniedA = blocker.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", b.id()));
            JsonNode deniedB = blocked.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", a.id()));
            assertError(deniedA, "BLOCKED");
            assertError(deniedB, "BLOCKED");
            assertEquals(deniedA.path("error"), deniedB.path("error"));
            assertEquals(b.id(), ok(blocker.request("GET_BLOCKED", Map.of())).at("/items/0/userId").asLong());
            assertTrue(ok(blocked.request("GET_BLOCKED", Map.of())).path("items").isEmpty());
            assertAck(blocker.request("BLOCK_USER", target(b.id())));
            assertQuiet(blocked);

            assertAck(blocked.request("BLOCK_USER", target(a.id())));
            assertListChange(blocked, a.id());
            assertQuiet(blocker);
            assertAck(blocker.request("UNBLOCK_USER", target(b.id())));
            assertListChange(blocker, b.id());
            assertQuiet(blocked);
            assertEquals(1, rowCount("SELECT COUNT(*) FROM user_blocks WHERE blocker_id = ? AND blocked_id = ?",
                    b.id(), a.id()));
            assertTrue(ok(blocker.request("SEARCH_USERS", Map.of("q", b.username()))).path("items").isEmpty());
            assertAck(blocked.request("UNBLOCK_USER", target(a.id())));
            assertListChange(blocked, a.id());
            assertEquals("NONE", searchFor(blocker, b).path("relation").asText());
            assertEquals(0, relationshipCount(a, b));
        }
    }

    @Test
    void simultaneousOppositeSendsResolveOneStoredInvitation() throws Exception {
        User a = person("mutual_a", "M3 Mutual A");
        User b = person("mutual_b", "M3 Mutual B");
        try (TestClient first = login(a); TestClient second = login(b)) {
            Pair<JsonNode> result = race(() -> invite(first, b), () -> invite(second, a));
            JsonNode pending = "PENDING".equals(result.first().path("status").asText()) ? result.first() : result.second();
            JsonNode accepted = pending == result.first() ? result.second() : result.first();
            assertEquals("PENDING", pending.path("status").asText());
            assertEquals("ACCEPTED", accepted.path("status").asText());
            assertEquals(pending.path("requestId"), accepted.path("requestId"));
            assertFalse(Instant.parse(accepted.path("resolvedAt").asText())
                    .isBefore(Instant.parse(accepted.path("requestedAt").asText())));
            assertEquals(1, relationshipCount(a, b));
            assertEquals(1, rowCount("""
                    SELECT COUNT(*) FROM friend_requests WHERE LEAST(sender_id, recipient_id) = ?
                        AND GREATEST(sender_id, recipient_id) = ? AND status = 'ACCEPTED'
                    """, Math.min(a.id(), b.id()), Math.max(a.id(), b.id())));
        }
    }

    @Test
    void overlappingBlockAndAcceptLeavesNoFriendshipOrPendingRequest() throws Exception {
        User a = person("race_a", "M3 Race A");
        User b = person("race_b", "M3 Race B");
        try (TestClient sender = login(a); TestClient recipient = login(b)) {
            long requestId = invite(sender, b).path("requestId").asLong();
            push(recipient, "FRIEND_REQUEST_NEW");
            Pair<JsonNode> result = race(() -> sender.request("BLOCK_USER", target(b.id())),
                    () -> recipient.request("FRIEND_REQUEST_RESPOND", action(requestId, "ACCEPT")));
            assertAck(result.first());
            String finalStatus = jdbc.queryForObject("SELECT status FROM friend_requests WHERE request_id = ?",
                    String.class, requestId);
            if (result.second().path("ok").asBoolean()) {
                assertEquals("ACCEPTED", finalStatus);
            } else {
                assertError(result.second(), "CONFLICT");
                assertEquals("CANCELLED", finalStatus);
            }
            assertEquals(0, relationshipCount(a, b));
            assertEquals(1, rowCount("SELECT COUNT(*) FROM user_blocks WHERE blocker_id = ? AND blocked_id = ?",
                    a.id(), b.id()));
            assertAck(sender.request("UNBLOCK_USER", target(b.id())));
            assertTrue(ok(recipient.request("GET_FRIEND_REQUESTS", Map.of("direction", "INCOMING"))).path("items").isEmpty());
        }
    }

    @Test
    void blockingAPendingInviteCancelsItAndUnblockingDoesNotRestoreIt() throws Exception {
        User a = person("pending_a", "M3 Pending A");
        User b = person("pending_b", "M3 Pending B");
        try (TestClient sender = login(a); TestClient recipient = login(b)) {
            long requestId = invite(sender, b).path("requestId").asLong();
            push(recipient, "FRIEND_REQUEST_NEW");
            assertAck(recipient.request("BLOCK_USER", target(a.id())));
            assertListChange(recipient, a.id());
            assertListChange(sender, b.id());
            assertEquals("CANCELLED", jdbc.queryForObject("SELECT status FROM friend_requests WHERE request_id = ?",
                    String.class, requestId));
            assertError(recipient.request("FRIEND_REQUEST_RESPOND", action(requestId, "ACCEPT")), "CONFLICT");

            assertAck(recipient.request("UNBLOCK_USER", target(a.id())));
            assertListChange(recipient, a.id());
            assertQuiet(sender);
            assertTrue(ok(sender.request("GET_FRIEND_REQUESTS", Map.of("direction", "OUTGOING"))).path("items").isEmpty());
            assertEquals(0, relationshipCount(a, b));
        }
    }

    @Test
    void presenceTracksCurrentSocketsThroughReplacementLogoutAndDisconnect() throws Exception {
        User observer = person("presence_a", "M3 Presence A");
        User subject = person("presence_b", "M3 Presence B");
        User stranger = person("presence_c", "M3 Presence C");
        seedFriendship(observer, subject);

        try (TestClient viewer = login(observer); TestClient unrelated = login(stranger); TestClient first = login(subject)) {
            assertPresence(viewer, subject.id(), true);
            assertQuiet(unrelated);
            try (TestClient replacement = login(subject)) {
                assertEquals("REPLACED", push(first, "FORCE_LOGOUT").path("reason").asText());
                assertNull(first.read());
                assertQuiet(viewer);
                assertAck(replacement.request("LOGOUT", Map.of()));
                assertPresence(viewer, subject.id(), false);
                assertNull(replacement.read());
            }

            try (TestClient reconnected = login(subject)) {
                assertPresence(viewer, subject.id(), true);
            }
            assertPresence(viewer, subject.id(), false);
            assertQuiet(unrelated);
        }
    }

    @Test
    void aReplacedSocketCannotWriteAfterWaitingForPairLocks() throws Exception {
        User smallerId = person("stale_peer", "M3 Stale Peer");
        User actor = person("stale_actor", "M3 Stale Actor");
        DataSource dataSource = context.getBean(DataSource.class);

        try (Connection lock = dataSource.getConnection(); TestClient old = login(actor)) {
            lock.setAutoCommit(false);
            try (PreparedStatement select = lock.prepareStatement("SELECT user_id FROM users WHERE user_id = ? FOR UPDATE")) {
                select.setLong(1, smallerId.id());
                select.executeQuery().close();
            }

            try (var worker = Executors.newSingleThreadExecutor()) {
                var mutation = worker.submit(() -> old.request("FRIEND_REQUEST_SEND",
                        Map.of("recipientUserId", smallerId.id())));
                try {
                    awaitPairLock();
                    try (TestClient replacement = login(actor)) {
                        lock.rollback();
                        assertError(mutation.get(4, TimeUnit.SECONDS), "UNAUTHENTICATED");
                        assertEquals("REPLACED", push(old, "FORCE_LOGOUT").path("reason").asText());
                        assertEquals(0, rowCount("SELECT COUNT(*) FROM friend_requests WHERE sender_id = ?", actor.id()));
                        assertAck(replacement.request("LOGOUT", Map.of()));
                    }
                } finally {
                    lock.rollback();
                }
            }
        }
    }

    private static void awaitPairLock() throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (System.nanoTime() < deadline) {
            Boolean waiting = jdbc.queryForObject("""
                    SELECT EXISTS (SELECT 1 FROM pg_stat_activity
                    WHERE datname = current_database() AND wait_event_type = 'Lock'
                        AND query LIKE 'SELECT * FROM users WHERE user_id = % FOR UPDATE%')
                    """, Boolean.class);
            if (Boolean.TRUE.equals(waiting)) {
                return;
            }
            Thread.sleep(10);
        }
        fail("The original socket did not reach the pair lock");
    }

    private static <T> Pair<T> race(Callable<T> first, Callable<T> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var one = workers.submit(() -> {
                ready.countDown();
                start.await();
                return first.call();
            });
            var two = workers.submit(() -> {
                ready.countDown();
                start.await();
                return second.call();
            });
            boolean bothReady = ready.await(2, TimeUnit.SECONDS);
            start.countDown();
            assertTrue(bothReady);
            return new Pair<>(one.get(5, TimeUnit.SECONDS), two.get(5, TimeUnit.SECONDS));
        }
    }

    private static long seedPrivateMessage(User a, User b) {
        long conversation = jdbc.queryForObject("""
                INSERT INTO conversations (conversation_type, created_by_user_id, private_user_low_id, private_user_high_id)
                VALUES ('PRIVATE', ?, ?, ?) RETURNING conversation_id
                """, Long.class, a.id(), Math.min(a.id(), b.id()), Math.max(a.id(), b.id()));
        long senderPeriod = addMember(conversation, a, "PRIVATE", "MEMBER");
        addMember(conversation, b, "PRIVATE", "MEMBER");
        return jdbc.queryForObject("""
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id, text_content)
                VALUES (?, 'PRIVATE', ?, ?, 'M3 retained history') RETURNING message_id
                """, Long.class, conversation, a.id(), senderPeriod);
    }

    private static long addMember(long conversationId, User user, String type, String role) {
        jdbc.update("INSERT INTO conversation_members (conversation_id, user_id) VALUES (?, ?)", conversationId, user.id());
        return jdbc.queryForObject("""
                INSERT INTO membership_periods (conversation_id, user_id, conversation_type, group_role)
                VALUES (?, ?, ?, ?) RETURNING period_id
                """, Long.class, conversationId, user.id(), type, role);
    }

    private static void seedFriendship(User a, User b) {
        jdbc.update("INSERT INTO friendships (user_low_id, user_high_id) VALUES (?, ?)",
                Math.min(a.id(), b.id()), Math.max(a.id(), b.id()));
    }

    private static int relationshipCount(User a, User b) {
        return rowCount("SELECT COUNT(*) FROM friendships WHERE user_low_id = ? AND user_high_id = ?",
                Math.min(a.id(), b.id()), Math.max(a.id(), b.id()));
    }

    private static int rowCount(String query, Object... args) {
        return jdbc.queryForObject(query, Integer.class, args);
    }

    private static void deleteSocialRows(String table, String firstEndpoint, String secondEndpoint) {
        jdbc.update("DELETE FROM " + table + " WHERE " + firstEndpoint + " IN (" + OWN_USERS + ") OR "
                + secondEndpoint + " IN (" + OWN_USERS + ")", PREFIX, PREFIX);
    }

    private static User person(String suffix, String fullName) {
        String username = PREFIX + suffix;
        long id = jdbc.queryForObject("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES (?, ?, ?, ?, 'SELF_REGISTERED') RETURNING user_id
                """, Long.class, username, username + "@example.test", passwordHash, fullName);
        return new User(id, username, fullName);
    }

    private static TestClient login(User user) throws IOException {
        TestClient client = new TestClient(port);
        try {
            ok(client.request("LOGIN", Map.of("username", user.username(), "password", PASSWORD)));
            return client;
        } catch (IOException | AssertionError error) {
            client.close();
            throw error;
        }
    }

    private static Map<String, Long> target(long userId) {
        return Map.of("userId", userId);
    }

    private static Map<String, Object> action(long requestId, String action) {
        return Map.of("requestId", requestId, "action", action);
    }

    private static JsonNode invite(TestClient client, User target) throws IOException {
        return ok(client.request("FRIEND_REQUEST_SEND", Map.of("recipientUserId", target.id()))).path("request");
    }

    private static JsonNode status(TestClient client, long requestId, String action, String expected) throws IOException {
        JsonNode request = ok(client.request("FRIEND_REQUEST_RESPOND", action(requestId, action))).path("request");
        assertEquals(expected, request.path("status").asText());
        assertTrue(request.path("resolvedAt").isTextual());
        return request;
    }

    private static JsonNode searchFor(TestClient client, User target) throws IOException {
        JsonNode page = ok(client.request("SEARCH_USERS", Map.of("q", target.username())));
        assertEquals(1, page.path("totalItems").asInt());
        assertEquals(target.id(), page.at("/items/0/userId").asLong());
        return page.at("/items/0");
    }

    private static JsonNode ok(JsonNode response) {
        assertTrue(response.path("ok").asBoolean(), response::toString);
        assertTrue(response.path("payload").isObject(), response::toString);
        return response.path("payload");
    }

    private static void assertAck(JsonNode response) {
        assertTrue(ok(response).isEmpty());
    }

    private static void assertError(JsonNode response, String code) {
        assertFalse(response.path("ok").asBoolean(), response::toString);
        assertEquals(code, response.at("/error/code").asText(), response::toString);
    }

    private static void assertFieldError(JsonNode response, String field) {
        assertError(response, "VALIDATION");
        assertEquals(field, response.at("/error/field").asText(), response::toString);
    }

    private static JsonNode push(TestClient client, String type) throws IOException {
        JsonNode event = client.read();
        assertNotNull(event);
        assertEquals(type, event.path("type").asText(), event::toString);
        assertFalse(event.has("reqId"), event::toString);
        return event.path("payload");
    }

    private static void assertListChange(TestClient client, long peerId) throws IOException {
        JsonNode payload = push(client, "FRIEND_LIST_CHANGED");
        assertEquals(1, payload.size());
        assertEquals(peerId, payload.path("peerUserId").asLong());
    }

    private static void assertPresence(TestClient client, long userId, boolean online) throws IOException {
        JsonNode payload = push(client, "FRIEND_STATUS");
        assertEquals(userId, payload.path("userId").asLong());
        assertEquals(online, payload.path("online").asBoolean());
    }

    private static void assertQuiet(TestClient client) {
        assertThrows(SocketTimeoutException.class, () -> client.readWithin(250));
    }

    private record User(long id, String username, String name) {
    }

    private record Pair<T>(T first, T second) {
    }
}
