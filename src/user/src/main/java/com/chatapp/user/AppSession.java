package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.api.AuthApi.LoginResult;
import com.chatapp.user.net.MockAuth;
import com.chatapp.user.net.MockChat;
import com.chatapp.user.net.MockFriends;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;
import javafx.application.Platform;

/** Holds the connection to server.jar and the logged-in user for the whole app. */
public final class AppSession {

    private static ServerConnection connection;
    private static volatile LoginResult currentUser;

    private AppSession() {
    }

    public static void open(AppConfig config) {
        if (!config.getBoolean("chat.mock", false)) {
            throw new IllegalStateException(
                    "Real server connection not available yet; set chat.mock=true in " + AppConfig.FILE_NAME);
        }
        MockServerConnection mock = new MockServerConnection();
        MockAuth.install(mock);
        MockChat.install(mock, MockFriends.install(mock));
        connection = mock;
        connection.onPush("FORCE_LOGOUT", payload -> endSession("Tài khoản của bạn vừa đăng nhập ở máy khác."));
        connection.onClosed(cause -> endSession("Mất kết nối máy chủ. Hãy đăng nhập lại."));
    }

    public static ServerConnection connection() {
        if (connection == null) {
            throw new IllegalStateException("AppSession is not open");
        }
        return connection;
    }

    /** The logged-in user, or {@code null} before login and after logout. */
    public static LoginResult currentUser() {
        return currentUser;
    }

    public static void setCurrentUser(LoginResult user) {
        currentUser = user;
    }

    public static void clearUser() {
        currentUser = null;
    }

    public static void close() {
        currentUser = null;
        if (connection != null) {
            connection.close();
            connection = null;
        }
    }

    /** Server kicked the session or the connection dropped: back to S01 with the reason (only while logged in). */
    private static void endSession(String notice) {
        if (currentUser == null) {
            return;
        }
        currentUser = null;
        Platform.runLater(() -> Navigator.showLogin(null, notice));
    }
}
