package com.chatapp.admin.controller;

import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.SpamDao;
import com.chatapp.admin.dao.UserDao;
import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.Page;
import com.chatapp.admin.model.SpamRow;
import com.chatapp.common.DateFields;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** S14 Báo cáo spam (UC-41, UC-35): reports in a date range, 50 per page, filtered and sorted by the database. */
public class SpamController {

    @FXML
    private HBox kickFailedNote;
    @FXML
    private Label kickFailedLabel;
    @FXML
    private DatePicker fromDate;
    @FXML
    private DatePicker toDate;
    @FXML
    private TextField searchField;
    @FXML
    private Label countLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private TableView<SpamRow> table;
    @FXML
    private TableColumn<SpamRow, LocalDateTime> timeColumn;
    @FXML
    private TableColumn<SpamRow, String> reporterColumn;
    @FXML
    private TableColumn<SpamRow, SpamRow> reportedColumn;
    @FXML
    private TableColumn<SpamRow, String> reasonColumn;
    @FXML
    private TableColumn<SpamRow, SpamRow> actionColumn;
    @FXML
    private Label pageSummary;
    @FXML
    private Button prevButton;
    @FXML
    private Label pageLabel;
    @FXML
    private Button nextButton;

    private int page = 1;
    private int request;

    @FXML
    private void initialize() {
        DateFields.useDayMonthYear(fromDate, toDate);
        LocalDate today = LocalDate.now(Db.ZONE);
        fromDate.setValue(today.withDayOfMonth(1));
        toDate.setValue(today);
        Tables.date(timeColumn, SpamRow::reportedAt, Tables.DATE_TIME);
        Tables.text(reporterColumn, SpamRow::reporterUsername, true);
        Tables.graphic(reportedColumn, r -> r, SpamController::reportedCell);
        Tables.text(reasonColumn, r -> r.reason() == null ? "—" : r.reason(), false);
        Tables.graphic(actionColumn, r -> r, this::action);

        // Sorting is done by the database across all pages; the table only reports which header was clicked.
        table.setSortPolicy(t -> true);
        timeColumn.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(timeColumn);
        table.getSortOrder().addListener((ListChangeListener<TableColumn<SpamRow, ?>>) c -> onFilter());
        timeColumn.sortTypeProperty().addListener((obs, old, type) -> onFilter());
        reportedColumn.sortTypeProperty().addListener((obs, old, type) -> onFilter());

        searchField.textProperty().addListener((obs, old, text) -> onFilter());
        reload();
    }

    @FXML
    private void onFilter() {
        page = 1;
        reload();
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

    private void reload() {
        if (!AdminSession.signedIn()) {
            return;
        }
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        if (from == null || to == null || from.isAfter(to)) {
            showError("Chọn khoảng ngày hợp lệ: “Từ” không sau “Đến”.");
            return;
        }
        int mine = ++request;
        String query = searchField.getText();
        SpamDao.Sort sort = sort();
        int wanted = page;
        Async.run(() -> new SpamDao(AdminSession.db()).page(from, to, query, sort, wanted), result -> {
            if (mine == request) {
                showPage(result);
            }
        }, error -> {
            if (mine == request) {
                showError(Async.message(error));
            }
        });
    }

    private SpamDao.Sort sort() {
        TableColumn<SpamRow, ?> column = table.getSortOrder().isEmpty() ? timeColumn : table.getSortOrder().get(0);
        boolean ascending = column.getSortType() == TableColumn.SortType.ASCENDING;
        if (column == reportedColumn) {
            return ascending ? SpamDao.Sort.USERNAME_ASC : SpamDao.Sort.USERNAME_DESC;
        }
        return ascending ? SpamDao.Sort.TIME_ASC : SpamDao.Sort.TIME_DESC;
    }

    private void showPage(Page<SpamRow> result) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        table.getItems().setAll(result.items());
        countLabel.setText(result.total() + " báo cáo");
        pageSummary.setText(result.summary());
        pageLabel.setText(result.page() + " / " + result.pages());
        prevButton.setDisable(result.page() <= 1);
        nextButton.setDisable(result.page() >= result.pages());
    }

    private static Node reportedCell(SpamRow r) {
        Label username = new Label(r.reportedUsername());
        username.getStyleClass().add("mono");
        Label name = new Label(r.reportedFullName() + " · " + r.reportedEmail());
        name.getStyleClass().addAll("xs", "muted");
        return new VBox(username, name);
    }

    /** D38: a pending report offers "Khóa tài khoản" and "Bỏ qua"; a handled one shows its status. */
    private Node action(SpamRow r) {
        return switch (r.status()) {
            case "PENDING" -> {
                Button lock = new Button("Khóa tài khoản");
                lock.getStyleClass().addAll("sm", "danger", "primary");
                lock.setOnAction(e -> onLock(r));
                Button dismiss = new Button("Bỏ qua");
                dismiss.getStyleClass().add("sm");
                dismiss.setOnAction(e -> act(() -> {
                    new SpamDao(AdminSession.db()).dismiss(AdminSession.admin(), r.reportId());
                    return null;
                }));
                yield new HBox(6, lock, dismiss);
            }
            case "RESOLVED" -> Tables.badge("Đã xử lý · đã khóa", "bad");
            default -> Tables.badge("Đã bỏ qua", null);
        };
    }

    /** UC-35 from a report: same lock as S11 (optional reason), then ADMIN_KICK once the lock is committed. */
    private void onLock(SpamRow r) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(table.getScene().getWindow());
        dialog.setTitle("Khóa tài khoản");
        dialog.setHeaderText("Khóa tài khoản " + r.reportedUsername() + "? Người này không đăng nhập được nữa; mọi "
                + "báo cáo spam đang chờ về người này được chuyển sang “Đã xử lý”.");
        dialog.setContentText("Lý do (không bắt buộc):");
        var answer = dialog.showAndWait();
        if (answer.isEmpty()) {
            return;
        }
        act(() -> {
            new UserDao(AdminSession.db()).setLocked(AdminSession.admin(), r.reportedUserId(), true, answer.get());
            return kickAfterLock(r.reportedUserId(), r.reportedUsername());
        });
    }

    /**
     * D12: ends the session of a user whose lock was just committed (S14 and S11). Returns null on ACK, otherwise
     * the warning line; the server still refuses that user's next command, so nothing is retried.
     */
    static String kickAfterLock(long userId, String username) {
        String reason;
        try {
            AdminSession.kickClient().kick(userId);
            return null;
        } catch (ConnectException | UnknownHostException e) {
            reason = "không kết nối được ChatServer";
        } catch (SocketTimeoutException e) {
            reason = "ChatServer không trả lời";
        } catch (IOException e) {
            reason = e.getMessage();
        }
        return "Đã khóa " + username + " nhưng chưa ngắt được phiên đang mở (" + reason + "). "
                + "Người này bị chặn ở lệnh kế tiếp hoặc lần đăng nhập sau.";
    }

    /** Runs a write, then reloads; a returned text is shown in the warning line. */
    private void act(Async.Call<String> write) {
        Async.run(write, warning -> {
            kickFailedLabel.setText(warning);
            kickFailedNote.setVisible(warning != null);
            kickFailedNote.setManaged(warning != null);
            reload();
        }, error -> showError(Async.message(error)));
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
