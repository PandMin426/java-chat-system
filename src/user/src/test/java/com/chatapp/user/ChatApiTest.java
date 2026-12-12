package com.chatapp.user;

import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatApi.ConversationPage;
import com.chatapp.user.api.ChatApi.History;
import com.chatapp.user.api.ChatApi.HistoryRequest;
import com.chatapp.user.api.ChatApi.MessageNew;
import com.chatapp.user.api.ChatApi.Opened;
import com.chatapp.user.api.ChatApi.PageRequest;
import com.chatapp.user.api.ChatApi.PublicUser;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.net.MockChat;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** ChatApi against the mock server: UC-15, UC-16, BR-06, BR-07. Every test starts from the sample data. */
class ChatApiTest {

    @BeforeEach
    void openSession() throws Exception {
        FxTestSupport.openMockSession();
    }

    @AfterEach
    void closeSession() {
        AppSession.close();
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(2, TimeUnit.SECONDS);
    }

    private static ServerException failure(CompletableFuture<?> future) {
        ExecutionException e = assertThrows(ExecutionException.class, () -> get(future));
        return assertInstanceOf(ServerException.class, e.getCause());
    }

    /** List row names: the peer's full name (the mock has no GROUP rows, like the server before M8). */
    private static List<String> names() throws Exception {
        return get(ChatApi.conversations()).stream().map(c -> c.peer().fullName()).toList();
    }

    private static Conversation row(String fullName) throws Exception {
        return get(ChatApi.conversations()).stream()
                .filter(c -> !c.group() && c.peer().fullName().equals(fullName))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no conversation with " + fullName));
    }

    private static long userId(String fullName) throws Exception {
        return row(fullName).peer().userId();
    }

    @Test
    void listIsNewestFirstWithUnreadCounts() throws Exception {
        assertEquals(List.of("Trần Thị Bích", "Lê Cẩm Ly", "Phạm Quốc Dũng", "Nguyễn Thị Hoa",
                "Kevin Trần", "Nguyễn Văn Hùng"), names());
        assertEquals(2, row("Lê Cẩm Ly").unreadCount());
        assertEquals(0, row("Trần Thị Bích").unreadCount());
        assertEquals("Bạn gửi giúp mình tài liệu đồ án với", row("Lê Cẩm Ly").privatePreviewText());
        assertTrue(row("Trần Thị Bích").peerIsFriend());
        assertNotNull(row("Trần Thị Bích").peerOnline());
        assertFalse(row("Nguyễn Thị Hoa").peerIsFriend());
        assertNull(row("Nguyễn Thị Hoa").peerOnline(), "peerOnline is null for a stranger (D21)");
    }

    @Test
    void everyConversationPageIsLoaded() throws Exception {
        List<Long> asked = new ArrayList<>();
        ((MockServerConnection) AppSession.connection()).handle("GET_CONVERSATIONS", payload -> {
            long page = ((PageRequest) payload).page();
            asked.add(page);
            List<Conversation> items = page < 3 ? List.of(conversation(page * 10), conversation(page * 10 + 1))
                    : List.of(conversation(30));
            return new ConversationPage(items, page, 2, 5);
        });

        assertEquals(5, get(ChatApi.conversations()).size());
        assertEquals(List.of(1L, 2L, 3L), asked);
    }

    private static Conversation conversation(long id) {
        return new Conversation(id, ChatApi.PRIVATE, new PublicUser(id, "u" + id, "Người " + id), Instant.EPOCH,
                null, null, null, 0, false, null, false, false);
    }

    @Test
    void openingFindsTheExistingChatOrCreatesOne() throws Exception {
        Opened bich = get(ChatApi.open(userId("Trần Thị Bích")));
        assertFalse(bich.created());
        assertEquals(row("Trần Thị Bích").conversationId(), bich.conversation().conversationId());

        long minh = get(FriendApi.friends()).stream().filter(f -> f.username().equals("minh_vo"))
                .map(Friend::userId).findFirst().orElseThrow();
        Opened created = get(ChatApi.open(minh));
        assertTrue(created.created());
        assertTrue(get(ChatApi.history(created.conversation().conversationId(), null)).items().isEmpty());
        assertTrue(names().contains("Võ Minh"));
    }

    @Test
    void historyComesInPagesOf50NewestFirst() throws Exception {
        long id = row("Trần Thị Bích").conversationId();

        History first = get(ChatApi.history(id, null));
        assertEquals(50, first.items().size());
        assertEquals("Mình đẩy code lên nhánh feature/socket-client rồi.", first.items().get(0).text());
        assertEquals(first.items().get(49).messageId(), first.nextBeforeMessageId());

        History second = get(ChatApi.history(id, first.nextBeforeMessageId()));
        assertEquals(10, second.items().size());
        assertEquals("Tin nhắn cũ số 1", second.items().get(9).text());
        assertNull(second.nextBeforeMessageId());
    }

    @Test
    void historyAfterAMarkIsOldestFirst() throws Exception {
        long id = row("Trần Thị Bích").conversationId();
        History newest = get(ChatApi.history(id, null));
        long tenth = newest.items().get(9).messageId();

        History after = get(ChatApi.historyAfter(id, tenth));
        assertEquals(9, after.items().size());
        assertTrue(after.items().get(0).messageId() < after.items().get(8).messageId());
        assertEquals(newest.items().get(0), after.items().get(8));
        assertNull(after.nextAfterMessageId());

        long oldest = get(ChatApi.history(id, newest.nextBeforeMessageId())).items().get(9).messageId();
        History firstPage = get(ChatApi.historyAfter(id, oldest));
        assertEquals(50, firstPage.items().size());
        assertEquals(firstPage.items().get(49).messageId(), firstPage.nextAfterMessageId());
        assertEquals("VALIDATION", failure(AppSession.connection().send("LOAD_HISTORY",
                new HistoryRequest(id, tenth, oldest, ChatApi.PAGE_SIZE), History.class)).code());
    }

    @Test
    void sendingStoresTheMessageAndMovesTheChatUp() throws Exception {
        long id = row("Phạm Quốc Dũng").conversationId();

        ChatMessage sent = get(ChatApi.send(id, "Mình gửi rồi nhé"));

        assertEquals("Mình gửi rồi nhé", sent.text());
        assertEquals("an_nguyen", sent.sender().username());
        assertEquals("Phạm Quốc Dũng", names().get(0));
        assertEquals(sent, get(ChatApi.history(id, null)).items().get(0));
        assertEquals("VALIDATION", failure(ChatApi.send(id, "   ")).code());
        assertEquals("VALIDATION", failure(ChatApi.send(id, "a".repeat(2001))).code());
    }

    @Test
    void blockInEitherDirectionStopsMessagesButKeepsHistory() throws Exception {
        Conversation kevin = row("Kevin Trần");
        assertTrue(kevin.blockedByMe());
        assertFalse(kevin.peerIsFriend());
        assertNull(kevin.peerOnline());
        assertEquals("BLOCKED", failure(ChatApi.send(kevin.conversationId(), "Chào")).code());

        Conversation hung = row("Nguyễn Văn Hùng");
        assertFalse(hung.blockedByMe(), "the blocked side is not told who blocked whom");
        assertEquals("BLOCKED", failure(ChatApi.send(hung.conversationId(), "Chào")).code());
        assertEquals(2, get(ChatApi.history(hung.conversationId(), null)).items().size());

        get(FriendApi.unblock(kevin.peer().userId()));
        assertFalse(row("Kevin Trần").blockedByMe());
        assertEquals("Chào", get(ChatApi.send(kevin.conversationId(), "Chào")).text());

        long bich = userId("Trần Thị Bích");
        get(FriendApi.block(bich));
        assertEquals("BLOCKED", failure(ChatApi.send(row("Trần Thị Bích").conversationId(), "Chào")).code());
    }

    @Test
    void aNewChatWithABlockedPersonIsRefused() throws Exception {
        long minh = get(FriendApi.friends()).stream().filter(f -> f.username().equals("minh_vo"))
                .map(Friend::userId).findFirst().orElseThrow();
        get(FriendApi.block(minh));
        assertEquals("BLOCKED", failure(ChatApi.open(minh)).code());

        // An existing chat still opens, to read the history.
        get(FriendApi.block(userId("Nguyễn Thị Hoa")));
        assertTrue(get(ChatApi.open(userId("Nguyễn Thị Hoa"))).conversation().blockedByMe());
        assertEquals("NOT_FOUND", failure(ChatApi.open(999)).code());
    }

    @Test
    void markReadClearsTheUnreadCount() throws Exception {
        Conversation ly = row("Lê Cẩm Ly");

        assertEquals(0, get(ChatApi.markRead(ly.conversationId(), ly.lastMessageId())).unreadCount());
        assertEquals(0, row("Lê Cẩm Ly").unreadCount());
        assertEquals("NOT_FOUND", failure(ChatApi.markRead(ly.conversationId(), 1)).code());
    }

    @Test
    void anIncomingMessageIsPushedAndCountedUnread() throws Exception {
        MockServerConnection mock = (MockServerConnection) AppSession.connection();
        CompletableFuture<Object> pushed = new CompletableFuture<>();
        mock.onPush("MESSAGE_NEW", pushed::complete);

        get(mock.send("MOCK_RECEIVE", new MockChat.Receive(userId("Phạm Quốc Dũng"), "Bạn ơi"), Void.class));

        ChatMessage message = ((MessageNew) get(pushed)).message();
        assertEquals("Bạn ơi", message.text());
        assertEquals("dung_pham", message.sender().username());
        assertEquals("Phạm Quốc Dũng", names().get(0));
        assertEquals(1, row("Phạm Quốc Dũng").unreadCount());
    }
}
