package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.common.protocol.dto.GroupDto.Device;
import com.chatapp.user.controller.MainController;
import com.chatapp.user.crypto.DeviceKeyStore;
import com.chatapp.user.net.ServerConnection;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * S01 and logout against a local {@link ServerSocket} standing in for server.jar, with the FX thread held so the
 * server's next frame lands before the {@code LOGIN} callback runs (PR #18 review).
 */
class SessionRaceTest {

    private static final String KICKED = "Tài khoản của bạn vừa đăng nhập ở máy khác.";
    private static final String LOST = "Mất kết nối máy chủ. Hãy đăng nhập lại.";
    private static final String PROFILE = "{\"profile\":{\"userId\":2,\"username\":\"an_nguyen\","
            + "\"fullName\":\"Nguyễn Văn An\",\"email\":\"an.nguyen@gmail.com\",\"mustChangePassword\":false}}";
    private static final Pattern REQ_ID = Pattern.compile("\"reqId\":(\\d+)");

    private static Stage stage;
    private ServerSocket server;
    @org.junit.jupiter.api.io.TempDir
    Path devices;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxTestSupport.startToolkit();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            Navigator.init(s);
            s.setScene(Navigator.scene(Navigator.load("LoginView"), 400, 300));
            return s;
        });
    }

    @BeforeEach
    void openSession() throws Exception {
        server = new ServerSocket(0);
        server.setSoTimeout(5000);
        // Measure socket ordering independently of the time needed to generate an RSA key.
        DeviceKeyStore.loadForServer(devices.toString(), "localhost:" + server.getLocalPort(), 2);
        Path config = Files.createTempFile("chat", ".properties");
        Files.writeString(config, "chat.mock=false\nchat.host=localhost\nchat.port=" + server.getLocalPort()
                + "\nchat.deviceDir=" + devices.toString().replace('\\', '/') + "\n");
        System.setProperty("chat.config", config.toString());
        AppSession.open(AppConfig.load());
        System.clearProperty("chat.config");
        Files.delete(config);
        FxTestSupport.onFx(() -> {
            Navigator.showLogin(null, null);
            return null;
        });
    }

    @AfterEach
    void closeSession() throws Exception {
        AppSession.close();
        server.close();
    }

    @Test
    void forceLogoutRightAfterTheLoginAnswerEndsTheSession() throws Exception {
        sessionEndsBeforeTheMainWindow(peer -> peer.push("FORCE_LOGOUT"), KICKED);
    }

    @Test
    void eofRightAfterTheLoginAnswerEndsTheSession() throws Exception {
        sessionEndsBeforeTheMainWindow(Peer::close, LOST);
    }

    @Test
    void revocationWhileDeviceRegistrationWaitsClearsTheSession() throws Exception {
        try (Peer peer = logIn()) {
            long ticket = AppSession.ticket();
            var socket = AppSession.connection();
            var identity = DeviceKeyStore.loadForServer(devices.toString(), "localhost:" + server.getLocalPort(), 2);
            peer.readSkipping("UPLOAD_PUBLIC_KEY");
            peer.send("{\"type\":\"FORCE_LOGOUT\",\"payload\":{\"reason\":\"LOCKED\"}}");
            waitFor(() -> shows("Tài khoản của bạn đã bị khóa."));
            assertNull(AppSession.currentUser());
            assertFalse(AppSession.deviceReady().join());
            var late = new Device(1, identity.uid(), Instant.now(), 1);
            assertFalse(AppSession.bindDevice(ticket, socket, identity, late));
            assertNull(AppSession.encryption());
        }
    }

    @Test
    void rejectedRegistrationPreservesTheAuthenticatedSession() throws Exception {
        try (Peer peer = logIn()) {
            peer.fail(peer.readSkipping("UPLOAD_PUBLIC_KEY"), "CONFLICT");
            assertFalse(AppSession.deviceReady().get(5, TimeUnit.SECONDS));
            assertNotNull(AppSession.currentUser());
            assertTrue(FxTestSupport.onFx(SessionRaceTest::onMain));
        }
    }

    @Test
    void quickLoginAfterLogoutUsesANewSocket() throws Exception {
        Peer first = logIn();
        ServerConnection old = AppSession.connection();
        CountDownLatch oldClosed = new CountDownLatch(1);
        old.onClosed(cause -> oldClosed.countDown());

        FxTestSupport.onFx(() -> {
            railButton("Đăng xuất").fire();
            return null;
        });
        long logout = first.readSkipping("LOGOUT"); // the server is slow: no answer yet
        assertFalse(FxTestSupport.onFx(SessionRaceTest::onMain));

        try (Peer second = logIn()) {
            first.answer(logout, "null");
            first.close();
            assertTrue(oldClosed.await(5, TimeUnit.SECONDS));
            FxTestSupport.onFx(() -> null); // let anything the old socket queued run

            assertNotNull(AppSession.currentUser());
            assertTrue(FxTestSupport.onFx(SessionRaceTest::onMain));
            assertFalse(shows(LOST));
        }
    }

    @Test
    void s01CannotBeLeftWhileLoginWaits() throws Exception {
        clickLogin();
        try (Peer peer = accept()) {
            long login = peer.read("LOGIN"); // the server is slow: no answer yet
            assertEquals(List.of(true, true, true), FxTestSupport.onFx(SessionRaceTest::s01Disabled));

            peer.fail(login, "UNAUTHENTICATED");
            waitFor(() -> shows("Tên đăng nhập hoặc mật khẩu không đúng."));
            assertEquals(List.of(false, false, false), FxTestSupport.onFx(SessionRaceTest::s01Disabled));
        }
    }

    @Test
    void serverDownKeepsS01AndItsError() throws Exception {
        server.close();

        clickLogin();
        waitFor(() -> shows("Không kết nối được máy chủ. Thử lại."));
        FxTestSupport.onFx(() -> null); // a "Mất kết nối" screen would be queued by now

        assertFalse(shows(LOST));
        assertEquals("an_nguyen", FxTestSupport.onFx(() ->
                ((TextField) stage.getScene().getRoot().lookup("#usernameField")).getText()));
    }

    /** {@code end} sends the frame that ends the session while the {@code LOGIN} callback waits for the FX thread. */
    private void sessionEndsBeforeTheMainWindow(Consumer<Peer> end, String notice) throws Exception {
        ServerConnection connection = AppSession.connection();
        CountDownLatch ended = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        connection.onPush("FORCE_LOGOUT", payload -> ended.countDown());
        connection.onClosed(cause -> {
            ended.countDown();
            closed.countDown();
        });

        clickLogin();
        CountDownLatch release = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                release.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try (Peer peer = accept()) {
            peer.answer(peer.read("LOGIN"), PROFILE);
            end.accept(peer);
            assertTrue(ended.await(5, TimeUnit.SECONDS));
        } finally {
            release.countDown();
        }

        waitFor(() -> shows(notice));
        assertNull(AppSession.currentUser());
        assertFalse(FxTestSupport.onFx(SessionRaceTest::onMain));

        // The server closes the socket after FORCE_LOGOUT too; the next login opens a new one.
        assertTrue(closed.await(5, TimeUnit.SECONDS));
        try (Peer fresh = logIn()) {
            // Checked while the socket is open: closing it first lets the reader clear the user (PR #18 review).
            assertNotNull(AppSession.currentUser());
        }
    }

    /** Logs in from S01 and waits for the main window; returns the server side of the socket. */
    private Peer logIn() throws Exception {
        clickLogin();
        Peer peer = accept();
        peer.answer(peer.read("LOGIN"), PROFILE);
        waitFor(SessionRaceTest::onMain);
        return peer;
    }

    private static void clickLogin() throws Exception {
        FxTestSupport.onFx(() -> {
            Node root = stage.getScene().getRoot();
            ((TextField) root.lookup("#usernameField")).setText("an_nguyen");
            ((TextField) root.lookup("#passwordField")).setText("matkhau123");
            ((Button) root.lookup("#loginButton")).fire();
            return null;
        });
    }

    private Peer accept() throws IOException {
        return new Peer(server.accept());
    }

    /** Disabled state of the login button, "Quên mật khẩu?" and "Tạo tài khoản". */
    private static List<Boolean> s01Disabled() {
        Node root = stage.getScene().getRoot();
        return List.of(root.lookup("#loginButton").isDisabled(), root.lookup("#forgotPasswordLink").isDisabled(),
                root.lookup("#registerLink").isDisabled());
    }

    private static boolean onMain() {
        return stage.getScene().getRoot().getUserData() instanceof MainController;
    }

    private static Button railButton(String tooltip) {
        return stage.getScene().getRoot().lookupAll(".rail-button").stream()
                .filter(n -> n instanceof Button b && b.getTooltip() != null
                        && tooltip.equals(b.getTooltip().getText()))
                .map(Button.class::cast)
                .findFirst().orElseThrow();
    }

    private static boolean shows(String text) throws Exception {
        return FxTestSupport.onFx(() -> stage.getScene().getRoot().lookupAll(".label").stream()
                .anyMatch(n -> text.equals(((Label) n).getText()) && n.isVisible()
                        && (n.getParent() == null || n.getParent().isVisible())));
    }

    private static void waitFor(Callable<Boolean> condition) throws Exception {
        for (int i = 0; i < 100; i++) {
            if (condition.call()) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Condition not met within 5 s");
    }

    /** Server side of one client socket: reads requests, writes answers and pushes. */
    private static final class Peer implements AutoCloseable {

        private final Socket socket;
        private final BufferedReader in;
        private final Writer out;

        Peer(Socket socket) throws IOException {
            this.socket = socket;
            socket.setSoTimeout(5000);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            out = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
        }

        /** Reads the next request, checks its type and returns its {@code reqId}. */
        long read(String type) throws IOException {
            String line = in.readLine();
            assertNotNull(line);
            assertTrue(line.contains("\"type\":\"" + type + "\""), line);
            Matcher reqId = REQ_ID.matcher(line);
            assertTrue(reqId.find(), line);
            return Long.parseLong(reqId.group(1));
        }

        /** Like {@link #read}, but first skips what the main window loads by itself (S04 asks for friends and chats). */
        long readSkipping(String type) throws IOException {
            String line = in.readLine();
            while (line != null && !line.contains("\"type\":\"" + type + "\"")) {
                line = in.readLine();
            }
            assertNotNull(line, "no " + type);
            Matcher reqId = REQ_ID.matcher(line);
            assertTrue(reqId.find(), line);
            return Long.parseLong(reqId.group(1));
        }

        void answer(long reqId, String payload) {
            send("{\"reqId\":" + reqId + ",\"ok\":true,\"payload\":" + payload + "}");
        }

        void fail(long reqId, String code) {
            send("{\"reqId\":" + reqId + ",\"ok\":false,\"error\":{\"code\":\"" + code + "\",\"message\":\"x\"}}");
        }

        void push(String type) {
            send("{\"type\":\"" + type + "\",\"payload\":{}}");
        }

        private void send(String frame) {
            try {
                out.write(frame + "\n");
                out.flush();
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        }

        @Override
        public void close() {
            try {
                socket.close();
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        }
    }
}
