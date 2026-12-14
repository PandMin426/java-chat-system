package com.chatapp.user.net;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Fake server for building screens before server.jar has the command (enabled by {@code chat.mock=true}).
 * Each feature registers canned answers with {@link #handle}; {@link #push} simulates a server push.
 * Answers run on one background thread, like the real connection, never on the caller's thread.
 */
public class MockServerConnection implements ServerConnection {

    private final Map<String, Function<Object, Object>> handlers = new ConcurrentHashMap<>();
    private final Map<String, List<Consumer<Object>>> pushListeners = new ConcurrentHashMap<>();
    private final List<Consumer<Throwable>> closedListeners = new CopyOnWriteArrayList<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "mock-server");
        thread.setDaemon(true);
        serverThread = thread;
        return thread;
    });
    private volatile Thread serverThread;
    private volatile boolean closed;

    /** Registers the answer for {@code type}; the handler may throw {@link ServerException} to answer an error. */
    public void handle(String type, Function<Object, Object> handler) {
        handlers.put(type, handler);
    }

    @Override
    public <T> CompletableFuture<T> send(String type, Object payload, Class<T> resultType) {
        if (closed) {
            return CompletableFuture.failedFuture(new ServerException("UNAVAILABLE", "Connection closed"));
        }
        return CompletableFuture.supplyAsync(() -> {
            Function<Object, Object> handler = handlers.get(type);
            if (handler == null) {
                throw new ServerException("UNAVAILABLE", "Mock has no handler for " + type);
            }
            return resultType.cast(handler.apply(payload));
        }, worker);
    }

    /**
     * Delivers {@code payload} to every listener of {@code type}, as if the server had pushed it. A handler that
     * pushes delivers it before its own answer, the order a real server writes them to the socket.
     */
    public void push(String type, Object payload) {
        if (closed) {
            return;
        }
        Runnable deliver = () -> pushListeners.getOrDefault(type, List.of()).forEach(l -> l.accept(payload));
        if (Thread.currentThread() == serverThread) {
            deliver.run();
        } else {
            worker.execute(deliver);
        }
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
        if (closed) {
            return;
        }
        closed = true;
        worker.execute(() -> closedListeners.forEach(l -> l.accept(null)));
        worker.shutdown();
    }
}
