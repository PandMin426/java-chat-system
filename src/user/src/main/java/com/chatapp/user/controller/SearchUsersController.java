package com.chatapp.user.controller;

import com.chatapp.user.Navigator;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.Relation;
import com.chatapp.user.api.FriendApi.SearchResult;
import com.chatapp.user.api.FriendRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.net.ServerException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * S07 Tìm người dùng (UC-08, UC-09). Enter sends {@code SEARCH_USERS}; each result gets the button of its relation,
 * and a button that succeeds redraws only its own row with the new relation.
 */
public class SearchUsersController {

    @FXML
    private TextField queryField;
    @FXML
    private Label countLabel;
    @FXML
    private Label messageLabel;
    @FXML
    private VBox resultBox;
    /** Bumped on the FX thread by every search, so a late answer to an older query can tell it is stale. */
    private long searchId;

    @FXML
    private void initialize() {
        queryField.setOnAction(e -> search());
    }

    /** Every Enter, valid or not, starts a new search; only the answer to the latest one is drawn. */
    private void search() {
        long id = ++searchId;
        String query = queryField.getText().trim();
        resultBox.getChildren().clear();
        countLabel.setText("");
        String error = FriendRules.searchError(query);
        if (error != null) {
            messageLabel.setText(error);
            return;
        }
        messageLabel.setText("");
        FriendApi.search(query).whenComplete((results, failure) -> Platform.runLater(() -> {
            if (id != searchId) {
                return;
            }
            if (failure != null) {
                messageLabel.setText(ErrorText.of(failure));
                return;
            }
            countLabel.setText(results.size() + " kết quả");
            messageLabel.setText(results.isEmpty() ? "Không tìm thấy người dùng phù hợp." : "");
            resultBox.getChildren().setAll(results.stream().map(this::row).toList());
        }));
    }

    private Node row(SearchResult u) {
        Label name = new Label(u.fullName());
        name.getStyleClass().add("strong");
        Label username = new Label(u.username());
        username.getStyleClass().addAll("mono", "small", "muted");
        VBox text = new VBox(2, name, username);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(12, ChatViews.avatar(ChatViews.initials(u.fullName()), null), text);
        row.getChildren().addAll(actions(u, row));
        // Anyone found can be messaged or put in a new group, friend or not, unless I blocked them (BR-06).
        if (!u.blockedByMe()) {
            Button chat = button("Nhắn tin", "sm");
            chat.setOnAction(e -> Navigator.showChat(u.userId()));
            Button group = button("Tạo nhóm", "sm");
            group.setOnAction(e -> Navigator.createGroup(
                new FriendApi.PublicUser(u.userId(), u.username(), u.fullName())));
            row.getChildren().addAll(chat, group);
        }
        row.getStyleClass().add("person-row");
        return row;
    }

    private Node[] actions(SearchResult u, HBox row) {
        if (u.blockedByMe()) {
            return new Node[]{badge("Đã chặn", "bad")};
        }
        Long requestId = u.pendingRequestId();
        return switch (u.relation()) {
            // The server accepts at once when that person had already invited me.
            case NONE -> new Node[]{action("Kết bạn", () -> FriendApi.sendRequest(u.userId()).thenApply(r ->
                    "ACCEPTED".equals(r.status()) ? with(u, Relation.FRIEND, null)
                            : with(u, Relation.SENT, r.requestId())), row, "sm", "primary")};
            case SENT -> new Node[]{action("Đã gửi lời mời · Hủy", () -> FriendApi.cancelRequest(requestId)
                    .thenApply(v -> with(u, Relation.NONE, null)), row, "sm", "sent")};
            case INCOMING -> new Node[]{
                    action("Từ chối", () -> FriendApi.respond(requestId, false)
                            .thenApply(v -> with(u, Relation.NONE, null)), row, "sm"),
                    action("Chấp nhận", () -> FriendApi.respond(requestId, true)
                            .thenApply(v -> with(u, Relation.FRIEND, null)), row, "sm", "primary")};
            case FRIEND -> new Node[]{badge("Bạn bè", "ok")};
        };
    }

    private static SearchResult with(SearchResult u, Relation relation, Long requestId) {
        return new SearchResult(u.userId(), u.username(), u.fullName(), relation, requestId, u.blockedByMe(),
                u.canStartPrivateChat());
    }

    /** Sends the command once; on success the row is redrawn in its new state, on failure the reason is shown. */
    private Button action(String text, Supplier<CompletableFuture<SearchResult>> command, HBox row,
                          String... classes) {
        Button button = button(text, classes);
        button.setOnAction(e -> {
            button.setDisable(true);
            command.get().whenComplete((next, failure) -> Platform.runLater(() -> {
                if (failure != null) {
                    button.setDisable(false);
                    messageLabel.setText(errorText(failure));
                    return;
                }
                messageLabel.setText("");
                int index = resultBox.getChildren().indexOf(row);
                if (index >= 0) {
                    resultBox.getChildren().set(index, row(next));
                }
            }));
        });
        return button;
    }

    private static String errorText(Throwable failure) {
        ServerException e = ErrorText.server(failure);
        return e != null && "BLOCKED".equals(e.code()) ? "Không thể gửi lời mời tới người này." : ErrorText.of(failure);
    }

    private static Label badge(String text, String kind) {
        Label badge = new Label(text);
        badge.getStyleClass().addAll("badge", kind);
        return badge;
    }

    private static Button button(String text, String... classes) {
        Button button = new Button(text);
        button.getStyleClass().addAll(classes);
        return button;
    }
}
