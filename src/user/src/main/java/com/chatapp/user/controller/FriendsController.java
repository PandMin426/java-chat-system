package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.BlockedUser;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendRequest;
import com.chatapp.user.api.FriendApi.FriendStatus;
import com.chatapp.user.api.FriendRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerConnection;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.text.Collator;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * S06 Bạn bè (UC-07, UC-10..13). The lists come from {@link FriendApi} and are filtered here; every action and
 * list push reloads them. Only {@code FRIEND_STATUS} updates the screen in place, because it can arrive often.
 */
public class FriendsController {

    private static final DateTimeFormatter SENT_AT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());
    private static final Comparator<Friend> ONLINE_FIRST = Comparator.comparing((Friend f) -> !f.online())
            .thenComparing(Friend::fullName, Collator.getInstance(Navigator.LOCALE));

    @FXML
    private Label summaryLabel;
    @FXML
    private TextField filterField;
    @FXML
    private Label errorLabel;
    @FXML
    private Tab allTab;
    @FXML
    private Tab onlineTab;
    @FXML
    private Tab requestTab;
    @FXML
    private Tab blockedTab;
    @FXML
    private VBox allBox;
    @FXML
    private VBox onlineBox;
    @FXML
    private VBox requestBox;
    @FXML
    private VBox blockedBox;

    private final ServerConnection connection = AppSession.connection();
    private final Consumer<Object> onStatus = p -> Platform.runLater(() -> updateStatus((FriendStatus) p));
    private final Consumer<Object> onListChanged = p -> Platform.runLater(this::reload);
    private List<Friend> friends = List.of();
    private List<FriendRequest> requests = List.of();
    private List<BlockedUser> blocked = List.of();

    @FXML
    private void initialize() {
        filterField.textProperty().addListener((obs, old, text) -> render());
        connection.onPush("FRIEND_STATUS", onStatus);
        connection.onPush("FRIEND_REQUEST_NEW", onListChanged);
        connection.onPush("FRIEND_LIST_CHANGED", onListChanged);
        // Stop listening once the main window swaps this screen out, or every visit would add listeners.
        filterField.sceneProperty().addListener((obs, old, scene) -> {
            if (old != null && scene == null) {
                connection.offPush("FRIEND_STATUS", onStatus);
                connection.offPush("FRIEND_REQUEST_NEW", onListChanged);
                connection.offPush("FRIEND_LIST_CHANGED", onListChanged);
            }
        });
        reload();
    }

    private void reload() {
        CompletableFuture<List<Friend>> loadFriends = FriendApi.friends();
        CompletableFuture<List<FriendRequest>> loadRequests = FriendApi.requests();
        CompletableFuture<List<BlockedUser>> loadBlocked = FriendApi.blocked();
        CompletableFuture.allOf(loadFriends, loadRequests, loadBlocked).whenComplete((done, error) ->
                Platform.runLater(() -> {
                    if (error != null) {
                        showError(ErrorText.of(error));
                        return;
                    }
                    friends = loadFriends.join().stream().sorted(ONLINE_FIRST).toList();
                    requests = loadRequests.join();
                    blocked = loadBlocked.join();
                    showError(null);
                    render();
                }));
    }

    private void updateStatus(FriendStatus status) {
        friends = friends.stream()
                .map(f -> f.userId() == status.userId()
                        ? new Friend(f.userId(), f.username(), f.fullName(), status.online(), f.friendsSince()) : f)
                .sorted(ONLINE_FIRST)
                .toList();
        render();
    }

    private void render() {
        String filter = filterField.getText();
        List<Friend> shown = friends.stream().filter(f -> FriendRules.matches(filter, f.fullName(), f.username()))
                .toList();
        long online = friends.stream().filter(Friend::online).count();
        fill(allBox, friends.isEmpty(), shown.stream().map(this::friendRow).toList(), noFriends());
        fill(onlineBox, online == 0, shown.stream().filter(Friend::online).map(this::friendRow).toList(),
                empty("Chưa có bạn nào đang online"));
        fill(requestBox, requests.isEmpty(), requests.stream()
                .filter(r -> FriendRules.matches(filter, r.sender().fullName(), r.sender().username()))
                .map(this::requestRow).toList(), empty("Không có lời mời nào"));
        fill(blockedBox, blocked.isEmpty(), blocked.stream()
                .filter(b -> FriendRules.matches(filter, b.fullName(), b.username()))
                .map(this::blockedRow).toList(), empty("Bạn chưa chặn ai"));
        allTab.setText("Tất cả · " + friends.size());
        onlineTab.setText("Đang online · " + online);
        requestTab.setText("Lời mời · " + requests.size());
        blockedTab.setText("Đã chặn · " + blocked.size());
        summaryLabel.setText(friends.size() + " bạn · " + online + " đang online · "
                + requests.size() + " lời mời đang chờ");
    }

    /** The rows, the tab's empty state when it has nobody at all, or a note when the filter hides everyone. */
    private static void fill(VBox box, boolean nobody, List<Node> rows, Node emptyState) {
        if (nobody) {
            box.getChildren().setAll(emptyState);
        } else if (rows.isEmpty()) {
            box.getChildren().setAll(empty("Không có ai khớp với bộ lọc"));
        } else {
            box.getChildren().setAll(rows);
        }
    }

    private Node friendRow(Friend f) {
        Button chat = button("Nhắn tin", "sm");
        chat.setOnAction(e -> Navigator.showChat(f.userId()));
        Button group = button("Tạo nhóm", "sm");
        group.setOnAction(e -> Navigator.createGroup(
                new FriendApi.PublicUser(f.userId(), f.username(), f.fullName())));
        MenuItem unfriend = new MenuItem("Hủy kết bạn");
        unfriend.setOnAction(e -> ChatViews.confirmUnfriend(f.fullName(), () -> run(FriendApi.unfriend(f.userId()))));
        // No "Báo cáo spam" here: only someone who sent you messages can be reported, from that chat (D37).
        MenuItem block = new MenuItem("Chặn…");
        block.getStyleClass().add("danger");
        block.setOnAction(e -> ChatViews.confirmBlock(f.fullName(), () -> run(FriendApi.block(f.userId()))));
        MenuButton more = new MenuButton(null, new FontIcon("fth-more-horizontal"), unfriend, block);
        more.getStyleClass().addAll("ghost", "sm", "icon");
        return row(f.fullName(), f.username(), f.online() ? "Đang online" : "Offline", f.online(), chat, group, more);
    }

    private Node requestRow(FriendRequest r) {
        return row(r.sender().fullName(), r.sender().username(), "Gửi lúc " + SENT_AT.format(r.requestedAt()), null,
                action("Từ chối", () -> FriendApi.respond(r.requestId(), false), "sm"),
                action("Chấp nhận", () -> FriendApi.respond(r.requestId(), true), "sm", "primary"));
    }

    private Node blockedRow(BlockedUser b) {
        return row(b.fullName(), b.username(), "Hai bên không nhắn tin 1-1 được với nhau", null,
                action("Bỏ chặn", () -> FriendApi.unblock(b.userId()), "sm"));
    }

    /** {@code online == null} hides the status dot. */
    private Node row(String fullName, String username, String subText, Boolean online, Node... actions) {
        Label name = new Label(fullName);
        name.getStyleClass().add("strong");
        Label user = new Label(username);
        user.getStyleClass().addAll("mono", "small", "muted");
        HBox title = new HBox(8, name, user);
        Label sub = new Label(subText);
        sub.getStyleClass().addAll("small", "muted");
        VBox text = new VBox(2, title, sub);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(12, ChatViews.avatar(ChatViews.initials(fullName), online), text);
        row.getChildren().addAll(actions);
        row.getStyleClass().add("person-row");
        return row;
    }

    private Node noFriends() {
        Button find = button("Tìm người dùng", "sm", "primary");
        find.setOnAction(e -> onFindPeople());
        HBox row = (HBox) empty("Chưa có bạn bè");
        row.getChildren().addAll(ChatViews.spacer(), find);
        return row;
    }

    private static Node empty(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted");
        HBox row = new HBox(12, label);
        row.getStyleClass().add("person-row");
        return row;
    }

    /** A row button that sends its command once; the lists reload when the server answers. */
    private Button action(String text, Supplier<CompletableFuture<Void>> command, String... classes) {
        Button button = button(text, classes);
        button.setOnAction(e -> {
            button.setDisable(true);
            run(command.get());
        });
        return button;
    }

    /** Reloads after a successful command; on failure keeps the lists, shows why and re-enables the buttons. */
    private void run(CompletableFuture<Void> command) {
        command.whenComplete((v, error) -> Platform.runLater(() -> {
            if (error != null) {
                showError(ErrorText.of(error));
                render();
            } else {
                reload();
            }
        }));
    }

    private void showError(String text) {
        errorLabel.setText(text);
        errorLabel.setVisible(text != null);
        errorLabel.setManaged(text != null);
    }

    private static Button button(String text, String... classes) {
        Button button = new Button(text);
        button.getStyleClass().addAll(classes);
        return button;
    }

    @FXML
    private void onFindPeople() {
        Navigator.showMain("SearchUsersView");
    }
}
