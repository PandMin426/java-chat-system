package com.chatapp.common.protocol.dto;

import java.time.Instant;
import java.util.List;

public final class FriendDto {
    private FriendDto() {
    }

    public enum Relation {
        NONE, SENT, INCOMING, FRIEND
    }

    public enum Direction {
        INCOMING, OUTGOING
    }

    public enum InvitationStatus {
        PENDING, ACCEPTED, REJECTED, CANCELLED
    }

    public enum InvitationAction {
        ACCEPT, REJECT, CANCEL
    }

    public record PageFilter(String q, long page, int pageSize) {
    }

    public record Page<T>(List<T> items, long page, int pageSize, long totalItems) {
    }

    public record PublicUser(long userId, String username, String fullName) {
    }

    public record Friend(long userId, String username, String fullName, boolean online, Instant friendsSince) {
    }

    public record SearchResult(long userId, String username, String fullName, Relation relation,
                               Long pendingRequestId, boolean blockedByMe, boolean canStartPrivateChat) {
    }

    public record Invitation(long requestId, PublicUser sender, PublicUser recipient, InvitationStatus status,
                            Instant requestedAt, Instant resolvedAt) {
    }

    public record InvitationResult(Invitation request) {
    }

    public record BlockedUser(long userId, String username, String fullName, Instant blockedAt) {
    }

    public record FriendStatus(long userId, boolean online) {
    }

    public record FriendListChanged(long peerUserId) {
    }
}
