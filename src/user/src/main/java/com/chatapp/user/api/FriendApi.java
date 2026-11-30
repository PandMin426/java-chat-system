package com.chatapp.user.api;

import com.chatapp.user.AppSession;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Friend commands for S06, S07 and D05 (UC-07..13). Screens call only this class.
 * The records below stand in for Minh's {@code FriendDto} until it exists in {@code common}; when it does,
 * only this class and {@code MockFriends} change. Requests are named by the other person's id: a pair has at most
 * one pending request. {@code FRIEND_REQUEST_CANCEL} is not in protocol round 1 yet (asked Minh to add it).
 */
public final class FriendApi {

    /** My relation to a search result. {@code BLOCKED} = I blocked them, so no request and no 1-1 chat (BR-06). */
    public enum Relation { NONE, SENT, INCOMING, FRIEND, BLOCKED }

    public record Friend(long userId, String username, String fullName, boolean online) {
    }

    public record FriendRequest(long userId, String username, String fullName, Instant sentAt) {
    }

    public record BlockedUser(long userId, String username, String fullName) {
    }

    public record SearchResult(long userId, String username, String fullName, Relation relation) {
    }

    public record UserRef(long userId) {
    }

    public record Respond(long userId, boolean accept) {
    }

    public record Search(String query) {
    }

    /** Payload of the {@code FRIEND_STATUS} push. */
    public record FriendStatus(long userId, boolean online) {
    }

    private FriendApi() {
    }

    public static CompletableFuture<List<Friend>> friends() {
        return AppSession.connection().send("GET_FRIENDS", null, Friend[].class).thenApply(List::of);
    }

    public static CompletableFuture<List<FriendRequest>> requests() {
        return AppSession.connection().send("GET_FRIEND_REQUESTS", null, FriendRequest[].class).thenApply(List::of);
    }

    public static CompletableFuture<List<BlockedUser>> blocked() {
        return AppSession.connection().send("GET_BLOCKED", null, BlockedUser[].class).thenApply(List::of);
    }

    public static CompletableFuture<List<SearchResult>> search(String query) {
        return AppSession.connection().send("SEARCH_USERS", new Search(query), SearchResult[].class)
                .thenApply(List::of);
    }

    public static CompletableFuture<Void> sendRequest(long userId) {
        return send("FRIEND_REQUEST_SEND", new UserRef(userId));
    }

    public static CompletableFuture<Void> cancelRequest(long userId) {
        return send("FRIEND_REQUEST_CANCEL", new UserRef(userId));
    }

    public static CompletableFuture<Void> respond(long userId, boolean accept) {
        return send("FRIEND_REQUEST_RESPOND", new Respond(userId, accept));
    }

    public static CompletableFuture<Void> unfriend(long userId) {
        return send("FRIEND_REMOVE", new UserRef(userId));
    }

    public static CompletableFuture<Void> block(long userId) {
        return send("BLOCK_USER", new UserRef(userId));
    }

    public static CompletableFuture<Void> unblock(long userId) {
        return send("UNBLOCK_USER", new UserRef(userId));
    }

    private static CompletableFuture<Void> send(String type, Object payload) {
        return AppSession.connection().send(type, payload, Void.class);
    }
}
