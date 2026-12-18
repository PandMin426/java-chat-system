package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.dto.GroupDto.Device;
import com.chatapp.common.protocol.dto.GroupDto.Rotation;
import com.chatapp.user.api.AuthApi.Profile;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.GroupApi;
import com.chatapp.user.crypto.DeviceKeyStore;
import com.chatapp.user.crypto.GroupEncryption;
import com.chatapp.user.net.MockAuth;
import com.chatapp.user.net.MockChat;
import com.chatapp.user.net.MockFriends;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;
import com.chatapp.user.net.TcpServerConnection;
import com.fasterxml.jackson.databind.JsonNode;
import javafx.application.Platform;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Holds the connection to server.jar and the logged-in user for the whole app. */
public final class AppSession {

    /** Push type → payload record for {@link TcpServerConnection}; each UI feature adds the pushes it listens to. */
    private static final Map<String, Class<?>> PUSH_TYPES = Map.of(
            "FRIEND_STATUS", FriendApi.FriendStatus.class,
            "MESSAGE_NEW", ChatApi.MessageNew.class,
            "GROUP_KEY_ROTATED", Rotation.class);

    private static AppConfig config;
    private static ServerConnection connection;
    /** The connection the user logged in or is logging in on; {@code null} when logged out. */
    private static ServerConnection sessionConnection;
    /** Bumped by every login, logout and session end, so a late {@code LOGIN} answer can tell it is stale. */
    private static long loginId;
    private static volatile Profile currentUser;
    private static GroupEncryption encryption;
    private static CompletableFuture<Boolean> deviceReady = CompletableFuture.completedFuture(false);

    public static synchronized GroupEncryption encryption() {
        return encryption;
    }

    private static void clearKeys() {
        if (encryption != null) {
            encryption.close();
            encryption = null;
        }
    }

    /** Keep S04 usable while generating the local key. Never submit an old login's key on a new socket. */
    public static synchronized void registerDevice(long ticket) {
        if (ticket != loginId || currentUser == null || sessionConnection instanceof MockServerConnection) {
            return;
        }
        long user = currentUser.userId();
        ServerConnection socket = sessionConnection;
        String host = config.get("chat.host", "localhost") + ":" + config.getInt("chat.port", 9999);
        String base = config.get("chat.deviceDir", System.getProperty("user.home") + "/.java-chat-system/devices");
        deviceReady = CompletableFuture.supplyAsync(() -> {
            try {
                return DeviceKeyStore.loadForServer(base, host, user);
            } catch (IOException | GeneralSecurityException e) {
                throw new java.util.concurrent.CompletionException(e);
            }
        }).thenCompose(identity -> {
            if (!isCurrent(ticket)) {
                return CompletableFuture.completedFuture(false);
            }
            return GroupApi.register(socket, identity).thenApply(result -> bindDevice(ticket, socket, identity, result));
        }).exceptionally(error -> false);
    }

    static synchronized boolean bindDevice(long ticket, ServerConnection socket, DeviceKeyStore.Identity identity,
                                           Device result) {
        if (!isCurrent(ticket) || currentUser == null || sessionConnection != socket || result.deviceId() <= 0
                || !identity.uid().equals(result.deviceUid()) || result.keyFormatVersion() != CryptoUtil.KEY_FORMAT_VERSION) {
            return false;
        }
        clearKeys();
        encryption = new GroupEncryption(socket, currentUser.userId(), result.deviceId(), identity.keys());
        return true;
    }

    public static synchronized CompletableFuture<Boolean> deviceReady() {
        return deviceReady;
    }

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
    public static Profile currentUser() {
        return currentUser;
    }

    /** Call before sending {@code LOGIN}; the ticket stays valid until the next login, logout or session end. */
    public static synchronized long beginLogin() {
        clearKeys();
        deviceReady = CompletableFuture.completedFuture(connection() instanceof MockServerConnection);
        sessionConnection = connection();
        currentUser = null;
        return ++loginId;
    }

    /**
     * Sets the user if {@code ticket} is still valid; {@code false} means the session ended in the meantime.
     * Call it on the thread that got the answer, so a {@code FORCE_LOGOUT} or EOF right behind it finds the user.
     */
    public static synchronized boolean completeLogin(long ticket, Profile user) {
        if (ticket != loginId) {
            return false;
        }
        currentUser = user;
        return true;
    }

    /** {@code true} while no newer login, logout or session end has happened since {@link #beginLogin()}. */
    public static synchronized boolean isCurrent(long ticket) {
        return ticket == loginId;
    }

    /** The ticket of the session now; take it before a command whose answer changes the user (S09 save). */
    public static synchronized long ticket() {
        return loginId;
    }

    /**
     * UC-05: puts the saved profile in place only if the user is still logged in on the session of {@code ticket};
     * after a logout, a kick or another login (even into the same account) the answer is dropped.
     */
    public static synchronized boolean updateUser(long ticket, Profile user) {
        if (ticket != loginId || currentUser == null) {
            return false;
        }
        currentUser = user;
        return true;
    }

    /**
     * UC-03: ends the session and returns the connection to send {@code LOGOUT} on ({@code null} when there is none).
     * The server closes a TCP socket after that answer, so the next {@link #connection()} opens a new one at once.
     */
    public static synchronized ServerConnection logout() {
        ServerConnection session = sessionConnection;
        end();
        if (session instanceof TcpServerConnection && connection == session) {
            connection = null;
        }
        return session;
    }

    public static synchronized void close() {
        end();
        if (connection != null) {
            connection.close();
            connection = null;
        }
        config = null;
    }

    /** Every new connection ends the session when the server kicks it or the link drops. */
    private static void watch(ServerConnection c) {
        c.onPush("FORCE_LOGOUT", payload -> {
            String reason = payload instanceof JsonNode body ? body.path("reason").asText() : "";
            endSession(c, switch (reason) {
                case "LOCKED" -> "Tài khoản của bạn đã bị khóa.";
                case "DELETED" -> "Tài khoản của bạn đã bị xóa.";
                default -> "Tài khoản của bạn vừa đăng nhập ở máy khác.";
            });
        });
        c.onClosed(cause -> endSession(c, "Mất kết nối máy chủ. Hãy đăng nhập lại."));
    }

    private static synchronized void forget(ServerConnection closed) {
        if (connection == closed) {
            connection = null;
        }
    }

    /**
     * Server kicked the session or its connection dropped: back to S01 with the reason, also when the main window
     * is still waiting in the FX queue. Events from a connection that is not the session's (logged out, or an older
     * one) are ignored. Before the user is set, S01 is still on screen and a waiting {@code LOGIN} shows its own error.
     */
    private static void endSession(ServerConnection from, String notice) {
        long ended;
        synchronized (AppSession.class) {
            if (from != sessionConnection) {
                return;
            }
            boolean loggedIn = currentUser != null;
            end();
            ended = loginId;
            if (!loggedIn) {
                return;
            }
        }
        Platform.runLater(() -> {
            if (isCurrent(ended)) {
                Navigator.showLogin(null, notice);
            }
        });
    }

    private static synchronized void end() {
        clearKeys();
        deviceReady = CompletableFuture.completedFuture(false);
        sessionConnection = null;
        currentUser = null;
        loginId++;
    }
}
