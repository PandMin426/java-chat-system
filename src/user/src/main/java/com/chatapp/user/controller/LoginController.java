package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

/** S01 Đăng nhập (UC-02). */
public class LoginController {

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private HBox noticeBox;
    @FXML
    private Label noticeLabel;
    @FXML
    private Button loginButton;
    @FXML
    private Hyperlink forgotPasswordLink;
    @FXML
    private Hyperlink registerLink;

    /** Fills the username (after registering) and shows a note (after registering or being logged out). */
    public void prefill(String username, String notice) {
        if (username != null) {
            usernameField.setText(username);
            Platform.runLater(passwordField::requestFocus);
        }
        if (notice != null) {
            noticeLabel.setText(notice);
            noticeBox.setVisible(true);
            noticeBox.setManaged(true);
        }
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            showError("Nhập tên đăng nhập và mật khẩu.");
            return;
        }
        showError(null);
        setBusy(true);
        long ticket = AppSession.beginLogin();
        AuthApi.login(username, password).whenComplete((result, error) -> {
            if (error == null && AppSession.completeLogin(ticket, result.profile())) {
                AppSession.registerDevice(ticket);
            }
            Platform.runLater(() -> {
                setBusy(false);
                if (error != null) {
                    ServerException e = ErrorText.server(error);
                    // UC-02 2a: never say which of the two was wrong
                    showError(e != null && "UNAUTHENTICATED".equals(e.code())
                            ? "Tên đăng nhập hoặc mật khẩu không đúng." : ErrorText.of(error));
                    return;
                }
                // FORCE_LOGOUT or a lost connection may have ended the session while this waited in the FX queue.
                if (AppSession.isCurrent(ticket)) {
                    Navigator.showMain("ChatView");
                }
            });
        });
    }

    @FXML
    private void onRegister() {
        Navigator.showAuth("RegisterView");
    }

    @FXML
    private void onForgotPassword() {
        Navigator.showAuth("ForgotPasswordView");
    }

    /** While LOGIN waits, S01 cannot be left: coming back would send a second LOGIN on the same socket (PR #18 review). */
    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        forgotPasswordLink.setDisable(busy);
        registerLink.setDisable(busy);
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(text != null);
        errorLabel.setManaged(text != null);
    }
}
