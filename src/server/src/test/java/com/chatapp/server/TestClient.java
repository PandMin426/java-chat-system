package com.chatapp.server;

import com.chatapp.common.protocol.JsonCodec;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

final class TestClient implements AutoCloseable {
    private static final int TIMEOUT_MS = 4_000;
    private final Socket socket;
    private final BufferedReader reader;
    private final Deque<JsonNode> pushes = new ArrayDeque<>();
    private long requestId;

    TestClient(int port) throws IOException {
        socket = new Socket();
        try {
            socket.connect(new InetSocketAddress("127.0.0.1", port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            socket.close();
            throw exception;
        }
    }

    long sendRequest(String type, Map<String, ?> payload) throws IOException {
        long id = ++requestId;
        socket.getOutputStream().write(JsonCodec.encode(Map.of("type", type, "reqId", id, "payload", payload)));
        socket.getOutputStream().write('\n');
        socket.getOutputStream().flush();
        return id;
    }

    JsonNode request(String type, Map<String, ?> payload) throws IOException {
        long id = sendRequest(type, payload);
        JsonNode frame = readFrame();
        while (frame != null && !frame.has("reqId")) {
            pushes.addLast(frame);
            frame = readFrame();
        }
        if (frame == null || !type.equals(frame.path("type").asText()) || id != frame.path("reqId").asLong()) {
            throw new IOException("Expected a response for " + type + " with reqId " + id);
        }
        return frame;
    }

    JsonNode read() throws IOException {
        return pushes.isEmpty() ? readFrame() : pushes.removeFirst();
    }

    JsonNode readWithin(int timeoutMillis) throws IOException {
        socket.setSoTimeout(timeoutMillis);
        try {
            return read();
        } finally {
            socket.setSoTimeout(TIMEOUT_MS);
        }
    }

    private JsonNode readFrame() throws IOException {
        String frame = reader.readLine();
        return frame == null ? null : JsonCodec.readJson(frame.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
