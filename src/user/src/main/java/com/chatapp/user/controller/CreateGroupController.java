package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.FriendApi.PublicUser;
import com.chatapp.user.api.GroupApi;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.Set;

public class CreateGroupController {

    @FXML
    private Label memberLabel;
    @FXML
    private FlowPane chipPane;
    @FXML
    private VBox suggestionBox;
    @FXML
    private Button createButton;

    @FXML
    private TextField searchField;
    @FXML
    private Label errorLabel;
    private MemberPicker picker;

    @FXML
    private TextField nameField;

    @FXML
    private void initialize() {
        picker = new MemberPicker("Thành viên", memberLabel, chipPane, suggestionBox, createButton, searchField,
                Set.of(), () -> !nameField.getText().isBlank() && nameField.getText().strip().codePoints().count() <= 50);
        nameField.textProperty().addListener((obs, old, value) -> {
            picker.updateButton();
            errorLabel.setText(value.strip().codePoints().count() > 50 ? "Tên nhóm tối đa 50 ký tự." : "");
        });
    }

    public void select(PublicUser user) {
        picker.select(user);
    }

    @FXML
    private void onCancel() {
        Navigator.close(createButton);
    }

    @FXML
    private void onCreate() {
        picker.setBusy(true);
        nameField.setDisable(true);
        long ticket = AppSession.ticket();
        GroupApi.create(nameField.getText().strip(), picker.ids()).whenComplete((result, error) -> Platform.runLater(() -> {
            if (!AppSession.isCurrent(ticket) || !createButton.getScene().getWindow().isShowing()) {
                return;
            }
            if (error != null) {
                picker.setBusy(false);
                nameField.setDisable(false);
                errorLabel.setText(GroupApi.error(error));
                return;
            }
            Navigator.close(createButton);
            Navigator.showGroup(result.group().conversationId());
        }));
    }
}
