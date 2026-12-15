package com.chatapp.admin;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.DatePicker;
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

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** S10–S13 against a throw-away schema (see {@link TestDb}): real login, real rows, dialogs that write. */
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
