package com.chatapp.user.api;

import com.chatapp.common.protocol.dto.ChatDto.RewriteStyle;
import com.chatapp.common.protocol.dto.SpamDto.Reason;
import com.chatapp.user.AppSession;
import com.chatapp.user.net.ServerConnection;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Shared S04/S05 history, sends and read receipts, plus private search, AI and spam reports. */
public final class ChatApi {

    public static final String PRIVATE = "PRIVATE";
    public static final String GROUP = "GROUP";
    /** Messages per {@code LOAD_HISTORY} page (Q01), and conversations per {@code GET_CONVERSATIONS} page. */
    public static final int PAGE_SIZE = 50;
    /** A message without an answer after this long is unconfirmed: maybe saved, maybe not (protocol.md). */
    public static final long SEND_TIMEOUT_SECONDS = 10;

    public record PublicUser(long userId, String username, String fullName) {
    }

    public record Conversation(long conversationId, String conversationType, PublicUser peer, Instant createdAt,
                               Long lastMessageId, Instant lastMessageAt, String privatePreviewText, long unreadCount,
                               boolean peerIsFriend, Boolean peerOnline, boolean blockedByMe, boolean canReportSpam,
                               String groupName, Instant closedAt, String myGroupRole, Integer memberCount,
                               String epochStatus, Boolean canSend, Long epochId, Long myPeriodId) {
        public Conversation(long id, String type, PublicUser peer, Instant createdAt, Long lastId, Instant lastAt,
                            String preview, long unread, boolean friend, Boolean online, boolean blocked, boolean report) {
            this(id, type, peer, createdAt, lastId, lastAt, preview, unread, friend, online, blocked, report,
                    null, null, null, null, null, null, null, null);
        }

        public boolean group() {
            return GROUP.equals(conversationType);
        }
    }

    public record ChatMessage(long messageId, long conversationId, String conversationType, PublicUser sender,
                              Instant sentAt, String text, byte[] ciphertext, Integer payloadVersion, Long epochId,
                              Long senderDeviceId, Long senderPeriodId) {
        public ChatMessage(long id, long conversation, String type, PublicUser sender, Instant time, String text) {
            this(id, conversation, type, sender, time, text, null, null, null, null, null);
        }
    }

    public record PageRequest(long page, int pageSize) {
    }

    public record ConversationPage(List<Conversation> items, long page, int pageSize, long totalItems) {
    }

    public record OpenRequest(long peerUserId) {
    }

    public record Opened(Conversation conversation, boolean created) {
    }

    /** At most one mark: none = the newest messages, {@code before} = older ones, {@code after} = newer ones. */
    public record HistoryRequest(long conversationId, Long beforeMessageId, Long afterMessageId, int limit) {
    }

    /**
     * Newest first, except after {@code afterMessageId}: oldest first. A {@code next…} mark is {@code null} when there
     * is nothing more in that direction.
     */
    public record History(List<ChatMessage> items, Long nextBeforeMessageId, Long nextAfterMessageId,
                          long unreadCount) {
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

    public record HideRequest(long conversationId, List<Long> messageIds) {
    }

    public record ClearRequest(long conversationId) {
    }

    /** {@code clearedThroughMessageId} is {@code null} when the chat had no message yet. */
    public record Cleared(Instant clearedAt, Long clearedThroughMessageId) {
    }

    /** No {@code conversationId} = every 1-1 chat I can read (D26: group messages are encrypted). */
    public record SearchRequest(String q, Long conversationId, Long beforeMessageId, int limit) {
    }

    public record SearchMatch(ChatMessage message, PublicUser peer) {
    }

    /** Newest first; {@code totalMatches} counts every match, not just this page. */
    public record SearchResult(List<SearchMatch> items, Long nextBeforeMessageId, long totalMatches) {
    }

    public record AroundRequest(long conversationId, long messageId, int limit) {
    }

    /** The mark and the messages around it, oldest first. */
    public record Around(long anchorMessageId, List<ChatMessage> items) {
    }

    public record SuggestRequest(long conversationId) {
    }

    public record Suggestions(List<String> suggestions) {
    }

    public record RewriteRequest(long conversationId, String draft, RewriteStyle style) {
    }

    public record Rewrite(String text) {
    }

    /** {@code reasons} come from {@link Reason}; the server joins their labels with "; " (D37). */
    public record ReportRequest(long conversationId, List<Reason> reasons, boolean blockUser) {
    }

    private ChatApi() {
    }

    /** Every page of the list. */
    public static CompletableFuture<List<Conversation>> conversations() {
        return conversations(1, new ArrayList<>());
    }

    private static CompletableFuture<List<Conversation>> conversations(long page, List<Conversation> items) {
        return AppSession.connection()
                .send("GET_CONVERSATIONS", new PageRequest(page, PAGE_SIZE), ConversationPage.class)
                .thenCompose(p -> {
                    items.addAll(p.items());
                    if (p.items().isEmpty() || items.size() >= p.totalItems()) {
                        return CompletableFuture.completedFuture(List.copyOf(items));
                    }
                    return conversations(page + 1, items);
                });
    }

    /** Gets the 1-1 conversation with this person, creating it if needed; fails with {@code BLOCKED} (BR-06). */
    public static CompletableFuture<Opened> open(long peerUserId) {
        return AppSession.connection().send("OPEN_CONVERSATION", new OpenRequest(peerUserId), Opened.class);
    }

    /** The newest messages ({@code beforeMessageId == null}) or the ones just older than the mark. */
    public static CompletableFuture<History> history(long conversationId, Long beforeMessageId) {
        return AppSession.connection().send("LOAD_HISTORY",
                new HistoryRequest(conversationId, beforeMessageId, null, PAGE_SIZE), History.class);
    }

    /** The messages just newer than the mark, oldest first: used to read what was missed. */
    public static CompletableFuture<History> historyAfter(long conversationId, long afterMessageId) {
        return AppSession.connection().send("LOAD_HISTORY",
                new HistoryRequest(conversationId, null, afterMessageId, PAGE_SIZE), History.class);
    }

    /**
     * Sends a 1-1 message; the result is the message as the server saved it. Fails with {@code ServerException} when
     * the server refused it (not saved), otherwise (time-out, lost connection) the outcome is unknown.
     */
    public static CompletableFuture<ChatMessage> send(long conversationId, String text) {
        return AppSession.connection()
                .send("SEND_MESSAGE", new SendRequest(conversationId, PRIVATE, text), Sent.class)
                .orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .thenApply(Sent::message);
    }

    public static CompletableFuture<ReadState> markRead(long conversationId, long messageId) {
        return AppSession.connection().send("MARK_READ", new MarkRead(conversationId, messageId), ReadState.class);
    }

    /** UC-18: hides these messages for me only; the other person still sees them. */
    public static CompletableFuture<Void> hide(long conversationId, List<Long> messageIds) {
        return AppSession.connection().send("HIDE_MESSAGES", new HideRequest(conversationId, messageIds), Void.class);
    }

    /**
     * UC-17: hides every message saved so far, for me only. Never resent on a lost answer: it could hide messages
     * that arrived since (protocol.md).
     */
    public static CompletableFuture<Cleared> clear(long conversationId) {
        return AppSession.connection().send("CLEAR_HISTORY", new ClearRequest(conversationId), Cleared.class);
    }

    /** UC-19, UC-20: the newest {@link #PAGE_SIZE} matches; {@code conversationId == null} searches every 1-1 chat. */
    public static CompletableFuture<SearchResult> search(String q, Long conversationId) {
        return AppSession.connection().send("SEARCH_MESSAGES", new SearchRequest(q, conversationId, null, PAGE_SIZE),
                SearchResult.class);
    }

    /** Up to {@code limit} messages around this one, oldest first; jumping to a search result. */
    public static CompletableFuture<Around> around(long conversationId, long messageId, int limit) {
        return AppSession.connection().send("LOAD_AROUND", new AroundRequest(conversationId, messageId, limit),
                Around.class);
    }

    /** UC-21: up to three replies from the last 10 messages; {@code UNAVAILABLE} when the AI service fails. */
    public static CompletableFuture<List<String>> suggest(long conversationId) {
        return AppSession.connection()
                .send("LLM_SUGGEST", new SuggestRequest(conversationId), Suggestions.class)
                .thenApply(Suggestions::suggestions);
    }

    /** UC-21: the draft rewritten in {@code style}; {@code UNAVAILABLE} when the AI service fails. */
    public static CompletableFuture<String> rewrite(long conversationId, String draft, RewriteStyle style) {
        return AppSession.connection()
                .send("LLM_REWRITE", new RewriteRequest(conversationId, draft, style), Rewrite.class)
                .thenApply(Rewrite::text);
    }

    /**
     * UC-14: reports the other person of this 1-1 chat, blocking them too when asked. Errors: {@code VALIDATION}
     * when they never wrote to me, {@code CONFLICT} when my earlier report on them is still pending.
     */
    public static CompletableFuture<Void> reportSpam(long conversationId, List<Reason> reasons, boolean blockUser) {
        return AppSession.connection()
                .send("REPORT_SPAM", new ReportRequest(conversationId, reasons, blockUser), Void.class);
    }

    public record EncryptedSend(long conversationId, String conversationType, byte[] ciphertext, int payloadVersion,
                                long epochId, long senderDeviceId, long senderPeriodId) {
    }

    public static CompletableFuture<ChatMessage> sendGroup(ServerConnection socket, EncryptedSend payload) {
        return socket.send("SEND_MESSAGE", payload, Sent.class)
                .orTimeout(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS).thenApply(Sent::message);
    }
}
