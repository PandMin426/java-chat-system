package com.chatapp.user;

import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendPage;
import com.chatapp.user.api.FriendApi.FriendStatus;
import com.chatapp.user.net.MockServerConnection;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S06 and S07 on the mock server (UC-07..13). Each test starts from fresh sample data. */
class FriendScreensTest {

    private static final int ALL = 0;
    private static final int ONLINE = 1;
    private static final int REQUESTS = 2;
    private static final int BLOCKED = 3;

    private Stage stage;

    @BeforeAll
    static void startToolkit() {
        FxTestSupport.startToolkit();
    }

    @BeforeEach
    void openMain() throws Exception {
        FxTestSupport.openMockSession();
        stage = FxTestSupport.onFx(() -> {
            Stage s = new Stage();
            Navigator.init(s);
            s.setScene(Navigator.scene(Navigator.load("LoginView"), Navigator.WIDTH, Navigator.HEIGHT));
            return s;
        });
    }

    @AfterEach
    void closeAll() throws Exception {
        FxTestSupport.onFx(() -> {
            for (Window w : List.copyOf(Window.getWindows())) {
                if (w instanceof Stage s) {
                    s.close();
                }
            }
            return null;
        });
        AppSession.close();
    }

    @Test
    void friendsScreenShowsEveryTabWithCounts() throws Exception {
        showFriends();

        FxTestSupport.onFx(() -> {
            assertEquals(4, names(ONLINE).size());
            assertEquals(Set.copyOf(names(ONLINE)), Set.copyOf(names(ALL).subList(0, 4)), "online friends first");
            assertEquals(List.of("Lâm Phong", "Mai Trâm", "Quách Bảo", "Nguyễn Gia Linh"), names(REQUESTS));
            assertEquals(List.of("Kevin Trần"), names(BLOCKED));
            assertEquals("Lời mời · 4", tabs().getTabs().get(REQUESTS).getText());
            assertTrue(labelShown("7 bạn · 4 đang online · 4 lời mời đang chờ"));
            return null;
        });
    }

    @Test
    void filterIgnoresAccentsInEveryTab() throws Exception {
        showFriends();

        FxTestSupport.onFx(() -> {
            field("Lọc theo").setText("nguyen");
            assertEquals(List.of("Nguyễn Khang"), names(ALL));
            assertEquals(List.of("Nguyễn Gia Linh"), names(REQUESTS));
            return null;
        });
    }

    @Test
    void acceptingARequestMovesThePersonToFriends() throws Exception {
        showFriends();

        FxTestSupport.onFx(() -> {
            button(rowOf(REQUESTS, "Lâm Phong"), "Chấp nhận").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> names(ALL).contains("Lâm Phong") && names(REQUESTS).size() == 3));
    }

    @Test
    void blockGoesThroughD05AndUnblockDoesNotRestoreTheFriend() throws Exception {
        showFriends();

        String title = FxTestSupport.onFx(() -> {
            ((MenuButton) rowOf(ALL, "Trần Thị Bích").lookup(".menu-button")).getItems().stream()
                    .filter(i -> "Chặn…".equals(i.getText()))
                    .findFirst()
                    .orElseThrow()
                    .fire();
            Stage dialog = (Stage) Window.getWindows().get(Window.getWindows().size() - 1);
            button(dialog.getScene().getRoot(), "Chặn").fire();
            return dialog.getTitle();
        });
        assertEquals("Chặn Trần Thị Bích?", title);
        assertTrue(FxTestSupport.waitFor(() -> names(BLOCKED).contains("Trần Thị Bích")
                && !names(ALL).contains("Trần Thị Bích")));

        FxTestSupport.onFx(() -> {
            button(rowOf(BLOCKED, "Trần Thị Bích"), "Bỏ chặn").fire();
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> names(BLOCKED).equals(List.of("Kevin Trần"))));
        FxTestSupport.onFx(() -> {
            assertFalse(names(ALL).contains("Trần Thị Bích"));
            return null;
        });
    }

    @Test
    void statusPushUpdatesTheOnlineTab() throws Exception {
        showFriends();
        long bich = FriendApi.friends().get(2, TimeUnit.SECONDS).stream()
                .filter(f -> f.username().equals("bich_tran")).findFirst().orElseThrow().userId();

        mock().push("FRIEND_STATUS", new FriendStatus(bich, false));

        assertTrue(FxTestSupport.waitFor(() -> names(ONLINE).size() == 3 && !names(ONLINE).contains("Trần Thị Bích")));
    }

    @Test
    void leavingTheScreenStopsItsPushListeners() throws Exception {
        for (int i = 0; i < 3; i++) {
            showFriends();
            show("ChatView");
        }
        showFriends();
        AtomicInteger loads = new AtomicInteger();
        mock().handle("GET_FRIENDS", payload -> {
            loads.incrementAndGet();
            return new FriendPage(List.of(), 1, FriendApi.PAGE_SIZE, 0);
        });

        mock().push("FRIEND_LIST_CHANGED", null);

        assertTrue(FxTestSupport.waitFor(() -> names(ALL).isEmpty()));
        Thread.sleep(300);
        assertEquals(1, loads.get(), "only the S06 on screen reloads");
    }

    @Test
    void searchShowsTheButtonOfEachRelation() throws Exception {
        show("SearchUsersView");

        search("n");
        FxTestSupport.onFx(() -> {
            assertTrue(labelShown("Nhập ít nhất 2 ký tự."));
            return null;
        });

        search("nguyễn");
        assertTrue(FxTestSupport.waitFor(() -> names(results()).size() == 4));
        FxTestSupport.onFx(() -> {
            assertTrue(labelShown("4 kết quả"));
            assertTrue(labelShown("Bạn bè", rowOf(results(), "Nguyễn Khang")));
            button(rowOf(results(), "Nguyễn Minh Tuấn"), "Đã gửi lời mời · Hủy");
            button(rowOf(results(), "Nguyễn Gia Linh"), "Chấp nhận");
            button(rowOf(results(), "Nguyễn Thị Hoa"), "Kết bạn").fire();
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> rowOf(results(), "Nguyễn Thị Hoa").lookupAll(".button").stream()
                .anyMatch(n -> "Đã gửi lời mời · Hủy".equals(((ButtonBase) n).getText()))));
    }

    @Test
    void searchExplainsEmptyResultsAndHidesActionsForBlockedPeople() throws Exception {
        show("SearchUsersView");

        search("zzz");
        assertTrue(FxTestSupport.waitFor(() -> labelShown("Không tìm thấy người dùng phù hợp.")));

        search("kevin");
        assertTrue(FxTestSupport.waitFor(() -> names(results()).size() == 1));
        FxTestSupport.onFx(() -> {
            Node kevin = rowOf(results(), "Kevin Trần");
            assertTrue(labelShown("Đã chặn", kevin));
            assertTrue(kevin.lookupAll(".button").isEmpty());
            return null;
        });
    }

    @Test
    void twoSearchesInARowShowOnlyTheLatestResults() throws Exception {
        show("SearchUsersView");

        // Both searches clear the list before either answer reaches the FX thread.
        FxTestSupport.onFx(() -> {
            enterQuery("nguyễn");
            enterQuery("kevin");
            return null;
        });
        settleSearches();

        FxTestSupport.onFx(() -> {
            assertEquals(List.of("Kevin Trần"), names(results()));
            assertTrue(labelShown("1 kết quả"));
            return null;
        });
    }

    @Test
    void lateAnswerDoesNotHideTheMinimumLengthMessage() throws Exception {
        show("SearchUsersView");

        FxTestSupport.onFx(() -> {
            enterQuery("nguyễn");
            enterQuery("n");
            return null;
        });
        settleSearches();

        FxTestSupport.onFx(() -> {
            assertTrue(names(results()).isEmpty());
            assertTrue(labelShown("Nhập ít nhất 2 ký tự."));
            assertFalse(labelShown("4 kết quả"));
            return null;
        });
    }

    // ---- helpers; the ones without onFx must run on the FX thread ----

    private static MockServerConnection mock() {
        return (MockServerConnection) AppSession.connection();
    }

    private void show(String view) throws Exception {
        FxTestSupport.onFx(() -> {
            Navigator.showMain(view);
            return null;
        });
    }

    /** Opens S06 and waits for the sample friends to arrive. */
    private void showFriends() throws Exception {
        show("FriendsView");
        assertTrue(FxTestSupport.waitFor(() -> names(ALL).size() == 7));
    }

    private void search(String query) throws Exception {
        FxTestSupport.onFx(() -> {
            enterQuery(query);
            return null;
        });
    }

    private void enterQuery(String query) {
        TextField field = field("Tên đăng nhập");
        field.setText(query);
        field.fireEvent(new ActionEvent());
    }

    /**
     * The mock answers in order on one worker thread, so once this extra search returns, the answers to the searches
     * before it are already queued on the FX thread and the next onFx runs after them.
     */
    private static void settleSearches() throws Exception {
        FriendApi.search("zz").get(2, TimeUnit.SECONDS);
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    private TabPane tabs() {
        return (TabPane) root().lookup(".tab-pane");
    }

    /** Full names of the rows in an S06 tab. Tab content has no skin in an unshown window, so go through getContent(). */
    private List<String> names(int tab) {
        return names(((ScrollPane) tabs().getTabs().get(tab).getContent()).getContent());
    }

    /** The S07 result list. */
    private Node results() {
        return root().lookupAll(".scroll-pane").stream()
                .map(n -> ((ScrollPane) n).getContent())
                .filter(c -> c != null && c.getStyleClass().contains("row-list"))
                .findFirst()
                .orElseThrow();
    }

    private static List<String> names(Node box) {
        return box.lookupAll(".strong").stream().map(n -> ((Label) n).getText()).toList();
    }

    private Node rowOf(int tab, String name) {
        return rowOf(((ScrollPane) tabs().getTabs().get(tab).getContent()).getContent(), name);
    }

    private static Node rowOf(Node box, String name) {
        return box.lookupAll(".person-row").stream()
                .filter(row -> names(row).contains(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no row for " + name));
    }

    private static ButtonBase button(Node parent, String text) {
        return parent.lookupAll(".button").stream()
                .map(n -> (ButtonBase) n)
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button \"" + text + "\""));
    }

    private TextField field(String promptStart) {
        return root().lookupAll(".text-field").stream()
                .map(n -> (TextField) n)
                .filter(f -> f.getPromptText() != null && f.getPromptText().startsWith(promptStart))
                .findFirst()
                .orElseThrow();
    }

    private boolean labelShown(String text) {
        return labelShown(text, root());
    }

    private static boolean labelShown(String text, Node parent) {
        return parent.lookupAll(".label").stream().anyMatch(n -> text.equals(((Label) n).getText()));
    }
}
