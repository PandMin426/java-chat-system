package com.chatapp.admin.model;

import java.time.LocalDateTime;

public record NewUserRow(String username, String fullName, String email, LocalDateTime created) {
}
