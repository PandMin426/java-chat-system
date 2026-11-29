package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;

/** Holds the connection to server.jar for the whole app. */
public final class AppSession {

    private static ServerConnection connection;

    private AppSession() {
    }

    public static void open(AppConfig config) {
        if (!config.getBoolean("chat.mock", false)) {
            throw new IllegalStateException(
                    "Real server connection not available yet; set chat.mock=true in " + AppConfig.FILE_NAME);
        }
        connection = new MockServerConnection();
    }

    public static ServerConnection connection() {
        if (connection == null) {
            throw new IllegalStateException("AppSession is not open");
        }
        return connection;
    }

    public static void close() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
    }
}
