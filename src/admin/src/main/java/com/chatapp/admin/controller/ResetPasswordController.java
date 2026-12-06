package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.model.UserRow;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

/** Reset password dialog (UC-36, D10: the admin types the new password, no email; Q7: user must change it). */
public class ResetPasswordController {

    @FXML
    private Label usernameLabel;
    @FXML
    private TextField passwordField;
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
    }

    @FXML
    private void onRandomPassword() {
        passwordField.setText(UserFormController.randomPassword());
    }

    @FXML
    private void onSave() {
        String password = passwordField.getText();
        saveButton.setDisable(true);
        Async.run(() -> {
            new UserDao(AdminSession.db()).resetPassword(AdminSession.admin(), user.userId(), password);
            return null;
        }, done -> AdminNavigator.close(saveButton), error -> {
            saveButton.setDisable(false);
            errorLabel.setText(Async.message(error));
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        });
    }

    @FXML
    private void onClose() {
        AdminNavigator.close(cancelButton);
    }
}
