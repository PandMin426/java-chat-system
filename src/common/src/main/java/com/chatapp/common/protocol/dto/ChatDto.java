package com.chatapp.common.protocol.dto;

import java.time.Instant;
import java.util.List;

import com.chatapp.common.protocol.dto.FriendDto.PublicUser;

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
                               Boolean peerOnline, boolean blockedByMe, boolean canReportSpam) {
    }

    public record Opened(Conversation conversation, boolean created) {
    }

    public record Message(long messageId, long conversationId, ConversationType conversationType,
                          PublicUser sender, Instant sentAt, String text) {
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
