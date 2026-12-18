package com.chatapp.user;

import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import javafx.event.ActionEvent;
import javafx.scene.Parent;
import javafx.scene.control.ContextMenu;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.chatapp.user.FxTestSupport.onFx;
import static com.chatapp.user.FxTestSupport.waitFor;
import static org.junit.jupiter.api.Assertions.*;

class GroupScreensTest {
    private static final Instant NOW = Instant.now();
    private Stage stage;
    private MockServerConnection server;

    @BeforeAll
    static void startToolkit() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void signIn() throws Exception {
        FxTestSupport.openMockSession();
        server = (MockServerConnection) AppSession.connection();
        AppSession.completeLogin(AppSession.beginLogin(), new AuthApi.Profile(1, "a", "An", "a@example.test",
                null, null, null, NOW, false));
        server.handle("GET_FRIENDS", ignored -> new FriendApi.FriendPage(List.of(
                new FriendApi.Friend(2, "b", "Bình", true, NOW),
                new FriendApi.Friend(3, "c", "Chi", false, NOW),
                new FriendApi.Friend(4, "d", "Dũng", true, NOW)), 1, 50, 3));
        server.handle("GET_CONVERSATIONS", ignored -> new ChatApi.ConversationPage(List.of(), 1, 50, 0));
        server.handle("GET_GROUP_MEMBERS", request -> roster((long) ((Map<?, ?>) request).get("conversationId")));
        server.handle("LOAD_HISTORY", ignored -> new ChatApi.History(List.of(), null, null, 0));
        stage = onFx(() -> {
            Stage window = new Stage();
            Navigator.init(window);
            window.setScene(Navigator.scene(Navigator.buildMain("ChatView"), Navigator.WIDTH, Navigator.HEIGHT));
            window.show();
            return window;
        });
    }

    @AfterEach
    void close() throws Exception {
        onFx(() -> {
            stage.close();
            return null;
        });
        AppSession.close();
    }

    private static Roster roster(long id) {
        String role = id == 7 ? "ADMIN" : "MEMBER";
        var group = new ChatDto.Conversation(id, ChatDto.ConversationType.GROUP, null, NOW, null, null,
                null, 0, false, null, false, false, "Java " + id, null, role, 3, "PENDING", false);
        return new Roster(group, List.of(new Member(1, "a", "An", role, true),
                new Member(2, "b", "Bình", "ADMIN", true), new Member(3, "c", "Chi", "MEMBER", false)));
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    private Parent dialog() {
        return Window.getWindows().stream().filter(w -> w instanceof Stage s && s.getOwner() == stage)
                .findFirst().orElseThrow().getScene().getRoot();
    }

    private boolean ready(long id) {
        return root().lookup("#headerName") instanceof Label name && name.getText().equals("Java " + id)
                && ((Label) root().lookup("#status")).getText().contains("Đang chờ");
    }

    @Test
    void onlineAvatarFriendsAndSearchPreselectTheIntendedPerson() throws Exception {
        assertTrue(waitFor(() -> ((Parent) root().lookup("#onlineStrip"))
                .getChildrenUnmodifiable().getFirst().getOnContextMenuRequested() != null));
        onFx(() -> {
            var avatar = ((Parent) root().lookup("#onlineStrip")).getChildrenUnmodifiable().getFirst();
            avatar.fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                    1, 1, 100, 100, false, null));
            var menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                    .map(ContextMenu.class::cast).findFirst().orElseThrow();
            menu.getItems().getFirst().fire();
            menu.hide();
            verifyChip("b");
            Navigator.showMain("FriendsView");
            return null;
        });
        assertTrue(waitFor(() -> createAction("#allBox") != null));
        server.handle("SEARCH_USERS", ignored -> new FriendApi.SearchPage(List.of(
                new FriendApi.SearchResult(4, "d", "Dũng", FriendApi.Relation.NONE, null, false, true)), 1, 50, 1));
        onFx(() -> {
            createAction("#allBox").fire();
            verifyChip("b");
            Navigator.showMain("SearchUsersView");
            TextField query = (TextField) root().lookup("#queryField");
            query.setText("Dũng");
            query.fireEvent(new ActionEvent());
            return null;
        });
        assertTrue(waitFor(() -> createAction("#resultBox") != null));
        onFx(() -> {
            createAction("#resultBox").fire();
            verifyChip("d");
            return null;
        });
    }

    private Button createAction(String selector) {
        var box = root().lookup(selector);
        if (box == null) {
            return null;
        }
        return box.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> "Tạo nhóm".equals(button.getText())).findFirst().orElse(null);
    }

    private void verifyChip(String user) {
        Parent dialog = dialog();
        assertEquals(1, dialog.lookupAll(".chip").size());
        assertTrue(dialog.lookupAll(".chip .label").stream().anyMatch(n -> user.equals(((Label) n).getText())));
        ((TextField) dialog.lookup("#nameField")).setText("Java");
        assertFalse(dialog.lookup("#createButton").isDisabled());
        assertEquals("Thành viên · 1 đã chọn", ((Label) dialog.lookup("#memberLabel")).getText());
        Navigator.close(dialog);
    }

    @Test
    void preselectedInviteeAndNameBoundsSurviveFailedCreate() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        AtomicReference<Object> payload = new AtomicReference<>();
        server.handle("GROUP_CREATE", request -> {
            payload.set(request);
            if (calls.incrementAndGet() == 1) {
                throw new ServerException("BLOCKED", "Không thể thêm");
            }
            return new GroupResult(roster(7).group());
        });
        onFx(() -> {
            Navigator.createGroup(new FriendApi.PublicUser(2, "b", "Bình"));
            return null;
        });
        assertTrue(waitFor(() -> dialog().lookupAll(".suggestion").size() == 2));
        onFx(() -> {
            Button create = (Button) dialog().lookup("#createButton");
            TextField name = (TextField) dialog().lookup("#nameField");
            assertTrue(create.isDisabled());
            dialog().lookup(".suggestion").getOnMouseClicked().handle(null);
            for (String invalid : List.of("   ", "x".repeat(51))) {
                name.setText(invalid);
                assertTrue(create.isDisabled());
            }
            name.setText(" " + "x".repeat(50) + " ");
            assertFalse(create.isDisabled());
            create.fire();
            create.fire();
            return null;
        });
        assertTrue(waitFor(() -> "Không thể thêm".equals(((Label) dialog().lookup("#errorLabel")).getText())));
        assertEquals(1, calls.get());
        assertEquals(Map.of("memberUserIds", List.of(2L, 3L), "groupName", "x".repeat(50)), payload.get());
        onFx(() -> {
            assertEquals(2, dialog().lookupAll(".chip").size());
            ((Button) dialog().lookup("#createButton")).fire();
            return null;
        });
        assertTrue(waitFor(() -> ready(7)));
        assertTrue(onFx(() -> root().lookup("#renameButton").isVisible()));
        assertEquals(2, calls.get());
    }

    @Test
    void ordinaryMemberCanAddOneOutsiderWithoutAdminControls() throws Exception {
        AtomicReference<Object> payload = new AtomicReference<>();
        server.handle("GROUP_ADD_MEMBER", request -> {
            payload.set(request);
            return new GroupResult(roster(8).group());
        });
        onFx(() -> {
            Navigator.showGroup(8);
            return null;
        });
        assertTrue(waitFor(() -> ready(8)));
        onFx(() -> {
            assertFalse(root().lookup("#renameButton").isVisible());
            assertEquals(1, ((MenuButton) root().lookup("#memberBox .menu-button")).getItems().size());
            ((Button) root().lookup("#addButton")).fire();
            return null;
        });
        assertTrue(waitFor(() -> dialog().lookupAll(".suggestion").size() == 1));
        onFx(() -> {
            dialog().lookup(".suggestion").getOnMouseClicked().handle(null);
            assertEquals("Thành viên mới · 1 đã chọn", ((Label) dialog().lookup("#memberLabel")).getText());
            ((Button) dialog().lookup("#addButton")).fire();
            return null;
        });
        assertTrue(waitFor(() -> payload.get() != null && ready(8)));
        assertEquals(Map.of("conversationId", 8L, "memberUserIds", List.of(4L)), payload.get());
    }

    @Test
    void lostMembershipClearsRosterAndReturnsToConversationList() throws Exception {
        server.handle("GET_GROUP_MEMBERS", request -> {
            throw new ServerException("NOT_FOUND", "Đã mất quyền");
        });
        onFx(() -> {
            Navigator.showGroup(7);
            return null;
        });
        assertTrue(waitFor(() -> root().lookup("#memberBox") == null && root().lookup("#composerField") != null));
    }

    @Test
    void switchedGroupIgnoresOldCallbacksAndDeduplicatesHistoryAndPushes() throws Exception {
        AtomicInteger lists = new AtomicInteger();
        server.handle("GET_CONVERSATIONS", ignored -> {
            lists.incrementAndGet();
            return new ChatApi.ConversationPage(List.of(), 1, 50, 0);
        });
        server.handle("LOAD_HISTORY", ignored -> new ChatApi.History(List.of(message(8, 10)), null, null, 1));
        onFx(() -> {
            Navigator.showGroup(7);
            Navigator.showGroup(8);
            return null;
        });
        assertTrue(waitFor(() -> ready(8) && messages().getChildren().size() == 1));
        int before = lists.get();
        server.push("MESSAGE_NEW", new ChatApi.MessageNew(message(7, 11)));
        server.push("MESSAGE_NEW", new ChatApi.MessageNew(message(8, 10)));
        server.push("MESSAGE_NEW", new ChatApi.MessageNew(message(8, 12)));
        assertTrue(waitFor(() -> lists.get() >= before + 3 && messages().getChildren().size() == 2));
        assertEquals(before + 3, lists.get());
        onFx(() -> {
            assertTrue(root().lookup(".composer").isDisabled());
            for (var node : messages().getChildren()) {
                assertTrue(((Label) node).getText().contains("Tin nhắn đã mã hóa"));
            }
            return null;
        });
    }

    private VBox messages() {
        return (VBox) root().lookup("#messageBox");
    }

    private static ChatApi.ChatMessage message(long group, long id) {
        return new ChatApi.ChatMessage(id, group, "GROUP", new ChatApi.PublicUser(2, "b", "Bình"), NOW,
                null, new byte[]{1, 2}, 1, 2L, 3L, 4L);
    }
}
