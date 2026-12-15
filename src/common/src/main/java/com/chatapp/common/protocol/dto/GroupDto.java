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
}
