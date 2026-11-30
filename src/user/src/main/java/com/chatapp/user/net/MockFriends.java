package com.chatapp.user.net;

import com.chatapp.user.api.FriendApi.BlockedUser;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendRequest;
import com.chatapp.user.api.FriendApi.Relation;
import com.chatapp.user.api.FriendApi.Respond;
import com.chatapp.user.api.FriendApi.Search;
import com.chatapp.user.api.FriendApi.SearchResult;
import com.chatapp.user.api.FriendApi.UserRef;
import com.chatapp.user.sample.SampleData;
import com.chatapp.user.sample.SampleData.Person;
import com.chatapp.user.sample.SampleData.SearchUser;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Mock answers for the friend commands, seen from {@code an_nguyen} whoever is logged in. People come from
 * {@code SampleData}. Search must hide me, the locked {@code cuong_le} and {@code hung_nguyen}, who has blocked me.
 * Changes live only while the app runs.
 */
public final class MockFriends {

    private record User(long id, String username, String fullName, boolean online) {
    }

    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    private MockFriends() {
    }

    public static void install(MockServerConnection mock) {
        // Handlers all run on the mock's single thread, so plain collections are enough.
        Map<Long, User> users = new LinkedHashMap<>();
        Map<String, Long> ids = new LinkedHashMap<>();
        Set<Long> friends = new LinkedHashSet<>();
        Map<Long, Instant> incoming = new LinkedHashMap<>();
        Set<Long> sent = new HashSet<>();
        Set<Long> blocked = new LinkedHashSet<>();
        Set<Long> hidden = new HashSet<>();

        for (Person p : SampleData.FRIENDS) {
            friends.add(add(users, ids, p.username(), p.name(), p.online()));
        }
        Instant now = Instant.now();
        for (Person p : SampleData.FRIEND_REQUESTS) {
            incoming.put(add(users, ids, p.username(), p.name(), false), now.minus(Duration.ofHours(5L * incoming.size())));
        }
        for (Person p : SampleData.BLOCKED) {
            blocked.add(add(users, ids, p.username(), p.name(), false));
        }
        for (SearchUser u : SampleData.SEARCH_USERS) {
            long id = add(users, ids, u.username(), u.name(), false);
            switch (u.relation()) {
                case SENT -> sent.add(id);
                case INCOMING -> incoming.put(id, now.minus(Duration.ofDays(1)));
                case FRIEND -> friends.add(id);
                case NONE -> { }
            }
        }
        hidden.add(add(users, ids, "an_nguyen", "Nguyễn Văn An", true));
        hidden.add(add(users, ids, "cuong_le", "Lê Văn Cường", false));
        hidden.add(add(users, ids, "hung_nguyen", "Nguyễn Văn Hùng", false));

        mock.handle("GET_FRIENDS", payload -> friends.stream()
                .map(users::get)
                .map(u -> new Friend(u.id(), u.username(), u.fullName(), u.online()))
                .toArray(Friend[]::new));
        mock.handle("GET_FRIEND_REQUESTS", payload -> incoming.entrySet().stream()
                .sorted(Map.Entry.<Long, Instant>comparingByValue().reversed())
                .map(e -> {
                    User u = users.get(e.getKey());
                    return new FriendRequest(u.id(), u.username(), u.fullName(), e.getValue());
                })
                .toArray(FriendRequest[]::new));
        mock.handle("GET_BLOCKED", payload -> blocked.stream()
                .map(users::get)
                .map(u -> new BlockedUser(u.id(), u.username(), u.fullName()))
                .toArray(BlockedUser[]::new));
        mock.handle("SEARCH_USERS", payload -> {
            String query = ((Search) payload).query().trim();
            if (query.length() < 2) {
                throw new ServerException("VALIDATION", "query");
            }
            // Username ignores case (BR-01); full name ignores case but keeps accents (S07 hint).
            return users.values().stream()
                    .filter(u -> !hidden.contains(u.id()))
                    .filter(u -> u.username().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                            || u.fullName().toLowerCase(VI).contains(query.toLowerCase(VI)))
                    .map(u -> new SearchResult(u.id(), u.username(), u.fullName(),
                            relation(u.id(), friends, incoming, sent, blocked)))
                    .toArray(SearchResult[]::new);
        });
        mock.handle("FRIEND_REQUEST_SEND", payload -> {
            long id = known(users, hidden, ((UserRef) payload).userId());
            if (blocked.contains(id)) {
                throw new ServerException("BLOCKED", "blocked");
            }
            if (relation(id, friends, incoming, sent, blocked) != Relation.NONE) {
                throw new ServerException("CONFLICT", "request or friendship exists");
            }
            sent.add(id);
            return null;
        });
        mock.handle("FRIEND_REQUEST_CANCEL", payload -> require(sent.remove(((UserRef) payload).userId())));
        mock.handle("FRIEND_REQUEST_RESPOND", payload -> {
            Respond respond = (Respond) payload;
            require(incoming.remove(respond.userId()) != null);
            if (respond.accept()) {
                friends.add(respond.userId());
            }
            return null;
        });
        mock.handle("FRIEND_REMOVE", payload -> require(friends.remove(((UserRef) payload).userId())));
        mock.handle("BLOCK_USER", payload -> {
            // BR-06: blocking also ends the friendship and every pending request between the two.
            long id = known(users, hidden, ((UserRef) payload).userId());
            friends.remove(id);
            incoming.remove(id);
            sent.remove(id);
            blocked.add(id);
            return null;
        });
        mock.handle("UNBLOCK_USER", payload -> require(blocked.remove(((UserRef) payload).userId())));
    }

    private static long add(Map<Long, User> users, Map<String, Long> ids, String username, String fullName,
                            boolean online) {
        return ids.computeIfAbsent(username, k -> {
            long id = 100L + users.size();
            users.put(id, new User(id, username, fullName, online));
            return id;
        });
    }

    private static Relation relation(long id, Set<Long> friends, Map<Long, Instant> incoming, Set<Long> sent,
                                     Set<Long> blocked) {
        if (blocked.contains(id)) {
            return Relation.BLOCKED;
        }
        if (friends.contains(id)) {
            return Relation.FRIEND;
        }
        if (incoming.containsKey(id)) {
            return Relation.INCOMING;
        }
        return sent.contains(id) ? Relation.SENT : Relation.NONE;
    }

    private static long known(Map<Long, User> users, Set<Long> hidden, long id) {
        if (!users.containsKey(id) || hidden.contains(id)) {
            throw new ServerException("NOT_FOUND", "user");
        }
        return id;
    }

    private static Object require(boolean found) {
        if (!found) {
            throw new ServerException("NOT_FOUND", "nothing to change");
        }
        return null;
    }
}
