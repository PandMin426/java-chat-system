package com.chatapp.user.controller;

import com.chatapp.user.Navigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** D03/D05 generic confirmation. The confirm button closes the dialog, then runs the action if one was given. */
public class ConfirmController {

    @FXML
    private Label titleLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private Label noteLabel;
    @FXML
    private Button cancelButton;
    @FXML
    private Button confirmButton;

    private Runnable onConfirm;

    public void setup(String title, String message, String note, String confirmText) {
        titleLabel.setText(title);
        messageLabel.setText(message);
        noteLabel.setText(note);
        noteLabel.setVisible(!note.isEmpty());
        noteLabel.setManaged(!note.isEmpty());
        confirmButton.setText(confirmText);
    }

    /** {@code null} = the dialog only closes (screens not wired yet). */
    public void setOnConfirm(Runnable onConfirm) {
        this.onConfirm = onConfirm;
    }

    @FXML
    private void onConfirm() {
        Navigator.close(confirmButton);
        if (onConfirm != null) {
            onConfirm.run();
        }
    }

    @FXML
    private void onClose() {
        Navigator.close(cancelButton);
    }
}
