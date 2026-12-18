package com.chatapp.user;

import com.chatapp.common.crypto.CryptoUtil;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.GroupDto.*;
import com.chatapp.user.api.AuthApi;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.crypto.DeviceKeyStore;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import javafx.event.ActionEvent;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
        return roster(id, false);
    }

    private static Roster roster(long id, boolean active) {
        String role = id == 7 ? "ADMIN" : "MEMBER";
        var group = new ChatDto.Conversation(id, ChatDto.ConversationType.GROUP, null, NOW, null, null,
                null, 0, false, null, false, false, "Java " + id, null, role, 3,
                active ? "ACTIVE" : "PENDING", active, 12L, 1L);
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

    private static final DeviceKeyStore.Identity DEVICE =
            new DeviceKeyStore.Identity(UUID.randomUUID(), CryptoUtil.generateDeviceKeyPair());

    private javax.crypto.SecretKey bindDevice() throws Exception {
        assertTrue(AppSession.bindDevice(AppSession.ticket(), server, DEVICE, new Device(10, DEVICE.uid(), NOW, 1)));
        var key = CryptoUtil.generateGroupKey();
        var wrapped = CryptoUtil.wrapGroupKey(key, DEVICE.keys().getPublic(), new CryptoUtil.Context(7, 12, 1, 10, 1));
        server.handle("GET_GROUP_MEMBERS", request -> roster(7, true));
        server.handle("GET_KEY_GRANTS", request -> new DeviceGrant(12, 10, 1, wrapped, 2));
        return key;
    }

    private void openActiveGroup() throws Exception {
        onFx(() -> {
            Navigator.showGroup(7);
            return null;
        });
        assertTrue(waitFor(() -> !root().lookup("#composerField").isDisabled()));
    }

    @Test
    void composerKeepsFailedDraftAndDeduplicatesPushAndAcknowledgement() throws Exception {
        bindDevice();
        var calls = new AtomicInteger();
        server.handle("SEND_MESSAGE", request -> {
            var payload = (ChatApi.EncryptedSend) request;
            if (calls.incrementAndGet() == 1) {
                throw new ServerException("CONFLICT", "Changed");
            }
            var sent = new ChatApi.ChatMessage(12, 7, "GROUP", new ChatApi.PublicUser(1, "a", "An"),
                    NOW, null, payload.ciphertext(), 2, 12L, 10L, 1L);
            server.push("MESSAGE_NEW", new ChatApi.MessageNew(sent));
            return new ChatApi.Sent(sent);
        });
        openActiveGroup();
        TextArea field = onFx(() -> (TextArea) root().lookup("#composerField"));
        Button send = onFx(() -> (Button) root().lookup("#sendButton"));
        onFx(() -> {
            for (String value : List.of("  ", "x".repeat(2001), "🐳".repeat(1001), "ệ".repeat(2000))) {
                field.setText(value);
                assertEquals(ChatRules.textError(value) != null, send.isDisabled());
            }
            field.setText("  Tin  nhắn  ");
            send.fire();
            send.fire();
            return null;
        });
        assertTrue(waitFor(() -> !send.isDisabled() && ((Label) root().lookup("#status")).getText().contains("Gửi lại")));
        assertEquals(1, calls.get());
        onFx(() -> {
            assertEquals("  Tin  nhắn  ", field.getText());
            send.fire();
            return null;
        });
        assertTrue(waitFor(() -> field.getText().isEmpty() && messages().lookup(".bubble") != null));
        onFx(() -> {
            assertEquals(1, messages().getChildren().size());
            assertEquals("Tin  nhắn", ((Text) messages().lookup(".bubble Text")).getText());
            assertEquals("An", ((Label) messages().lookup(".sender")).getText());
            assertEquals(ChatRules.time(ChatRules.local(NOW)), ((Label) messages().lookup(".meta")).getText());
            return null;
        });
        assertEquals(2, calls.get());
    }

    @Test
    void tamperedHistoryBlocksReadMarkerUntilAValidReload() throws Exception {
        var key = bindDevice();
        var ctx = new CryptoUtil.Context(7, 12, 2, 20, 2);
        var good = CryptoUtil.encrypt("Đã xác thực", key, ctx);
        var bad = good.clone();
        bad[bad.length - 1] ^= 1;
        var sender = new ChatApi.PublicUser(2, "b", "Bình");
        var newer = new ChatApi.ChatMessage(9, 7, "GROUP", sender, NOW, null, good, 2, 12L, 20L, 2L);
        var older = new ChatApi.ChatMessage(8, 7, "GROUP", sender, NOW, null, bad, 2, 12L, 20L, 2L);
        var marked = new AtomicReference<ChatApi.MarkRead>();
        server.handle("MARK_READ", request -> {
            marked.set((ChatApi.MarkRead) request);
            return new ChatApi.ReadState(9, 0);
        });
        server.handle("LOAD_HISTORY", ignored -> new ChatApi.History(List.of(newer, older), null, null, 2));
        openActiveGroup();
        assertTrue(waitFor(() -> messages().lookupAll(".bubble").size() == 1
                && messages().getChildren().getFirst() instanceof Label l && l.getText().contains("Không đọc được")));
        assertNull(marked.get());
        server.handle("LOAD_HISTORY", ignored -> new ChatApi.History(List.of(newer), null, null, 1));
        server.push("GROUP_KEY_ROTATED", new Rotation(7, 12, "ACTIVE"));
        assertTrue(waitFor(() -> marked.get() != null));
        assertEquals(new ChatApi.MarkRead(7, 9), marked.get());
    }


    @Test
    void lateGrantAfterSwitchCannotRenderOrMarkOldHistory() throws Exception {
        var key = bindDevice();
        var wrapped = CryptoUtil.wrapGroupKey(key, DEVICE.keys().getPublic(), new CryptoUtil.Context(7, 12, 1, 10, 1));
        var lookup = new java.util.concurrent.CompletableFuture<DeviceGrant>();
        var calls = new AtomicInteger();
        var reads = new AtomicInteger();
        server.handle("GET_GROUP_MEMBERS", request -> {
            long group = (long) ((Map<?, ?>) request).get("conversationId");
            return roster(group, group == 7);
        });
        server.handle("GET_KEY_GRANTS", ignored -> {
            calls.incrementAndGet();
            return lookup.join();
        });
        var body = CryptoUtil.encrypt("Nhóm 7", key, new CryptoUtil.Context(7, 12, 2, 20, 2));
        var old = new ChatApi.ChatMessage(9, 7, "GROUP", new ChatApi.PublicUser(2, "b", "Bình"),
                NOW, null, body, 2, 12L, 20L, 2L);
        server.handle("LOAD_HISTORY", request -> ((ChatApi.HistoryRequest) request).conversationId() == 7
                ? new ChatApi.History(List.of(old), null, null, 1) : new ChatApi.History(List.of(), null, null, 0));
        server.handle("MARK_READ", request -> reads.incrementAndGet());
        try {
            onFx(() -> {
                Navigator.showGroup(7);
                return null;
            });
            assertTrue(waitFor(() -> calls.get() == 1 && messages().getChildren().size() == 1));
            onFx(() -> {
                Navigator.showGroup(8);
                return null;
            });
        } finally {
            lookup.complete(new DeviceGrant(12, 10, 1, wrapped, 2));
        }
        assertTrue(waitFor(() -> ((Label) root().lookup("#headerName")).getText().equals("Java 8")
                && ((Label) root().lookup("#status")).getText().contains("Hãy tải lại")));
        assertTrue(onFx(() -> messages().getChildren().isEmpty()));
        assertEquals(0, reads.get());
    }

    @Test
    void manualRefreshRecoversFromInterruptedIssuerWithoutRotationPush() throws Exception {
        bindDevice();
        var active = new java.util.concurrent.atomic.AtomicBoolean();
        server.handle("GET_GROUP_MEMBERS", request -> roster(7, active.get()));
        server.handle("GET_MEMBER_KEYS", ignored -> {
            throw new ServerException("UNAVAILABLE", "Disconnected");
        });
        onFx(() -> {
            Navigator.showGroup(7);
            return null;
        });
        assertTrue(waitFor(() -> ((Label) root().lookup("#status")).getText().contains("Hãy tải lại")));
        onFx(() -> {
            assertTrue(root().lookup("#composerField").isDisabled());
            active.set(true);
            root().lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(button -> "Tải lại".equals(button.getText())).findFirst().orElseThrow().fire();
            return null;
        });
        assertTrue(waitFor(() -> !root().lookup("#composerField").isDisabled()));
    }


    @Test
    void lostAcknowledgementReloadsCommittedMessageWithoutAutomaticResend() throws Exception {
        bindDevice();
        var calls = new AtomicInteger();
        server.handle("SEND_MESSAGE", request -> {
            calls.incrementAndGet();
            var payload = (ChatApi.EncryptedSend) request;
            var saved = new ChatApi.ChatMessage(40, 7, "GROUP", new ChatApi.PublicUser(1, "a", "An"),
                    NOW, null, payload.ciphertext(), 2, 12L, 10L, 1L);
            server.handle("LOAD_HISTORY", ignored -> new ChatApi.History(List.of(saved), null, null, 0));
            throw new java.util.concurrent.CompletionException(new java.util.concurrent.TimeoutException());
        });
        openActiveGroup();
        onFx(() -> {
            ((TextArea) root().lookup("#composerField")).setText("Mất phản hồi");
            ((Button) root().lookup("#sendButton")).fire();
            return null;
        });
        assertTrue(waitFor(() -> messages().lookupAll(".bubble").size() == 1
                && ((Label) root().lookup("#status")).getText().contains("Chưa xác nhận gửi")));
        assertEquals("Mất phản hồi", onFx(() -> ((TextArea) root().lookup("#composerField")).getText()));
        assertEquals(1, calls.get());
    }

}
