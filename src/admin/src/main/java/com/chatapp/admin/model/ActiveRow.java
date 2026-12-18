package com.chatapp.admin.model;

import java.time.LocalDateTime;

public record ActiveRow(String username, String fullName, LocalDateTime created,
                        int appOpens, int peopleChatted, int groupsChatted) {
}
