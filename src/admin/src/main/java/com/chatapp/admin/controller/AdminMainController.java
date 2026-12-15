package com.chatapp.admin.controller;

import com.chatapp.admin.AdminNavigator;
import com.chatapp.admin.AdminSession;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;

/** Admin main window: the left navigation switches the view shown in the center. */
public class AdminMainController {

    @FXML
    private BorderPane root;
    @FXML
    private ToggleButton usersButton;
    @FXML
    private ToggleButton loginLogButton;
    @FXML
    private ToggleButton groupsButton;
    @FXML
    private ToggleButton spamButton;
    @FXML
    private ToggleButton newUsersButton;
    @FXML
    private ToggleButton friendStatsButton;
    @FXML
    private ToggleButton activeButton;

    /** Shows {@code view} (an FXML name in the view folder) and highlights its navigation item. */
    public void setContent(String view) {
        root.setCenter(AdminNavigator.load(view));
        ToggleButton active = switch (view) {
            case "LoginLogView" -> loginLogButton;
            case "GroupsView" -> groupsButton;
            case "SpamView" -> spamButton;
            case "NewUsersView" -> newUsersButton;
            case "FriendStatsView" -> friendStatsButton;
            case "ActiveUsersView" -> activeButton;
            default -> usersButton;
        };
        active.setSelected(true);
    }

    /** S11 with its search box set to {@code username} (UC-39: from S12). */
    public void showUsers(String username) {
        FXMLLoader loader = AdminNavigator.loader("UsersView");
        root.setCenter(AdminNavigator.load(loader));
        usersButton.setSelected(true);
        ((UsersController) loader.getController()).search(username);
    }

    @FXML
    private void onUsers() {
        AdminNavigator.showMain("UsersView");
    }

    @FXML
    private void onLoginLog() {
        AdminNavigator.showMain("LoginLogView");
    }

    @FXML
    private void onGroups() {
        AdminNavigator.showMain("GroupsView");
    }

    @FXML
    private void onSpam() {
        AdminNavigator.showMain("SpamView");
    }

    @FXML
    private void onNewUsers() {
        AdminNavigator.showMain("NewUsersView");
    }

    @FXML
    private void onFriendStats() {
        AdminNavigator.showMain("FriendStatsView");
    }

    @FXML
    private void onActive() {
        AdminNavigator.showMain("ActiveUsersView");
    }

    @FXML
    private void onLogout() {
        AdminSession.signOut();
        AdminNavigator.showLogin();
    }
}
