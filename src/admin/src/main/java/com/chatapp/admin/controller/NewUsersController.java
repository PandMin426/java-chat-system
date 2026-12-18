package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.StatsDao;
import com.chatapp.admin.model.NewUserRow;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** S15 Đăng ký mới. */
public class NewUsersController {

    @FXML
    private ToggleButton year2026;
    @FXML
    private Label totalLabel;
    @FXML
    private Label chartTitle;
    @FXML
    private BarChart<String, Number> chart;
    @FXML
    private DatePicker fromDate;
    @FXML
    private DatePicker toDate;
    @FXML
    private TableView<NewUserRow> table;
    @FXML
    private TableColumn<NewUserRow, String> usernameColumn;
    @FXML
    private TableColumn<NewUserRow, String> nameColumn;
    @FXML
    private TableColumn<NewUserRow, String> emailColumn;
    @FXML
    private TableColumn<NewUserRow, LocalDateTime> createdColumn;

    @FXML
    private TextField searchField;
    @FXML
    private Label countLabel;
    @FXML
    private Label rangeLabel;

    private MonthlyChart monthly;
    private StatsTable<NewUserRow> report;

    @FXML
    private void initialize() {
        StatsTable.initDates(fromDate, toDate);
        Tables.text(usernameColumn, NewUserRow::username, true);
        Tables.text(nameColumn, NewUserRow::fullName, false);
        nameColumn.setComparator(Collator.getInstance(AdminNavigator.LOCALE)::compare);
        Tables.text(emailColumn, NewUserRow::email, false);
        Tables.date(createdColumn, NewUserRow::created, Tables.DATE_TIME);
        report = new StatsTable<>(table, countLabel, " người đăng ký trong khoảng", searchField,
                r -> r.username() + " " + r.fullName() + " " + r.email());
        createdColumn.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(createdColumn);
        monthly = new MonthlyChart(chart, chartTitle, totalLabel,
                "Số người đăng ký mới theo tháng, năm ");
        year2026.setSelected(true);
        showYear(2026);
        onFilter();
    }

    @FXML
    private void onFilter() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        report.loadPeriod(from, to, rangeLabel, () -> new StatsDao(AdminSession.db()).newUsers(from, to));
    }

    @FXML
    private void onYear(ActionEvent event) {
        ToggleButton button = (ToggleButton) event.getSource();
        button.setSelected(true);
        showYear(Integer.parseInt(button.getText()));
    }

    private void showYear(int year) {
        monthly.load(year, () -> new StatsDao(AdminSession.db()).newUsersMonthly(year));
    }
}
