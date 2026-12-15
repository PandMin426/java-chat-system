package com.chatapp.admin.model;

/** The signed-in AdminApp account; its names are copied into every audit row. */
public record AdminUser(long userId, String username, String fullName) {
}
