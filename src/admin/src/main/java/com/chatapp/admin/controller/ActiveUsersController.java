package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.StatsDao;
import com.chatapp.admin.model.ActiveRow;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;

import java.text.Collator;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** S17 Người dùng hoạt động. */
public class ActiveUsersController {

    @FXML
    private ToggleButton year2026;
    @FXML
    private DatePicker fromDate;
    @FXML
    private DatePicker toDate;
    @FXML
    private TableView<ActiveRow> table;
    @FXML
    private TableColumn<ActiveRow, String> usernameColumn;
    @FXML
    private TableColumn<ActiveRow, String> nameColumn;
    @FXML
    private TableColumn<ActiveRow, LocalDateTime> createdColumn;
    @FXML
    private TableColumn<ActiveRow, Integer> opensColumn;
    @FXML
    private TableColumn<ActiveRow, Integer> peopleColumn;
    @FXML
    private TableColumn<ActiveRow, Integer> groupsColumn;
    @FXML
    private Label chartTitle;
    @FXML
    private BarChart<String, Number> chart;

    @FXML
    private TextField searchField;
    @FXML
    private Label countLabel;
    @FXML
    private ToggleGroup operatorGroup;
    @FXML
    private Spinner<Integer> limit;
    @FXML
    private Label rangeLabel;

    private MonthlyChart monthly;
    private StatsTable<ActiveRow> report;

    @FXML
    private void initialize() {
        StatsTable.initDates(fromDate, toDate);
        Tables.text(usernameColumn, ActiveRow::username, true);
        Tables.text(nameColumn, ActiveRow::fullName, false);
        nameColumn.setComparator(Collator.getInstance(AdminNavigator.LOCALE)::compare);
        Tables.date(createdColumn, ActiveRow::created, Tables.DATE);
        Tables.number(opensColumn, ActiveRow::appOpens);
        Tables.number(peopleColumn, ActiveRow::peopleChatted);
        Tables.number(groupsColumn, ActiveRow::groupsChatted);
        report = new StatsTable<>(table, countLabel, " người", searchField,
                r -> r.username() + " " + r.fullName());
        report.compare(operatorGroup, limit, ActiveRow::appOpens);
        table.getSortOrder().add(nameColumn);
        monthly = new MonthlyChart(chart, chartTitle, null,
                "Số người có mở ứng dụng theo tháng, năm ");
        year2026.setSelected(true);
        showYear(2026);
        onFilter();
    }

    @FXML
    private void onFilter() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        report.loadPeriod(from, to, rangeLabel, () -> new StatsDao(AdminSession.db()).activity(from, to));
    }

    @FXML
    private void onYear(ActionEvent event) {
        ToggleButton button = (ToggleButton) event.getSource();
        button.setSelected(true);
        showYear(Integer.parseInt(button.getText()));
    }

    private void showYear(int year) {
        monthly.load(year, () -> new StatsDao(AdminSession.db()).activityMonthly(year));
    }
}
