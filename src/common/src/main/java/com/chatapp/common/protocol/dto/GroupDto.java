package com.chatapp.common.protocol.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GroupDto {
    private GroupDto() {
    }

    public record Member(long userId, String username, String fullName, String groupRole, boolean online) {
    }

    public record Roster(ChatDto.Conversation group, List<Member> items) {
    }

    public record GroupResult(ChatDto.Conversation group) {
    }

    public record MemberResult(Member member) {
    }

    public record Device(long deviceId, UUID deviceUid, Instant authorizedAt, int keyFormatVersion) {
    }

    public record Recipient(long userId, long deviceId, long periodId, byte[] publicKey, int keyFormatVersion) {
    }

    public record MemberKeys(long epochId, Instant startsAt, List<Recipient> recipients) {
    }

    public record Grant(long deviceId, long periodId, byte[] wrappedKey, int envelopeVersion) {
    }

    public record Batch(long conversationId, long epochId, List<Grant> grants) {
    }

    public record Activation(long epochId, String status, Instant activatedAt) {
    }

    public record DeviceGrant(long epochId, long deviceId, long periodId, byte[] wrappedKey, int envelopeVersion) {
    }

    public record Rotation(long conversationId, long epochId, String status) {
    }
}
