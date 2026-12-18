package com.chatapp.admin.model;

import java.time.LocalDateTime;

/** The second count includes only distinct people at exactly two hops. */
public record FriendStatRow(String username, String fullName, LocalDateTime created, int direct, int friendsOfFriends) {
}
