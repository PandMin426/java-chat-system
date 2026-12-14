package com.chatapp.server;

import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.server.net.ChatServer;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.net.Dispatcher;
import com.chatapp.server.net.SessionRegistry;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class SocketServerTest {
    @Test
    void routesRealTcpFramesAndKeepsOtherConnectionsAlive() throws Exception {
        AtomicBoolean checked = new AtomicBoolean();
        ChatServer server = new ChatServer(0, new Dispatcher(List.of(testHandler())), () -> checked.set(true));
        try {
            server.start();
            assertTrue(checked.get());
            try (Socket first = connect(server); Socket second = connect(server)) {
                BufferedReader firstIn = reader(first);
                BufferedReader secondIn = reader(second);

                send(first, "{\"type\":\"UNSUPPORTED\",\"reqId\":1,\"payload\":{}}\n");
                JsonNode unsupported = read(firstIn);
                assertEquals("UNSUPPORTED", unsupported.path("type").asText());
                assertEquals(1, unsupported.path("reqId").asLong());
                assertEquals("VALIDATION", unsupported.at("/error/code").asText());

                send(first, "{\"type\":\"TEST\",\"reqId\":2,\"payload\":{\"echo\":\"Được\\n line\"}}\n");
                JsonNode push = read(firstIn);
                assertEquals("TEST_PUSH", push.path("type").asText());
                assertFalse(push.has("reqId"));
                JsonNode ack = read(firstIn);
                assertEquals(2, ack.path("reqId").asLong());
                assertEquals("Được\n line", ack.at("/payload/echo").asText());

                send(first, "{\"type\":\"TEST\",\"reqId\":2,\"payload\":{}}\n");
                assertEquals("VALIDATION", read(firstIn).at("/error/code").asText());

                send(second, "{\"type\":\"TEST\",\"reqId\":1,\"payload\":{}");
                second.shutdownOutput();
                assertNull(secondIn.readLine());

                send(first, "{\"type\":\"TEST\",\"reqId\":3,\"payload\":{\"extra\":1,\"extra\":2}}\n");
                JsonNode invalid = read(firstIn);
                assertEquals(3, invalid.path("reqId").asLong());
                assertEquals("VALIDATION", invalid.at("/error/code").asText());

                send(first, "{\"type\":\"UNSUPPORTED\",\"reqId\":4,\"payload\":{}}\n");
                assertEquals(4, read(firstIn).path("reqId").asLong());
                server.stop();
                assertNull(firstIn.readLine());
            }
        } finally {
            server.stop();
        }
        assertFalse(server.isRunning());
    }

    @Test
    void acceptsTheInboundByteLimitAndClosesOnlyTheOversizedConnection() throws Exception {
        ChatServer server = new ChatServer(0, new Dispatcher(List.of()), () -> {});
        try {
            server.start();
            try (Socket first = connect(server); Socket second = connect(server)) {
                BufferedReader firstIn = reader(first);
                BufferedReader secondIn = reader(second);
                String request = "{\"type\":\"UNSUPPORTED\",\"reqId\":1,\"payload\":{}}";
                String padding = " ".repeat(1024 * 1024 - request.length());

                send(first, request + padding + "\n");
                assertEquals(1, read(firstIn).path("reqId").asLong());

                send(first, request + padding + " ");
                assertNull(firstIn.readLine());

                send(second, request + "\n");
                assertEquals("VALIDATION", read(secondIn).at("/error/code").asText());
            }
        } finally {
            server.stop();
        }
    }

    @Test
    void keepsUnexpectedHandlerDetailsOutOfTheResponse() throws Exception {
        CommandHandler failingHandler = new CommandHandler() {
            @Override
            public Set<String> commandTypes() {
                return Set.of("TEST_FAILURE");
            }

            @Override
            public Response handle(ClientSession session, Request request) {
                throw new IllegalStateException("Internal handler detail");
            }
        };
        ChatServer server = new ChatServer(0, new Dispatcher(List.of(failingHandler)), () -> {});
        try {
            server.start();
            try (Socket socket = connect(server)) {
                send(socket, "{\"type\":\"TEST_FAILURE\",\"reqId\":1,\"payload\":{}}\n");
                JsonNode response = read(reader(socket));
                assertEquals(1, response.path("reqId").asLong());
                assertEquals("INTERNAL", response.at("/error/code").asText());
                assertEquals("Máy chủ gặp lỗi.", response.at("/error/message").asText());
            }
        } finally {
            server.stop();
        }
    }

    @Test
    void failedDatabaseCheckPreventsListening() {
        ChatServer server = new ChatServer(0, new Dispatcher(List.of()), () -> {
            throw new IllegalStateException("Database is not ready");
        });
        assertThrows(IllegalStateException.class, server::start);
        assertFalse(server.isRunning());
        assertEquals(-1, server.boundPort());
    }

    private static CommandHandler testHandler() {
        return new CommandHandler() {
            @Override
            public Set<String> commandTypes() {
                return Set.of("TEST");
            }

            @Override
            public Response handle(ClientSession session, Request request) {
                try {
                    session.send(new Push("TEST_PUSH", Map.of()));
                } catch (IOException exception) {
                    throw new UncheckedIOException(exception);
                }
                return Response.success(request, request.payload());
            }
        };
    }

    private static Socket connect(ChatServer server) throws IOException {
        Socket socket = new Socket("127.0.0.1", server.boundPort());
        socket.setSoTimeout(3000);
        return socket;
    }

    private static BufferedReader reader(Socket socket) throws IOException {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private static JsonNode read(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        assertNotNull(line);
        return JsonCodec.readJson(line.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void pushArrivesWhileTheRecipientsHandlerIsStillRunning() throws Exception {
        SessionRegistry sessions = new SessionRegistry(event -> { });
        CountDownLatch slowStarted = new CountDownLatch(1);
        CountDownLatch releaseSlow = new CountDownLatch(1);
        CommandHandler handler = new CommandHandler() {
            @Override
            public Set<String> commandTypes() {
                return Set.of("LOGIN", "SLOW", "PUSH");
            }

            @Override
            public Response handle(ClientSession session, Request request) {
                switch (request.type()) {
                    case "LOGIN" -> sessions.replace(1, session);
                    case "SLOW" -> {
                        slowStarted.countDown();
                        await(releaseSlow);
                    }
                    case "PUSH" -> {
                        try {
                            sessions.currentSession(1).send(new Push("TEST_PUSH", Map.of()));
                        } catch (IOException disconnected) {
                            throw new UncheckedIOException(disconnected);
                        }
                    }
                }
                return Response.success(request, Map.of());
            }
        };

        ChatServer server = new ChatServer(0, new Dispatcher(List.of(handler)), () -> { });
        try {
            server.start();
            try (Socket recipient = connect(server); Socket sender = connect(server)) {
                BufferedReader recipientIn = reader(recipient);
                send(recipient, "{\"type\":\"LOGIN\",\"reqId\":1,\"payload\":{}}\n");
                assertTrue(read(recipientIn).path("ok").asBoolean());
                send(recipient, "{\"type\":\"SLOW\",\"reqId\":2,\"payload\":{}}\n");
                assertTrue(slowStarted.await(3, TimeUnit.SECONDS));
                try {
                    send(sender, "{\"type\":\"PUSH\",\"reqId\":1,\"payload\":{}}\n");
                    assertTrue(read(reader(sender)).path("ok").asBoolean());
                    assertEquals("TEST_PUSH", read(recipientIn).path("type").asText());
                } finally {
                    releaseSlow.countDown();
                }
                assertEquals(2, read(recipientIn).path("reqId").asLong());
            }
        } finally {
            releaseSlow.countDown();
            server.stop();
        }
    }

    @Test
    void replacementPushFollowsTheInitialLoginReply() throws Exception {
        SessionRegistry sessions = new SessionRegistry(event -> { });
        AtomicBoolean firstLogin = new AtomicBoolean(true);
        CountDownLatch firstBound = new CountDownLatch(1);
        CountDownLatch releaseFirstReply = new CountDownLatch(1);
        CommandHandler handler = new CommandHandler() {
            @Override
            public Set<String> commandTypes() {
                return Set.of("LOGIN");
            }

            @Override
            public Response handle(ClientSession session, Request request) {
                sessions.replace(1, session);
                if (firstLogin.getAndSet(false)) {
                    firstBound.countDown();
                    await(releaseFirstReply);
                }
                return Response.success(request, Map.of());
            }
        };

        ChatServer server = new ChatServer(0, new Dispatcher(List.of(handler)), () -> { });
        try {
            server.start();
            try (Socket first = connect(server); Socket replacement = connect(server)) {
                BufferedReader firstIn = reader(first);
                send(first, "{\"type\":\"LOGIN\",\"reqId\":1,\"payload\":{}}\n");
                assertTrue(firstBound.await(3, TimeUnit.SECONDS));
                send(replacement, "{\"type\":\"LOGIN\",\"reqId\":1,\"payload\":{}}\n");
                assertTrue(read(reader(replacement)).path("ok").asBoolean());

                first.setSoTimeout(150);
                assertThrows(SocketTimeoutException.class, firstIn::readLine);
                first.setSoTimeout(3000);
                releaseFirstReply.countDown();

                JsonNode login = read(firstIn);
                assertEquals("LOGIN", login.path("type").asText());
                assertTrue(login.path("ok").asBoolean());
                assertEquals("FORCE_LOGOUT", read(firstIn).path("type").asText());
                assertNull(firstIn.readLine());
            }
        } finally {
            releaseFirstReply.countDown();
            server.stop();
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(8, TimeUnit.SECONDS), "Timed out waiting for the test to release the handler");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    private static void send(Socket socket, String frame) throws IOException {
        socket.getOutputStream().write(frame.getBytes(StandardCharsets.UTF_8));
        socket.getOutputStream().flush();
    }
}
