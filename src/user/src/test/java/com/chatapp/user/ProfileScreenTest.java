package com.chatapp.user;

import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthApi.Profile;
import com.chatapp.user.api.AuthRules;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S09 Hồ sơ and the D9 reminder on the mock server (UC-05, UC-06). Each test starts from fresh mock accounts. */
class ProfileScreenTest {

    private static final int INFO = 0;
    private static final int PASSWORD = 1;

    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void openSession() throws Exception {
        FxTestSupport.openMockSession();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            Navigator.init(s);
            s.setScene(Navigator.scene(Navigator.load("LoginView"), Navigator.WIDTH, Navigator.HEIGHT));
            return s;
        });
    }

    @AfterEach
    void closeAll() throws Exception {
        FxTestSupport.onFx(() -> {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w instanceof Stage s) {
                    s.close();
                }
            }
            return null;
        });
        AppSession.close();
    }

    @Test
    void profileShowsTheLoggedInUser() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            // Same rule as S06 (ChatViews.initials): first letters of the first and last word.
            assertEquals("NA", label("#avatarLabel").getText());
            assertEquals("Nguyễn Văn An", label("#nameLabel").getText());
            assertEquals("an_nguyen · tham gia 12/09/2026", label("#accountLabel").getText());
            assertEquals("an_nguyen", text(INFO, "#usernameField"));
            assertTrue(field(INFO, "#usernameField").isDisabled());
            assertEquals("Nguyễn Văn An", text(INFO, "#fullNameField"));
            assertEquals("an.nguyen@gmail.com", text(INFO, "#emailField"));
            assertEquals(LocalDate.of(2004, 5, 12), ((DatePicker) node(INFO, "#birthDatePicker")).getValue());
            assertEquals("Nam", ((ComboBox<?>) node(INFO, "#genderBox")).getValue());
            assertEquals("227 Nguyễn Văn Cừ, Quận 5, TP.HCM", text(INFO, "#addressField"));
            return null;
        });
    }

    @Test
    void saveKeepsTheNewValuesAndUpdatesTheHeader() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            field(INFO, "#fullNameField").setText("  Trần Văn An ");
            field(INFO, "#addressField").setText("");
            button(INFO, "Lưu thay đổi").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> node(INFO, "#infoNotice").isVisible()));
        FxTestSupport.onFx(() -> {
            assertEquals("Trần Văn An", label("#nameLabel").getText());
            assertEquals("TA", label("#avatarLabel").getText());
            assertEquals("Trần Văn An", AppSession.currentUser().fullName());
            assertNull(AppSession.currentUser().address());
            return null;
        });
        assertEquals("Trần Văn An", AuthApi.login("an_nguyen", "matkhau123").get(2, TimeUnit.SECONDS)
                .profile().fullName());
    }

    @Test
    void takenEmailShowsUnderTheEmailField() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            field(INFO, "#emailField").setText("cuong.le@gmail.com");
            button(INFO, "Lưu thay đổi").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Email đã được dùng cho tài khoản khác."
                .equals(shownText(INFO, "#emailError"))));
        FxTestSupport.onFx(() -> {
            assertFalse(node(INFO, "#infoNotice").isVisible());
            assertEquals("an.nguyen@gmail.com", AppSession.currentUser().email());
            return null;
        });
    }

    @Test
    void invalidFieldsShowTheirErrorsAndNothingIsSent() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            field(INFO, "#fullNameField").setText(" ");
            field(INFO, "#emailField").setText("an.nguyen");
            button(INFO, "Lưu thay đổi").fire();
            assertEquals("Nhập họ tên.", shownText(INFO, "#fullNameError"));
            assertEquals("Email không đúng định dạng.", shownText(INFO, "#emailError"));
            return null;
        });
        Thread.sleep(200);
        FxTestSupport.onFx(() -> {
            assertFalse(node(INFO, "#infoNotice").isVisible());
            assertEquals("Nguyễn Văn An", AppSession.currentUser().fullName());
            return null;
        });
    }

    @Test
    void undoPutsBackTheSavedValues() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            field(INFO, "#fullNameField").setText("");
            field(INFO, "#emailField").setText("x");
            button(INFO, "Lưu thay đổi").fire();
            button(INFO, "Hoàn tác").fire();
            assertEquals("Nguyễn Văn An", text(INFO, "#fullNameField"));
            assertEquals("an.nguyen@gmail.com", text(INFO, "#emailField"));
            assertNull(shownText(INFO, "#fullNameError"));
            assertNull(shownText(INFO, "#emailError"));
            return null;
        });
    }

    @Test
    void passwordFieldsAreCheckedBeforeSending() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            button(PASSWORD, "Đổi mật khẩu").fire();
            assertEquals("Nhập mật khẩu hiện tại.", shownText(PASSWORD, "#currentPasswordError"));
            assertEquals("Mật khẩu cần ít nhất 8 ký tự, có cả chữ và số.", shownText(PASSWORD, "#newPasswordError"));

            typePasswords("matkhau123", "matkhau123", "matkhau124");
            button(PASSWORD, "Đổi mật khẩu").fire();
            assertNull(shownText(PASSWORD, "#currentPasswordError"));
            assertEquals("Mật khẩu mới phải khác mật khẩu hiện tại.", shownText(PASSWORD, "#newPasswordError"));
            assertEquals("Mật khẩu nhập lại không khớp.", shownText(PASSWORD, "#confirmPasswordError"));
            return null;
        });
    }

    @Test
    void wrongCurrentPasswordShowsUnderItsField() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            typePasswords("sai_mat_khau1", "matkhau456", "matkhau456");
            button(PASSWORD, "Đổi mật khẩu").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Mật khẩu hiện tại không đúng."
                .equals(shownText(PASSWORD, "#currentPasswordError"))));
        FxTestSupport.onFx(() -> {
            assertEquals("matkhau456", text(PASSWORD, "#newPasswordField"));
            assertEquals("an_nguyen", AppSession.currentUser().username());
            return null;
        });
    }

    @Test
    void changedPasswordEndsTheSessionAndAsksToLogInAgain() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            typePasswords("matkhau123", "matkhau456", "matkhau456");
            button(PASSWORD, "Đổi mật khẩu").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> stage.getScene().getRoot().lookup("#loginButton") != null));
        FxTestSupport.onFx(() -> {
            assertNull(AppSession.currentUser());
            assertTrue(labelShown("Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.", stage.getScene().getRoot()));
            assertEquals("an_nguyen", ((TextField) stage.getScene().getRoot().lookup("#usernameField")).getText());
            return null;
        });
        assertEquals("an_nguyen", AuthApi.login("an_nguyen", "matkhau456").get(2, TimeUnit.SECONDS)
                .profile().username());
    }

    @Test
    void serverFieldErrorShowsUnderThatField() throws Exception {
        showProfile("an_nguyen");
        ((MockServerConnection) AppSession.connection()).handle("UPDATE_PROFILE", payload -> {
            throw new ServerException("VALIDATION", "Ngày sinh không hợp lệ.", "birthDate");
        });

        FxTestSupport.onFx(() -> {
            button(INFO, "Lưu thay đổi").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Ngày sinh không hợp lệ.".equals(shownText(INFO, "#birthDateError"))));
        FxTestSupport.onFx(() -> {
            assertNull(shownText(INFO, "#genderError"));
            assertNull(shownText(INFO, "#infoError"));
            return null;
        });
    }

    @Test
    void reminderIsHiddenWhenThePasswordNeedNotChange() throws Exception {
        showProfile("an_nguyen");

        FxTestSupport.onFx(() -> {
            assertFalse(reminder().isVisible());
            assertFalse(reminder().isManaged());
            return null;
        });
    }

    @Test
    void reminderLinkOpensThePasswordTab() throws Exception {
        showProfile("reset_demo");

        FxTestSupport.onFx(() -> {
            assertTrue(reminder().isVisible());
            assertTrue(labelShown("Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới.", reminder()));
            assertEquals(INFO, tabs().getSelectionModel().getSelectedIndex());
            ((ButtonBase) reminder().lookup(".hyperlink")).fire();
            assertEquals(PASSWORD, tabs().getSelectionModel().getSelectedIndex());
            assertTrue(((ToggleButton) stage.getScene().getRoot().lookup("#profileButton")).isSelected());
            return null;
        });
    }

    @Test
    void aSaveAnsweredAfterLogoutDoesNotBringTheUserBack() throws Exception {
        saveAnsweredLate(() -> {
        });

        assertNull(AppSession.currentUser());
    }

    @Test
    void aSaveAnsweredAfterAnotherLoginKeepsTheNewUser() throws Exception {
        saveAnsweredLate(() -> logIn("reset_demo", "matkhau123"));

        Profile user = AppSession.currentUser();
        assertEquals("reset_demo", user.username());
        assertFalse(user.fullName().equals("Trần Văn An"));
    }

    @Test
    void aBirthDateAfterTodayIsRefusedAndNothingIsSent() throws Exception {
        showProfile("an_nguyen");
        LocalDate tomorrow = LocalDate.now(AuthRules.BIRTH_DATE_ZONE).plusDays(1);

        FxTestSupport.onFx(() -> {
            ((DatePicker) node(INFO, "#birthDatePicker")).setValue(tomorrow);
            button(INFO, "Lưu thay đổi").fire();
            assertEquals("Ngày sinh không được sau hôm nay.", shownText(INFO, "#birthDateError"));
            return null;
        });

        Thread.sleep(300);
        FxTestSupport.onFx(() -> {
            assertFalse(node(INFO, "#infoNotice").isVisible());
            assertEquals(LocalDate.of(2004, 5, 12), AppSession.currentUser().birthDate());
            return null;
        });
        assertEquals(LocalDate.of(2004, 5, 12), AuthApi.login("an_nguyen", "matkhau123").get(2, TimeUnit.SECONDS)
                .profile().birthDate());
    }

    /**
     * PR #21 review: Lưu is answered, but before the FX thread handles the answer the user logs out (as Đăng xuất
     * does), then {@code meanwhile} runs. The FX thread is held so the answer waits in its queue.
     */
    private void saveAnsweredLate(ThrowingRunnable meanwhile) throws Exception {
        showProfile("an_nguyen");
        CountDownLatch release = new CountDownLatch(1);
        FxTestSupport.onFx(() -> {
            // Queued before the save, so the answer's FX callback is queued behind it.
            Platform.runLater(() -> {
                try {
                    release.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            field(INFO, "#fullNameField").setText("Trần Văn An");
            button(INFO, "Lưu thay đổi").fire();
            return null;
        });

        // The mock answers in order, so once LOGOUT is answered the save answer is waiting for the FX thread.
        AuthApi.logout().get(2, TimeUnit.SECONDS);
        meanwhile.run();
        release.countDown();
        FxTestSupport.onFx(() -> null);
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    @Test
    void reminderIsGoneAfterLoggingInWithTheNewPassword() throws Exception {
        showProfile("reset_demo");

        FxTestSupport.onFx(() -> {
            ((ButtonBase) reminder().lookup(".hyperlink")).fire();
            typePasswords("matkhau123", "matkhau456", "matkhau456");
            button(PASSWORD, "Đổi mật khẩu").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> stage.getScene().getRoot().lookup("#loginButton") != null));
        logIn("reset_demo", "matkhau456");
        FxTestSupport.onFx(() -> {
            Navigator.showMain("ProfileView");
            assertFalse(reminder().isVisible());
            return null;
        });
    }

    /** Logs in through the API the way S01 does: ticket first, then the user from the answer. */
    private static void logIn(String username, String password) throws Exception {
        long ticket = AppSession.beginLogin();
        assertTrue(AppSession.completeLogin(ticket, AuthApi.login(username, password).get(2, TimeUnit.SECONDS).profile()));
    }

    /** Logs in through the API (as S01 does) and opens S09 in the main window. */
    private void showProfile(String username) throws Exception {
        logIn(username, "matkhau123");
        FxTestSupport.onFx(() -> {
            Navigator.showMain("ProfileView");
            return null;
        });
    }

    private void typePasswords(String current, String next, String confirm) {
        field(PASSWORD, "#currentPasswordField").setText(current);
        field(PASSWORD, "#newPasswordField").setText(next);
        field(PASSWORD, "#confirmPasswordField").setText(confirm);
    }

    /** S09's content. ScrollPane and Tab content have no skin in an unshown window, so go through getContent(). */
    private Parent page() {
        ScrollPane scroll = (ScrollPane) ((BorderPane) stage.getScene().getRoot()).getCenter();
        return (Parent) scroll.getContent();
    }

    private TabPane tabs() {
        return (TabPane) page().lookup(".tab-pane");
    }

    private Node node(int tab, String id) {
        return tabs().getTabs().get(tab).getContent().lookup(id);
    }

    private TextField field(int tab, String id) {
        return (TextField) node(tab, id);
    }

    private String text(int tab, String id) {
        return field(tab, id).getText();
    }

    /** Text of a message label, or {@code null} while it is hidden. */
    private String shownText(int tab, String id) {
        Label label = (Label) node(tab, id);
        return label.isVisible() ? label.getText() : null;
    }

    /** The D9 bar on top of the main window. */
    private Node reminder() {
        return stage.getScene().getRoot().lookup("#passwordReminder");
    }

    private static boolean labelShown(String text, Node parent) {
        return parent.lookupAll(".label").stream().anyMatch(n -> text.equals(((Label) n).getText()));
    }

    private Label label(String id) {
        return (Label) page().lookup(id);
    }

    private ButtonBase button(int tab, String text) {
        return tabs().getTabs().get(tab).getContent().lookupAll(".button").stream()
                .map(n -> (ButtonBase) n)
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button \"" + text + "\""));
    }
}
