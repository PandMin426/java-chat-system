package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;

/** Main window shell: the icon rail switches the view shown in the center. */
public class MainController {

    @FXML
    private BorderPane root;
    @FXML
    private ToggleButton chatsButton;
    @FXML
    private ToggleButton friendsButton;
    @FXML
    private ToggleButton searchButton;
    @FXML
    private ToggleButton profileButton;

    /** Shows {@code view} (an FXML name in the view folder) and highlights its rail button. */
    public void setContent(String view) {
        root.setCenter(Navigator.load(view));
        ToggleButton active = switch (view) {
            case "FriendsView" -> friendsButton;
            case "SearchUsersView" -> searchButton;
            case "ProfileView" -> profileButton;
            default -> chatsButton;
        };
        active.setSelected(true);
    }

    /** Shows S04 with the 1-1 chat with this person (UC-15 opened from S06, S07 or the online strip). */
    public void showChat(long peerUserId) {
        FXMLLoader loader = Navigator.loader("ChatView");
        Parent view = Navigator.load(loader);
        ((ChatController) loader.getController()).openPeer(peerUserId);
        root.setCenter(view);
        chatsButton.setSelected(true);
    }

    @FXML
    private void onChats() {
        Navigator.showMain("ChatView");
    }

    @FXML
    private void onFriends() {
        Navigator.showMain("FriendsView");
    }

    @FXML
    private void onSearchUsers() {
        Navigator.showMain("SearchUsersView");
    }

    @FXML
    private void onProfile() {
        Navigator.showMain("ProfileView");
    }

    /** UC-03: tell the server, but go back to S01 right away even if the server cannot be reached. */
    @FXML
    private void onLogout() {
        AppSession.clearUser();
        AuthApi.logout();
        Navigator.showAuth("LoginView");
    }
}
