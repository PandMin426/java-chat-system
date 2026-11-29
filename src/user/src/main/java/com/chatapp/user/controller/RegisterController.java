package com.chatapp.user.controller;

import com.chatapp.common.DateFields;
import com.chatapp.common.GenderFields;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** S02 Đăng ký (UC-01). Errors show under their field and the typed data is kept. */
public class RegisterController {

    @FXML
    private TextField usernameField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField addressField;
    @FXML
    private Label usernameError;
    @FXML
    private Label fullNameError;
    @FXML
    private Label emailError;
    @FXML
    private Label passwordError;
    @FXML
    private Label confirmPasswordError;
    @FXML
    private Label formError;
    @FXML
    private Button registerButton;

    @FXML
    private void initialize() {
        DateFields.useDayMonthYear(birthDatePicker);
        GenderFields.setup(genderBox);
    }

    @FXML
    private void onRegister() {
        String username = usernameField.getText().trim();
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        // & instead of && so every field shows its error at once
        boolean valid = show(usernameError, AuthRules.usernameError(username))
                & show(fullNameError, AuthRules.fullNameError(fullName))
                & show(emailError, AuthRules.emailError(email))
                & show(passwordError, AuthRules.passwordError(password))
                & show(confirmPasswordError, AuthRules.confirmError(password, confirmPasswordField.getText()));
        show(formError, null);
        if (!valid) {
            return;
        }
        String address = addressField.getText().trim();
        AuthApi.RegisterRequest request = new AuthApi.RegisterRequest(username, fullName, email, password,
                birthDatePicker.getValue(), genderBox.getValue(), address.isEmpty() ? null : address);
        registerButton.setDisable(true);
        AuthApi.register(request).whenComplete((ignored, error) -> Platform.runLater(() -> {
            registerButton.setDisable(false);
            if (error == null) {
                Navigator.showLogin(username, "Tạo tài khoản thành công. Mời bạn đăng nhập.");
            } else {
                showServerError(error);
            }
        }));
    }

    @FXML
    private void onBack() {
        Navigator.showAuth("LoginView");
    }

    /** UC-01 4a: a taken username or email goes under its field; the server names the field in the message. */
    private void showServerError(Throwable error) {
        ServerException e = ErrorText.server(error);
        if (e != null && "CONFLICT".equals(e.code())) {
            if ("email".equals(e.getMessage())) {
                show(emailError, "Email đã được dùng cho tài khoản khác.");
            } else {
                show(usernameError, "Tên đăng nhập đã được dùng.");
            }
        } else {
            show(formError, ErrorText.of(error));
        }
    }

    /** Shows {@code text} in the label, or hides it when {@code null}; returns true when there is no error. */
    private static boolean show(Label label, String text) {
        label.setText(text);
        label.setVisible(text != null);
        label.setManaged(text != null);
        return text == null;
    }
}
