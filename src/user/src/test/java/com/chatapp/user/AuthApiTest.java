package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthApi.LoginResult;
import com.chatapp.user.api.AuthApi.RegisterRequest;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** AuthApi against the mock server, plus what AppSession does when the server ends the session. */
class AuthApiTest {

    private static Stage stage;

    @BeforeAll
    static void startToolkit() throws Exception {
        FxTestSupport.startToolkit();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            Navigator.init(s);
            s.setScene(Navigator.scene(Navigator.load("ProfileView"), 400, 300));
            return s;
        });
    }

    @BeforeEach
    void openSession() throws Exception {
        Path config = Files.createTempFile("chat", ".properties");
        Files.writeString(config, "chat.mock=true\n");
        System.setProperty("chat.config", config.toString());
        AppSession.open(AppConfig.load());
        System.clearProperty("chat.config");
        Files.delete(config);
    }

    @AfterEach
    void closeSession() {
        AppSession.close();
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(2, TimeUnit.SECONDS);
    }

    private static ServerException failure(CompletableFuture<?> future) {
        ExecutionException e = assertThrows(ExecutionException.class, () -> get(future));
        return assertInstanceOf(ServerException.class, e.getCause());
    }

    private static RegisterRequest request(String username, String email) {
        return new RegisterRequest(username, "Trần Thị Bình", email, "matkhau123", null, null, null);
    }

    /** Waits until the window shows a label with exactly this text. */
    private static boolean screenShows(String text) throws Exception {
        for (int i = 0; i < 40; i++) {
            boolean found = FxTestSupport.onFx(() -> stage.getScene().getRoot().lookupAll(".label").stream()
                    .anyMatch(n -> text.equals(((Label) n).getText())));
            if (found) {
                return true;
            }
            Thread.sleep(50);
        }
        return false;
    }

    @Test
    void loginReturnsTheAccount() throws Exception {
        LoginResult user = get(AuthApi.login("an_nguyen", "matkhau123")).profile();

        assertEquals("an_nguyen", user.username());
        assertEquals("Nguyễn Văn An", user.fullName());
    }

    @Test
    void usernameIgnoresCase() throws Exception {
        assertEquals("an_nguyen", get(AuthApi.login("AN_Nguyen", "matkhau123")).profile().username());
    }

    @Test
    void wrongPasswordOrUnknownUserGiveTheSameCode() {
        assertEquals("UNAUTHENTICATED", failure(AuthApi.login("an_nguyen", "sai_mat_khau1")).code());
        assertEquals("UNAUTHENTICATED", failure(AuthApi.login("khong_co", "matkhau123")).code());
    }

    @Test
    void lockedAccountIsRejectedOnlyWithTheRightPassword() {
        assertEquals("LOCKED", failure(AuthApi.login("cuong_le", "matkhau123")).code());
        assertEquals("UNAUTHENTICATED", failure(AuthApi.login("cuong_le", "sai_mat_khau1")).code());
    }

    @Test
    void registeredAccountCanLogIn() throws Exception {
        get(AuthApi.register(request("binh_tran", "binh.tran@gmail.com")));

        assertEquals("Trần Thị Bình", get(AuthApi.login("binh_tran", "matkhau123")).profile().fullName());
    }

    @Test
    void takenUsernameOrEmailNamesTheField() {
        ServerException username = failure(AuthApi.register(request("An_Nguyen", "moi@gmail.com")));
        ServerException email = failure(AuthApi.register(request("binh_tran", "AN.NGUYEN@gmail.com")));

        assertEquals("CONFLICT", username.code());
        assertEquals("username", username.field());
        assertEquals("CONFLICT", email.code());
        assertEquals("email", email.field());
    }

    /** Logs in the way S01 does: ticket first, then the user from the answer. */
    private static void logIn() throws Exception {
        long ticket = AppSession.beginLogin();
        assertTrue(AppSession.completeLogin(ticket, get(AuthApi.login("an_nguyen", "matkhau123")).profile()));
    }

    @Test
    void logoutSucceeds() throws Exception {
        logIn();

        assertNull(get(AuthApi.logout()));
        assertNull(AppSession.currentUser());
    }

    @Test
    void errorTextExplainsCommonCodes() {
        assertEquals("Tài khoản đã bị khóa. Liên hệ quản trị viên.",
                ErrorText.of(new ServerException("LOCKED", "x")));
        assertEquals("Tài khoản quản trị chỉ dùng AdminApp.", ErrorText.of(new ServerException("FORBIDDEN", "x")));
        assertEquals("Không kết nối được máy chủ. Thử lại.", ErrorText.of(new IllegalStateException()));
    }

    @Test
    void forceLogoutClearsTheUserAndExplainsWhy() throws Exception {
        logIn();

        ((MockServerConnection) AppSession.connection()).push("FORCE_LOGOUT", null);

        assertTrue(screenShows("Tài khoản của bạn vừa đăng nhập ở máy khác."));
        assertNull(AppSession.currentUser());
    }

    @Test
    void lostConnectionSendsTheUserBackToLogin() throws Exception {
        logIn();

        AppSession.connection().close();

        assertTrue(screenShows("Mất kết nối máy chủ. Hãy đăng nhập lại."));
        assertNull(AppSession.currentUser());
    }
}
