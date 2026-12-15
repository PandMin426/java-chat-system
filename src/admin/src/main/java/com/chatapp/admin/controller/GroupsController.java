package com.chatapp.admin.controller;

import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.GroupDao;
import com.chatapp.admin.model.GroupMember;
import com.chatapp.admin.model.GroupRow;
import com.chatapp.admin.model.Page;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** S13 Nhóm chat (UC-40): metadata and current members only, never message content. */
public class GroupsController {

    @FXML
    private TextField searchField;
    @FXML
    private Label countLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private TableView<GroupRow> table;
    @FXML
    private TableColumn<GroupRow, String> nameColumn;
    @FXML
    private TableColumn<GroupRow, Integer> membersColumn;
    @FXML
    private TableColumn<GroupRow, Boolean> statusColumn;
    @FXML
    private TableColumn<GroupRow, LocalDate> createdColumn;
    @FXML
    private Label pageSummary;
    @FXML
    private Button prevButton;
    @FXML
    private Label pageLabel;
    @FXML
    private Button nextButton;
    @FXML
    private Label groupNameLabel;
    @FXML
    private Label groupInfoLabel;
    @FXML
    private Tab membersTab;
    @FXML
    private Tab adminsTab;
    @FXML
    private VBox memberBox;
    @FXML
    private VBox adminBox;

    private int page = 1;
    private int request;

    @FXML
    private void initialize() {
        Tables.text(nameColumn, GroupRow::name, false);
        Tables.number(membersColumn, GroupRow::members);
        Tables.graphic(statusColumn, g -> g.closed() != null,
                closed -> closed ? Tables.badge("Đã đóng", "warn") : Tables.badge("Hoạt động", "ok"));
        Tables.date(createdColumn, GroupRow::created, Tables.DATE);

        // Sorting is done by the database across all pages (A3a: name / created date).
        table.setSortPolicy(t -> true);
        createdColumn.setSortType(TableColumn.SortType.DESCENDING);
        table.getSortOrder().add(createdColumn);
        table.getSortOrder().addListener((ListChangeListener<TableColumn<GroupRow, ?>>) c -> onFilter());
        nameColumn.sortTypeProperty().addListener((obs, old, type) -> onFilter());
        createdColumn.sortTypeProperty().addListener((obs, old, type) -> onFilter());

        searchField.textProperty().addListener((obs, old, text) -> onFilter());
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, group) -> showDetail(group));
        showDetail(null);
        reload();
    }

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
        int mine = ++request;
        String query = searchField.getText();
        GroupDao.Sort sort = sort();
        int wanted = page;
        Async.run(() -> new GroupDao(AdminSession.db()).page(query, sort, wanted), result -> {
            if (mine == request) {
                showPage(result);
            }
        }, error -> {
            if (mine == request) {
                showError(Async.message(error));
            }
        });
    }

    private GroupDao.Sort sort() {
        TableColumn<GroupRow, ?> column = table.getSortOrder().isEmpty() ? createdColumn : table.getSortOrder().get(0);
        boolean ascending = column.getSortType() == TableColumn.SortType.ASCENDING;
        if (column == nameColumn) {
            return ascending ? GroupDao.Sort.NAME_ASC : GroupDao.Sort.NAME_DESC;
        }
        return ascending ? GroupDao.Sort.CREATED_ASC : GroupDao.Sort.CREATED_DESC;
    }

    private void showPage(Page<GroupRow> result) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        table.getItems().setAll(result.items());
        countLabel.setText(result.total() + " nhóm");
        pageSummary.setText(result.summary());
        pageLabel.setText(result.page() + " / " + result.pages());
        prevButton.setDisable(result.page() <= 1);
        nextButton.setDisable(result.page() >= result.pages());
        if (!result.items().isEmpty()) {
            table.getSelectionModel().select(0);
        }
    }

    private void showDetail(GroupRow g) {
        memberBox.getChildren().clear();
        adminBox.getChildren().clear();
        if (g == null) {
            groupNameLabel.setText(null);
            groupInfoLabel.setText(null);
            membersTab.setText("Thành viên");
            adminsTab.setText("Admin");
            return;
        }
        groupNameLabel.setText(g.name());
        groupInfoLabel.setText("Tạo ngày " + Tables.DATE.format(g.created())
                + (g.closed() == null ? "" : " · Đóng ngày " + Tables.DATE.format(g.closed())));
        membersTab.setText("Thành viên · " + g.members());
        adminsTab.setText("Admin · " + g.admins());
        long id = g.conversationId();
        Async.run(() -> new GroupDao(AdminSession.db()).members(id), members -> {
            GroupRow shown = table.getSelectionModel().getSelectedItem();
            if (shown == null || shown.conversationId() != id) {
                return;
            }
            for (GroupMember m : members) {
                memberBox.getChildren().add(UsersController.personRow(m, "Vào nhóm "));
                if (m.admin()) {
                    adminBox.getChildren().add(UsersController.personRow(m, "Vào nhóm "));
                }
            }
        }, error -> showError(Async.message(error)));
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
