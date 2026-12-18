package com.chatapp.common.protocol.dto;

import java.time.Instant;

import com.chatapp.common.protocol.dto.FriendDto.PublicUser;

public final class SpamDto {
    private SpamDto() {
    }

    /** D37 reasons; the server stores the selected labels joined by "; ". */
    public enum Reason {
        ADVERTISING("Quảng cáo, bán hàng"),
        FRAUD("Lừa đảo, giả mạo"),
        HARASSMENT("Quấy rối, xúc phạm"),
        BULK_MESSAGES("Gửi tin nhắn hàng loạt"),
        OTHER("Khác");

        private final String label;

        Reason(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public enum Status {
        PENDING, RESOLVED, DISMISSED
    }

    public record Report(long reportId, PublicUser reporter, PublicUser reportedUser, String reason,
                         Status status, Instant reportedAt, Instant resolvedAt) {
    }

    public record ReportResult(Report report) {
    }
}
