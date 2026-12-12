package com.chatapp.user.api;

import com.chatapp.user.AppSession;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;

/**
 * Friend commands for S06, S07 and D05 (UC-07..13). Screens call only this class.
 * The records below copy the shape of Minh's {@code FriendDto} (PR #16) until it is merged into {@code common};
 * then only this class and {@code MockFriends} change. Lists come in pages and every page is loaded.
 */
public final class FriendApi {

    /** Largest page the server accepts. */
    public static final int PAGE_SIZE = 50;

    /** My relation to a search result. Whether I blocked them is {@link SearchResult#blockedByMe()}. */
    public enum Relation { NONE, SENT, INCOMING, FRIEND }

    public record PublicUser(long userId, String username, String fullName) {
    }

    public record Friend(long userId, String username, String fullName, boolean online, Instant friendsSince) {
    }

    /** {@code status} is PENDING, ACCEPTED, REJECTED or CANCELLED. */
    public record FriendRequest(long requestId, PublicUser sender, PublicUser recipient, String status,
                                Instant requestedAt, Instant resolvedAt) {
    }

    public record BlockedUser(long userId, String username, String fullName, Instant blockedAt) {
    }

    /** {@code pendingRequestId} is set when {@code relation} is SENT or INCOMING. */
    public record SearchResult(long userId, String username, String fullName, Relation relation,
                               Long pendingRequestId, boolean blockedByMe, boolean canStartPrivateChat) {
    }

    /** One page of a list answer. */
    public interface Paged<T> {
        List<T> items();

        long totalItems();
    }

    public record FriendPage(List<Friend> items, long page, int pageSize, long totalItems) implements Paged<Friend> {
    }

    public record RequestPage(List<FriendRequest> items, long page, int pageSize, long totalItems)
            implements Paged<FriendRequest> {
    }

    public record BlockedPage(List<BlockedUser> items, long page, int pageSize, long totalItems)
            implements Paged<BlockedUser> {
    }

    public record SearchPage(List<SearchResult> items, long page, int pageSize, long totalItems)
            implements Paged<SearchResult> {
    }

    public record PageRequest(long page, int pageSize) {
    }

    public record RequestsQuery(String direction, long page, int pageSize) {
    }

    public record Search(String q, long page, int pageSize) {
    }

    public record SendRequest(long recipientUserId) {
    }

    /** {@code action} is ACCEPT, REJECT (recipient) or CANCEL (sender). */
    public record Respond(long requestId, String action) {
    }

    /** Answer of {@code FRIEND_REQUEST_SEND} and {@code FRIEND_REQUEST_RESPOND}. */
    public record RequestResult(FriendRequest request) {
    }

    public record UserRef(long userId) {
    }

    /** Payload of the {@code FRIEND_STATUS} push. */
    public record FriendStatus(long userId, boolean online) {
    }

    private FriendApi() {
    }

    public static CompletableFuture<List<Friend>> friends() {
        return all("GET_FRIENDS", page -> new PageRequest(page, PAGE_SIZE), FriendPage.class);
    }

    /** Requests sent to me that wait for my answer. */
    public static CompletableFuture<List<FriendRequest>> requests() {
        return all("GET_FRIEND_REQUESTS", page -> new RequestsQuery("INCOMING", page, PAGE_SIZE), RequestPage.class);
    }

    public static CompletableFuture<List<BlockedUser>> blocked() {
        return all("GET_BLOCKED", page -> new PageRequest(page, PAGE_SIZE), BlockedPage.class);
    }

    public static CompletableFuture<List<SearchResult>> search(String q) {
        return all("SEARCH_USERS", page -> new Search(q, page, PAGE_SIZE), SearchPage.class);
    }

    /** The saved request: PENDING, or ACCEPTED when that person had already invited me. */
    public static CompletableFuture<FriendRequest> sendRequest(long userId) {
        return AppSession.connection().send("FRIEND_REQUEST_SEND", new SendRequest(userId), RequestResult.class)
                .thenApply(RequestResult::request);
    }

    public static CompletableFuture<Void> cancelRequest(long requestId) {
        return send("FRIEND_REQUEST_RESPOND", new Respond(requestId, "CANCEL"));
    }

    public static CompletableFuture<Void> respond(long requestId, boolean accept) {
        return send("FRIEND_REQUEST_RESPOND", new Respond(requestId, accept ? "ACCEPT" : "REJECT"));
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

    /** Asks for page 1, 2, … until {@code totalItems} items arrived or a page comes back empty. */
    private static <T, P extends Paged<T>> CompletableFuture<List<T>> all(String type, IntFunction<Object> payload,
                                                                        Class<P> pageType) {
        return next(type, payload, pageType, 1, new ArrayList<>());
    }

    private static <T, P extends Paged<T>> CompletableFuture<List<T>> next(String type, IntFunction<Object> payload,
                                                                         Class<P> pageType, int page,
                                                                         List<T> items) {
        return AppSession.connection().send(type, payload.apply(page), pageType).thenCompose(p -> {
            items.addAll(p.items());
            if (p.items().isEmpty() || items.size() >= p.totalItems()) {
                return CompletableFuture.completedFuture(List.copyOf(items));
            }
            return next(type, payload, pageType, page + 1, items);
        });
    }
}
