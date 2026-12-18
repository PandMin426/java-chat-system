package com.chatapp.user.net;

import com.chatapp.user.api.FriendApi.BlockedPage;
import com.chatapp.user.api.FriendApi.BlockedUser;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendPage;
import com.chatapp.user.api.FriendApi.FriendRequest;
import com.chatapp.user.api.FriendApi.PageRequest;
import com.chatapp.user.api.FriendApi.PublicUser;
import com.chatapp.user.api.FriendApi.Relation;
import com.chatapp.user.api.FriendApi.RequestPage;
import com.chatapp.user.api.FriendApi.RequestResult;
import com.chatapp.user.api.FriendApi.RequestsQuery;
import com.chatapp.user.api.FriendApi.Respond;
import com.chatapp.user.api.FriendApi.Search;
import com.chatapp.user.api.FriendApi.SearchPage;
import com.chatapp.user.api.FriendApi.SearchResult;
import com.chatapp.user.api.FriendApi.SendRequest;
import com.chatapp.user.api.FriendApi.UserRef;
import com.chatapp.user.sample.SampleData;
import com.chatapp.user.sample.SampleData.Person;
import com.chatapp.user.sample.SampleData.SearchUser;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Mock answers for the friend commands, seen from {@code an_nguyen} whoever is logged in. People come from
 * {@code SampleData}. Search must hide me, the locked {@code cuong_le} and {@code hung_nguyen}, who has blocked me.
 * Answers have the shapes of {@code protocol.md}: pages, request ids, {@code blockedByMe}. Changes live only while
 * the app runs.
 */
public final class MockFriends {

    /** A person known to the mock; {@code MockChat} reads them too. */
    record User(long id, String username, String fullName, boolean online) {
    }

    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    // Handlers all run on the mock's single thread, so plain collections are enough.
    private final Map<Long, User> users = new LinkedHashMap<>();
    private final Map<String, Long> ids = new LinkedHashMap<>();
    private final Set<Long> friends = new LinkedHashSet<>();
    private final Map<Long, Instant> incoming = new LinkedHashMap<>();
    private final Map<Long, Instant> sent = new LinkedHashMap<>();
    /** One pending request per pair, either way: other person's id → request id. */
    private final Map<Long, Long> requestIds = new HashMap<>();
    private final Map<Long, Instant> blocked = new LinkedHashMap<>();
    private final Set<Long> hidden = new HashSet<>();
    private final Instant now = Instant.now();
    private final long me;
    private final long blockedMe;
    private long lastRequestId = 200;

    private MockFriends() {
        for (Person p : SampleData.FRIENDS) {
            friends.add(add(users, ids, p.username(), p.name(), p.online()));
        }
        for (Person p : SampleData.FRIEND_REQUESTS) {
            long id = add(users, ids, p.username(), p.name(), false);
            incoming.put(id, now.minus(Duration.ofHours(5L * incoming.size())));
            requestIds.put(id, ++lastRequestId);
        }
        for (Person p : SampleData.BLOCKED) {
            blocked.put(add(users, ids, p.username(), p.name(), false), now);
        }
        for (SearchUser u : SampleData.SEARCH_USERS) {
            long id = add(users, ids, u.username(), u.name(), false);
            switch (u.relation()) {
                case SENT -> {
                    sent.put(id, now.minus(Duration.ofDays(1)));
                    requestIds.put(id, ++lastRequestId);
                }
                case INCOMING -> {
                    incoming.put(id, now.minus(Duration.ofDays(1)));
                    requestIds.put(id, ++lastRequestId);
                }
                case FRIEND -> friends.add(id);
                case NONE -> { }
            }
        }
        me = add(users, ids, "an_nguyen", "Nguyễn Văn An", true);
        hidden.add(me);
        hidden.add(add(users, ids, "cuong_le", "Lê Văn Cường", false));
        blockedMe = add(users, ids, "hung_nguyen", "Nguyễn Văn Hùng", false);
        hidden.add(blockedMe);
    }

    /** Registers the friend commands; the returned state is shared with {@code MockChat}. */
    public static MockFriends install(MockServerConnection mock) {
        MockFriends state = new MockFriends();
        state.register(mock);
        return state;
    }

    private void register(MockServerConnection mock) {
        mock.handle("GET_FRIENDS", payload -> {
            PageRequest page = (PageRequest) payload;
            List<Friend> all = friends.stream()
                    .map(users::get)
                    .map(u -> new Friend(u.id(), u.username(), u.fullName(), u.online(), now))
                    .toList();
            return new FriendPage(slice(all, page.page(), page.pageSize()), page.page(), page.pageSize(), all.size());
        });
        mock.handle("GET_FRIEND_REQUESTS", payload -> {
            RequestsQuery query = (RequestsQuery) payload;
            boolean mine = "OUTGOING".equals(query.direction());
            List<FriendRequest> all = (mine ? sent : incoming).entrySet().stream()
                    .sorted(Map.Entry.<Long, Instant>comparingByValue().reversed())
                    .map(e -> {
                        PublicUser other = person(users.get(e.getKey()));
                        PublicUser self = person(users.get(me));
                        return new FriendRequest(requestIds.get(e.getKey()), mine ? self : other, mine ? other : self,
                                "PENDING", e.getValue(), null);
                    })
                    .toList();
            return new RequestPage(slice(all, query.page(), query.pageSize()), query.page(), query.pageSize(),
                    all.size());
        });
        mock.handle("GET_BLOCKED", payload -> {
            PageRequest page = (PageRequest) payload;
            List<BlockedUser> all = blocked.entrySet().stream()
                    .map(e -> {
                        User u = users.get(e.getKey());
                        return new BlockedUser(u.id(), u.username(), u.fullName(), e.getValue());
                    })
                    .toList();
            return new BlockedPage(slice(all, page.page(), page.pageSize()), page.page(), page.pageSize(),
                    all.size());
        });
        mock.handle("SEARCH_USERS", payload -> {
            Search search = (Search) payload;
            String query = search.q().trim();
            if (query.length() < 2) {
                throw new ServerException("VALIDATION", "Nhập ít nhất 2 ký tự để tìm.", "q");
            }
            // Username ignores case (BR-01); full name ignores case but keeps accents (S07 hint).
            List<SearchResult> all = users.values().stream()
                    .filter(u -> !hidden.contains(u.id()))
                    .filter(u -> u.username().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                            || u.fullName().toLowerCase(VI).contains(query.toLowerCase(VI)))
                    .map(u -> {
                        Relation relation = relation(u.id(), friends, incoming, sent);
                        boolean pending = relation == Relation.SENT || relation == Relation.INCOMING;
                        return new SearchResult(u.id(), u.username(), u.fullName(), relation,
                                pending ? requestIds.get(u.id()) : null, blocked.containsKey(u.id()),
                                !blocked.containsKey(u.id()));
                    })
                    .toList();
            return new SearchPage(slice(all, search.page(), search.pageSize()), search.page(), search.pageSize(),
                    all.size());
        });
        mock.handle("FRIEND_REQUEST_SEND", payload -> {
            long id = known(users, hidden, ((SendRequest) payload).recipientUserId());
            if (blocked.containsKey(id)) {
                throw new ServerException("BLOCKED", "Không thể gửi lời mời kết bạn.");
            }
            PublicUser self = person(users.get(me));
            if (incoming.containsKey(id)) {
                // A pending request the other way is accepted at once (protocol.md).
                Instant requestedAt = incoming.remove(id);
                friends.add(id);
                return new RequestResult(new FriendRequest(requestIds.remove(id), person(users.get(id)), self,
                        "ACCEPTED", requestedAt, Instant.now()));
            }
            if (relation(id, friends, incoming, sent) != Relation.NONE) {
                throw new ServerException("CONFLICT", "Đã có lời mời hoặc đã là bạn bè.");
            }
            Instant requestedAt = Instant.now();
            sent.put(id, requestedAt);
            requestIds.put(id, ++lastRequestId);
            return new RequestResult(new FriendRequest(lastRequestId, self, person(users.get(id)), "PENDING",
                    requestedAt, null));
        });
        mock.handle("FRIEND_REQUEST_RESPOND", payload -> {
            Respond respond = (Respond) payload;
            Long id = requestIds.entrySet().stream()
                    .filter(e -> e.getValue() == respond.requestId())
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElseThrow(() -> new ServerException("NOT_FOUND", "Không tìm thấy lời mời."));
            Map<Long, Instant> pending = "CANCEL".equals(respond.action()) ? sent : incoming;
            if (!pending.containsKey(id)) {
                throw new ServerException("NOT_FOUND", "Không tìm thấy lời mời.");
            }
            pending.remove(id);
            requestIds.remove(id);
            if ("ACCEPT".equals(respond.action())) {
                friends.add(id);
            }
            // The server answers {request}; FriendApi does not read it.
            return null;
        });
        mock.handle("FRIEND_REMOVE", payload -> require(friends.remove(((UserRef) payload).userId())));
        mock.handle("BLOCK_USER", payload -> {
            block(known(users, hidden, ((UserRef) payload).userId()));
            return null;
        });
        mock.handle("UNBLOCK_USER", payload -> require(blocked.remove(((UserRef) payload).userId()) != null));
    }

    // Access for MockChat; like the handlers, call these only on the mock's thread.

    /** BR-06: blocking also ends the friendship and every pending request between the two. */
    void block(long id) {
        friends.remove(id);
        incoming.remove(id);
        sent.remove(id);
        requestIds.remove(id);
        blocked.putIfAbsent(id, Instant.now());
    }

    User user(long id) {
        return users.get(id);
    }

    long idOf(String username) {
        return ids.get(username);
    }

    /** Someone who may be found and messaged: not me, not locked, not someone who blocked me. */
    boolean findable(long id) {
        return users.containsKey(id) && !hidden.contains(id);
    }

    boolean blockedByMe(long id) {
        return blocked.containsKey(id);
    }

    boolean friend(long id) {
        return friends.contains(id);
    }

    boolean blockedMe(long id) {
        return id == blockedMe;
    }

    private static long add(Map<Long, User> users, Map<String, Long> ids, String username, String fullName,
                            boolean online) {
        return ids.computeIfAbsent(username, k -> {
            long id = 100L + users.size();
            users.put(id, new User(id, username, fullName, online));
            return id;
        });
    }

    private static PublicUser person(User u) {
        return new PublicUser(u.id(), u.username(), u.fullName());
    }

    /** Items of page {@code page} (from 1) of {@code size}. */
    private static <T> List<T> slice(List<T> all, long page, int size) {
        int from = (int) Math.min(all.size(), (page - 1) * size);
        return all.subList(from, Math.min(all.size(), from + size));
    }

    private static Relation relation(long id, Set<Long> friends, Map<Long, Instant> incoming,
                                     Map<Long, Instant> sent) {
        if (friends.contains(id)) {
            return Relation.FRIEND;
        }
        if (incoming.containsKey(id)) {
            return Relation.INCOMING;
        }
        return sent.containsKey(id) ? Relation.SENT : Relation.NONE;
    }

    private static long known(Map<Long, User> users, Set<Long> hidden, long id) {
        if (!users.containsKey(id) || hidden.contains(id)) {
            throw new ServerException("NOT_FOUND", "Không tìm thấy người dùng.");
        }
        return id;
    }

    private static Object require(boolean found) {
        if (!found) {
            throw new ServerException("NOT_FOUND", "Không có gì để thay đổi.");
        }
        return null;
    }
}
