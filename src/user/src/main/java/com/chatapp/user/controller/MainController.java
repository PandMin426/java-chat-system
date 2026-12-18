package com.chatapp.user.controller;

import com.chatapp.user.AppSession;
import com.chatapp.user.Navigator;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.AuthApi.Profile;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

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
    @FXML
    private HBox passwordReminder;

    @FXML
    private void initialize() {
        refreshPasswordReminder();
    }

    /** D9: the bar on top is shown only while the logged-in account must change its password. */
    public void refreshPasswordReminder() {
        Profile user = AppSession.currentUser();
        boolean show = user != null && user.mustChangePassword();
        passwordReminder.setVisible(show);
        passwordReminder.setManaged(show);
    }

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

    /** Shows S04 with the 1-1 chat with this person, at this message (UC-20 opened from S08). */
    public void showChatAt(long peerUserId, long messageId) {
        FXMLLoader loader = Navigator.loader("ChatView");
        Parent view = Navigator.load(loader);
        ((ChatController) loader.getController()).openPeerAt(peerUserId, messageId);
        root.setCenter(view);
        chatsButton.setSelected(true);
    }

    public void showGroup(long id) {
        FXMLLoader loader = Navigator.loader("GroupChatView");
        Parent view = Navigator.load(loader);
        root.setCenter(view);
        ((GroupChatController) loader.getController()).open(id);
        chatsButton.setSelected(true);
    }

    /** D9 link: S09 opened on the Đổi mật khẩu tab (UC-06). */
    @FXML
    private void onChangePassword() {
        FXMLLoader loader = Navigator.loader("ProfileView");
        Parent view = Navigator.load(loader);
        ((ProfileController) loader.getController()).selectPasswordTab();
        root.setCenter(view);
        profileButton.setSelected(true);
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
        AuthApi.logout();
        Navigator.showAuth("LoginView");
    }
}
