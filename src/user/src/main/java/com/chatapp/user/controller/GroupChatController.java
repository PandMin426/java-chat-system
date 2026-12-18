package com.chatapp.user.controller;

import com.chatapp.common.protocol.dto.GroupDto.Member;
import com.chatapp.common.protocol.dto.GroupDto.Roster;
import com.chatapp.common.protocol.dto.GroupDto.Rotation;
import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.GroupApi;
import com.chatapp.user.crypto.GroupEncryption;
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
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.time.format.DateTimeFormatter;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** S05. Enable sending only with the current grant and authenticate history one epoch at a time. */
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
    @FXML private HBox composer;
    @FXML private TextArea composerField;
    @FXML private ScrollPane historyScroll;
    @FXML private Button sendButton, olderButton;
    private final TreeMap<Long, Line> lines = new TreeMap<>();
    private GroupEncryption encryption;
    private Long before;
    private long marked, unread, loadedIncoming;
    private boolean sending, marking, loading;
    private String notice = "";
    private final Consumer<Object> rotation = payload -> Platform.runLater(() -> {
        if (active() && ((Rotation) payload).conversationId() == id) {
            refresh();
        }
    });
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
        socket.onPush("GROUP_KEY_ROTATED", rotation);
        composerField.textProperty().addListener((obs, old, value) -> {
            notice = "";
            updateComposer();
        });
        composerField.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER && !event.isShiftDown()) {
                event.consume();
                onSend();
            }
        });
        conversationList.sceneProperty().addListener((obs, old, scene) -> {
            if (old != null && scene == null) {
                socket.offPush("MESSAGE_NEW", incoming);
                socket.offPush("GROUP_KEY_ROTATED", rotation);
                lines.clear();
                messageBox.getChildren().clear();
                encryption = null;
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

    @FXML
    private void refresh() {
        refresh(true);
    }

    private void refresh(boolean retryConflict) {
        if (!active()) {
            return;
        }
        int request = ++revision;
        composer.setDisable(true);
        reloadList();
        setBusy(true);
        status.setText("Đang tải nhóm…");
        var registration = AppSession.deviceReady();
        boolean registering = !registration.isDone();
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
            status.setText("Đang chờ thiết lập khóa nhóm");
            registration.thenAccept(ready -> Platform.runLater(() -> {
                if (!active() || request != revision) {
                    return;
                }
                if (!ready) {
                    status.setText("Chưa đăng ký được khóa thiết bị. Hãy đăng nhập lại.");
                    return;
                }
                // A roster queried before binding may have canSend=false even for an existing device.
                if (registering) {
                    refresh(retryConflict);
                    return;
                }
                encryption = AppSession.encryption();
                loadHistory(request, null);
                if (encryption == null) {
                    return;
                }
                boolean pending = "PENDING".equals(data.group().epochStatus());
                CompletableFuture<?> setup = pending ? encryption.issue(data) : encryption.ready(data);
                setup.orTimeout(15, TimeUnit.SECONDS).whenComplete((result, failure) -> Platform.runLater(() -> {
                    if (!active() || request != revision) {
                        return;
                    }
                    var rejected = ErrorText.server(failure);
                    if (failure != null) {
                        if (retryConflict && rejected != null && "CONFLICT".equals(rejected.code())) {
                            refresh(false);
                        } else {
                            status.setText("Chưa lấy được khóa nhóm. Hãy tải lại.");
                        }
                    } else if (pending) {
                        refresh(false);
                    } else {
                        composer.setDisable(false);
                        updateComposer();
                    }
                }));
            }));
        }));
    }

    private void updateComposer() {
        String warning = ChatRules.textError(composerField.getText());
        sendButton.setDisable(sending || warning != null);
        if (!composer.isDisabled()) {
            status.setText(warning != null && !warning.isEmpty() ? warning : notice);
        }
    }

    @FXML
    private void onSend() {
        String draft = composerField.getText();
        if (sending || composer.isDisabled() || ChatRules.textError(draft) != null || !active()) {
            return;
        }
        sending = true;
        notice = "";
        updateComposer();
        encryption.send(roster, draft).whenComplete((message, failure) -> Platform.runLater(() -> {
            if (!active()) {
                return;
            }
            sending = false;
            if (failure == null) {
                if (draft.equals(composerField.getText())) {
                    composerField.clear();
                }
                append(message);
                reloadList();
            } else {
                var rejected = ErrorText.server(failure);
                if (rejected == null) {
                    notice = "Chưa xác nhận gửi. Kiểm tra lịch sử trước khi gửi lại.";
                } else if ("CONFLICT".equals(rejected.code())) {
                    notice = "Khóa nhóm vừa thay đổi. Hãy bấm Gửi lại.";
                } else {
                    notice = GroupApi.error(failure);
                }
                refresh();
            }
            updateComposer();
        }));
    }

    @FXML
    private void onOlder() {
        if (before != null) {
            loadHistory(revision, before);
        }
    }

    private void loadHistory(int request, Long cursor) {
        loading = true;
        if (cursor == null) {
            before = null;
            loadedIncoming = 0;
            olderButton.setManaged(false);
            olderButton.setVisible(false);
            lines.clear();
            messageBox.getChildren().clear();
        }
        olderButton.setDisable(true);
        ChatApi.history(id, cursor).whenComplete((page, error) -> Platform.runLater(() -> {
            if (!active() || request != revision) {
                return;
            }
            olderButton.setDisable(false);
            if (error != null) {
                status.setText(GroupApi.error(error));
                return;
            }
            if (cursor == null) {
                unread = page.unreadCount();
            }
            loading = false;
            before = page.nextBeforeMessageId();
            olderButton.setVisible(before != null);
            olderButton.setManaged(before != null);
            for (ChatMessage message : page.items().reversed()) {
                append(message);
                Line line = lines.get(message.messageId());
                if (line != null && line.incoming && !line.inHistory) {
                    line.inHistory = true;
                    loadedIncoming++;
                }
            }
            markRead();
        }));
    }

    private void append(ChatMessage message) {
        if (message.conversationId() != id || !ChatApi.GROUP.equals(message.conversationType())
                || lines.containsKey(message.messageId())) {
            return;
        }
        long mid = message.messageId();
        Label placeholder = new Label(message.sender().fullName() + " · Tin nhắn đã mã hóa · "
                + ChatRules.time(ChatRules.local(message.sentAt())));
        placeholder.getStyleClass().addAll("small", "muted");
        Line line = new Line(placeholder, message.sender().userId() != AppSession.currentUser().userId());
        lines.put(mid, line);
        int index = lines.headMap(mid).size();
        messageBox.getChildren().add(index, placeholder);
        if (encryption == null) {
            return;
        }
        encryption.decrypt(message).whenComplete((text, error) -> Platform.runLater(() -> {
            if (!active() || lines.get(mid) != line) {
                return;
            }
            if (error != null) {
                placeholder.setText("Không đọc được tin này");
                return;
            }
            int position = messageBox.getChildren().indexOf(line.placeholder);
            messageBox.getChildren().set(position, ChatViews.groupMessage(message, text, !line.incoming));
            line.verified = true;
            if (mid == lines.lastKey()) {
                Platform.runLater(() -> historyScroll.setVvalue(1));
            }
            markRead();
        }));
    }

    private void markRead() {
        if (loading || marking || (before != null && loadedIncoming < unread)) {
            return;
        }
        long latest = marked;
        for (var entry : lines.entrySet()) {
            if (!entry.getValue().verified) {
                break;
            }
            if (entry.getValue().incoming && entry.getKey() > latest) {
                latest = entry.getKey();
            }
        }
        if (latest == marked) {
            return;
        }
        marking = true;
        ChatApi.markRead(id, latest).whenComplete((state, error) -> Platform.runLater(() -> {
            marking = false;
            if (active() && error == null) {
                marked = state.lastReadMessageId();
                unread = state.unreadCount();
                reloadList();
                markRead();
            }
        }));
    }

    private static final class Line {
        private final Label placeholder;
        private final boolean incoming;
        private boolean verified, inHistory;

        Line(Label placeholder, boolean incoming) {
            this.placeholder = placeholder;
            this.incoming = incoming;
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
