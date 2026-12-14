package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.model.UserRow;
import com.chatapp.common.DateFields;
import com.chatapp.common.GenderFields;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.security.SecureRandom;
import java.util.function.LongConsumer;

/** Add / edit user form (UC-32, UC-33). Validation and duplicate checks are done by {@link UserDao}. */
public class UserFormController {

    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    @FXML
    private Label titleLabel;
    @FXML
    private TextField usernameField;
    @FXML
    private Label usernameHint;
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
    private VBox passwordRow;
    @FXML
    private TextField passwordField;
    @FXML
    private Label errorLabel;
    @FXML
    private Button cancelButton;
    @FXML
    private Button saveButton;

    private UserRow editing;
    private LongConsumer onSaved;

    /** Add mode when {@code user} is null: empty fields and an initial password; edit mode locks the username. */
    public void setup(UserRow user, LongConsumer onSaved) {
        this.editing = user;
        this.onSaved = onSaved;
        DateFields.useDayMonthYear(birthDatePicker);
        GenderFields.setup(genderBox);
        boolean edit = user != null;
        titleLabel.setText(edit ? "Sửa thông tin người dùng" : "Thêm người dùng");
        saveButton.setText(edit ? "Lưu thay đổi" : "Tạo tài khoản");
        usernameField.setDisable(edit);
        usernameHint.setText(edit ? "Không đổi được."
                : "3–30 ký tự: chữ cái không dấu, số và dấu _. Không phân biệt chữ hoa/thường, không đổi được về sau.");
        passwordRow.setVisible(!edit);
        passwordRow.setManaged(!edit);
        if (edit) {
            usernameField.setText(user.username());
            fullNameField.setText(user.fullName());
            emailField.setText(user.email());
            birthDatePicker.setValue(user.birthDate());
            genderBox.setValue(user.gender());
            addressField.setText(user.address());
        } else {
            passwordField.setText(randomPassword());
        }
    }

    /** 10 characters with letters and digits, without look-alike characters (0/O, 1/l/I). */
    static String randomPassword() {
        StringBuilder password = new StringBuilder();
        password.append(DIGITS.charAt(RANDOM.nextInt(DIGITS.length())));
        password.append(LETTERS.charAt(RANDOM.nextInt(LETTERS.length())));
        String all = LETTERS + DIGITS;
        while (password.length() < 10) {
            password.insert(RANDOM.nextInt(password.length() + 1), all.charAt(RANDOM.nextInt(all.length())));
        }
        return password.toString();
    }

    @FXML
    private void onRandomPassword() {
        passwordField.setText(randomPassword());
    }

    @FXML
    private void onSave() {
        clearErrors();
        UserRow input = new UserRow(editing == null ? 0 : editing.userId(), usernameField.getText(),
                fullNameField.getText(), emailField.getText(), genderBox.getValue(), birthDatePicker.getValue(),
                addressField.getText(), null, false);
        String password = passwordField.getText();
        saveButton.setDisable(true);
        Async.run(() -> {
            UserDao users = new UserDao(AdminSession.db());
            if (editing == null) {
                return users.create(AdminSession.admin(), input, password);
            }
            users.update(AdminSession.admin(), input);
            return input.userId();
        }, id -> {
            AdminNavigator.close(saveButton);
            if (onSaved != null) {
                onSaved.accept(id);
            }
        }, error -> {
            saveButton.setDisable(false);
            errorLabel.setText(Async.message(error));
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
            Control field = switch (String.valueOf(Async.field(error))) {
                case "username" -> usernameField;
                case "fullName" -> fullNameField;
                case "email" -> emailField;
                case "password" -> passwordField;
                case "gender" -> genderBox;
                case "birthDate" -> birthDatePicker;
                default -> null;
            };
            if (field != null) {
                field.getStyleClass().add("error");
                field.requestFocus();
            }
        });
    }

    private void clearErrors() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        for (Control field : new Control[]{usernameField, fullNameField, emailField, passwordField, genderBox,
                birthDatePicker}) {
            field.getStyleClass().remove("error");
        }
    }

    @FXML
    private void onClose() {
        AdminNavigator.close(cancelButton);
    }
}
