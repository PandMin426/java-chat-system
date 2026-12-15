package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.api.FriendApi.PublicUser;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.GroupApi;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

/**
 * Picked people as chips above a suggestion list, shared by D01 (create group) and D04 (add members).
 * Clicking a suggestion picks it, the chip's x puts it back; the confirm button is off while fewer than
 * {@code minPicked} people are picked.
 */
final class MemberPicker {

    private final int minimum;
    private final Label count;
    private final FlowPane chipPane;
    private final VBox suggestionBox;
    private final Button confirmButton;
    private final BooleanSupplier valid;
    private final Set<Long> excluded;
    private final Map<Long, PublicUser> picked = new LinkedHashMap<>();
    private List<PublicUser> suggestions = List.of();
    private int query;
    private boolean busy;

    MemberPicker(int minimum, Label count, FlowPane chips, VBox results, Button confirm, TextField search,
                 Set<Long> excluded, BooleanSupplier valid) {
        this.minimum = minimum;
        this.count = count;
        this.chipPane = chips;
        this.suggestionBox = results;
        this.confirmButton = confirm;
        this.valid = valid;
        this.excluded = excluded;
        search.textProperty().addListener((obs, old, value) -> load(value.strip()));
        load("");
    }

    private void load(String text) {
        int request = ++query;
        long ticket = AppSession.ticket();
        suggestions = List.of();
        refresh();
        suggestionBox.getChildren().setAll(new Label("Đang tải…"));
        CompletableFuture<List<PublicUser>> result = text.isEmpty()
                ? FriendApi.friends().thenApply(rows -> rows.stream()
                        .map(f -> new PublicUser(f.userId(), f.username(), f.fullName())).toList())
                : FriendApi.search(text).thenApply(rows -> rows.stream().filter(r -> !r.blockedByMe())
                        .map(r -> new PublicUser(r.userId(), r.username(), r.fullName())).toList());
        result.whenComplete((people, error) -> Platform.runLater(() -> {
            if (request != query || !AppSession.isCurrent(ticket)) {
                return;
            }
            if (error != null) {
                suggestionBox.getChildren().setAll(new Label(GroupApi.error(error)));
                return;
            }
            var me = AppSession.currentUser();
            suggestions = people.stream().filter(p -> !excluded.contains(p.userId())
                    && (me == null || me.userId() != p.userId())).toList();
            refresh();
        }));
    }

    void select(PublicUser person) {
        picked.put(person.userId(), person);
        refresh();
    }

    List<Long> ids() {
        return List.copyOf(picked.keySet());
    }

    void setBusy(boolean value) {
        busy = value;
        chipPane.setDisable(value);
        suggestionBox.setDisable(value);
        updateButton();
    }

    void updateButton() {
        confirmButton.setDisable(busy || picked.size() < minimum || !valid.getAsBoolean());
    }

    private void refresh() {
        count.setText((minimum == 2 ? "Thành viên" : "Thành viên mới") + " · " + picked.size() + " đã chọn");
        chipPane.getChildren().setAll(picked.values().stream().map(this::chip).toList());
        suggestionBox.getChildren().setAll(suggestions.stream().filter(p -> !picked.containsKey(p.userId()))
                .map(this::suggestion).toList());
        if (suggestionBox.getChildren().isEmpty()) {
            suggestionBox.getChildren().add(new Label("Không còn gợi ý. Tìm theo tên hoặc tên đăng nhập."));
        }
        updateButton();
    }

    private Node chip(PublicUser p) {
        Label name = new Label(p.fullName());
        name.getStyleClass().add("small");
        Label username = new Label(p.username());
        username.getStyleClass().addAll("mono", "xs", "muted");
        Button remove = new Button(null, new FontIcon("fth-x"));
        remove.getStyleClass().addAll("ghost", "sm", "icon");
        remove.setOnAction(e -> {
            picked.remove(p.userId());
            refresh();
        });
        HBox chip = new HBox(name, username, remove);
        chip.getStyleClass().add("chip");
        return chip;
    }

    private Node suggestion(PublicUser p) {
        Label name = new Label(p.fullName() + "  ");
        name.getStyleClass().add("small");
        Label username = new Label(p.username());
        username.getStyleClass().addAll("mono", "xs", "muted");
        HBox text = new HBox(name, username);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(10, ChatViews.avatar(ChatViews.initials(p.fullName()), null, "sm"), text);
        row.getStyleClass().add("suggestion");
        row.setOnMouseClicked(e -> {
            picked.put(p.userId(), p);
            refresh();
        });
        return row;
    }
}
