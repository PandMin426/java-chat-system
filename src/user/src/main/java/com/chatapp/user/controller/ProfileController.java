package com.chatapp.user.controller;

import com.chatapp.common.DateFields;
import com.chatapp.common.GenderFields;
import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthApi.ChangePasswordRequest;
import com.chatapp.user.api.AuthApi.Profile;
import com.chatapp.user.api.AuthApi.UpdateProfileRequest;
import com.chatapp.user.api.AuthRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** S09 Hồ sơ (UC-05, UC-06). Shows the logged-in user's profile; nothing is filled when no one is logged in. */
public class ProfileController {

    private static final DateTimeFormatter JOINED = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private TabPane tabs;
    @FXML
    private Tab passwordTab;
    @FXML
    private Label avatarLabel;
    @FXML
    private Label nameLabel;
    @FXML
    private Label accountLabel;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField emailField;
    @FXML
    private DatePicker birthDatePicker;
    @FXML
    private ComboBox<String> genderBox;
    @FXML
    private TextField addressField;
    @FXML
    private Label fullNameError;
    @FXML
    private Label emailError;
    @FXML
    private Label birthDateError;
    @FXML
    private Label genderError;
    @FXML
    private Node infoNotice;
    @FXML
    private Label infoError;
    @FXML
    private Button saveButton;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Label currentPasswordError;
    @FXML
    private Label newPasswordError;
    @FXML
    private Label confirmPasswordError;
    @FXML
    private Label passwordFormError;
    @FXML
    private Button changePasswordButton;

    @FXML
    private void initialize() {
        DateFields.useDayMonthYear(birthDatePicker);
        GenderFields.setup(genderBox);
        Profile user = AppSession.currentUser();
        if (user != null) {
            fill(user);
        }
    }

    /** Opened from the D9 banner: start on the Đổi mật khẩu tab. */
    public void selectPasswordTab() {
        tabs.getSelectionModel().select(passwordTab);
    }

    /** UC-05: checks the fields, saves, then shows the saved values and "Đã lưu thay đổi.". */
    @FXML
    private void onSave() {
        String fullName = fullNameField.getText().trim();
        String email = emailField.getText().trim();
        show(infoNotice, false);
        show(infoError, null);
        show(genderError, null);
        // & instead of && so every field shows its error at once
        boolean valid = show(fullNameError, AuthRules.fullNameError(fullName))
                & show(emailError, AuthRules.emailError(email))
                & show(birthDateError, AuthRules.birthDateError(birthDatePicker.getValue()));
        if (!valid) {
            return;
        }
        String address = addressField.getText().trim();
        UpdateProfileRequest request = new UpdateProfileRequest(fullName, email, address.isEmpty() ? null : address,
                birthDatePicker.getValue(), genderBox.getValue());
        saveButton.setDisable(true);
        long ticket = AppSession.ticket();
        AuthApi.updateProfile(request).whenComplete((result, error) -> Platform.runLater(() -> {
            saveButton.setDisable(false);
            if (error != null) {
                showSaveError(error);
                return;
            }
            // Logged out (or into another session) while saving: the answer belongs to a session that is gone.
            if (!AppSession.updateUser(ticket, result.profile())) {
                return;
            }
            fill(result.profile());
            show(infoNotice, true);
        }));
    }

    /** Puts back the saved values and clears the messages. */
    @FXML
    private void onUndo() {
        Profile user = AppSession.currentUser();
        if (user != null) {
            fill(user);
        }
    }

    /** UC-05 exceptions: the server names the input in {@code error.field}; its message goes under that field. */
    private void showSaveError(Throwable error) {
        ServerException e = ErrorText.server(error);
        String field = e == null ? null : e.field();
        if (e != null && "CONFLICT".equals(e.code()) && "email".equals(field)) {
            show(emailError, "Email đã được dùng cho tài khoản khác.");
        } else if (e != null && "VALIDATION".equals(e.code()) && fieldError(field) != null) {
            show(fieldError(field), e.getMessage());
        } else {
            show(infoError, ErrorText.of(error));
        }
    }

    private Label fieldError(String field) {
        return switch (field == null ? "" : field) {
            case "fullName" -> fullNameError;
            case "email" -> emailError;
            case "birthDate" -> birthDateError;
            case "gender" -> genderError;
            default -> null;
        };
    }

    /**
     * UC-06: checks the three fields and changes the password. The server then ends the session and closes the
     * socket, so the user goes back to S01 to log in with the new password.
     */
    @FXML
    private void onChangePassword() {
        String current = currentPasswordField.getText();
        String next = newPasswordField.getText();
        String newError = AuthRules.passwordError(next);
        if (newError == null && !current.isEmpty()) {
            newError = AuthRules.samePasswordError(current, next);
        }
        show(passwordFormError, null);
        boolean valid = show(currentPasswordError, current.isEmpty() ? "Nhập mật khẩu hiện tại." : null)
                & show(newPasswordError, newError)
                & show(confirmPasswordError, AuthRules.confirmError(next, confirmPasswordField.getText()));
        if (!valid) {
            return;
        }
        changePasswordButton.setDisable(true);
        Profile user = AppSession.currentUser();
        AuthApi.changePassword(new ChangePasswordRequest(current, next)).whenComplete((ignored, error) -> {
            if (error == null) {
                // Before the socket close that follows, so AppSession does not report a lost connection.
                AppSession.logout();
            }
            Platform.runLater(() -> {
                changePasswordButton.setDisable(false);
                if (error != null) {
                    showPasswordError(error);
                    return;
                }
                Navigator.showLogin(user == null ? null : user.username(),
                        "Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.");
            });
        });
    }

    /** UC-06 exceptions: the server names the wrong field in {@code error.field}. */
    private void showPasswordError(Throwable error) {
        ServerException e = ErrorText.server(error);
        if (e != null && "VALIDATION".equals(e.code()) && "currentPassword".equals(e.field())) {
            show(currentPasswordError, "Mật khẩu hiện tại không đúng.");
        } else if (e != null && "VALIDATION".equals(e.code()) && "newPassword".equals(e.field())) {
            show(newPasswordError, "Mật khẩu mới không được chấp nhận. Hãy chọn mật khẩu khác.");
        } else {
            show(passwordFormError, ErrorText.of(error));
        }
    }

    private void fill(Profile user) {
        avatarLabel.setText(ChatViews.initials(user.fullName()));
        nameLabel.setText(user.fullName());
        accountLabel.setText(user.username() + " · tham gia "
                + JOINED.format(user.createdAt().atZone(ZoneId.systemDefault())));
        usernameField.setText(user.username());
        fullNameField.setText(user.fullName());
        emailField.setText(user.email());
        birthDatePicker.setValue(user.birthDate());
        genderBox.setValue(user.gender());
        addressField.setText(user.address() == null ? "" : user.address());
        show(fullNameError, null);
        show(emailError, null);
        show(birthDateError, null);
        show(genderError, null);
        show(infoError, null);
        show(infoNotice, false);
    }

    /** Shows {@code text} in the label, or hides it when {@code null}; returns true when there is no error. */
    private boolean show(Label label, String text) {
        label.setText(text);
        show(label, text != null);
        return text == null;
    }

    /** The TabPane keeps its old height when a message appears inside a tab, so ask it to measure again. */
    private void show(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
        tabs.requestLayout();
    }
}
