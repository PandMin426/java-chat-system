package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerConnection;
import com.chatapp.user.net.TcpServerConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppSessionTest {

    @TempDir
    Path dir;

    @AfterEach
    void close() {
        AppSession.close();
        System.clearProperty("chat.config");
    }

    private void open(String config) throws Exception {
        Path file = dir.resolve(AppConfig.FILE_NAME);
        Files.writeString(file, config);
        System.setProperty("chat.config", file.toString());
        AppSession.open(AppConfig.load());
    }

    @Test
    void mockFlagKeepsTheMock() throws Exception {
        open("chat.mock=true\n");

        assertInstanceOf(MockServerConnection.class, AppSession.connection());
    }

    @Test
    void reopensTheRealConnectionAfterTheServerClosesIt() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            server.setSoTimeout(2000);
            open("chat.mock=false\nchat.host=localhost\nchat.port=" + server.getLocalPort() + "\n");

            ServerConnection first = AppSession.connection();
            assertInstanceOf(TcpServerConnection.class, first);
            assertSame(first, AppSession.connection());

            // LOGOUT: the server answers, then closes the socket (protocol.md).
            CompletableFuture<Void> logout = first.send("LOGOUT", null, Void.class);
            try (Socket socket = server.accept()) {
                assertNotNull(new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine());
            }
            assertThrows(ExecutionException.class, () -> logout.get(2, TimeUnit.SECONDS));

            ServerConnection second = AppSession.connection();
            assertNotSame(first, second);
            second.send("LOGIN", null, Void.class);
            try (Socket socket = server.accept()) {
                assertNotNull(new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8)).readLine());
            }
        }
    }

    @Test
    void connectionBeforeOpenFails() {
        assertThrows(IllegalStateException.class, AppSession::connection);
    }
}
