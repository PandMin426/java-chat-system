package com.chatapp.user.controller;

import com.chatapp.common.protocol.dto.ChatDto.RewriteStyle;
import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatApi.MessageNew;
import com.chatapp.user.api.ChatApi.PublicUser;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendStatus;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerConnection;
import com.chatapp.user.net.ServerException;
import com.chatapp.user.sample.SampleData;
import com.chatapp.user.sample.SampleData.Kind;
import com.chatapp.user.sample.SampleData.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * S04 Trò chuyện 1-1 (UC-12..16, UC-21). Data comes from {@link ChatApi} and {@link FriendApi}; like S06,
 * the conversation list simply reloads after every change. Find in chat, deleting messages and clearing history
 * are still the V1 sample (T8).
 */
public class ChatController {

    /** Avatars that fit in the online strip next to "Xem tất cả". */
    private static final int STRIP_SIZE = 5;
    private static final String CANNOT_SEND = "Không thể gửi tin nhắn tới người này";

    @FXML
    private HBox onlineStrip;
    @FXML
    private Label onlineLabel;
    @FXML
    private ListView<Conversation> conversationList;
    @FXML
    private StackPane peerAvatarBox;
    @FXML
    private Label peerNameLabel;
    @FXML
    private Label peerUsernameLabel;
    @FXML
    private Label peerStatusLabel;
    @FXML
    private MenuButton chatMenu;
    @FXML
    private MenuItem unfriendItem;
    @FXML
    private MenuItem blockItem;
    @FXML
    private MenuItem reportItem;
    @FXML
    private HBox findBar;
    @FXML
    private HBox selectBar;
    @FXML
    private Label selectedLabel;
    @FXML
    private Button deleteSelectedButton;
    @FXML
    private ScrollPane messageScroll;
    @FXML
    private VBox messageBox;
    @FXML
    private Label composerError;
    @FXML
    private HBox blockedBar;
    @FXML
    private HBox composerBox;
    @FXML
    private TextArea composerField;
    @FXML
    private Button sendButton;
    @FXML
    private ToggleButton aiToggle;
    @FXML
    private VBox aiPanel;
    @FXML
    private ToggleGroup aiModeGroup;
    @FXML
    private ToggleButton suggestTab;
    @FXML
    private VBox suggestPane;
    @FXML
    private VBox suggestionBox;
    @FXML
    private Button suggestButton;
    @FXML
    private VBox rewritePane;
    @FXML
    private ToggleGroup styleGroup;
    @FXML
    private Button rewriteButton;
    @FXML
    private VBox rewriteResult;
    @FXML
    private Label originalLabel;
    @FXML
    private Label rewrittenLabel;
    @FXML
    private Button useRewriteButton;
    @FXML
    private Label aiStatus;

    private final ServerConnection connection = AppSession.connection();
    private final Consumer<Object> onMessage = p -> Platform.runLater(() -> receive(((MessageNew) p).message()));
    private final Consumer<Object> onStatus = p -> Platform.runLater(() -> updateStatus((FriendStatus) p));
    /** The open chat's messages, oldest first, then the texts refused by the server, then those never answered. */
    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<String> failed = new ArrayList<>();
    private final List<String> unconfirmed = new ArrayList<>();
    private List<Friend> friends = List.of();
    private Long requestedPeer;
    private Conversation current;
    private Long nextBefore;
    private boolean loadingOlder;
    private boolean sending;
    /** Goes up on every composer change, so an answer only clears the draft it was sent from. */
    private long draftVersion;
    private boolean selecting;
    private int selectedCount;
    /** Goes up on every AI request and every chat change, so only the answer to the latest request is shown. */
    private long aiRequest;
    private boolean asking;

    @FXML
    private void initialize() {
        conversationList.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(Conversation c, boolean empty) {
                super.updateItem(c, empty);
                setText(null);
                setPrefWidth(0);
                setGraphic(empty || c == null ? null : ChatViews.conversationCell(row(c)));
            }
        });
        conversationList.setOnMouseClicked(event -> onConversationClicked());
        composerField.addEventFilter(KeyEvent.KEY_PRESSED, this::onComposerKey);
        composerField.textProperty().addListener((obs, old, text) -> {
            draftVersion++;
            updateComposer();
        });
        // UC-16: reaching the top of the messages loads 50 older ones.
        messageScroll.vvalueProperty().addListener((obs, old, value) -> {
            if (value.doubleValue() == 0 && old.doubleValue() > 0) {
                loadOlder();
            }
        });
        setUpAiPanel();
        connection.onPush("MESSAGE_NEW", onMessage);
        connection.onPush("FRIEND_STATUS", onStatus);
        // Stop listening once the main window swaps this screen out, or every visit would add listeners.
        composerField.sceneProperty().addListener((obs, old, scene) -> {
            if (old != null && scene == null) {
                connection.offPush("MESSAGE_NEW", onMessage);
                connection.offPush("FRIEND_STATUS", onStatus);
            }
        });
        show(null);
        loadFriends();
        ChatApi.conversations().whenComplete((items, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(ErrorText.of(error));
                return;
            }
            setConversations(items);
            if (requestedPeer != null) {
                open(requestedPeer);
            } else {
                conversationList.getItems().stream().findFirst().ifPresent(c -> open(c.peer().userId()));
            }
        }));
    }

    /** Opens the chat with this person once the screen has loaded ("Nhắn tin" in S06, S07). */
    public void openPeer(long peerUserId) {
        requestedPeer = peerUserId;
    }

    // ---- conversation list and online strip ----

    private void reloadConversations() {
        ChatApi.conversations().whenComplete((items, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(ErrorText.of(error));
            } else {
                setConversations(items);
            }
        }));
    }

    /** GROUP rows belong to the group feature (M8); this 1-1 list shows PRIVATE ones only. */
    private void setConversations(List<Conversation> items) {
        conversationList.getItems().setAll(items.stream().filter(c -> !c.group()).toList());
        selectCurrent();
    }

    private void selectCurrent() {
        conversationList.getSelectionModel().clearSelection();
        if (current != null) {
            for (int i = 0; i < conversationList.getItems().size(); i++) {
                if (conversationList.getItems().get(i).conversationId() == current.conversationId()) {
                    conversationList.getSelectionModel().select(i);
                }
            }
        }
    }

    private void onConversationClicked() {
        Conversation c = conversationList.getSelectionModel().getSelectedItem();
        if (c == null) {
            return;
        }
        if (!isOpen(c.conversationId())) {
            open(c.peer().userId());
        }
    }

    /** The V1 row look: dots only for friends (BR-07 allows strangers), "Người lạ" / "Đã chặn" tags. */
    private SampleData.Conversation row(Conversation c) {
        Instant at = c.lastMessageAt() != null ? c.lastMessageAt() : c.createdAt();
        String time = ChatRules.listTime(ChatRules.local(at), LocalDate.now());
        int unread = (int) c.unreadCount();
        Friend friend = friend(c.peer().userId());
        String tag = c.blockedByMe() ? "Đã chặn" : friend == null ? "Người lạ" : null;
        String preview = c.privatePreviewText() == null ? "Chưa có tin nhắn" : c.privatePreviewText().replace('\n', ' ');
        return new SampleData.Conversation(ChatViews.initials(c.peer().fullName()), c.peer().fullName(), preview,
                time, friend == null ? null : friend.online(), false, tag, unread);
    }

    private void loadFriends() {
        FriendApi.friends().whenComplete((list, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(ErrorText.of(error));
                return;
            }
            friends = list;
            friendsChanged();
        }));
    }

    private void updateStatus(FriendStatus status) {
        friends = friends.stream()
                .map(f -> f.userId() == status.userId()
                        ? new Friend(f.userId(), f.username(), f.fullName(), status.online(), f.friendsSince()) : f)
                .toList();
        friendsChanged();
    }

    /** Online strip (UC-13), header dot and list dots all come from the friend list. */
    private void friendsChanged() {
        List<Friend> online = friends.stream().filter(Friend::online).toList();
        onlineLabel.setText("BẠN BÈ ĐANG ONLINE · " + online.size());
        // Avatars go before the "Xem tất cả" link, which stays last.
        onlineStrip.getChildren().remove(0, onlineStrip.getChildren().size() - 1);
        int index = 0;
        for (Friend f : online.stream().limit(STRIP_SIZE).toList()) {
            StackPane avatar = ChatViews.avatar(ChatViews.initials(f.fullName()), true);
            Tooltip.install(avatar, new Tooltip(f.fullName()));
            avatar.setCursor(Cursor.HAND);
            avatar.setOnMouseClicked(e -> open(f.userId()));
            onlineStrip.getChildren().add(index++, avatar);
        }
        updateHeader();
        conversationList.refresh();
    }

    private Friend friend(long userId) {
        return friends.stream().filter(f -> f.userId() == userId).findFirst().orElse(null);
    }

    // ---- the open chat ----

    private void open(long peerUserId) {
        ChatApi.open(peerUserId).whenComplete((opened, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(isBlocked(error) ? CANNOT_SEND : ErrorText.of(error));
                return;
            }
            show(opened.conversation());
            loadLatest();
            if (opened.created()) {
                reloadConversations();
            }
        }));
    }

    private void show(Conversation c) {
        current = c;
        messages.clear();
        failed.clear();
        unconfirmed.clear();
        nextBefore = null;
        composerField.clear();
        showSelectBar(false);
        resetAi();
        updateHeader();
        updateLock();
        render();
        selectCurrent();
    }

    private boolean isOpen(long conversationId) {
        return current != null && current.conversationId() == conversationId;
    }

    private void updateHeader() {
        chatMenu.setDisable(current == null);
        if (current == null) {
            peerAvatarBox.getChildren().clear();
            peerNameLabel.setText("Chưa chọn cuộc trò chuyện");
            peerUsernameLabel.setText("");
            peerStatusLabel.setText("");
            return;
        }
        PublicUser peer = current.peer();
        Friend friend = friend(peer.userId());
        peerAvatarBox.getChildren().setAll(
                ChatViews.avatar(ChatViews.initials(peer.fullName()), friend == null ? null : friend.online()));
        peerNameLabel.setText(peer.fullName());
        peerUsernameLabel.setText(peer.username());
        peerStatusLabel.setText(friend == null ? "" : friend.online() ? "· Đang online" : "· Offline");
        unfriendItem.setDisable(friend == null);
        blockItem.setDisable(current.blockedByMe());
        // UC-14: only someone who has written to me can be reported.
        reportItem.setDisable(!current.canReportSpam());
    }

    /**
     * UC-12: only my own block locks the composer. Someone who blocked me is not told in advance;
     * their message is refused when sent.
     */
    private void updateLock() {
        boolean locked = current != null && current.blockedByMe();
        blockedBar.setVisible(locked);
        blockedBar.setManaged(locked);
        composerBox.setVisible(!locked);
        composerBox.setManaged(!locked);
        updateComposer();
    }

    private void loadLatest() {
        long id = current.conversationId();
        ChatApi.history(id, null).whenComplete((history, error) -> Platform.runLater(() -> {
            if (!isOpen(id)) {
                return;
            }
            if (error != null) {
                showError(ErrorText.of(error));
                return;
            }
            // A push (or my own sent message) may arrive before this page; the page may or may not hold it.
            List<ChatMessage> arrived = List.copyOf(messages);
            messages.clear();
            messages.addAll(history.items().reversed());
            addMissing(arrived);
            nextBefore = history.nextBeforeMessageId();
            render();
            scrollToBottom();
            markRead();
        }));
    }

    private void loadOlder() {
        if (current == null || nextBefore == null || loadingOlder) {
            return;
        }
        loadingOlder = true;
        long id = current.conversationId();
        double oldHeight = messageBox.getHeight();
        ChatApi.history(id, nextBefore).whenComplete((history, error) -> Platform.runLater(() -> {
            loadingOlder = false;
            if (!isOpen(id)) {
                return;
            }
            if (error != null) {
                showError(ErrorText.of(error));
                return;
            }
            messages.addAll(0, history.items().reversed());
            nextBefore = history.nextBeforeMessageId();
            render();
            keepPosition(oldHeight);
        }));
    }

    /** After older messages were added on top, scroll so the message that was at the top stays in view. */
    private void keepPosition(double oldHeight) {
        messageScroll.applyCss();
        messageScroll.layout();
        double newHeight = messageBox.getHeight();
        double viewport = messageScroll.getViewportBounds().getHeight();
        if (newHeight > viewport) {
            messageScroll.setVvalue((newHeight - oldHeight) / (newHeight - viewport));
        }
    }

    private void scrollToBottom() {
        messageScroll.applyCss();
        messageScroll.layout();
        messageScroll.setVvalue(1);
    }

    /**
     * Reads the messages newer than the newest one shown, page after page (protocol.md "Khi mất phản hồi": read what
     * was missed before deciding about a message without answer), then marks them read.
     */
    private void catchUp() {
        if (current == null) {
            return;
        }
        if (messages.isEmpty()) {
            loadLatest();
            return;
        }
        long id = current.conversationId();
        ChatApi.historyAfter(id, messages.get(messages.size() - 1).messageId())
                .whenComplete((history, error) -> Platform.runLater(() -> {
                    if (!isOpen(id) || error != null) {
                        return;
                    }
                    addMissing(history.items());
                    render();
                    scrollToBottom();
                    if (history.nextAfterMessageId() != null) {
                        catchUp();
                    } else {
                        markRead();
                    }
                }));
    }

    /** Adds, at the end and in order, the messages not shown yet; the same message never shows twice. */
    private void addMissing(List<ChatMessage> items) {
        for (ChatMessage m : items) {
            if (messages.stream().noneMatch(old -> old.messageId() == m.messageId())) {
                messages.add(m);
            }
        }
    }

    /** Marks the newest message read; the list reloads so its unread badge disappears. */
    private void markRead() {
        if (messages.isEmpty()) {
            return;
        }
        ChatApi.markRead(current.conversationId(), messages.get(messages.size() - 1).messageId())
                .whenComplete((state, error) -> Platform.runLater(this::reloadConversations));
    }

    /** {@code MESSAGE_NEW}: shown once if its chat is open (the server may repeat a push), else the list moves. */
    private void receive(ChatMessage message) {
        if (!isOpen(message.conversationId())) {
            reloadConversations();
            return;
        }
        if (messages.stream().noneMatch(m -> m.messageId() == message.messageId())) {
            messages.add(message);
            render();
            scrollToBottom();
        }
        markRead();
    }

    /** Day separators, then each message with its time (BR-15), then the failed ones with "Thử lại". */
    private void render() {
        List<Node> lines = new ArrayList<>();
        if (current == null) {
            lines.add(ChatViews.messageLine(Message.system(
                    "Chọn một cuộc trò chuyện, hoặc bấm Nhắn tin ở Bạn bè / Tìm người dùng để bắt đầu.")));
        } else if (nextBefore != null) {
            lines.add(ChatViews.messageLine(Message.system("Cuộn lên để tải thêm tin cũ hơn")));
        } else if (messages.isEmpty() && failed.isEmpty() && unconfirmed.isEmpty()) {
            lines.add(ChatViews.messageLine(Message.system("Chưa có tin nhắn nào. Hãy gửi lời chào!")));
        }
        LocalDate today = LocalDate.now();
        LocalDate day = null;
        for (ChatMessage m : messages) {
            LocalDateTime at = ChatRules.local(m.sentAt());
            if (!at.toLocalDate().equals(day)) {
                day = at.toLocalDate();
                lines.add(ChatViews.messageLine(Message.day(ChatRules.dayLabel(day, today))));
            }
            String time = ChatRules.time(at);
            Message line = m.sender().userId() != current.peer().userId()
                    ? Message.out(m.text(), time) : Message.in(m.text(), time);
            lines.add(selecting ? selectableLine(line) : ChatViews.messageLine(line));
        }
        failed.forEach(text -> lines.add(failedLine(text)));
        unconfirmed.forEach(text -> lines.add(unconfirmedLine(text)));
        messageBox.getChildren().setAll(lines);
    }

    /** No answer: the server may have saved it, so there is no Thử lại (protocol.md "Khi mất phản hồi"). */
    private Node unconfirmedLine(String text) {
        Label note = new Label("Chưa xác nhận — kiểm tra tin ở trên trước khi gửi lại");
        note.getStyleClass().addAll("small", "muted");
        HBox status = new HBox(note);
        status.setAlignment(Pos.CENTER_RIGHT);
        return new VBox(2, ChatViews.messageLine(Message.out(text, null)), status);
    }

    /** UC-15 3b: refused by the server, so not saved: "Gửi lỗi — Thử lại"; Thử lại sends it again. */
    private Node failedLine(String text) {
        Label note = new Label("Gửi lỗi —");
        note.getStyleClass().add("error-text");
        Hyperlink retry = new Hyperlink("Thử lại");
        retry.getStyleClass().add("small");
        retry.setOnAction(e -> {
            if (!sending) {
                failed.remove(text);
                render();
                send(text, false);
            }
        });
        HBox status = new HBox(4, note, retry);
        status.setAlignment(Pos.CENTER_RIGHT);
        return new VBox(2, ChatViews.messageLine(Message.out(text, null)), status);
    }

    // ---- composer ----

    /** Enter sends, Shift+Enter adds a line (UC-15). */
    private void onComposerKey(KeyEvent event) {
        if (event.getCode() != KeyCode.ENTER) {
            return;
        }
        event.consume();
        if (event.isShiftDown()) {
            composerField.replaceSelection("\n");
        } else {
            onSend();
        }
    }

    /** Gửi is off while blank, over 2000 characters (with a warning) or while a message is on its way. */
    private void updateComposer() {
        String error = ChatRules.textError(composerField.getText());
        sendButton.setDisable(current == null || sending || error != null);
        showError(error == null || error.isEmpty() ? null : error);
        updateAi();
    }

    @FXML
    private void onSend() {
        String text = composerField.getText().strip();
        if (current != null && !sending && ChatRules.textError(text) == null) {
            send(text, true);
        }
    }

    private void send(String text, boolean fromComposer) {
        long id = current.conversationId();
        long draft = draftVersion;
        sending = true;
        updateComposer();
        ChatApi.send(id, text).whenComplete((message, error) -> Platform.runLater(() -> {
            sending = false;
            boolean blocked = error != null && isBlocked(error);
            boolean answered = error == null || ErrorText.server(error) != null;
            if (isOpen(id)) {
                if (blocked) {
                    // UC-12: the text stays in the composer; a retried message stays failed.
                    if (!fromComposer) {
                        failed.add(text);
                    }
                } else {
                    // Gửi is off while sending but typing is not: keep what was typed after this text left.
                    if (fromComposer && draftVersion == draft) {
                        composerField.clear();
                    }
                    if (error == null) {
                        messages.add(message);
                    } else if (answered) {
                        failed.add(text);
                    } else {
                        unconfirmed.add(text);
                    }
                }
                render();
                scrollToBottom();
            }
            updateComposer();
            if (blocked) {
                showError(CANNOT_SEND);
            }
            if (error == null) {
                reloadConversations();
            } else if (!answered && isOpen(id)) {
                catchUp();
            }
        }));
    }

    private void showError(String text) {
        composerError.setText(text);
        composerError.setVisible(text != null);
        composerError.setManaged(text != null);
    }

    private static boolean isBlocked(Throwable error) {
        ServerException e = ErrorText.server(error);
        return e != null && "BLOCKED".equals(e.code());
    }

    // ---- "⋯" menu ----

    /** Block, unblock and unfriend change the friend list, this chat's lock and its row in the list. */
    private void afterFriendChange(CompletableFuture<Void> command) {
        long peer = current.peer().userId();
        command.whenComplete((v, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(ErrorText.of(error));
                return;
            }
            loadFriends();
            ChatApi.open(peer).whenComplete((opened, openError) -> Platform.runLater(() -> {
                if (openError == null && isOpen(opened.conversation().conversationId())) {
                    current = opened.conversation();
                    updateHeader();
                    updateLock();
                }
                reloadConversations();
            }));
        }));
    }

    @FXML
    private void onUnfriend() {
        PublicUser peer = current.peer();
        ChatViews.confirmUnfriend(peer.fullName(), () -> afterFriendChange(FriendApi.unfriend(peer.userId())));
    }

    @FXML
    private void onBlock() {
        PublicUser peer = current.peer();
        ChatViews.confirmBlock(peer.fullName(), () -> afterFriendChange(FriendApi.block(peer.userId())));
    }

    @FXML
    private void onUnblock() {
        afterFriendChange(FriendApi.unblock(current.peer().userId()));
    }

    /** Swaps the find bar for the "Đã chọn n tin · Xóa · Hủy" bar and puts a check box before each message. */
    private void setSelecting(boolean on) {
        showSelectBar(on);
        render();
    }

    private void showSelectBar(boolean on) {
        selecting = on;
        findBar.setVisible(!on);
        findBar.setManaged(!on);
        selectBar.setVisible(on);
        selectBar.setManaged(on);
        selectedCount = 0;
        updateSelection();
    }

    /** Day separators and system lines cannot be selected; they stay as they are. */
    private Node selectableLine(Message m) {
        Node line = ChatViews.messageLine(m);
        if (m.kind() == Kind.DAY || m.kind() == Kind.SYSTEM) {
            return line;
        }
        CheckBox check = new CheckBox();
        check.selectedProperty().addListener((obs, was, now) -> {
            selectedCount += now ? 1 : -1;
            updateSelection();
        });
        HBox.setHgrow(line, Priority.ALWAYS);
        HBox row = new HBox(10, check, line);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void updateSelection() {
        selectedLabel.setText("Đã chọn " + selectedCount + " tin");
        deleteSelectedButton.setDisable(selectedCount == 0);
    }

    @FXML
    private void onSelectMessages() {
        setSelecting(true);
    }

    @FXML
    private void onCancelSelect() {
        setSelecting(false);
    }

    @FXML
    private void onDeleteSelected() {
        ChatViews.confirmDeleteSelected(selectedCount);
    }

    @FXML
    private void onNewGroup() {
        Navigator.openDialog("CreateGroupDialog", "Tạo nhóm chat");
    }

    @FXML
    private void onSearchMessages() {
        Navigator.showMain("SearchMessagesView");
    }

    @FXML
    private void onAllFriends() {
        Navigator.showMain("FriendsView");
    }

    @FXML
    private void onClearHistory() {
        ChatViews.confirmClearHistory(current.peer().fullName());
    }

    /** D02 for the open chat; reporting with "Chặn luôn" changes the friend list and locks the composer. */
    @FXML
    private void onReportSpam() {
        FXMLLoader loader = Navigator.loader("ReportSpamDialog");
        Parent root = Navigator.load(loader);
        ReportSpamController dialog = loader.getController();
        dialog.setup(current.conversationId(), current.peer().fullName(), blocked -> {
            if (blocked) {
                afterFriendChange(CompletableFuture.completedFuture(null));
            }
        });
        Navigator.openDialog(root, "Báo cáo spam");
    }

    // ---- AI panel (UC-21) ----

    private void setUpAiPanel() {
        aiPanel.managedProperty().bind(aiPanel.visibleProperty());
        aiToggle.selectedProperty().bindBidirectional(aiPanel.visibleProperty());
        keepOneSelected(aiModeGroup);
        keepOneSelected(styleGroup);
        aiModeGroup.selectedToggleProperty().addListener((obs, old, mode) -> {
            boolean suggest = mode == suggestTab;
            suggestPane.setVisible(suggest);
            suggestPane.setManaged(suggest);
            rewritePane.setVisible(!suggest);
            rewritePane.setManaged(!suggest);
        });
    }

    /** A segmented control always has one choice: clicking the selected button again keeps it selected. */
    private static void keepOneSelected(ToggleGroup group) {
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null && old != null) {
                group.selectToggle(old);
            }
        });
    }

    @FXML
    private void onOpenAi() {
        aiPanel.setVisible(true);
    }

    @FXML
    private void onCloseAi() {
        aiPanel.setVisible(false);
    }

    /** A new chat starts with an empty panel; an answer still on its way for the old chat is dropped. */
    private void resetAi() {
        aiRequest++;
        asking = false;
        suggestionBox.getChildren().clear();
        suggestButton.setText("Tạo gợi ý");
        rewriteResult.setVisible(false);
        rewriteResult.setManaged(false);
        showAiStatus(null, false);
        updateAi();
    }

    /** Buttons are locked while a request waits, with no open chat, or while I block the person. */
    private void updateAi() {
        boolean usable = current != null && !current.blockedByMe() && !asking;
        suggestButton.setDisable(!usable);
        suggestionBox.setDisable(!usable);
        rewriteButton.setDisable(!usable || ChatRules.textError(composerField.getText()) != null);
        useRewriteButton.setDisable(!usable);
    }

    @FXML
    private void onSuggest() {
        long id = current.conversationId();
        long ticket = startAi();
        ChatApi.suggest(id).whenComplete((suggestions, error) -> Platform.runLater(() -> {
            if (!finishAi(ticket, error)) {
                return;
            }
            suggestionBox.getChildren().setAll(suggestions.stream().map(this::suggestionCard).toList());
            suggestButton.setText("Tạo gợi ý khác");
        }));
    }

    /** UC-21 step 4: a click puts the text in the composer; it is not sent. */
    private Button suggestionCard(String text) {
        Button card = new Button(text);
        card.getStyleClass().add("ai-card");
        card.setWrapText(true);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setOnAction(e -> putInComposer(text));
        return card;
    }

    @FXML
    private void onRewrite() {
        long id = current.conversationId();
        String draft = composerField.getText().strip();
        RewriteStyle style = RewriteStyle.valueOf((String) styleGroup.getSelectedToggle().getUserData());
        long ticket = startAi();
        ChatApi.rewrite(id, draft, style).whenComplete((text, error) -> Platform.runLater(() -> {
            if (!finishAi(ticket, error)) {
                return;
            }
            originalLabel.setText(draft);
            rewrittenLabel.setText(text);
            rewriteResult.setVisible(true);
            rewriteResult.setManaged(true);
        }));
    }

    @FXML
    private void onUseRewrite() {
        putInComposer(rewrittenLabel.getText());
    }

    private void putInComposer(String text) {
        composerField.setText(text);
        composerField.requestFocus();
        composerField.positionCaret(text.length());
    }

    private long startAi() {
        asking = true;
        showAiStatus("Đang hỏi trợ lý AI…", false);
        updateAi();
        return ++aiRequest;
    }

    /** {@code false} when the answer is stale or failed (the error is then shown); unlocks the panel either way. */
    private boolean finishAi(long ticket, Throwable error) {
        if (ticket != aiRequest) {
            return false;
        }
        asking = false;
        updateAi();
        if (error != null) {
            showAiStatus(aiErrorText(error), true);
            return false;
        }
        showAiStatus(null, false);
        return true;
    }

    /** The server words its own AI failures ("Trợ lý AI chưa phản hồi, thử lại sau."). */
    private static String aiErrorText(Throwable error) {
        ServerException e = ErrorText.server(error);
        boolean own = e != null && ("UNAVAILABLE".equals(e.code()) || "VALIDATION".equals(e.code()));
        return own ? e.getMessage() : ErrorText.of(error);
    }

    private void showAiStatus(String text, boolean error) {
        aiStatus.setText(text);
        aiStatus.getStyleClass().setAll("label", "small", error ? "error-text" : "muted");
        aiStatus.setVisible(text != null);
        aiStatus.setManaged(text != null);
    }
}
