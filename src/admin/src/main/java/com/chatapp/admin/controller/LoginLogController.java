package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.LoginHistoryDao;
import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.LoginRow;
import com.chatapp.admin.model.Page;
import com.chatapp.common.DateFields;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** S12 Nhật ký đăng nhập (UC-39): UserApp logins in a Vietnam-local date range, newest first, 50 per page. */
public class LoginLogController {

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
    private TableView<LoginRow> table;
    @FXML
    private TableColumn<LoginRow, LocalDateTime> timeColumn;
    @FXML
    private TableColumn<LoginRow, String> usernameColumn;
    @FXML
    private TableColumn<LoginRow, String> nameColumn;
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
        Tables.date(timeColumn, LoginRow::time, Tables.DATE_TIME);
        Tables.text(usernameColumn, LoginRow::username, true);
        Tables.text(nameColumn, LoginRow::fullName, false);
        // Rows arrive newest first from the database; the time header is not clickable.
        timeColumn.setSortable(false);
        table.setRowFactory(t -> {
            TableRow<LoginRow> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    AdminNavigator.showUsers(row.getItem().username());
                }
            });
            return row;
        });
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
        int wanted = page;
        Async.run(() -> new LoginHistoryDao(AdminSession.db()).page(from, to, query, wanted), result -> {
            if (mine == request) {
                showPage(result);
            }
        }, error -> {
            if (mine == request) {
                showError(Async.message(error));
            }
        });
    }

    private void showPage(Page<LoginRow> result) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        table.getItems().setAll(result.items());
        countLabel.setText(result.total() + " lượt đăng nhập");
        pageSummary.setText(result.summary());
        pageLabel.setText(result.page() + " / " + result.pages());
        prevButton.setDisable(result.page() <= 1);
        nextButton.setDisable(result.page() >= result.pages());
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
