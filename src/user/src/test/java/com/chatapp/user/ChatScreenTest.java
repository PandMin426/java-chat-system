package com.chatapp.user;

import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatApi.ConversationPage;
import com.chatapp.user.api.ChatApi.History;
import com.chatapp.user.api.ChatApi.HistoryRequest;
import com.chatapp.user.api.ChatApi.MessageNew;
import com.chatapp.user.api.ChatApi.PublicUser;
import com.chatapp.user.api.ChatApi.SendRequest;
import com.chatapp.user.api.ChatApi.Sent;
import com.chatapp.user.api.FriendApi.FriendStatus;
import com.chatapp.user.net.MockChat;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** S04 Trò chuyện 1-1 on the mock server (UC-12, UC-13, UC-15, UC-16). Each test starts from fresh sample data. */
class ChatScreenTest {

    private static final String BICH = "Trần Thị Bích";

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
    void opensTheNewestChatWithItsLast50Messages() throws Exception {
        showChats();

        FxTestSupport.onFx(() -> {
            assertEquals(List.of(BICH, "Lê Cẩm Ly", "Phạm Quốc Dũng", "Nguyễn Thị Hoa", "Kevin Trần",
                    "Nguyễn Văn Hùng"), names());
            assertEquals("bich_tran", text("#peerUsernameLabel"));
            assertEquals("· Đang online", text("#peerStatusLabel"));
            assertEquals("Mình đẩy code lên nhánh feature/socket-client rồi.", last(bubbles()));
            assertTrue(systemLines().contains("Cuộn lên để tải thêm tin cũ hơn"));
            assertTrue(dayLines().stream().anyMatch(d -> d.startsWith("Hôm nay · ")));
            assertEquals("BẠN BÈ ĐANG ONLINE · 4", text("#onlineLabel"));
            return null;
        });
    }

    @Test
    void scrollingToTheTopLoadsOlderMessages() throws Exception {
        showChats();

        FxTestSupport.onFx(() -> {
            scroll().setVvalue(1);
            scroll().setVvalue(0);
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> bubbles().size() == 60));
        FxTestSupport.onFx(() -> {
            assertEquals("Tin nhắn cũ số 1", bubbles().get(0));
            assertFalse(systemLines().contains("Cuộn lên để tải thêm tin cũ hơn"));
            return null;
        });
    }

    @Test
    void openingAChatMarksItRead() throws Exception {
        showChats();
        assertEquals(2, row("Lê Cẩm Ly").unreadCount());

        clickRow("Lê Cẩm Ly");

        assertTrue(FxTestSupport.waitFor(() -> "Lê Cẩm Ly".equals(text("#peerNameLabel"))
                && row("Lê Cẩm Ly").unreadCount() == 0));
        FxTestSupport.onFx(() -> {
            assertEquals("Bạn gửi giúp mình tài liệu đồ án với", last(bubbles()));
            return null;
        });
    }

    @Test
    void enterSendsAndShiftEnterAddsALine() throws Exception {
        showChats();
        clickRow("Phạm Quốc Dũng");
        assertTrue(FxTestSupport.waitFor(() -> "Phạm Quốc Dũng".equals(text("#peerNameLabel"))));

        FxTestSupport.onFx(() -> {
            composer().setText("Xin chào");
            composer().positionCaret(8);
            press(true);
            assertEquals("Xin chào\n", composer().getText());
            composer().appendText("Dũng");
            press(false);
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Xin chào\nDũng".equals(last(bubbles()))
                && composer().getText().isEmpty() && names().get(0).equals("Phạm Quốc Dũng")));
    }

    @Test
    void blankOrTooLongTextCannotBeSent() throws Exception {
        showChats();

        FxTestSupport.onFx(() -> {
            composer().setText("  \n ");
            assertTrue(sendButton().isDisabled());
            assertFalse(composerError().isVisible());
            composer().setText("a".repeat(2001));
            assertTrue(sendButton().isDisabled());
            assertTrue(composerError().isVisible());
            assertEquals("Tin nhắn tối đa 2000 ký tự", composerError().getText());
            composer().setText("a".repeat(2000));
            assertFalse(sendButton().isDisabled());
            assertFalse(composerError().isVisible());
            return null;
        });
    }

    @Test
    void anIncomingMessageShowsOnceInTheOpenChat() throws Exception {
        showChats();
        long bich = row(BICH).peer().userId();

        receive(bich, "Tối nay 8 giờ nhé");
        assertTrue(FxTestSupport.waitFor(() -> "Tối nay 8 giờ nhé".equals(last(bubbles()))));
        // The server may repeat a push; the message must not appear twice.
        ChatMessage pushed = ChatApi.history(row(BICH).conversationId(), null).get(2, TimeUnit.SECONDS).items().get(0);
        mock().push("MESSAGE_NEW", new MessageNew(pushed));
        Thread.sleep(300);
        FxTestSupport.onFx(() -> {
            assertEquals(1, bubbles().stream().filter("Tối nay 8 giờ nhé"::equals).count());
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> row(BICH).unreadCount() == 0));
    }

    @Test
    void anIncomingMessageForAnotherChatMovesItUp() throws Exception {
        showChats();

        receive(row("Lê Cẩm Ly").peer().userId(), "An ơi?");

        assertTrue(FxTestSupport.waitFor(() -> names().get(0).equals("Lê Cẩm Ly") && row("Lê Cẩm Ly").unreadCount() == 3));
        FxTestSupport.onFx(() -> {
            assertEquals(BICH, text("#peerNameLabel"));
            return null;
        });
    }

    @Test
    void someoneWhoBlockedMeIsRefusedOnlyWhenSending() throws Exception {
        showChats();
        clickRow("Nguyễn Văn Hùng");
        assertTrue(FxTestSupport.waitFor(() -> "Nguyễn Văn Hùng".equals(text("#peerNameLabel"))
                && bubbles().size() == 2));

        FxTestSupport.onFx(() -> {
            assertTrue(composerBox().isVisible(), "UC-12: the blocked side is not told in advance");
            composer().setText("Chào Hùng");
            sendButton().fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> composerError().isVisible()));
        FxTestSupport.onFx(() -> {
            assertEquals("Không thể gửi tin nhắn tới người này", composerError().getText());
            assertEquals("Chào Hùng", composer().getText());
            assertEquals(2, bubbles().size());
            return null;
        });
    }

    @Test
    void aFailedMessageCanBeSentAgain() throws Exception {
        showChats();
        AtomicInteger calls = new AtomicInteger();
        mock().handle("SEND_MESSAGE", payload -> {
            if (calls.incrementAndGet() == 1) {
                throw new ServerException("UNAVAILABLE", "lost");
            }
            SendRequest request = (SendRequest) payload;
            return new Sent(new ChatMessage(9999, request.conversationId(), ChatApi.PRIVATE,
                    new PublicUser(0, "an_nguyen", "Nguyễn Văn An"), Instant.now(), request.text()));
        });

        FxTestSupport.onFx(() -> {
            composer().setText("Gửi lại nhé");
            sendButton().fire();
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> retryLink() != null));
        FxTestSupport.onFx(() -> {
            assertEquals("Gửi lại nhé", last(bubbles()));
            retryLink().fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> retryLink() == null && "Gửi lại nhé".equals(last(bubbles()))));
        assertEquals(2, calls.get());
    }

    @Test
    void anAnswerKeepsWhatWasTypedWhileTheMessageWasOnItsWay() throws Exception {
        showChats();
        CountDownLatch answer = new CountDownLatch(1);
        AtomicLong nextId = new AtomicLong(9990);
        mock().handle("SEND_MESSAGE", payload -> {
            try {
                answer.await(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            SendRequest request = (SendRequest) payload;
            return new Sent(new ChatMessage(nextId.incrementAndGet(), request.conversationId(), ChatApi.PRIVATE,
                    new PublicUser(0, "an_nguyen", "Nguyễn Văn An"), Instant.now(), request.text()));
        });

        FxTestSupport.onFx(() -> {
            composer().setText("first");
            sendButton().fire();
            composer().setText("second");
            return null;
        });
        answer.countDown();

        assertTrue(FxTestSupport.waitFor(() -> "first".equals(last(bubbles()))));
        FxTestSupport.onFx(() -> {
            assertEquals(1, bubbles().stream().filter("first"::equals).count());
            assertEquals("second", composer().getText());
            sendButton().fire();
            return null;
        });
        // Nothing typed while this one was on its way, so the composer empties as usual.
        assertTrue(FxTestSupport.waitFor(() -> "second".equals(last(bubbles())) && composer().getText().isEmpty()));
    }

    @Test
    void aMessagePushedBeforeTheLatestPageStaysWhenThePageMissesIt() throws Exception {
        assertPushedBeforeLatestPageShowsOnce(false);
    }

    @Test
    void aMessagePushedBeforeTheLatestPageShowsOnceWhenThePageHasIt() throws Exception {
        assertPushedBeforeLatestPageShowsOnce(true);
    }

    /** The server reads the page, pushes a new message, then answers with the page; the message shows exactly once. */
    private void assertPushedBeforeLatestPageShowsOnce(boolean pageHasIt) throws Exception {
        showChats();
        Conversation ly = row("Lê Cẩm Ly");
        ChatMessage inPage = new ChatMessage(9980, ly.conversationId(), ChatApi.PRIVATE, ly.peer(),
                Instant.now().minusSeconds(60), "Tin trong trang");
        ChatMessage pushed = new ChatMessage(9981, ly.conversationId(), ChatApi.PRIVATE, ly.peer(),
                Instant.now(), "Tin đến giữa chừng");
        mock().handle("LOAD_HISTORY", payload -> {
            mock().push("MESSAGE_NEW", new MessageNew(pushed));
            return new History(pageHasIt ? List.of(pushed, inPage) : List.of(inPage), null, null, 0);
        });

        clickRow("Lê Cẩm Ly");

        assertTrue(FxTestSupport.waitFor(() -> "Lê Cẩm Ly".equals(text("#peerNameLabel"))
                && bubbles().contains("Tin trong trang")));
        FxTestSupport.onFx(() -> {
            assertEquals(List.of("Tin trong trang", "Tin đến giữa chừng"), bubbles());
            return null;
        });
    }

    @Test
    void aMessageWithoutAnswerHasNoRetryAndTheMissedMessagesAreRead() throws Exception {
        showChats();
        long conversationId = row(BICH).conversationId();
        long newestShown = ChatApi.history(conversationId, null).get(2, TimeUnit.SECONDS).items().get(0).messageId();
        AtomicLong askedAfter = new AtomicLong();
        mock().handle("SEND_MESSAGE", payload -> {
            throw new IllegalStateException("no answer");
        });
        mock().handle("LOAD_HISTORY", payload -> {
            HistoryRequest request = (HistoryRequest) payload;
            askedAfter.set(request.afterMessageId() == null ? -1 : request.afterMessageId());
            ChatMessage saved = new ChatMessage(9998, conversationId, ChatApi.PRIVATE,
                    new PublicUser(0, "an_nguyen", "Nguyễn Văn An"), Instant.now(), "Tin chưa rõ");
            return new History(List.of(saved), saved.messageId(), null, 0);
        });

        FxTestSupport.onFx(() -> {
            composer().setText("Tin chưa rõ");
            sendButton().fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> messages().lookupAll(".label").stream()
                .anyMatch(n -> "Chưa xác nhận — kiểm tra tin ở trên trước khi gửi lại".equals(((Label) n).getText()))));
        assertTrue(FxTestSupport.waitFor(() -> askedAfter.get() == newestShown));
        FxTestSupport.onFx(() -> {
            assertEquals(null, retryLink());
            assertEquals(2, bubbles().stream().filter("Tin chưa rõ"::equals).count(),
                    "the saved copy read back, then the unconfirmed line");
            return null;
        });
    }

    @Test
    void myBlockLocksTheComposerUntilUnblocked() throws Exception {
        showChats();
        clickRow("Kevin Trần");
        assertTrue(FxTestSupport.waitFor(() -> "Kevin Trần".equals(text("#peerNameLabel")) && blockedBar().isVisible()));
        FxTestSupport.onFx(() -> {
            assertFalse(composerBox().isVisible());
            assertTrue(menuItem("Chặn người này…").isDisable());
            ((Hyperlink) blockedBar().getChildren().get(1)).fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> composerBox().isVisible() && !blockedBar().isVisible()));
        FxTestSupport.onFx(() -> {
            composer().setText("Chào Kevin");
            sendButton().fire();
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> "Chào Kevin".equals(last(bubbles()))));
    }

    @Test
    void blockingFromTheChatMenuGoesThroughD05() throws Exception {
        showChats();

        String title = FxTestSupport.onFx(() -> {
            menuItem("Chặn người này…").fire();
            return confirmLastDialog("Chặn");
        });

        assertEquals("Chặn " + BICH + "?", title);
        assertTrue(FxTestSupport.waitFor(() -> blockedBar().isVisible() && row(BICH).blockedByMe()));
    }

    @Test
    void unfriendingFromTheChatMenuTurnsThePersonIntoAStranger() throws Exception {
        showChats();
        clickRow("Phạm Quốc Dũng");
        assertTrue(FxTestSupport.waitFor(() -> "Phạm Quốc Dũng".equals(text("#peerNameLabel"))
                && !menuItem("Hủy kết bạn").isDisable()));

        FxTestSupport.onFx(() -> {
            menuItem("Hủy kết bạn").fire();
            return confirmLastDialog("Hủy kết bạn");
        });

        assertTrue(FxTestSupport.waitFor(() -> menuItem("Hủy kết bạn").isDisable() && text("#peerStatusLabel").isEmpty()));
    }

    @Test
    void messageButtonInFriendsOpensThatPerson() throws Exception {
        show("FriendsView");
        assertTrue(FxTestSupport.waitFor(() -> friendRow("Võ Minh") != null));

        FxTestSupport.onFx(() -> {
            button(friendRow("Võ Minh"), "Nhắn tin").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Võ Minh".equals(text("#peerNameLabel"))
                && systemLines().contains("Chưa có tin nhắn nào. Hãy gửi lời chào!") && names().contains("Võ Minh")));
    }

    @Test
    void messageButtonInSearchOpensTheExistingChat() throws Exception {
        show("SearchUsersView");
        FxTestSupport.onFx(() -> {
            TextField field = (TextField) root().lookup("#queryField");
            field.setText("nguyễn");
            field.fireEvent(new ActionEvent());
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> searchRow("Nguyễn Thị Hoa") != null));

        FxTestSupport.onFx(() -> {
            button(searchRow("Nguyễn Thị Hoa"), "Nhắn tin").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Nguyễn Thị Hoa".equals(text("#peerNameLabel"))
                && "Chào bạn, cho mình hỏi lịch nộp đồ án Java với".equals(last(bubbles()))));
    }

    @Test
    void statusPushUpdatesTheStripAndTheHeader() throws Exception {
        showChats();

        mock().push("FRIEND_STATUS", new FriendStatus(row(BICH).peer().userId(), false));

        assertTrue(FxTestSupport.waitFor(() -> "BẠN BÈ ĐANG ONLINE · 3".equals(text("#onlineLabel"))
                && "· Offline".equals(text("#peerStatusLabel"))));
    }

    @Test
    void leavingTheScreenStopsItsPushListeners() throws Exception {
        for (int i = 0; i < 3; i++) {
            showChats();
            show("FriendsView");
        }
        showChats();
        long ly = row("Lê Cẩm Ly").peer().userId();
        Thread.sleep(300);
        AtomicInteger loads = new AtomicInteger();
        mock().handle("GET_CONVERSATIONS", payload -> {
            loads.incrementAndGet();
            return new ConversationPage(List.of(), 1, 50, 0);
        });

        receive(ly, "Có ai không?");

        assertTrue(FxTestSupport.waitFor(() -> names().isEmpty()));
        Thread.sleep(300);
        assertEquals(1, loads.get(), "only the S04 on screen reloads");
    }

    @Test
    void selectedMessagesAreHiddenAfterD07() throws Exception {
        showChats();
        List<String> ticked = FxTestSupport.onFx(() -> {
            menuItem("Chọn tin nhắn để xóa").fire();
            List<CheckBox> checks = checks();
            checks.get(0).setSelected(true);
            checks.get(1).setSelected(true);
            assertEquals("Đã chọn 2 tin", text("#selectedLabel"));
            return bubbles().subList(0, 2);
        });

        String title = FxTestSupport.onFx(() -> {
            ((ButtonBase) root().lookup("#deleteSelectedButton")).fire();
            return confirmLastDialog("Xóa");
        });

        assertEquals("Xóa tin nhắn đã chọn?", title);
        assertTrue(FxTestSupport.waitFor(() -> bubbles().size() == 48 && checks().isEmpty()));
        List<String> history = ChatApi.history(row(BICH).conversationId(), null).get(2, TimeUnit.SECONDS).items()
                .stream().map(ChatMessage::text).toList();
        assertFalse(history.contains(ticked.get(0)) || history.contains(ticked.get(1)), "gone from my history too");
    }

    @Test
    void clearingTheHistoryKeepsOnlyLaterMessages() throws Exception {
        showChats();
        long bich = row(BICH).peer().userId();

        FxTestSupport.onFx(() -> {
            menuItem("Xóa toàn bộ lịch sử…").fire();
            return confirmLastDialog("Xóa lịch sử");
        });
        assertTrue(FxTestSupport.waitFor(() -> bubbles().isEmpty()
                && systemLines().contains("Chưa có tin nhắn nào. Hãy gửi lời chào!")));

        receive(bich, "Tin sau khi xóa");
        assertTrue(FxTestSupport.waitFor(() -> List.of("Tin sau khi xóa").equals(bubbles())
                && "Tin sau khi xóa".equals(row(BICH).privatePreviewText())));
    }

    @Test
    void findInChatWalksTheMatchesAndJumpsToOldOnes() throws Exception {
        showChats();
        long bich = row(BICH).peer().userId();
        FxTestSupport.onFx(() -> {
            menuItem("Tìm trong cuộc trò chuyện").fire();
            findField().setText("CŨ SỐ 5");
            findField().fireEvent(new ActionEvent());
            return null;
        });
        // Matches 54, 53, 52, 51, 50 are on the newest page; 5 is not.
        assertTrue(FxTestSupport.waitFor(() -> "1/6 kết quả".equals(text("#findCountLabel"))
                && "Tin nhắn cũ số 54".equals(focusedBubble())));

        FxTestSupport.onFx(() -> {
            for (int i = 0; i < 5; i++) {
                ((ButtonBase) root().lookup("#findOlderButton")).fire();
            }
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> "Tin nhắn cũ số 5".equals(focusedBubble()) && latestBar().isVisible()));
        FxTestSupport.onFx(() -> {
            assertEquals("6/6 kết quả", text("#findCountLabel"));
            assertTrue(root().lookup("#findOlderButton").isDisabled());
            assertEquals("Tin nhắn cũ số 1", bubbles().get(0));
            assertEquals(30, bubbles().size(), "the mark, 24 older and 25 newer, cut at the first message");
            return null;
        });

        // While old messages are shown, a new one waits for "Về tin mới nhất" instead of showing after a gap.
        receive(bich, "Tin mới khi đang xem tin cũ");
        Thread.sleep(300);
        FxTestSupport.onFx(() -> {
            assertEquals(30, bubbles().size());
            button(root(), "Về tin mới nhất").fire();
            return null;
        });
        assertTrue(FxTestSupport.waitFor(() -> "Tin mới khi đang xem tin cũ".equals(last(bubbles()))
                && bubbles().size() == 50 && !latestBar().isVisible() && focusedBubble() == null
                && row(BICH).unreadCount() == 0));
    }

    @Test
    void searchingEveryChatOpensTheChatAtTheResult() throws Exception {
        show("SearchMessagesView");
        FxTestSupport.onFx(() -> {
            TextField field = (TextField) root().lookup("#queryField");
            field.setText("báo cáo");
            field.fireEvent(new ActionEvent());
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "2 kết quả".equals(text("#countLabel"))
                && text("#previewInfoLabel").startsWith("Kết quả 1/2 · ")
                && inScrolls(".hl").size() == 3));
        FxTestSupport.onFx(() -> {
            assertEquals(List.of("Phạm Quốc Dũng"), inScrolls(".result-group .strong").stream()
                    .map(n -> ((Label) n).getText()).toList());
            assertEquals(List.of("Bạn: Mai gửi bạn bản báo cáo nhé", "Báo cáo phần CSDL xong chưa bạn?"),
                    inScrolls(".result-text").stream().map(ChatScreenTest::flowText).toList());
            button(root(), "Mở cuộc trò chuyện").fire();
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Phạm Quốc Dũng".equals(text("#peerNameLabel"))
                && "Mai gửi bạn bản báo cáo nhé".equals(focusedBubble()) && latestBar().isVisible()));
    }

    @Test
    void aSearchWithoutMatchesSaysSo() throws Exception {
        show("SearchMessagesView");
        FxTestSupport.onFx(() -> {
            TextField field = (TextField) root().lookup("#queryField");
            field.setText("không có từ này");
            field.fireEvent(new ActionEvent());
            return null;
        });

        assertTrue(FxTestSupport.waitFor(() -> "Không tìm thấy tin nhắn nào".equals(text("#countLabel"))));
        FxTestSupport.onFx(() -> {
            assertTrue(root().lookup("#openButton").isDisabled());
            return null;
        });
    }

    // ---- helpers; the ones without onFx must run on the FX thread ----

    private static MockServerConnection mock() {
        return (MockServerConnection) AppSession.connection();
    }

    private static void receive(long peerUserId, String text) throws Exception {
        mock().send("MOCK_RECEIVE", new MockChat.Receive(peerUserId, text), Void.class).get(2, TimeUnit.SECONDS);
    }

    private static Conversation row(String fullName) throws Exception {
        return ChatApi.conversations().get(2, TimeUnit.SECONDS).stream()
                .filter(c -> !c.group() && c.peer().fullName().equals(fullName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no conversation with " + fullName));
    }

    private void show(String view) throws Exception {
        FxTestSupport.onFx(() -> {
            Navigator.showMain(view);
            return null;
        });
    }

    /** Opens S04 from the rail and waits for the newest chat (Trần Thị Bích) to load. */
    private void showChats() throws Exception {
        show("ChatView");
        assertTrue(FxTestSupport.waitFor(() -> BICH.equals(text("#peerNameLabel")) && bubbles().size() == 50
                && names().size() == 6));
    }

    private void clickRow(String name) throws Exception {
        FxTestSupport.onFx(() -> {
            ListView<Conversation> list = list();
            list.getSelectionModel().select(names().indexOf(name));
            list.getOnMouseClicked().handle(null);
            return null;
        });
    }

    /** Enter (or Shift+Enter) in the composer. */
    private void press(boolean shift) {
        composer().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, shift, false, false, false));
    }

    /** Clicks the confirm button of the dialog just opened and returns its title. */
    private static String confirmLastDialog(String confirmText) {
        Stage dialog = (Stage) Window.getWindows().get(Window.getWindows().size() - 1);
        button(dialog.getScene().getRoot(), confirmText).fire();
        return dialog.getTitle();
    }

    private Parent root() {
        return stage.getScene().getRoot();
    }

    @SuppressWarnings("unchecked")
    private ListView<Conversation> list() {
        return (ListView<Conversation>) root().lookup("#conversationList");
    }

    private List<String> names() {
        return list().getItems().stream().map(c -> c.peer().fullName()).toList();
    }

    private String text(String id) {
        return ((Label) root().lookup(id)).getText();
    }

    private ScrollPane scroll() {
        return (ScrollPane) root().lookup("#messageScroll");
    }

    /** Message content; a ScrollPane in an unshown window has no skin, so go through getContent(). */
    private Node messages() {
        return scroll().getContent();
    }

    private List<String> bubbles() {
        return messages().lookupAll(".bubble").stream()
                .map(n -> ((TextFlow) n).getChildren().stream()
                        .map(t -> ((Text) t).getText())
                        .collect(Collectors.joining()))
                .toList();
    }

    private List<String> systemLines() {
        return messages().lookupAll(".sys").stream().map(n -> ((Label) n).getText()).toList();
    }

    private List<String> dayLines() {
        return messages().lookupAll(".day-sep").stream().map(n -> ((Label) n).getText()).toList();
    }

    private Hyperlink retryLink() {
        return (Hyperlink) messages().lookupAll(".hyperlink").stream()
                .filter(n -> "Thử lại".equals(((Hyperlink) n).getText()))
                .findFirst().orElse(null);
    }

    private TextArea composer() {
        return (TextArea) root().lookup("#composerField");
    }

    private ButtonBase sendButton() {
        return (ButtonBase) root().lookup("#sendButton");
    }

    private Label composerError() {
        return (Label) root().lookup("#composerError");
    }

    private HBox composerBox() {
        return (HBox) root().lookup("#composerBox");
    }

    private HBox blockedBar() {
        return (HBox) root().lookup("#blockedBar");
    }

    private MenuItem menuItem(String text) {
        return ((MenuButton) root().lookup("#chatMenu")).getItems().stream()
                .filter(i -> text.equals(i.getText()))
                .findFirst().orElseThrow();
    }

    /** A row of the S06 Tất cả tab, or {@code null} while the friends are loading. */
    private Node friendRow(String fullName) {
        TabPane tabs = (TabPane) root().lookup(".tab-pane");
        Node all = ((ScrollPane) tabs.getTabs().get(0).getContent()).getContent();
        return rowWith(all, fullName);
    }

    private Node searchRow(String fullName) {
        Node results = root().lookupAll(".scroll-pane").stream()
                .map(n -> ((ScrollPane) n).getContent())
                .filter(c -> c != null && c.getStyleClass().contains("row-list"))
                .findFirst().orElseThrow();
        return rowWith(results, fullName);
    }

    private static Node rowWith(Node box, String fullName) {
        return box.lookupAll(".person-row").stream()
                .filter(r -> r.lookupAll(".label").stream().anyMatch(l -> fullName.equals(((Label) l).getText())))
                .findFirst().orElse(null);
    }

    private static ButtonBase button(Node parent, String text) {
        return parent.lookupAll(".button").stream()
                .filter(n -> n instanceof ButtonBase b && text.equals(b.getText()))
                .map(n -> (ButtonBase) n)
                .findFirst()
                .orElseThrow(() -> new AssertionError("no button \"" + text + "\""));
    }

    /** Nodes inside the screen's scroll panes (unskinned in an unshown window, so lookups skip their content). */
    private List<Node> inScrolls(String selector) {
        return root().lookupAll(".scroll-pane").stream()
                .map(n -> ((ScrollPane) n).getContent())
                .filter(c -> c != null)
                .flatMap(c -> c.lookupAll(selector).stream())
                .toList();
    }

    private List<CheckBox> checks() {
        return messages().lookupAll(".check-box").stream().map(n -> (CheckBox) n).toList();
    }

    private TextField findField() {
        return (TextField) root().lookup("#findField");
    }

    private HBox latestBar() {
        return (HBox) root().lookup("#latestBar");
    }

    /** Text of the message with the search border, or {@code null}. */
    private String focusedBubble() {
        return messages().lookupAll(".bubble").stream()
                .filter(n -> n.getStyleClass().contains("focus"))
                .map(ChatScreenTest::flowText)
                .findFirst().orElse(null);
    }

    /** A TextFlow's text, highlighted hits (labels) included. */
    private static String flowText(Node flow) {
        return ((TextFlow) flow).getChildren().stream()
                .map(n -> n instanceof Text t ? t.getText() : ((Label) n).getText())
                .collect(Collectors.joining());
    }

    private static String last(List<String> items) {
        return items.isEmpty() ? null : items.get(items.size() - 1);
    }
}
