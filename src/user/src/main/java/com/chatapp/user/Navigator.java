package com.chatapp.user;

import com.chatapp.common.protocol.dto.GroupDto.Roster;
import com.chatapp.user.api.FriendApi.PublicUser;
import com.chatapp.user.controller.AddMemberController;
import com.chatapp.user.controller.CreateGroupController;
import com.chatapp.user.controller.ConfirmController;
import com.chatapp.user.controller.LoginController;
import com.chatapp.user.controller.MainController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

/** Switches between the auth screens, the main window and dialogs. V1: navigation only, no business logic. */
public final class Navigator {

    public static final String VIEW_DIR = "/com/chatapp/user/view/";
    public static final double WIDTH = 1280;
    public static final double HEIGHT = 800;
    /** Vietnamese locale so DatePicker shows dd/MM/yyyy and Vietnamese month names. */
    public static final Locale LOCALE = Locale.forLanguageTag("vi-VN");

    private static Stage stage;

    private Navigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static FXMLLoader loader(String view) {
        return new FXMLLoader(Navigator.class.getResource(VIEW_DIR + view + ".fxml"));
    }

    public static Parent load(String view) {
        return load(loader(view));
    }

    public static Parent load(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load view " + loader.getLocation(), e);
        }
    }

    /** Creates a scene with the shared theme and the user-app stylesheet. Width/height -1 = computed size. */
    public static Scene scene(Parent root, double width, double height) {
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().addAll(
                Navigator.class.getResource("/com/chatapp/common/theme.css").toExternalForm(),
                Navigator.class.getResource("/com/chatapp/user/user.css").toExternalForm());
        return scene;
    }

    /** Builds the main window with {@code view} in its content area; the controller is kept as the root's user data. */
    public static Parent buildMain(String view) {
        FXMLLoader loader = loader("MainView");
        Parent root = load(loader);
        MainController main = loader.getController();
        main.setContent(view);
        root.setUserData(main);
        return root;
    }

    public static void showAuth(String view) {
        stage.getScene().setRoot(load(view));
    }

    /** S01 with the username filled in and a note on top; either may be {@code null}. */
    public static void showLogin(String username, String notice) {
        // A forced logout can arrive with D01, D04 or a confirmation still open.
        for (Window window : List.copyOf(Window.getWindows())) {
            if (window instanceof Stage dialog && dialog.getOwner() == stage) {
                dialog.close();
            }
        }
        FXMLLoader loader = loader("LoginView");
        Parent root = load(loader);
        LoginController controller = loader.getController();
        controller.prefill(username, notice);
        stage.getScene().setRoot(root);
    }

    /** Swaps the content if the main window is on screen, otherwise replaces the auth screen with it. */
    public static void showMain(String view) {
        if (stage.getScene().getRoot().getUserData() instanceof MainController main) {
            main.setContent(view);
        } else {
            stage.getScene().setRoot(buildMain(view));
        }
    }

    /** From inside the main window: opens the 1-1 chat with this person. */
    public static void showChat(long peerUserId) {
        ((MainController) stage.getScene().getRoot().getUserData()).showChat(peerUserId);
    }

    /** From S08: opens the 1-1 chat with this person at this message. */
    public static void showChatAt(long peerUserId, long messageId) {
        ((MainController) stage.getScene().getRoot().getUserData()).showChatAt(peerUserId, messageId);
    }

    public static void showGroup(long id) {
        ((MainController) stage.getScene().getRoot().getUserData()).showGroup(id);
    }

    public static void createGroup(PublicUser selected) {
        FXMLLoader loader = loader("CreateGroupDialog");
        Parent root = load(loader);
        if (selected != null) {
            ((CreateGroupController) loader.getController()).select(selected);
        }
        show(root, "Tạo nhóm chat");
    }

    public static void addMembers(Roster roster, Runnable refresh) {
        FXMLLoader loader = loader("AddMemberDialog");
        Parent root = load(loader);
        ((AddMemberController) loader.getController()).setup(roster, refresh);
        show(root, "Thêm thành viên");
    }

    public static void openDialog(String view, String title) {
        openDialog(load(view), title);
    }

    /** For a dialog the caller has set up through its controller first. */
    public static void openDialog(Parent root, String title) {
        show(root, title);
    }

    public static Parent buildConfirm(String title, String message, String note, String confirmText) {
        return buildConfirm(title, message, note, confirmText, null);
    }

    /** {@code onConfirm} runs on the FX thread after the dialog closes; {@code null} = just close. */
    public static Parent buildConfirm(String title, String message, String note, String confirmText,
                                      Runnable onConfirm) {
        FXMLLoader loader = loader("ConfirmDialog");
        Parent root = load(loader);
        ConfirmController controller = loader.getController();
        controller.setup(title, message, note, confirmText);
        controller.setOnConfirm(onConfirm);
        return root;
    }

    public static void openConfirm(String title, String message, String note, String confirmText) {
        openConfirm(title, message, note, confirmText, null);
    }

    public static void openConfirm(String title, String message, String note, String confirmText,
                                   Runnable onConfirm) {
        show(buildConfirm(title, message, note, confirmText, onConfirm), title);
    }

    public static void close(Node node) {
        ((Stage) node.getScene().getWindow()).close();
    }

    private static void show(Parent root, String title) {
        Stage dialog = new Stage();
        dialog.initOwner(stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(title);
        dialog.setResizable(false);
        dialog.setScene(scene(root, -1, -1));
        dialog.show();
    }
}
