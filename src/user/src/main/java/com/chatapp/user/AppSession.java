package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;
import com.chatapp.user.net.TcpServerConnection;

import java.util.Map;

/** Holds the connection to server.jar for the whole app. */
public final class AppSession {

    /** Push type → payload record for {@link TcpServerConnection}; each UI feature adds the pushes it listens to. */
    private static final Map<String, Class<?>> PUSH_TYPES = Map.of();

    private static AppConfig config;
    private static ServerConnection connection;

    private AppSession() {
    }

    /** With {@code chat.mock=true} the app talks to the in-memory mock, otherwise to {@code chat.host:chat.port}. */
    public static synchronized void open(AppConfig appConfig) {
        config = appConfig;
        if (appConfig.getBoolean("chat.mock", false)) {
            connection = new MockServerConnection();
        }
    }

    /**
     * The current connection. The server closes the socket after {@code LOGOUT}, {@code CHANGE_PASSWORD} and
     * {@code FORCE_LOGOUT}; the next call then opens a new one, so the user can log in again.
     */
    public static synchronized ServerConnection connection() {
        if (config == null) {
            throw new IllegalStateException("AppSession is not open");
        }
        if (connection == null) {
            TcpServerConnection tcp = new TcpServerConnection(
                    config.get("chat.host", "localhost"), config.getInt("chat.port", 9999), PUSH_TYPES);
            tcp.onClosed(cause -> forget(tcp));
            connection = tcp;
        }
        return connection;
    }

    public static synchronized void close() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        config = null;
    }

    private static synchronized void forget(ServerConnection closed) {
        if (connection == closed) {
            connection = null;
        }
    }
}
