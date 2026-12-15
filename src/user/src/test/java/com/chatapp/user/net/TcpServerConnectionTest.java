package com.chatapp.user.net;

import com.chatapp.common.protocol.JsonCodec;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the connection against a local {@link ServerSocket} that plays the server's side of protocol.md. */
class TcpServerConnectionTest {

    record Login(String username, String password) {
    }

    record Profile(long userId, String username, LocalDate birthDate, Instant createdAt) {
    }

    record ProfileResult(Profile profile) {
    }

    record FriendStatus(long userId, boolean online) {
    }

    private final ServerSocket server = new ServerSocket(0);
    private final TcpServerConnection connection = new TcpServerConnection("localhost", server.getLocalPort(),
            Map.of("FRIEND_STATUS", FriendStatus.class));
    private Socket client;
    private BufferedReader in;

    TcpServerConnectionTest() throws IOException {
    }

    @AfterEach
    void close() throws IOException {
        connection.close();
        if (client != null) {
            client.close();
        }
        server.close();
    }

    /** Accepts the connection the first {@code send} opens and returns the frame it wrote. */
    private JsonNode firstFrame() throws IOException {
        server.setSoTimeout(2000);
        client = server.accept();
        client.setSoTimeout(2000);
        in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
        return nextFrame();
    }

    private JsonNode nextFrame() throws IOException {
        return JsonCodec.readJson(in.readLine().getBytes(StandardCharsets.UTF_8));
    }

    private void reply(String json) throws IOException {
        OutputStream out = client.getOutputStream();
        out.write((json + "\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    private static Throwable failure(CompletableFuture<?> future) {
        return assertThrows(ExecutionException.class, () -> future.get(2, TimeUnit.SECONDS)).getCause();
    }

    @Test
    void writesOneJsonLinePerCommandWithRisingReqId() throws Exception {
        connection.send("LOGIN", new Login("an", "Mật khẩu1"), Void.class);
        connection.send("LOGOUT", null, Void.class);

        JsonNode login = firstFrame();
        assertEquals("LOGIN", login.path("type").asText());
        assertEquals(1, login.path("reqId").asLong());
        assertEquals("Mật khẩu1", login.at("/payload/password").asText());
        JsonNode logout = nextFrame();
        assertEquals(2, logout.path("reqId").asLong());
        assertTrue(logout.path("payload").isObject(), "null payload is sent as {}");
        assertEquals(0, logout.path("payload").size());
    }

    @Test
    void matchesAnswersByReqIdAndIgnoresUnknownFields() throws Exception {
        CompletableFuture<ProfileResult> login = connection.send("LOGIN", new Login("an", "x"), ProfileResult.class);
        CompletableFuture<Void> logout = connection.send("LOGOUT", null, Void.class);
        firstFrame();
        nextFrame();

        reply("{\"type\":\"LOGOUT\",\"reqId\":2,\"ok\":true,\"payload\":{},\"error\":null}");
        reply("{\"type\":\"LOGIN\",\"reqId\":1,\"ok\":true,\"error\":null,\"payload\":{\"profile\":{\"userId\":7,"
                + "\"username\":\"an\",\"birthDate\":\"2004-02-29\",\"createdAt\":\"2026-11-27T03:30:00Z\","
                + "\"mustChangePassword\":false},\"newField\":1}}");

        assertNull(logout.get(2, TimeUnit.SECONDS));
        Profile profile = login.get(2, TimeUnit.SECONDS).profile();
        assertEquals(7, profile.userId());
        assertEquals(LocalDate.of(2004, 2, 29), profile.birthDate());
        assertEquals(Instant.parse("2026-11-27T03:30:00Z"), profile.createdAt());
    }

    @Test
    void errorAnswerKeepsCodeMessageAndField() throws Exception {
        CompletableFuture<Void> register = connection.send("REGISTER", null, Void.class);
        firstFrame();

        reply("{\"type\":\"REGISTER\",\"reqId\":1,\"ok\":false,\"payload\":null,"
                + "\"error\":{\"code\":\"CONFLICT\",\"message\":\"Email đã tồn tại.\",\"field\":\"email\"}}");

        ServerException e = assertInstanceOf(ServerException.class, failure(register));
        assertEquals("CONFLICT", e.code());
        assertEquals("Email đã tồn tại.", e.getMessage());
        assertEquals("email", e.field());
    }

    @Test
    void errorWithoutFieldHasNullField() throws Exception {
        CompletableFuture<Void> login = connection.send("LOGIN", null, Void.class);
        firstFrame();

        reply("{\"type\":\"LOGIN\",\"reqId\":1,\"ok\":false,\"error\":{\"code\":\"UNAUTHENTICATED\",\"message\":\"x\"}}");

        assertNull(assertInstanceOf(ServerException.class, failure(login)).field());
    }

    @Test
    void pushReachesListenersOfItsTypeAsTheRegisteredRecord() throws Exception {
        LinkedBlockingQueue<Object> status = new LinkedBlockingQueue<>();
        LinkedBlockingQueue<Object> other = new LinkedBlockingQueue<>();
        connection.onPush("FRIEND_STATUS", status::add);
        connection.onPush("FORCE_LOGOUT", other::add);
        connection.send("GET_FRIENDS", null, Void.class);
        firstFrame();

        reply("{\"type\":\"FRIEND_STATUS\",\"payload\":{\"userId\":9,\"online\":true}}");
        reply("{\"type\":\"FORCE_LOGOUT\",\"payload\":{\"reason\":\"REPLACED\"}}");

        assertEquals(new FriendStatus(9, true), status.poll(2, TimeUnit.SECONDS));
        JsonNode raw = assertInstanceOf(JsonNode.class, other.poll(2, TimeUnit.SECONDS));
        assertEquals("REPLACED", raw.path("reason").asText());
        assertTrue(status.isEmpty());
    }

    @Test
    void offPushStopsOnlyThatListener() throws Exception {
        LinkedBlockingQueue<Object> kept = new LinkedBlockingQueue<>();
        LinkedBlockingQueue<Object> removed = new LinkedBlockingQueue<>();
        Consumer<Object> stopped = removed::add;
        connection.onPush("FRIEND_STATUS", kept::add);
        connection.onPush("FRIEND_STATUS", stopped);
        connection.offPush("FRIEND_STATUS", stopped);
        connection.send("GET_FRIENDS", null, Void.class);
        firstFrame();

        reply("{\"type\":\"FRIEND_STATUS\",\"payload\":{\"userId\":9,\"online\":false}}");

        assertEquals(new FriendStatus(9, false), kept.poll(2, TimeUnit.SECONDS));
        assertTrue(removed.isEmpty());
    }

    @Test
    void serverCloseFailsPendingRequestsAndReportsTheCause() throws Exception {
        LinkedBlockingQueue<Object> closed = new LinkedBlockingQueue<>();
        connection.onClosed(cause -> closed.add(cause == null ? "null" : cause));
        CompletableFuture<Void> pending = connection.send("LOGOUT", null, Void.class);
        firstFrame();

        client.close();

        Throwable error = failure(pending);
        assertFalse(error instanceof ServerException, "a lost connection is not a server answer");
        assertInstanceOf(Throwable.class, closed.poll(2, TimeUnit.SECONDS));
        assertFalse(failure(connection.send("LOGIN", null, Void.class)) instanceof ServerException);
    }

    @Test
    void refusedConnectFailsTheRequestAndClosesTheConnection() throws Exception {
        server.close();
        LinkedBlockingQueue<Object> closed = new LinkedBlockingQueue<>();
        connection.onClosed(closed::add);

        assertInstanceOf(IOException.class, failure(connection.send("LOGIN", null, Void.class)));
        assertNotNull(closed.poll(2, TimeUnit.SECONDS));
    }

    @Test
    void closeReportsNullToClosedListeners() throws Exception {
        LinkedBlockingQueue<String> closed = new LinkedBlockingQueue<>();
        connection.onClosed(cause -> closed.add(String.valueOf(cause)));

        connection.close();

        assertEquals("null", closed.poll(2, TimeUnit.SECONDS));
    }

    @Test
    void failingClosedListenerDoesNotLeavePendingRequests() throws Exception {
        AtomicInteger second = new AtomicInteger();
        connection.onClosed(cause -> {
            throw new IllegalStateException("listener bug");
        });
        connection.onClosed(cause -> second.incrementAndGet());
        CompletableFuture<Void> pending = connection.send("GET_FRIENDS", null, Void.class);
        firstFrame();

        connection.close();

        assertEquals(1, second.get());
        Throwable error = failure(pending);
        assertInstanceOf(IOException.class, error);
        assertFalse(error instanceof ServerException);
        connection.close();
        assertEquals(1, second.get(), "a second close reports nothing more");
    }
}
