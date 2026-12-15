package com.chatapp.user;

import com.chatapp.common.config.AppConfig;
import com.chatapp.user.api.FriendApi;
import com.chatapp.user.api.FriendApi.BlockedUser;
import com.chatapp.user.api.FriendApi.Friend;
import com.chatapp.user.api.FriendApi.FriendPage;
import com.chatapp.user.api.FriendApi.FriendRequest;
import com.chatapp.user.api.FriendApi.PageRequest;
import com.chatapp.user.api.FriendApi.Relation;
import com.chatapp.user.api.FriendApi.SearchResult;
import com.chatapp.user.net.MockServerConnection;
import com.chatapp.user.net.ServerException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** FriendApi against the mock server: UC-08..12 and BR-06. Every test starts from the sample data. */
class FriendApiTest {

    @BeforeEach
    void openSession() throws Exception {
        Path config = Files.createTempFile("chat", ".properties");
        Files.writeString(config, "chat.mock=true\n");
        System.setProperty("chat.config", config.toString());
        AppSession.open(AppConfig.load());
        System.clearProperty("chat.config");
        Files.delete(config);
    }

    @AfterEach
    void closeSession() {
        AppSession.close();
    }

    private static <T> T get(CompletableFuture<T> future) throws Exception {
        return future.get(2, TimeUnit.SECONDS);
    }

    private static ServerException failure(CompletableFuture<?> future) {
        ExecutionException e = assertThrows(ExecutionException.class, () -> get(future));
        return assertInstanceOf(ServerException.class, e.getCause());
    }

    private static List<String> friendNames() throws Exception {
        return get(FriendApi.friends()).stream().map(Friend::username).toList();
    }

    private static List<String> requestNames() throws Exception {
        return get(FriendApi.requests()).stream().map(r -> r.sender().username()).toList();
    }

    private static SearchResult found(String query, String username) throws Exception {
        return get(FriendApi.search(query)).stream()
                .filter(r -> r.username().equals(username))
                .findFirst()
                .orElseThrow(() -> new AssertionError(username + " not found for \"" + query + "\""));
    }

    private static long id(String username) throws Exception {
        return found(username, username).userId();
    }

    @Test
    void listsComeFromTheSampleData() throws Exception {
        List<Friend> friends = get(FriendApi.friends());

        assertEquals(7, friends.size());
        assertEquals(4, friends.stream().filter(Friend::online).count());
        assertEquals(List.of("phong_lam", "tram_mai", "bao_quach", "linh_ng"), requestNames());
        assertEquals(List.of("kevin_tran"), get(FriendApi.blocked()).stream().map(BlockedUser::username).toList());
    }

    @Test
    void searchHidesMeLockedAndPeopleWhoBlockedMe() throws Exception {
        List<SearchResult> results = get(FriendApi.search("nguyễn"));

        assertEquals(List.of("khang_nguyen", "hoa_nguyen", "tuan_nguyen", "linh_ng"),
                results.stream().map(SearchResult::username).toList());
        assertEquals(List.of(Relation.FRIEND, Relation.NONE, Relation.SENT, Relation.INCOMING),
                results.stream().map(SearchResult::relation).toList());
        assertEquals(List.of(), get(FriendApi.search("cuong")));
    }

    @Test
    void searchMatchesUsernameWithoutAccents() throws Exception {
        assertEquals(List.of("khang_nguyen", "hoa_nguyen", "tuan_nguyen"),
                get(FriendApi.search("NGUYEN")).stream().map(SearchResult::username).toList());
    }

    @Test
    void searchNeedsTwoCharacters() {
        assertEquals("VALIDATION", failure(FriendApi.search("n")).code());
    }

    @Test
    void acceptMakesFriendsAndRejectOnlyDropsTheRequest() throws Exception {
        get(FriendApi.respond(found("phong_lam", "phong_lam").pendingRequestId(), true));
        get(FriendApi.respond(found("tram_mai", "tram_mai").pendingRequestId(), false));

        assertEquals(List.of("bao_quach", "linh_ng"), requestNames());
        assertEquals(Relation.FRIEND, found("phong_lam", "phong_lam").relation());
        assertEquals(Relation.NONE, found("tram_mai", "tram_mai").relation());
    }

    @Test
    void sentRequestCanBeCancelled() throws Exception {
        long hoa = id("hoa_nguyen");

        FriendRequest request = get(FriendApi.sendRequest(hoa));
        assertEquals("PENDING", request.status());
        assertEquals(hoa, request.recipient().userId());
        SearchResult row = found("hoa_nguyen", "hoa_nguyen");
        assertEquals(Relation.SENT, row.relation());
        assertEquals(request.requestId(), row.pendingRequestId());
        assertEquals("CONFLICT", failure(FriendApi.sendRequest(hoa)).code());

        get(FriendApi.cancelRequest(request.requestId()));
        assertEquals(Relation.NONE, found("hoa_nguyen", "hoa_nguyen").relation());
        assertNull(found("hoa_nguyen", "hoa_nguyen").pendingRequestId());
        assertEquals("NOT_FOUND", failure(FriendApi.cancelRequest(request.requestId())).code());
    }

    @Test
    void sendingToSomeoneWhoInvitedMeAcceptsAtOnce() throws Exception {
        FriendRequest request = get(FriendApi.sendRequest(id("tram_mai")));

        assertEquals("ACCEPTED", request.status());
        assertEquals(Relation.FRIEND, found("tram_mai", "tram_mai").relation());
        assertEquals(List.of("phong_lam", "bao_quach", "linh_ng"), requestNames());
    }

    @Test
    void searchMarksPeopleIBlocked() throws Exception {
        SearchResult kevin = found("kevin", "kevin_tran");

        assertTrue(kevin.blockedByMe());
        assertFalse(kevin.canStartPrivateChat());
        assertEquals(Relation.NONE, kevin.relation());
        assertFalse(found("hoa", "hoa_nguyen").blockedByMe());
    }

    @Test
    void everyPageIsLoaded() throws Exception {
        List<Long> asked = new ArrayList<>();
        ((MockServerConnection) AppSession.connection()).handle("GET_FRIENDS", payload -> {
            PageRequest page = (PageRequest) payload;
            asked.add(page.page());
            List<Friend> items = page.page() < 3
                    ? List.of(friend(page.page() * 10), friend(page.page() * 10 + 1)) : List.of(friend(30));
            return new FriendPage(items, page.page(), 2, 5);
        });

        assertEquals(5, get(FriendApi.friends()).size());
        assertEquals(List.of(1L, 2L, 3L), asked);
    }

    private static Friend friend(long id) {
        return new Friend(id, "u" + id, "Người " + id, false, Instant.EPOCH);
    }

    @Test
    void unfriendRemovesBothWays() throws Exception {
        get(FriendApi.unfriend(id("bich_tran")));

        assertEquals(6, friendNames().size());
        assertEquals(Relation.NONE, found("bich_tran", "bich_tran").relation());
    }

    @Test
    void blockEndsFriendshipAndRequestsAndUnblockDoesNotRestoreThem() throws Exception {
        long bich = id("bich_tran");
        long phong = id("phong_lam");

        get(FriendApi.block(bich));
        get(FriendApi.block(phong));
        assertEquals(List.of("kevin_tran", "bich_tran", "phong_lam"),
                get(FriendApi.blocked()).stream().map(BlockedUser::username).toList());
        assertEquals(6, friendNames().size());
        assertEquals(3, requestNames().size());
        assertEquals("BLOCKED", failure(FriendApi.sendRequest(bich)).code());

        get(FriendApi.unblock(bich));
        assertEquals(Relation.NONE, found("bich_tran", "bich_tran").relation());
        assertEquals(6, friendNames().size());
    }
}
