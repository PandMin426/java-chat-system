package com.chatapp.user.controller;

import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/**
 * S03 Quên mật khẩu (UC-04). Sends {@code RESET_PASSWORD}; on success goes back to S01 with a note, and after login
 * the D9 banner asks for a new password.
 */
public class ForgotPasswordController {

    @FXML
    private TextField emailField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button sendButton;
    @FXML
    private Hyperlink backLink;

    @FXML
    private void onSend() {
        String email = emailField.getText().trim();
        String error = AuthRules.emailError(email);
        if (error != null) {
            showError(error);
            return;
        }
        showError(null);
        setBusy(true);
        AuthApi.resetPassword(email).whenComplete((result, failure) -> Platform.runLater(() -> {
            setBusy(false);
            if (failure != null) {
                showError(errorText(failure));
                return;
            }
            Navigator.showLogin(null, "Đã gửi mật khẩu mới tới " + AuthRules.maskEmail(email)
                    + ". Hãy kiểm tra hộp thư, đăng nhập rồi đổi mật khẩu.");
        }));
    }

    /** The server words "Email không hợp lệ" (unknown or locked account) and the mail failure itself. */
    private static String errorText(Throwable failure) {
        ServerException e = ErrorText.server(failure);
        boolean own = e != null && ("email".equals(e.field()) || "UNAVAILABLE".equals(e.code()));
        return own ? e.getMessage() : ErrorText.of(failure);
    }

    @FXML
    private void onBack() {
        Navigator.showAuth("LoginView");
    }

    /** While the mail is on its way S03 cannot be left, so a late answer never replaces another screen. */
    private void setBusy(boolean busy) {
        sendButton.setDisable(busy);
        backLink.setDisable(busy);
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(text != null);
        errorLabel.setManaged(text != null);
    }
}
