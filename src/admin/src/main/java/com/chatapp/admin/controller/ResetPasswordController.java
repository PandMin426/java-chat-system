package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.model.UserRow;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * Reset password dialog (UC-36, D10: the admin types the new password; Q7: user must change it). T19 adds the other
 * way: ChatServer mails a random password (Excel admin 1.5).
 */
public class ResetPasswordController {

    private static final String SEND_EMAIL = "Gửi mật khẩu ngẫu nhiên qua email";
    /** SMTP on ChatServer can take several seconds before the ACK. */
    private static final String SENDING = "Đang gửi email…";

    @FXML
    private Label usernameLabel;
    @FXML
    private TextField passwordField;
    @FXML
    private Label emailLabel;
    @FXML
    private Label lockedHint;
    @FXML
    private Button emailButton;
    @FXML
    private Label errorLabel;
    @FXML
    private Button cancelButton;
    @FXML
    private Button saveButton;

    private UserRow user;

    public void setup(UserRow user) {
        this.user = user;
        usernameLabel.setText(user.username());
        passwordField.setText(UserFormController.randomPassword());
        emailLabel.setText(user.email());
        emailButton.setDisable(user.locked());
        lockedHint.setVisible(user.locked());
        lockedHint.setManaged(user.locked());
    }

    @FXML
    private void onRandomPassword() {
        passwordField.setText(UserFormController.randomPassword());
    }

    @FXML
    private void onSave() {
        String password = passwordField.getText();
        setBusy(true);
        Async.run(() -> {
            new UserDao(AdminSession.db()).resetPassword(AdminSession.admin(), user.userId(), password);
            return null;
        }, done -> AdminNavigator.close(saveButton), error -> showError(Async.message(error)));
    }

    /** RESET_PASSWORD makes, mails and stores the password on ChatServer; after its ACK only the audit row is left. */
    @FXML
    private void onSendEmail() {
        setBusy(true);
        emailButton.setText(SENDING);
        Async.run(() -> {
            try {
                AdminSession.kickClient().resetPassword(user.email());
            } catch (IOException e) {
                return emailError(e);
            }
            try {
                new UserDao(AdminSession.db()).logEmailReset(AdminSession.admin(), user.userId());
            } catch (Exception e) {
                return "Đã gửi mật khẩu mới nhưng chưa ghi được nhật ký (" + Async.message(e) + ").";
            }
            return null;
        }, problem -> {
            if (problem == null) {
                AdminNavigator.close(emailButton);
            } else {
                showError(problem);
            }
        }, error -> showError(Async.message(error)));
    }

    /** The line shown when RESET_PASSWORD got no ACK. */
    private static String emailError(IOException error) {
        if (error instanceof ConnectException || error instanceof UnknownHostException) {
            return "Không kết nối được ChatServer. Mật khẩu chưa đổi.";
        }
        if (error instanceof SocketTimeoutException) {
            return "ChatServer không trả lời kịp; thư có thể đã được gửi. Hỏi người dùng trước khi gửi lại.";
        }
        return switch (String.valueOf(error.getMessage())) {
            case "VALIDATION" -> "ChatServer từ chối email này: không có tài khoản hoạt động với email này.";
            case "UNAVAILABLE" -> "ChatServer không gửi được email, thử lại sau. Mật khẩu chưa đổi.";
            case "INTERNAL" ->
                    "ChatServer đã gửi thư nhưng chưa lưu được mật khẩu mới; mật khẩu trong thư chưa có hiệu lực.";
            default -> "Không kết nối được ChatServer (" + error.getMessage() + "). Mật khẩu chưa đổi.";
        };
    }

    private void setBusy(boolean busy) {
        saveButton.setDisable(busy);
        emailButton.setDisable(busy || user.locked());
    }

    private void showError(String message) {
        setBusy(false);
        emailButton.setText(SEND_EMAIL);
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    @FXML
    private void onClose() {
        AdminNavigator.close(cancelButton);
    }
}
