package com.chatapp.user.api;

import com.chatapp.user.AppSession;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 1-1 chat commands for S04 (UC-15, UC-16). Screens call only this class.
 * The records stand in for Minh's {@code ChatDto}; names follow his draft {@code protocol.md} (PR #10, not merged).
 * When the official protocol lands, only this class and {@code MockChat} change.
 */
public final class ChatApi {

    public static final String PRIVATE = "PRIVATE";
    public static final String GROUP = "GROUP";
    /** Messages per {@code LOAD_HISTORY} page (Q01). */
    public static final int PAGE_SIZE = 50;

    public record PublicUser(long userId, String username, String fullName) {
    }

    /**
     * One row of the conversation list. PRIVATE rows have {@code peer} and {@code privatePreviewText};
     * GROUP rows have {@code groupName} and {@code memberCount} (group text is end-to-end encrypted).
     */
    public record Conversation(long conversationId, String conversationType, PublicUser peer, Instant createdAt,
                               Long lastMessageId, Instant lastMessageAt, String privatePreviewText, long unreadCount,
                               boolean canSend, boolean blockedByMe, boolean canReportSpam, String groupName,
                               Integer memberCount) {

        public boolean group() {
            return GROUP.equals(conversationType);
        }
    }

    public record ChatMessage(long messageId, long conversationId, String conversationType, PublicUser sender,
                              Instant sentAt, String text) {
    }

    public record PageRequest(int page, int pageSize) {
    }

    public record ConversationPage(List<Conversation> items, int page, int pageSize, long totalItems) {
    }

    public record OpenRequest(long peerUserId) {
    }

    public record Opened(Conversation conversation, boolean created) {
    }

    /** {@code beforeMessageId == null} = the newest messages. */
    public record HistoryRequest(long conversationId, Long beforeMessageId, int limit) {
    }

    /** Newest first; {@code nextBeforeMessageId == null} when there is nothing older. */
    public record History(List<ChatMessage> items, Long nextBeforeMessageId, long unreadCount) {
    }

    public record SendRequest(long conversationId, String conversationType, String text) {
    }

    public record Sent(ChatMessage message) {
    }

    public record MarkRead(long conversationId, long messageId) {
    }

    public record ReadState(long lastReadMessageId, long unreadCount) {
    }

    /** Payload of the {@code MESSAGE_NEW} push. */
    public record MessageNew(ChatMessage message) {
    }

    private ChatApi() {
    }

    public static CompletableFuture<List<Conversation>> conversations() {
        return AppSession.connection()
                .send("GET_CONVERSATIONS", new PageRequest(1, PAGE_SIZE), ConversationPage.class)
                .thenApply(ConversationPage::items);
    }

    /** Gets the 1-1 conversation with this person, creating it if needed; fails with {@code BLOCKED} (BR-06). */
    public static CompletableFuture<Opened> open(long peerUserId) {
        return AppSession.connection().send("OPEN_CONVERSATION", new OpenRequest(peerUserId), Opened.class);
    }

    public static CompletableFuture<History> history(long conversationId, Long beforeMessageId) {
        return AppSession.connection().send("LOAD_HISTORY",
                new HistoryRequest(conversationId, beforeMessageId, PAGE_SIZE), History.class);
    }

    /** Sends a 1-1 message; the result is the message as the server saved it. */
    public static CompletableFuture<ChatMessage> send(long conversationId, String text) {
        return AppSession.connection()
                .send("SEND_MESSAGE", new SendRequest(conversationId, PRIVATE, text), Sent.class)
                .thenApply(Sent::message);
    }

    public static CompletableFuture<ReadState> markRead(long conversationId, long messageId) {
        return AppSession.connection().send("MARK_READ", new MarkRead(conversationId, messageId), ReadState.class);
    }
}
