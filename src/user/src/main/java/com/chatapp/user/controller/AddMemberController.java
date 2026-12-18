package com.chatapp.user.controller;

import com.chatapp.common.protocol.dto.GroupDto.Member;
import com.chatapp.common.protocol.dto.GroupDto.Roster;
import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.GroupApi;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.stream.Collectors;

public class AddMemberController {

    @FXML
    private Label memberLabel;
    @FXML
    private FlowPane chipPane;
    @FXML
    private VBox suggestionBox;
    @FXML
    private Button addButton;

    @FXML
    private TextField searchField;
    @FXML
    private Label errorLabel;
    private MemberPicker picker;

    @FXML
    private Label groupLabel;
    private long group;
    private Runnable refresh;

    public void setup(Roster roster, Runnable refresh) {
        this.group = roster.group().conversationId();
        this.refresh = refresh;
        groupLabel.setText("Thêm vào nhóm “" + roster.group().groupName()
                + "”. Thành viên mới chỉ xem được tin nhắn gửi từ lúc được thêm.");
        picker = new MemberPicker("Thành viên mới", memberLabel, chipPane, suggestionBox, addButton, searchField,
                roster.items().stream().map(Member::userId).collect(Collectors.toSet()), () -> true);
    }

    @FXML
    private void onClose() {
        Navigator.close(addButton);
    }

    @FXML
    private void onAdd() {
        picker.setBusy(true);
        long ticket = AppSession.ticket();
        GroupApi.add(group, picker.ids()).whenComplete((result, error) -> Platform.runLater(() -> {
            if (!AppSession.isCurrent(ticket)) {
                return;
            }
            if (error != null) {
                picker.setBusy(false);
                errorLabel.setText(GroupApi.error(error));
                refresh.run();
                return;
            }
            Navigator.close(addButton);
            refresh.run();
        }));
    }
}
