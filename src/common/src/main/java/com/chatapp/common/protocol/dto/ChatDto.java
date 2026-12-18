package com.chatapp.common.protocol.dto;

import com.chatapp.common.protocol.dto.FriendDto.PublicUser;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

public final class ChatDto {
    private ChatDto() {
    }

    public enum ConversationType {
        PRIVATE, GROUP
    }

    public enum RewriteStyle {
        SPELLING, POLITE, SHORTER
    }

    public record Conversation(long conversationId, ConversationType conversationType, PublicUser peer,
                               Instant createdAt, Long lastMessageId, Instant lastMessageAt,
                               String privatePreviewText, long unreadCount, boolean peerIsFriend,
                               Boolean peerOnline, boolean blockedByMe, boolean canReportSpam,
                               @JsonInclude(JsonInclude.Include.NON_NULL) String groupName,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Instant closedAt,
                               @JsonInclude(JsonInclude.Include.NON_NULL) String myGroupRole,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Integer memberCount,
                               @JsonInclude(JsonInclude.Include.NON_NULL) String epochStatus,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Boolean canSend,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Long epochId,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Long myPeriodId) {
        public Conversation(long id, ConversationType type, PublicUser peer, Instant createdAt, Long lastId,
                            Instant lastAt, String preview, long unread, boolean friend, Boolean online,
                            boolean blocked, boolean report) {
            this(id, type, peer, createdAt, lastId, lastAt, preview, unread, friend, online, blocked, report,
                    null, null, null, null, null, null, null, null);
        }
    }

    public record Opened(Conversation conversation, boolean created) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Message(long messageId, long conversationId, ConversationType conversationType,
                          PublicUser sender, Instant sentAt, String text, byte[] ciphertext,
                          Integer payloadVersion, Long epochId, Long senderDeviceId, Long senderPeriodId) {
        public Message(long id, long conversation, ConversationType type, PublicUser sender, Instant at, String text) {
            this(id, conversation, type, sender, at, text, null, null, null, null, null);
        }
    }

    public record MessageResult(Message message) {
    }

    public record History(List<Message> items, Long nextBeforeMessageId, Long nextAfterMessageId,
                          long unreadCount) {
    }

    public record ClearedHistory(Instant clearedAt, Long clearedThroughMessageId) {
    }

    public record SearchMatch(Message message, PublicUser peer) {
    }

    public record SearchResult(List<SearchMatch> items, Long nextBeforeMessageId, long totalMatches) {
    }

    public record Around(long anchorMessageId, List<Message> items) {
    }

    public record ReadState(long lastReadMessageId, long unreadCount) {
    }

    public record Rewrite(String text) {
    }

    public record Suggestions(List<String> suggestions) {
    }
}
