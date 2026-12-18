package com.chatapp.user.controller;

import com.chatapp.common.protocol.dto.GroupDto.Member;
import com.chatapp.common.protocol.dto.GroupDto.Roster;
import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.GroupApi;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerConnection;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/** S05. No group plaintext is sent or rendered before the device grant flow is available. */
public class GroupChatController {
    @FXML private ListView<Conversation> conversationList;
    @FXML private VBox messageBox, memberBox, infoPanel;
    @FXML private Label headerAvatar, infoAvatar, headerName, infoName, presence, createdLabel, countLabel, status;
    @FXML private Button addButton, renameButton;

    private long id;
    private Roster roster;
    private int revision;
    private int listRevision;
    private final long ticket = AppSession.ticket();
    private final Set<Long> displayed = new HashSet<>();
    private final Consumer<Object> incoming = payload -> Platform.runLater(() -> {
        if (!active()) {
            return;
        }
        ChatMessage message = ((ChatApi.MessageNew) payload).message();
        if (message.conversationId() == id && ChatApi.GROUP.equals(message.conversationType())) {
            append(message);
        }
        reloadList();
    });

    public void open(long group) {
        id = group;
        ServerConnection socket = AppSession.connection();
        socket.onPush("MESSAGE_NEW", incoming);
        conversationList.sceneProperty().addListener((obs, old, scene) -> {
            if (old != null && scene == null) {
                socket.offPush("MESSAGE_NEW", incoming);
            }
        });
        ChatViews.setupConversations(conversationList);
        refresh();
    }

    private boolean active() {
        return conversationList.getScene() != null && AppSession.isCurrent(ticket);
    }

    private void reloadList() {
        int request = ++listRevision;
        ChatApi.conversations().whenComplete((items, error) -> Platform.runLater(() -> {
            if (!active() || request != listRevision) {
                return;
            }
            if (error != null) {
                status.setText(GroupApi.error(error));
                return;
            }
            conversationList.getItems().setAll(items);
            items.stream().filter(c -> c.conversationId() == id).findFirst()
                    .ifPresent(conversationList.getSelectionModel()::select);
        }));
    }

    private void refresh() {
        if (!active()) {
            return;
        }
        int request = ++revision;
        reloadList();
        setBusy(true);
        status.setText("Đang tải nhóm…");
        GroupApi.members(id).whenComplete((data, error) -> Platform.runLater(() -> {
            if (!active() || request != revision) {
                return;
            }
            if (error != null) {
                var failure = ErrorText.server(error);
                if (failure != null && ("NOT_FOUND".equals(failure.code()) || "FORBIDDEN".equals(failure.code()))) {
                    Navigator.showMain("ChatView");
                    return;
                }
                status.setText(GroupApi.error(error));
                setBusy(false);
                return;
            }
            roster = data;
            render();
            setBusy(false);
            AppSession.deviceReady().thenAccept(ready -> Platform.runLater(() -> {
                if (!active() || request != revision) {
                    return;
                }
                if (!ready) {
                    status.setText("Chưa đăng ký được khóa thiết bị. Hãy đăng nhập lại.");
                    return;
                }
                status.setText("PENDING".equals(data.group().epochStatus())
                        ? "Đang chờ thiết lập khóa nhóm" : "Chưa có khóa để gửi tin nhắn.");
                loadHistory(request);
            }));
        }));
    }

    private void loadHistory(int request) {
        ChatApi.history(id, null).whenComplete((page, error) -> Platform.runLater(() -> {
            if (!active() || request != revision) {
                return;
            }
            if (error != null) {
                status.setText(GroupApi.error(error));
                return;
            }
            for (ChatMessage message : page.items().reversed()) {
                append(message);
            }
        }));
    }

    private void append(ChatMessage message) {
        if (message.conversationId() == id && displayed.add(message.messageId())) {
            Label line = new Label(message.sender().fullName() + " · Tin nhắn đã mã hóa · "
                    + ChatRules.time(ChatRules.local(message.sentAt())));
            line.getStyleClass().addAll("small", "muted");
            messageBox.getChildren().add(line);
        }
    }

    private void render() {
        var group = roster.group();
        String name = group.groupName();
        headerName.setText(name);
        infoName.setText(name);
        headerAvatar.setText(ChatViews.initials(name));
        infoAvatar.setText(headerAvatar.getText());
        createdLabel.setText("Tạo ngày " + ChatRules.local(group.createdAt()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        presence.setText(roster.items().size() + " thành viên · " + roster.items().stream().filter(Member::online).count() + " online");
        countLabel.setText("THÀNH VIÊN · " + roster.items().size());
        boolean admin = "ADMIN".equals(group.myGroupRole());
        renameButton.setManaged(admin);
        renameButton.setVisible(admin);
        memberBox.getChildren().setAll(roster.items().stream().map(m -> memberRow(m, admin)).toList());
    }

    private Node memberRow(Member m, boolean admin) {
        Label name = new Label(m.fullName());
        name.getStyleClass().add("small");
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        HBox row = new HBox(10, ChatViews.avatar(ChatViews.initials(m.fullName()), m.online(), "sm"), name);
        row.setAlignment(Pos.CENTER_LEFT);
        if ("ADMIN".equals(m.groupRole())) {
            Label badge = new Label("Admin");
            badge.getStyleClass().addAll("badge", "dark");
            row.getChildren().add(badge);
        }
        if (AppSession.currentUser() != null && m.userId() != AppSession.currentUser().userId()) {
            row.getChildren().add(memberMenu(m, admin));
        }
        return row;
    }

    private MenuButton memberMenu(Member m, boolean admin) {
        MenuItem message = new MenuItem("Nhắn tin riêng");
        message.setOnAction(e -> Navigator.showChat(m.userId()));
        MenuButton menu = new MenuButton(null, new FontIcon("fth-more-horizontal"), message);
        menu.getStyleClass().addAll("ghost", "sm", "icon");
        if (admin) {
            boolean promote = !"ADMIN".equals(m.groupRole());
            MenuItem role = new MenuItem(promote ? "Đặt làm admin nhóm" : "Gỡ quyền admin");
            role.setOnAction(e -> submit(GroupApi.setAdmin(id, m.userId(), promote)));
            MenuItem remove = new MenuItem("Xóa khỏi nhóm…");
            remove.getStyleClass().add("danger");
            remove.setOnAction(e -> Navigator.openConfirm("Xóa khỏi nhóm?",
                    "Xóa " + m.fullName() + " khỏi nhóm “" + roster.group().groupName() + "”?",
                    "Người này sẽ không nhận tin nhắn mới của nhóm.", "Xóa khỏi nhóm",
                    () -> submit(GroupApi.remove(id, m.userId()))));
            menu.getItems().addAll(role, new SeparatorMenuItem(), remove);
        }
        return menu;
    }

    private void setBusy(boolean value) {
        memberBox.setDisable(value);
        renameButton.setDisable(value);
        addButton.setDisable(value || roster == null);
    }

    private void submit(CompletableFuture<?> command) {
        setBusy(true);
        ++revision;
        command.whenComplete((ignored, error) -> Platform.runLater(() -> {
            if (!active()) {
                return;
            }
            var failure = ErrorText.server(error);
            if (error == null || failure != null && ("NOT_FOUND".equals(failure.code()) || "FORBIDDEN".equals(failure.code()))) {
                refresh();
            } else {
                setBusy(false);
                status.setText(GroupApi.error(error));
            }
        }));
    }

    @FXML
    private void onRename() {
        TextInputDialog dialog = new TextInputDialog(roster.group().groupName());
        dialog.initOwner(headerName.getScene().getWindow());
        dialog.setTitle("Đổi tên nhóm");
        dialog.setHeaderText("Tên nhóm mới (1–50 ký tự)");
        dialog.showAndWait().filter(name -> active()).ifPresent(name -> submit(GroupApi.rename(id, name.strip())));
    }

    @FXML
    private void onInfo() {
        infoPanel.setVisible(!infoPanel.isVisible());
        infoPanel.setManaged(infoPanel.isVisible());
    }

    @FXML
    private void onNewGroup() {
        Navigator.createGroup(null);
    }

    @FXML
    private void onSearchMessages() {
        Navigator.showMain("SearchMessagesView");
    }

    @FXML
    private void onAddMember() {
        Navigator.addMembers(roster, this::refresh);
    }
}
