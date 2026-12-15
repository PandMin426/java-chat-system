package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import com.chatapp.admin.dao.StatsDao;
import com.chatapp.admin.model.FriendStatRow;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;

import java.text.Collator;
import java.time.LocalDateTime;

/** S16 Số lượng bạn bè. */
public class FriendStatsController {

    @FXML
    private TableView<FriendStatRow> table;
    @FXML
    private TableColumn<FriendStatRow, String> usernameColumn;
    @FXML
    private TableColumn<FriendStatRow, String> nameColumn;
    @FXML
    private TableColumn<FriendStatRow, LocalDateTime> createdColumn;
    @FXML
    private TableColumn<FriendStatRow, Integer> directColumn;
    @FXML
    private TableColumn<FriendStatRow, Integer> twoHopColumn;

    @FXML
    private TextField searchField;
    @FXML
    private Label countLabel;
    @FXML
    private ToggleGroup operatorGroup;
    @FXML
    private Spinner<Integer> limit;

    @FXML
    private void initialize() {
        Tables.text(usernameColumn, FriendStatRow::username, true);
        Tables.text(nameColumn, FriendStatRow::fullName, false);
        nameColumn.setComparator(Collator.getInstance(AdminNavigator.LOCALE)::compare);
        Tables.date(createdColumn, FriendStatRow::created, Tables.DATE);
        Tables.number(directColumn, FriendStatRow::direct);
        Tables.number(twoHopColumn, FriendStatRow::friendsOfFriends);
        StatsTable<FriendStatRow> report = new StatsTable<>(table, countLabel, " người phù hợp", searchField,
                r -> r.username() + " " + r.fullName());
        report.compare(operatorGroup, limit, FriendStatRow::direct);
        table.getSortOrder().add(nameColumn);
        report.load(() -> new StatsDao(AdminSession.db()).friendCounts(), () -> { });
    }
}
