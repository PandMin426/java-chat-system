package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.LoginHistoryDao;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.model.GroupMember;
import com.chatapp.admin.model.LoginRow;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.UserRow;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** S11 Quản lý người dùng (UC-31..38): 50 rows per page, filtered and sorted by the database. */
public class UsersController {

    @FXML
    private Label countLabel;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> statusBox;
    @FXML
    private Label errorLabel;
    @FXML
    private TableView<UserRow> table;
    @FXML
    private TableColumn<UserRow, String> usernameColumn;
    @FXML
    private TableColumn<UserRow, String> nameColumn;
    @FXML
    private TableColumn<UserRow, LocalDate> createdColumn;
    @FXML
    private TableColumn<UserRow, Boolean> statusColumn;
    @FXML
    private Label pageSummary;
    @FXML
    private Button prevButton;
    @FXML
    private Label pageLabel;
    @FXML
    private Button nextButton;
    @FXML
    private VBox detailPane;
    @FXML
    private Label initialsLabel;
    @FXML
    private Label nameLabel;
    @FXML
    private Label usernameLabel;
    @FXML
    private Label statusBadge;
    @FXML
    private Button lockButton;
    @FXML
    private Label emailLabel;
    @FXML
    private Label genderLabel;
    @FXML
    private Label birthLabel;
    @FXML
    private Label addressLabel;
    @FXML
    private Label createdLabel;
    @FXML
    private TableView<LoginRow> loginTable;
    @FXML
    private TableColumn<LoginRow, LocalDateTime> loginTimeColumn;
    @FXML
    private Tab friendsTab;
    @FXML
    private VBox friendBox;

    private int page = 1;
    /** Answers to an older request are dropped, so fast typing never shows stale rows. */
    private int request;
    private Long keepSelected;
    /** A failed ADMIN_KICK after "Khóa", shown again once the reloaded page arrives. */
    private String keepWarning;

    @FXML
    private void initialize() {
        Tables.text(usernameColumn, UserRow::username, true);
        Tables.text(nameColumn, UserRow::fullName, false);
        Tables.date(createdColumn, UserRow::created, Tables.DATE);
        Tables.graphic(statusColumn, UserRow::locked,
                locked -> locked ? Tables.badge("Bị khóa", "bad") : Tables.badge("Hoạt động", "ok"));
        Tables.date(loginTimeColumn, LoginRow::time, Tables.DATE_TIME);

        // Sorting is done by the database across all pages; the table only reports which header was clicked.
        table.setSortPolicy(t -> true);
        createdColumn.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(createdColumn);
        table.getSortOrder().addListener((ListChangeListener<TableColumn<UserRow, ?>>) c -> reloadFromFirstPage());
        nameColumn.sortTypeProperty().addListener((obs, old, type) -> reloadFromFirstPage());
        createdColumn.sortTypeProperty().addListener((obs, old, type) -> reloadFromFirstPage());

        searchField.textProperty().addListener((obs, old, text) -> reloadFromFirstPage());
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, user) -> showDetail(user));
        showDetail(null);
        reload();
    }

    /** S12 opens this screen searched on one username (UC-39). */
    public void search(String username) {
        searchField.setText(username);
    }

    @FXML
    private void onFilter() {
        reloadFromFirstPage();
    }

    @FXML
    private void onPrev() {
        page--;
        reload();
    }

    @FXML
    private void onNext() {
        page++;
        reload();
    }

    private void reloadFromFirstPage() {
        page = 1;
        reload();
    }

    private void reload() {
        if (!AdminSession.signedIn()) {
            return;
        }
        int mine = ++request;
        String query = searchField.getText();
        Boolean locked = switch (statusBox.getValue()) {
            case "Hoạt động" -> false;
            case "Bị khóa" -> true;
            default -> null;
        };
        UserDao.Sort sort = sort();
        int wanted = page;
        Async.run(() -> new UserDao(AdminSession.db()).page(query, locked, sort, wanted), result -> {
            if (mine == request) {
                showPage(result);
            }
        }, error -> {
            if (mine == request) {
                showError(Async.message(error));
            }
        });
    }

    private UserDao.Sort sort() {
        TableColumn<UserRow, ?> column = table.getSortOrder().isEmpty() ? createdColumn : table.getSortOrder().get(0);
        boolean ascending = column.getSortType() == TableColumn.SortType.ASCENDING;
        if (column == nameColumn) {
            return ascending ? UserDao.Sort.NAME_ASC : UserDao.Sort.NAME_DESC;
        }
        return ascending ? UserDao.Sort.CREATED_ASC : UserDao.Sort.CREATED_DESC;
    }

    private void showPage(Page<UserRow> result) {
        hideError();
        if (keepWarning != null) {
            showError(keepWarning);
            keepWarning = null;
        }
        Long selected = keepSelected != null ? keepSelected
                : table.getSelectionModel().getSelectedItem() == null ? null
                : table.getSelectionModel().getSelectedItem().userId();
        keepSelected = null;
        table.getItems().setAll(result.items());
        countLabel.setText(result.total() + " tài khoản · không gồm tài khoản đã xóa");
        pageSummary.setText(result.summary());
        pageLabel.setText(result.page() + " / " + result.pages());
        prevButton.setDisable(result.page() <= 1);
        nextButton.setDisable(result.page() >= result.pages());
        result.items().stream().filter(u -> selected != null && u.userId() == selected).findFirst()
                .ifPresentOrElse(u -> table.getSelectionModel().select(u),
                        () -> {
                            if (!result.items().isEmpty()) {
                                table.getSelectionModel().select(0);
                            }
                        });
    }

    private void showDetail(UserRow u) {
        detailPane.setDisable(u == null);
        loginTable.getItems().clear();
        friendBox.getChildren().clear();
        friendsTab.setText("Bạn bè");
        if (u == null) {
            for (Label label : List.of(initialsLabel, nameLabel, usernameLabel, statusBadge, emailLabel, genderLabel,
                    birthLabel, addressLabel, createdLabel)) {
                label.setText(null);
            }
            return;
        }
        initialsLabel.setText(initials(u.fullName()));
        nameLabel.setText(u.fullName());
        usernameLabel.setText(u.username());
        statusBadge.setText(u.locked() ? "Bị khóa" : "Hoạt động");
        statusBadge.getStyleClass().setAll("label", "badge", u.locked() ? "bad" : "ok");
        lockButton.setText(u.locked() ? "Mở khóa" : "Khóa");
        emailLabel.setText(u.email());
        genderLabel.setText(u.gender() == null ? "—" : u.gender());
        birthLabel.setText(u.birthDate() == null ? "—" : Tables.DATE.format(u.birthDate()));
        addressLabel.setText(u.address() == null ? "—" : u.address());
        createdLabel.setText(Tables.DATE.format(u.created()));

        long id = u.userId();
        Async.run(() -> new LoginHistoryDao(AdminSession.db()).recentFor(id), logins -> {
            if (isShown(id)) {
                loginTable.getItems().setAll(logins);
            }
        }, error -> showError(Async.message(error)));
        Async.run(() -> new UserDao(AdminSession.db()).friendsOf(id), friends -> {
            if (isShown(id)) {
                friendsTab.setText("Bạn bè · " + friends.size());
                friends.forEach(f -> friendBox.getChildren().add(personRow(f, "Bạn từ ")));
            }
        }, error -> showError(Async.message(error)));
    }

    private boolean isShown(long userId) {
        UserRow shown = table.getSelectionModel().getSelectedItem();
        return shown != null && shown.userId() == userId;
    }

    /** Avatar, name, username and "{@code sincePrefix}dd/MM/yyyy"; shared with S13. */
    static Node personRow(GroupMember m, String sincePrefix) {
        Label avatar = new Label(initials(m.fullName()));
        avatar.getStyleClass().addAll("avatar", "sm");
        Label name = new Label(m.fullName());
        name.getStyleClass().add("small");
        Label username = new Label(m.username() == null ? "—" : m.username());
        username.getStyleClass().addAll("xs", "muted", "mono");
        VBox text = new VBox(name, username);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(10, avatar, text);
        if (m.admin()) {
            row.getChildren().add(Tables.badge("Admin", "dark"));
        }
        if (m.since() != null) {
            Label since = new Label(sincePrefix + Tables.DATE.format(m.since()));
            since.getStyleClass().addAll("xs", "muted");
            row.getChildren().add(since);
        }
        row.getStyleClass().add("member-row");
        return row;
    }

    /** First letters of the last two words, e.g. "Trần Thị Bích" → "TB". */
    static String initials(String fullName) {
        String[] words = fullName.trim().split("\\s+");
        return Arrays.stream(words, Math.max(0, words.length - 2), words.length)
                .map(w -> w.substring(0, 1).toUpperCase(AdminNavigator.LOCALE))
                .collect(Collectors.joining());
    }

    private UserRow selected() {
        return table.getSelectionModel().getSelectedItem();
    }

    @FXML
    private void onAdd() {
        AdminNavigator.openUserForm(null, id -> {
            keepSelected = id;
            reload();
        });
    }

    @FXML
    private void onEdit() {
        if (selected() != null) {
            AdminNavigator.openUserForm(selected(), id -> reload());
        }
    }

    @FXML
    private void onResetPassword() {
        if (selected() != null) {
            AdminNavigator.openResetPassword(selected());
        }
    }

    /** UC-35: lock asks for an optional reason; unlock only confirms. */
    @FXML
    private void onToggleLock() {
        UserRow u = selected();
        if (u == null) {
            return;
        }
        String reason;
        if (u.locked()) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Người này sẽ đăng nhập lại được.",
                    ButtonType.OK, ButtonType.CANCEL);
            prepare(confirm, "Mở khóa tài khoản", "Mở khóa tài khoản " + u.username() + "?");
            if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
            reason = null;
        } else {
            TextInputDialog dialog = new TextInputDialog();
            prepare(dialog, "Khóa tài khoản", "Khóa tài khoản " + u.username() + "? Người này không đăng nhập được "
                    + "nữa; các báo cáo spam đang chờ về người này được chuyển sang “Đã xử lý”.");
            dialog.setContentText("Lý do (không bắt buộc):");
            var answer = dialog.showAndWait();
            if (answer.isEmpty()) {
                return;
            }
            reason = answer.get();
        }
        boolean lock = !u.locked();
        Async.run(() -> {
            new UserDao(AdminSession.db()).setLocked(AdminSession.admin(), u.userId(), lock, reason);
            return lock ? SpamController.kickAfterLock(u.userId(), u.username()) : null;
        }, warning -> {
            keepWarning = warning;
            reload();
        }, error -> showError(Async.message(error)));
    }

    /** UC-34: confirm by typing the username again; soft delete (D11). */
    @FXML
    private void onDelete() {
        UserRow u = selected();
        if (u == null) {
            return;
        }
        TextInputDialog dialog = new TextInputDialog();
        prepare(dialog, "Xóa người dùng", "Xóa tài khoản " + u.username() + "? Tài khoản không đăng nhập được nữa và "
                + "bị ẩn khỏi danh sách; tin nhắn và lịch sử vẫn được giữ.");
        dialog.setContentText("Gõ lại tên đăng nhập để xác nhận:");
        Node ok = dialog.getDialogPane().lookupButton(ButtonType.OK);
        ok.setDisable(true);
        dialog.getEditor().textProperty().addListener((obs, old, text) -> ok.setDisable(!u.username().equals(text)));
        if (dialog.showAndWait().isEmpty()) {
            return;
        }
        act(() -> new UserDao(AdminSession.db()).softDelete(AdminSession.admin(), u.userId()));
    }

    private void prepare(Dialog<?> dialog, String title, String header) {
        dialog.initOwner(table.getScene().getWindow());
        dialog.setTitle(title);
        dialog.setHeaderText(header);
    }

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    private void act(Action action) {
        Async.run(() -> {
            action.run();
            return null;
        }, done -> reload(), error -> showError(Async.message(error)));
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
