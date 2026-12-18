package com.chatapp.admin;

import com.chatapp.admin.net.KickClient;
import com.chatapp.common.protocol.JsonCodec;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * admin-spam plan step 2 and admin-reset-email step 1: KickClient against a fake ChatServer that answers one line like
 * protocol.md.
 */
class KickClientTest {

    @Test
    void kickSendsUserIdAndTokenAndReturnsOnAck() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            CompletableFuture<JsonNode> request = answerOnce(server, """
                    {"type":"ADMIN_KICK","reqId":1,"ok":true,"payload":{}}""");
            new KickClient("localhost", server.getLocalPort(), "TestToken").kick(102);
            JsonNode sent = request.get(5, TimeUnit.SECONDS);
            assertEquals("ADMIN_KICK", sent.path("type").asText());
            assertEquals(102, sent.path("payload").path("userId").asLong());
            assertEquals("TestToken", sent.path("payload").path("adminToken").asText());
        }
    }

    @Test
    void errorAnswerThrowsItsCode() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            answerOnce(server, """
                    {"type":"ADMIN_KICK","reqId":1,"ok":false,"error":{"code":"FORBIDDEN","message":"x"}}""");
            KickClient client = new KickClient("localhost", server.getLocalPort(), "wrong");
            assertEquals("FORBIDDEN", assertThrows(IOException.class, () -> client.kick(102)).getMessage());
        }
    }

    @Test
    void resetPasswordSendsOnlyTheEmail() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            CompletableFuture<JsonNode> request = answerOnce(server, """
                    {"type":"RESET_PASSWORD","reqId":1,"ok":true,"payload":{"message":"x"}}""");
            new KickClient("localhost", server.getLocalPort(), "TestToken").resetPassword("an@example.test");
            JsonNode sent = request.get(5, TimeUnit.SECONDS);
            assertEquals("RESET_PASSWORD", sent.path("type").asText());
            assertEquals(1, sent.path("payload").size());
            assertEquals("an@example.test", sent.path("payload").path("email").asText());
        }
    }

    @Test
    void resetPasswordErrorThrowsItsCode() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            answerOnce(server, """
                    {"type":"RESET_PASSWORD","reqId":1,"ok":false,"error":{"code":"UNAVAILABLE","message":"x"}}""");
            KickClient client = new KickClient("localhost", server.getLocalPort(), "TestToken");
            assertEquals("UNAVAILABLE",
                    assertThrows(IOException.class, () -> client.resetPassword("an@example.test")).getMessage());
        }
    }

    @Test
    void noServerThrows() throws Exception {
        int port;
        try (ServerSocket server = new ServerSocket(0)) {
            port = server.getLocalPort();
        }
        KickClient client = new KickClient("localhost", port, "TestToken");
        assertThrows(IOException.class, () -> client.kick(102));
    }

    /** Accepts one connection, reads one request line, writes {@code answer}; completes with the request. */
    private static CompletableFuture<JsonNode> answerOnce(ServerSocket server, String answer) {
        return CompletableFuture.supplyAsync(() -> {
            try (Socket socket = server.accept()) {
                String line = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                        .readLine();
                socket.getOutputStream().write((answer + "\n").getBytes(StandardCharsets.UTF_8));
                socket.getOutputStream().flush();
                return JsonCodec.readJson(line.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
