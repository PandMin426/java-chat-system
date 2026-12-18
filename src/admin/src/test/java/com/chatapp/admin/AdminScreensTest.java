package com.chatapp.admin;

import com.chatapp.admin.net.KickClient;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Labeled;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S10–S14 against a throw-away schema (see {@link TestDb}): real login, real rows, dialogs that write. */
class AdminScreensTest {

    private static TestDb test;
    private Stage stage;

    @BeforeAll
    static void open() throws Exception {
        test = TestDb.create();
        AdminSession.useDb(test.db);
        FxTestSupport.startToolkit();
    }

    @AfterAll
    static void close() throws Exception {
        AdminSession.signOut();
        AdminSession.useDb(null);
        if (test != null) {
            test.close();
        }
    }

    @BeforeEach
    void openLogin() throws Exception {
        AdminSession.signOut();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            AdminNavigator.init(s);
            s.setScene(AdminNavigator.scene(AdminNavigator.load("AdminLoginView"), AdminNavigator.WIDTH, AdminNavigator.HEIGHT));
            return s;
        });
    }

    @AfterEach
    void closeWindows() throws Exception {
        FxTestSupport.onFx(() -> {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w instanceof Stage s) {
                    s.close();
                }
            }
            return null;
        });
    }

    @Test
    void onlyAnAdminGetsIn() throws Exception {
        login("demo_an", "DemoAn2026");
        waitShows("Tài khoản không có quyền quản trị.");
        login("demo_admin", "wrong-pass1");
        waitShows("Tên đăng nhập hoặc mật khẩu không đúng.");
        login("demo_admin", "DemoAdmin2026");
        waitShows("Thêm người dùng");
    }

    @Test
    void usersScreenSearchesAndAddsAUser() throws Exception {
        signIn();
        type(root(), "Họ tên hoặc tên đăng nhập", "fx_");
        FxTestSupport.waitUntil("3 fx_ rows", () -> table(root()).getItems().size() == 3);
        waitShows("3 tài khoản · không gồm tài khoản đã xóa");

        click(root(), "Thêm người dùng");
        Parent form = lastDialog();
        FxTestSupport.onFx(() -> {
            List<TextInputControl> fields = FxTestSupport.nodes(form).stream()
                    .filter(n -> n instanceof TextInputControl).map(n -> (TextInputControl) n).toList();
            fields.get(0).setText("fx_binh");          // username, already taken
            fields.get(1).setText("Người Thêm Mới");
            fields.get(2).setText("ui_new@example.test");
            return null;
        });
        click(form, "Tạo tài khoản");
        waitShows("Tên đăng nhập đã tồn tại.");
        FxTestSupport.onFx(() -> {
            ((TextInputControl) FxTestSupport.nodes(form).stream().filter(n -> n instanceof TextInputControl)
                    .findFirst().orElseThrow()).setText("fx_ui_new");
            return null;
        });
        click(form, "Tạo tài khoản");
        FxTestSupport.waitUntil("4 fx_ rows after adding", () -> table(root()).getItems().size() == 4);
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE username = 'fx_ui_new' AND must_change_password"));
    }

    @Test
    void loginLogFiltersByDateRange() throws Exception {
        signIn();
        click(root(), "Nhật ký đăng nhập");
        FxTestSupport.onFx(() -> {
            List<DatePicker> pickers = FxTestSupport.nodes(root()).stream().filter(n -> n instanceof DatePicker)
                    .map(n -> (DatePicker) n).toList();
            pickers.get(0).setValue(LocalDate.of(2026, 11, 1));
            pickers.get(1).setValue(LocalDate.of(2026, 11, 30));
            return null;
        });
        type(root(), "Tên đăng nhập hoặc họ tên", "fx_an");
        waitShows("3 lượt đăng nhập");
    }

    @Test
    void groupsScreenCountsGroups() throws Exception {
        signIn();
        click(root(), "Nhóm chat");
        type(root(), "Lọc theo tên nhóm", "nhóm fx");
        waitShows("2 nhóm");
        waitShows("Thành viên · 3");
    }

    /** S14 (admin-spam): filter, "Bỏ qua", "Khóa tài khoản" with no ChatServer running → the kick warning line. */
    @Test
    void spamScreenDismissesAndLocksFromAReport() throws Exception {
        test.execute("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES ('s14_bad', 's14_bad@example.test', 'x', 'Người Gửi Rác', 'SELF_REGISTERED'),
                       ('s14_ok', 'baonham@example.test', 'x', 'Người Bị Báo Nhầm', 'SELF_REGISTERED');
                INSERT INTO spam_reports (reporter_id, reported_user_id, reason)
                SELECT r.user_id, t.user_id, v.reason
                FROM (VALUES ('fx_an', 's14_bad', 'Quảng cáo'), ('fx_chi', 's14_bad', 'Lừa đảo'),
                             ('fx_an', 's14_ok', 'Khác')) AS v(reporter, reported, reason)
                JOIN users r ON r.username = v.reporter
                JOIN users t ON t.username = v.reported
                """);
        useNoChatServer();
        signIn();
        click(root(), "Báo cáo spam");
        type(root(), "Tên đăng nhập hoặc email người bị báo cáo", "s14_");
        waitShows("3 báo cáo");

        // Excel 4.2: s14_ok found by its email, which does not contain the username.
        type(root(), "Tên đăng nhập hoặc email người bị báo cáo", "baonham@");
        waitShows("1 báo cáo");
        FxTestSupport.waitUntil("email under the name", () -> cells("Người Bị Báo Nhầm · baonham@example.test") == 1);
        FxTestSupport.waitUntil("one dismiss button", () -> buttons("Bỏ qua").size() == 1);
        FxTestSupport.onFx(() -> {
            buttons("Bỏ qua").get(0).fire();
            return null;
        });
        FxTestSupport.waitUntil("dismissed badge", () -> cells("Đã bỏ qua") == 1);
        assertEquals(1, test.count("""
                SELECT count(*) FROM spam_reports r JOIN users u ON u.user_id = r.reported_user_id
                WHERE u.username = 's14_ok' AND r.status = 'DISMISSED'
                """));

        type(root(), "Tên đăng nhập hoặc email người bị báo cáo", "s14_bad");
        waitShows("2 báo cáo");
        FxTestSupport.waitUntil("two lock buttons", () -> buttons("Khóa tài khoản").size() == 2);
        fireAndConfirm("Khóa tài khoản");
        waitShows("Đã khóa s14_bad nhưng chưa ngắt được phiên đang mở (không kết nối được ChatServer). "
                + "Người này bị chặn ở lệnh kế tiếp hoặc lần đăng nhập sau.");
        FxTestSupport.waitUntil("both rows resolved", () -> cells("Đã xử lý · đã khóa") == 2);
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE username = 's14_bad' AND account_status = 'LOCKED'"));
        AdminSession.useKickClient(null);
    }

    /** S11 "Khóa" also sends ADMIN_KICK; with no ChatServer the warning stays after the page reloads. */
    @Test
    void usersScreenLockWarnsWhenTheKickFails() throws Exception {
        test.execute("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source)
                VALUES ('s11_lock', 's11_lock@example.test', 'x', 'Người Sắp Bị Khóa', 'SELF_REGISTERED')
                """);
        useNoChatServer();
        signIn();
        type(root(), "Họ tên hoặc tên đăng nhập", "s11_lock");
        waitShows("1 tài khoản · không gồm tài khoản đã xóa");
        FxTestSupport.waitUntil("Khóa enabled", () -> buttons("Khóa").size() == 1 && !buttons("Khóa").get(0).isDisabled());
        fireAndConfirm("Khóa");
        waitShows("Đã khóa s11_lock nhưng chưa ngắt được phiên đang mở (không kết nối được ChatServer). "
                + "Người này bị chặn ở lệnh kế tiếp hoặc lần đăng nhập sau.");
        waitShows("Mở khóa");
        assertEquals(1, test.count("SELECT count(*) FROM users WHERE username = 's11_lock' AND account_status = 'LOCKED'"));
        AdminSession.useKickClient(null);
    }

    /** T19: ChatServer ACKs RESET_PASSWORD, the dialog closes and AdminApp writes only the audit row. */
    @Test
    void resetDialogSendsTheEmailThroughChatServer() throws Exception {
        addUser("s11c_mail", "ACTIVE");
        try (ServerSocket server = new ServerSocket(0)) {
            CompletableFuture<String> request = CompletableFuture.supplyAsync(() -> {
                try (Socket socket = server.accept()) {
                    String line = new BufferedReader(new InputStreamReader(socket.getInputStream(),
                            StandardCharsets.UTF_8)).readLine();
                    socket.getOutputStream().write("""
                            {"type":"RESET_PASSWORD","reqId":1,"ok":true,"payload":{"message":"x"}}
                            """.getBytes(StandardCharsets.UTF_8));
                    return line;
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
            AdminSession.useKickClient(new KickClient("localhost", server.getLocalPort(), "TestToken"));
            Parent dialog = openResetDialog("s11c_mail");
            click(dialog, "Gửi mật khẩu ngẫu nhiên qua email");
            String sent = request.get(5, TimeUnit.SECONDS);
            assertTrue(sent.contains("\"RESET_PASSWORD\"") && sent.contains("\"s11c_mail@example.test\"")
                    && !sent.contains("adminToken"), sent);
            FxTestSupport.waitUntil("dialog closed", () -> !shows("Hoặc gửi mật khẩu ngẫu nhiên qua email"));
        } finally {
            AdminSession.useKickClient(null);
        }
        assertEquals(1, test.count("""
                SELECT count(*) FROM admin_audit_log a JOIN users u ON u.user_id = a.target_user_id
                WHERE u.username = 's11c_mail' AND a.event_type = 'PASSWORD_RESET' AND a.detail = 'Gửi qua email'
                """));
    }

    /** No ChatServer: one line in the dialog and no audit row. */
    @Test
    void resetDialogEmailShowsTheErrorWithoutAChatServer() throws Exception {
        addUser("s11c_nosrv", "ACTIVE");
        useNoChatServer();
        try {
            Parent dialog = openResetDialog("s11c_nosrv");
            click(dialog, "Gửi mật khẩu ngẫu nhiên qua email");
            waitShows("Không kết nối được ChatServer. Mật khẩu chưa đổi.");
        } finally {
            AdminSession.useKickClient(null);
        }
        assertEquals(0, test.count("""
                SELECT count(*) FROM admin_audit_log a JOIN users u ON u.user_id = a.target_user_id
                WHERE u.username = 's11c_nosrv' AND a.event_type = 'PASSWORD_RESET'
                """));
    }

    /** A locked account cannot get the mail (the server would answer VALIDATION). */
    @Test
    void resetDialogDisablesEmailForALockedUser() throws Exception {
        addUser("s11c_locked", "LOCKED");
        Parent dialog = openResetDialog("s11c_locked");
        waitShows("Tài khoản đang khóa nên không gửi mật khẩu qua email được.");
        assertTrue(FxTestSupport.onFx(() -> FxTestSupport.nodes(dialog).stream()
                .anyMatch(n -> n instanceof ButtonBase b && "Gửi mật khẩu ngẫu nhiên qua email".equals(b.getText())
                        && b.isDisabled())));
    }

    private static void addUser(String username, String status) throws Exception {
        test.execute("""
                INSERT INTO users (username, email, password_hash, full_name, registration_source, account_status)
                VALUES ('%1$s', '%1$s@example.test', 'x', 'Người Thử S11c', 'SELF_REGISTERED', '%2$s')
                """.formatted(username, status));
    }

    /** Signs in, finds the user on S11, selects the row and opens "Đặt lại mật khẩu". */
    private Parent openResetDialog(String username) throws Exception {
        signIn();
        type(root(), "Họ tên hoặc tên đăng nhập", username);
        waitShows("1 tài khoản · không gồm tài khoản đã xóa");
        FxTestSupport.onFx(() -> {
            table(root()).getSelectionModel().select(0);
            return null;
        });
        click(root(), "Đặt lại mật khẩu");
        FxTestSupport.waitUntil("reset dialog", () -> shows("Hoặc gửi mật khẩu ngẫu nhiên qua email"));
        return lastDialog();
    }

    /** KickClient aimed at a port nobody listens on. */
    private static void useNoChatServer() throws Exception {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        AdminSession.useKickClient(new KickClient("localhost", closedPort, "TestToken"));
    }

    /** The lock dialog blocks in showAndWait, so the click is not awaited; then OK is pressed in the dialog. */
    private void fireAndConfirm(String button) throws Exception {
        FxTestSupport.onFx(() -> {
            Platform.runLater(() -> buttons(button).get(0).fire());
            return null;
        });
        FxTestSupport.waitUntil("dialog after \"" + button + "\"", () -> dialogPane() != null);
        FxTestSupport.onFx(() -> {
            ((ButtonBase) dialogPane().lookupButton(ButtonType.OK)).fire();
            return null;
        });
    }

    /** Buttons with this text, after a layout pass: the main stage is never shown, so table cells need one. */
    private List<ButtonBase> buttons(String text) {
        layoutMain();
        return screenNodes().stream().filter(n -> n instanceof ButtonBase b && text.equals(b.getText()))
                .map(n -> (ButtonBase) n).toList();
    }

    /** Labels with this text (table cells included), after a layout pass. */
    private long cells(String text) {
        layoutMain();
        return screenNodes().stream().filter(n -> n instanceof Labeled l && text.equals(l.getText())).count();
    }

    private void layoutMain() {
        root().applyCss();
        root().layout();
    }

    private DialogPane dialogPane() {
        return screenNodes().stream().filter(n -> n instanceof DialogPane).map(n -> (DialogPane) n)
                .findFirst().orElse(null);
    }

    private void signIn() throws Exception {
        login("demo_admin", "DemoAdmin2026");
        waitShows("Thêm người dùng");
    }

    private void login(String username, String password) throws Exception {
        type(root(), "Tên đăng nhập quản trị", username);
        type(root(), "Mật khẩu", password);
        click(root(), "Đăng nhập");
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    private static Parent lastDialog() throws Exception {
        return FxTestSupport.onFx(() -> ((Stage) Window.getWindows().get(Window.getWindows().size() - 1))
                .getScene().getRoot());
    }

    @SuppressWarnings("unchecked")
    private static TableView<Object> table(Parent root) {
        return (TableView<Object>) FxTestSupport.nodes(root).stream().filter(n -> n instanceof TableView<?>)
                .findFirst().orElseThrow();
    }

    private static void type(Parent root, String prompt, String text) throws Exception {
        FxTestSupport.onFx(() -> {
            TextInputControl field = (TextInputControl) FxTestSupport.nodes(root).stream()
                    .filter(n -> n instanceof TextInputControl t && prompt.equals(t.getPromptText()))
                    .findFirst().orElseThrow(() -> new AssertionError("no field \"" + prompt + "\""));
            field.setText(text);
            return null;
        });
    }

    private static void click(Parent root, String text) throws Exception {
        FxTestSupport.onFx(() -> {
            ((ButtonBase) FxTestSupport.nodes(root).stream()
                    .filter(n -> n instanceof ButtonBase b && text.equals(b.getText()))
                    .findFirst().orElseThrow(() -> new AssertionError("no button \"" + text + "\""))).fire();
            return null;
        });
    }

    private void waitShows(String text) throws Exception {
        try {
            FxTestSupport.waitUntil("\"" + text + "\" on screen", () -> shows(text));
        } catch (AssertionError e) {
            throw new AssertionError(e.getMessage() + "; labels on screen: " + FxTestSupport.onFx(this::labels));
        }
    }

    /**
     * Every node of the main stage and of every open dialog. The main stage is never shown, so
     * {@link Window#getWindows()} does not list it.
     */
    private List<Node> screenNodes() {
        return Stream.concat(Stream.of(stage), Window.getWindows().stream()).distinct()
                .filter(w -> w.getScene() != null)
                .flatMap(w -> FxTestSupport.nodes(w.getScene().getRoot()).stream()).toList();
    }

    private List<String> labels() {
        return screenNodes().stream()
                .filter(n -> n instanceof Labeled l && l.getText() != null && !l.getText().isBlank())
                .map(n -> ((Labeled) n).getText()).toList();
    }

    /** Looks in the main stage and every open dialog, also in tab titles. */
    private boolean shows(String text) {
        return screenNodes().stream().anyMatch(n -> n instanceof Labeled l && text.equals(l.getText())
                || n instanceof TabPane t && t.getTabs().stream().anyMatch(tab -> text.equals(tab.getText())));
    }
}
