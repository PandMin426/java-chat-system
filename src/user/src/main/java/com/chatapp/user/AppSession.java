package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.api.AuthApi.LoginResult;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.net.MockAuth;
import com.chatapp.user.net.MockChat;
import com.chatapp.user.net.MockFriends;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;
import com.chatapp.user.net.TcpServerConnection;
import javafx.application.Platform;

import java.util.Map;

/** Holds the connection to server.jar and the logged-in user for the whole app. */
public final class AppSession {

    /** Push type → payload record for {@link TcpServerConnection}; each UI feature adds the pushes it listens to. */
    private static final Map<String, Class<?>> PUSH_TYPES = Map.of(
            "FRIEND_STATUS", FriendApi.FriendStatus.class,
            "MESSAGE_NEW", ChatApi.MessageNew.class);

    private static AppConfig config;
    private static ServerConnection connection;
    private static volatile LoginResult currentUser;

    private AppSession() {
    }

    /** With {@code chat.mock=true} the app talks to the in-memory mock, otherwise to {@code chat.host:chat.port}. */
    public static synchronized void open(AppConfig appConfig) {
        config = appConfig;
        if (appConfig.getBoolean("chat.mock", false)) {
            MockServerConnection mock = new MockServerConnection();
            MockAuth.install(mock);
            MockChat.install(mock, MockFriends.install(mock));
            watch(mock);
            connection = mock;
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
            watch(tcp);
            connection = tcp;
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

    public static synchronized void close() {
        currentUser = null;
        if (connection != null) {
            connection.close();
            connection = null;
        }
        config = null;
    }

    /** Every new connection ends the session when the server kicks it or the link drops. */
    private static void watch(ServerConnection c) {
        c.onPush("FORCE_LOGOUT", payload -> endSession("Tài khoản của bạn vừa đăng nhập ở máy khác."));
        c.onClosed(cause -> endSession("Mất kết nối máy chủ. Hãy đăng nhập lại."));
    }

    private static synchronized void forget(ServerConnection closed) {
        if (connection == closed) {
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
