package com.chatapp.server.net;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class ChatServer implements SmartLifecycle {
    private static final Logger LOG = LoggerFactory.getLogger(ChatServer.class);

    private final int port;
    private final Dispatcher dispatcher;
    private final Runnable databaseCheck;
    private final Set<ClientSession> sessions = ConcurrentHashMap.newKeySet();

    private volatile ServerSocket listener;
    private ExecutorService workers;

    public ChatServer(int port, Dispatcher dispatcher, Runnable databaseCheck) {
        this.port = port;
        this.dispatcher = dispatcher;
        this.databaseCheck = databaseCheck;
    }

    @Override
    public synchronized void start() {
        if (isRunning()) {
            return;
        }
        databaseCheck.run();

        ServerSocket bound;
        try {
            bound = new ServerSocket(port);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot listen on chat.port " + port, exception);
        }
        listener = bound;
        workers = Executors.newVirtualThreadPerTaskExecutor();
        Thread.ofPlatform().name("chat-accept").start(() -> acceptConnections(bound));
        LOG.info("Chat TCP server listening on port {}", bound.getLocalPort());
    }

    private void acceptConnections(ServerSocket bound) {
        try {
            while (!bound.isClosed()) {
                Socket socket = bound.accept();
                synchronized (this) {
                    ClientSession session = new ClientSession(socket, dispatcher);
                    if (listener != bound) {
                        session.close();
                        break;
                    }
                    sessions.add(session);
                    workers.execute(() -> {
                        try {
                            session.run();
                        } finally {
                            sessions.remove(session);
                        }
                    });
                }
            }
        } catch (IOException exception) {
            synchronized (this) {
                if (listener == bound) {
                    LOG.error("Chat listener stopped unexpectedly", exception);
                    stop();
                }
            }
        }
    }

    public int boundPort() {
        ServerSocket bound = listener;
        return bound == null ? -1 : bound.getLocalPort();
    }

    @Override
    public boolean isRunning() {
        return listener != null;
    }

    @Override
    public synchronized void stop() {
        ServerSocket bound = listener;
        if (bound == null) {
            return;
        }
        listener = null;
        try {
            bound.close();
        } catch (IOException ignored) {
            // Continue closing connections and workers.
        }
        sessions.forEach(ClientSession::close);
        workers.shutdownNow();
    }
}
