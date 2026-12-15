package com.chatapp.user.net;

import com.chatapp.common.protocol.JsonCodec;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Connection to server.jar over one {@link Socket}: one JSON object per line (UTF-8, LF), as in {@code protocol.md}.
 * Connects on the first {@link #send}, so creating it never blocks. Answers and pushes are delivered on the reader
 * thread. The server closes the socket after {@code LOGOUT}, {@code CHANGE_PASSWORD} and {@code FORCE_LOGOUT};
 * a closed connection stays closed, so open a new one to log in again.
 */
public final class TcpServerConnection implements ServerConnection {

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final System.Logger LOG = System.getLogger(TcpServerConnection.class.getName());
    /** Clients ignore fields they do not know, at every level (protocol.md, framing rules). */
    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private final String host;
    private final int port;
    private final Map<String, Class<?>> pushTypes;
    private final Map<Long, Pending> pending = new ConcurrentHashMap<>();
    private final Map<String, List<Consumer<Object>>> pushListeners = new ConcurrentHashMap<>();
    private final List<Consumer<Throwable>> closedListeners = new CopyOnWriteArrayList<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(r -> daemon(r, "server-writer"));
    private volatile Socket socket;
    private long lastRequestId;

    /** {@code pushTypes} maps a push type to the record its payload is read into; other pushes arrive as JSON. */
    public TcpServerConnection(String host, int port, Map<String, Class<?>> pushTypes) {
        this.host = host;
        this.port = port;
        this.pushTypes = Map.copyOf(pushTypes);
    }

    @Override
    public <T> CompletableFuture<T> send(String type, Object payload, Class<T> resultType) {
        CompletableFuture<T> future = new CompletableFuture<>();
        try {
            writer.execute(() -> write(type, payload, new Pending(resultType, future)));
        } catch (RejectedExecutionException e) {
            future.completeExceptionally(new IOException("Connection closed"));
        }
        return future;
    }

    @Override
    public void onPush(String type, Consumer<Object> listener) {
        pushListeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    @Override
    public void offPush(String type, Consumer<Object> listener) {
        List<Consumer<Object>> listeners = pushListeners.get(type);
        if (listeners != null) {
            listeners.remove(listener);
        }
    }

    @Override
    public void onClosed(Consumer<Throwable> listener) {
        closedListeners.add(listener);
    }

    @Override
    public void close() {
        shutdown(null);
    }

    /** Runs on the writer thread, so request ids reach the server in rising order. */
    private void write(String type, Object payload, Pending<?> request) {
        if (closed.get()) {
            request.future().completeExceptionally(new IOException("Connection closed"));
            return;
        }
        long reqId = ++lastRequestId;
        Map<String, Object> frame = new LinkedHashMap<>();
        frame.put("type", type);
        frame.put("reqId", reqId);
        frame.put("payload", payload == null ? Map.of() : payload);
        byte[] bytes;
        try {
            bytes = JsonCodec.encode(frame);
        } catch (IllegalArgumentException e) {
            request.future().completeExceptionally(e);
            return;
        }
        try {
            OutputStream output = output();
            pending.put(reqId, request);
            output.write(bytes);
            output.write('\n');
            output.flush();
        } catch (IOException e) {
            request.future().completeExceptionally(e);
            shutdown(e);
        }
    }

    private OutputStream output() throws IOException {
        if (socket == null) {
            Socket connected = new Socket();
            connected.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            socket = connected;
            if (closed.get()) {
                connected.close();
                throw new IOException("Connection closed");
            }
            daemon(() -> read(connected), "server-reader").start();
        }
        return socket.getOutputStream();
    }

    private void read(Socket connected) {
        Throwable cause;
        try (InputStream input = new BufferedInputStream(connected.getInputStream())) {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            int next;
            while ((next = input.read()) != -1) {
                if (next == '\n') {
                    handle(JsonCodec.readJson(frame.toByteArray()));
                    frame.reset();
                } else {
                    frame.write(next);
                }
            }
            cause = new EOFException("Server closed the connection");
        } catch (IOException | RuntimeException e) {
            cause = e;
        }
        shutdown(cause);
    }

    private void handle(JsonNode frame) throws IOException {
        JsonNode reqId = frame.get("reqId");
        if (reqId == null || reqId.isNull()) {
            String type = frame.path("type").asText();
            Object payload = payload(frame.get("payload"), pushTypes.get(type));
            pushListeners.getOrDefault(type, List.of()).forEach(listener -> listener.accept(payload));
            return;
        }
        Pending<?> request = pending.remove(reqId.asLong());
        if (request == null) {
            return;
        }
        if (frame.path("ok").asBoolean()) {
            try {
                request.complete(payload(frame.get("payload"), request.resultType()));
            } catch (IOException e) {
                request.future().completeExceptionally(e);
            }
        } else {
            JsonNode error = frame.path("error");
            request.future().completeExceptionally(new ServerException(error.path("code").asText(),
                    error.path("message").asText(), error.path("field").textValue()));
        }
    }

    /** {@code null} for {@code Void}, the raw JSON when no type is known, otherwise the record. */
    private static Object payload(JsonNode payload, Class<?> type) throws IOException {
        if (type == Void.class) {
            return null;
        }
        if (type == null || payload == null) {
            return payload;
        }
        return MAPPER.treeToValue(payload, type);
    }

    /** Ends the connection once: pending requests fail, {@code onClosed} listeners get {@code cause}. */
    private void shutdown(Throwable cause) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        writer.shutdown();
        Socket current = socket;
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
                // The connection is already unusable.
            }
        }
        // Listeners first, so a caller that sees its request fail already sees the connection as closed.
        try {
            for (Consumer<Throwable> listener : closedListeners) {
                try {
                    listener.accept(cause);
                } catch (RuntimeException e) {
                    // One faulty listener must not stop the others or leave requests waiting.
                    LOG.log(System.Logger.Level.WARNING, "onClosed listener failed", e);
                }
            }
        } finally {
            IOException failure = new IOException("Connection closed", cause);
            pending.values().forEach(request -> request.future().completeExceptionally(failure));
            pending.clear();
        }
    }

    private static Thread daemon(Runnable task, String name) {
        Thread thread = new Thread(task, name);
        thread.setDaemon(true);
        return thread;
    }

    private record Pending<T>(Class<T> resultType, CompletableFuture<T> future) {
        void complete(Object result) {
            future.complete(resultType.cast(result));
        }
    }
}
