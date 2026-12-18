package com.chatapp.admin.net;

import com.chatapp.common.config.AppConfig;
import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.common.protocol.Request;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * AdminApp's commands to ChatServer (protocol.md): a new {@link Socket} per call, one JSON line each way.
 * {@code ADMIN_KICK} carries {@code adminToken}; {@code RESET_PASSWORD} is a pre-login command and sends only the
 * email. Call it off the FX thread.
 */
public final class KickClient {

    private static final int CONNECT_MS = 3000;
    private static final int READ_MS = 5000;
    /** ChatServer answers RESET_PASSWORD only after SMTP accepted the mail (10 s limit per SMTP step there). */
    private static final int RESET_READ_MS = 30000;

    private final String host;
    private final int port;
    private final String adminToken;

    public KickClient(String host, int port, String adminToken) {
        this.host = host;
        this.port = port;
        this.adminToken = adminToken;
    }

    /** {@code chat.host}, {@code chat.port} and {@code admin.token} from {@code config.properties}. */
    public static KickClient fromConfig(AppConfig config) {
        return new KickClient(config.get("chat.host", "localhost"), config.getInt("chat.port", 9999),
                config.get("admin.token", ""));
    }

    /**
     * ADMIN_KICK after a lock has been committed: returns on ACK. No server, no answer in time or an error answer
     * throws, with the error code (e.g. FORBIDDEN) as the message.
     */
    public void kick(long userId) throws IOException {
        call("ADMIN_KICK", JsonNodeFactory.instance.objectNode().put("userId", userId).put("adminToken", adminToken),
                READ_MS);
    }

    /**
     * RESET_PASSWORD (T19): ChatServer mails a random password to {@code email} and only then stores it. Returns on
     * ACK; an error answer throws with its code (VALIDATION, UNAVAILABLE, INTERNAL).
     */
    public void resetPassword(String email) throws IOException {
        call("RESET_PASSWORD", JsonNodeFactory.instance.objectNode().put("email", email), RESET_READ_MS);
    }

    private void call(String type, ObjectNode payload, int readMs) throws IOException {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), CONNECT_MS);
            socket.setSoTimeout(readMs);
            OutputStream out = socket.getOutputStream();
            out.write(JsonCodec.encode(new Request(type, 1, payload)));
            out.write('\n');
            out.flush();
            String line = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
                    .readLine();
            if (line == null) {
                throw new IOException("ChatServer đóng kết nối");
            }
            JsonNode response = JsonCodec.readJson(line.getBytes(StandardCharsets.UTF_8));
            if (!response.path("ok").asBoolean()) {
                throw new IOException(response.path("error").path("code").asText("lỗi không rõ"));
            }
        }
    }
}
