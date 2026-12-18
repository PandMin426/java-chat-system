package com.chatapp.user.controller;

import com.chatapp.user.Navigator;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.PublicUser;
import com.chatapp.user.api.ChatApi.SearchMatch;
import com.chatapp.user.api.ChatApi.SearchResult;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.net.ErrorText;
import com.chatapp.user.sample.SampleData.Kind;
import com.chatapp.user.sample.SampleData.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * S08 Tìm tin nhắn (UC-20): {@code SEARCH_MESSAGES} without {@code conversationId} searches every 1-1 chat. Results
 * are grouped by chat, newest chat first; clicking one shows it among its neighbours ({@code LOAD_AROUND}), and
 * "Mở cuộc trò chuyện" (or a double click) opens S04 at that message. Only the newest page is shown (no paging).
 */
public class SearchMessagesController {

    /** Messages in the preview: the result and three on each side. */
    private static final int PREVIEW_SIZE = 7;

    @FXML
    private TextField queryField;
    @FXML
    private Label countLabel;
    @FXML
    private VBox resultBox;
    @FXML
    private StackPane previewAvatarBox;
    @FXML
    private Label previewNameLabel;
    @FXML
    private Label previewInfoLabel;
    @FXML
    private Button openButton;
    @FXML
    private VBox previewBox;

    /** The results in the order shown, for "Kết quả 2/4". */
    private final List<SearchMatch> shown = new ArrayList<>();
    private final Map<SearchMatch, Node> rows = new LinkedHashMap<>();
    private String query;
    private SearchMatch selected;
    /** Goes up on every search, so only the answer to the last one is shown. */
    private long version;

    @FXML
    private void initialize() {
        preview(null);
        Platform.runLater(queryField::requestFocus);
    }

    @FXML
    private void onSearch() {
        String q = queryField.getText().strip();
        if (q.isEmpty()) {
            return;
        }
        long current = ++version;
        countLabel.setText("Đang tìm…");
        ChatApi.search(q, null).whenComplete((result, error) -> Platform.runLater(() -> {
            if (current != version) {
                return;
            }
            if (error != null) {
                countLabel.setText(ErrorText.of(error));
                return;
            }
            show(q, result);
        }));
    }

    private void show(String q, SearchResult result) {
        query = q;
        shown.clear();
        rows.clear();
        resultBox.getChildren().clear();
        // Group by chat, keeping the order of each chat's newest match.
        Map<Long, List<SearchMatch>> byChat = new LinkedHashMap<>();
        for (SearchMatch match : result.items()) {
            byChat.computeIfAbsent(match.message().conversationId(), id -> new ArrayList<>()).add(match);
        }
        for (List<SearchMatch> chat : byChat.values()) {
            resultBox.getChildren().add(groupHeader(chat.get(0).peer()));
            for (SearchMatch match : chat) {
                Node row = result(match);
                shown.add(match);
                rows.put(match, row);
                resultBox.getChildren().add(row);
            }
        }
        long total = result.totalMatches();
        if (total == 0) {
            countLabel.setText("Không tìm thấy tin nhắn nào");
        } else if (total > shown.size()) {
            countLabel.setText(total + " kết quả · hiện " + shown.size() + " tin mới nhất");
        } else {
            countLabel.setText(total + " kết quả");
        }
        preview(shown.isEmpty() ? null : shown.get(0));
    }

    private Node groupHeader(PublicUser peer) {
        Label name = new Label(peer.fullName());
        name.getStyleClass().addAll("small", "strong");
        HBox header = new HBox(8, ChatViews.avatar(ChatViews.initials(peer.fullName()), null, "sm"), name);
        header.getStyleClass().add("result-group");
        return header;
    }

    /** "Bạn: " before my own messages, the hit highlighted, the date and time under it. */
    private Node result(SearchMatch match) {
        ChatMessage m = match.message();
        String[] parts = ChatRules.hitParts(m.text().replace('\n', ' '), query, ChatRules.HIT_CONTEXT);
        Text who = ChatViews.text(mine(match) ? "Bạn: " : "");
        who.getStyleClass().add("who");
        TextFlow text = new TextFlow(who, ChatViews.text(parts[0]));
        if (parts[1] != null) {
            Label highlight = new Label(parts[1]);
            highlight.getStyleClass().add("hl");
            text.getChildren().addAll(highlight, ChatViews.text(parts[2]));
        }
        text.getStyleClass().add("result-text");
        Label time = new Label(ChatRules.resultTime(ChatRules.local(m.sentAt()), LocalDate.now()));
        time.getStyleClass().addAll("mono", "xs", "muted");
        VBox box = new VBox(3, text, time);
        box.getStyleClass().add("result");
        box.setAlignment(Pos.CENTER_LEFT);
        box.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                open(match);
            } else {
                preview(match);
            }
        });
        return box;
    }

    /** Shows the result among its neighbours; {@code null} = nothing chosen yet. */
    private void preview(SearchMatch match) {
        selected = match;
        rows.forEach((m, row) -> row.getStyleClass().remove("selected"));
        openButton.setDisable(match == null);
        previewBox.getChildren().clear();
        if (match == null) {
            previewAvatarBox.getChildren().clear();
            previewNameLabel.setText("Chưa chọn kết quả");
            previewInfoLabel.setText("");
            ChatViews.fillMessages(previewBox, List.of(Message.system(query == null
                    ? "Nhập từ khóa rồi nhấn Enter để tìm trong mọi cuộc trò chuyện 1-1."
                    : "Không có kết quả để xem.")));
            return;
        }
        rows.get(match).getStyleClass().add("selected");
        ChatMessage m = match.message();
        String name = match.peer().fullName();
        previewAvatarBox.getChildren().setAll(ChatViews.avatar(ChatViews.initials(name), null));
        previewNameLabel.setText(name);
        previewInfoLabel.setText("Kết quả " + (shown.indexOf(match) + 1) + "/" + shown.size() + " · "
                + ChatRules.resultTime(ChatRules.local(m.sentAt()), LocalDate.now()));
        ChatApi.around(m.conversationId(), m.messageId(), PREVIEW_SIZE)
                .whenComplete((around, error) -> Platform.runLater(() -> {
                    if (selected != match) {
                        return;
                    }
                    if (error != null) {
                        ChatViews.fillMessages(previewBox, List.of(Message.system(ErrorText.of(error))));
                        return;
                    }
                    ChatViews.fillMessages(previewBox, lines(match, around.items()));
                }));
    }

    /** Day separators, then the messages; the result has the focus border and its hit highlighted. */
    private List<Message> lines(SearchMatch match, List<ChatMessage> items) {
        LocalDate today = LocalDate.now();
        LocalDate day = null;
        List<Message> lines = new ArrayList<>();
        for (ChatMessage m : items) {
            LocalDateTime at = ChatRules.local(m.sentAt());
            if (!at.toLocalDate().equals(day)) {
                day = at.toLocalDate();
                lines.add(Message.day(ChatRules.dayLabel(day, today)));
            }
            Kind kind = m.sender().userId() == match.peer().userId() ? Kind.IN : Kind.OUT;
            String time = ChatRules.time(at);
            if (m.messageId() == match.message().messageId()) {
                String[] parts = ChatRules.hitParts(m.text(), query, Integer.MAX_VALUE);
                lines.add(Message.hit(kind, parts[0], parts[1], parts[2], time, true));
            } else {
                lines.add(kind == Kind.IN ? Message.in(m.text(), time) : Message.out(m.text(), time));
            }
        }
        return lines;
    }

    private static boolean mine(SearchMatch match) {
        return match.message().sender().userId() != match.peer().userId();
    }

    private void open(SearchMatch match) {
        Navigator.showChatAt(match.peer().userId(), match.message().messageId());
    }

    @FXML
    private void onBack() {
        Navigator.showMain("ChatView");
    }

    @FXML
    private void onOpenConversation() {
        if (selected != null) {
            open(selected);
        }
    }
}
