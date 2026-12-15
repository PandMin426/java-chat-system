package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.AdminAuthDao;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** S10 Đăng nhập quản trị (UC-30): only a non-deleted, active ADMIN account, checked directly in the database. */
public class AdminLoginController {

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button loginButton;

    @FXML
    private void onLogin() {
        if (usernameField.getText().isBlank() || passwordField.getText().isEmpty()) {
            showError("Nhập tên đăng nhập và mật khẩu.");
            return;
        }
        String username = usernameField.getText();
        String password = passwordField.getText();
        loginButton.setDisable(true);
        Async.run(() -> new AdminAuthDao(AdminSession.db()).login(username, password), admin -> {
            AdminSession.signIn(admin);
            AdminNavigator.showMain("UsersView");
        }, error -> {
            loginButton.setDisable(false);
            passwordField.clear();
            showError(Async.message(error));
        });
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
