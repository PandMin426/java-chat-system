package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.ErrorInfo;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.dto.FriendDto;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.BlockRepository;
import com.chatapp.server.repository.FriendRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class FriendService {
    private static final Locale VIETNAMESE = Locale.forLanguageTag("vi-VN");
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

    private final UserRepository users;
    private final FriendRepository friends;
    private final BlockRepository blocks;
    private final SessionRegistry sessions;

    public FriendService(UserRepository users, FriendRepository friends, BlockRepository blocks,
                         SessionRegistry sessions) {
        this.users = users;
        this.friends = friends;
        this.blocks = blocks;
        this.sessions = sessions;
    }

    public long requireCaller(ClientSession session) {
        long actorId = currentUserId(session);
        requireActiveCaller(users.findById(actorId).orElse(null));
        return actorId;
    }

    public FriendDto.Page<FriendDto.Friend> listFriends(long actorId, FriendDto.PageFilter filter, boolean onlineOnly) {
        String query = normalize(filter.q(), true);
        Set<Long> onlineIds = sessions.onlineUserIds();
        Collator vietnameseNames = Collator.getInstance(VIETNAMESE);
        Comparator<FriendDto.Friend> order = Comparator.comparing(FriendDto.Friend::online).reversed()
                .thenComparing(FriendDto.Friend::fullName, vietnameseNames)
                .thenComparingLong(FriendDto.Friend::userId);
        List<FriendDto.Friend> matches = friends.findFriends(actorId).stream()
                .filter(row -> matches(query, row.user().fullName(), row.user().username(), true))
                .map(row -> new FriendDto.Friend(row.user().userId(), row.user().username(), row.user().fullName(),
                        row.active() && onlineIds.contains(row.user().userId()), row.friendsSince()))
                .filter(friend -> !onlineOnly || friend.online())
                .sorted(order)
                .toList();
        return page(matches, filter);
    }

    public FriendDto.Page<FriendDto.SearchResult> search(long actorId, FriendDto.PageFilter filter) {
        String query = normalize(filter.q(), false);
        List<FriendDto.SearchResult> matches = friends.searchCandidates(actorId).stream()
                .filter(person -> matches(query, person.fullName(), person.username(), false)).toList();
        return page(matches, filter);
    }

    public FriendDto.Page<FriendDto.Invitation> listRequests(long actorId, FriendDto.Direction direction,
                                                            FriendDto.PageFilter filter) {
        String query = normalize(filter.q(), true);
        List<FriendDto.Invitation> matches = friends.findPendingFor(actorId, direction).stream()
                .filter(invitation -> {
                    FriendDto.PublicUser peer = direction == FriendDto.Direction.INCOMING
                            ? invitation.sender() : invitation.recipient();
                    return matches(query, peer.fullName(), peer.username(), true);
                }).toList();
        return page(matches, filter);
    }

    public FriendDto.Page<FriendDto.BlockedUser> listBlocked(long actorId, FriendDto.PageFilter filter) {
        String query = normalize(filter.q(), true);
        List<FriendDto.BlockedUser> matches = blocks.findBlockedBy(actorId).stream()
                .filter(person -> matches(query, person.fullName(), person.username(), true)).toList();
        return page(matches, filter);
    }

    @Transactional
    public Mutation sendRequest(ClientSession session, long recipientId) {
        long actorId = currentUserId(session);
        UserAccount recipient = lockPair(session, actorId, recipientId, "recipientUserId");
        if (!isActive(recipient) || !"USER".equals(recipient.systemRole())) {
            throw missingUser();
        }
        if (blocks.existsBetween(actorId, recipientId)) {
            throw new Rejected(ErrorCode.BLOCKED, "Không thể gửi lời mời kết bạn tới người này.", null);
        }
        if (friends.areFriends(actorId, recipientId)) {
            throw conflict("Hai người đã là bạn bè.");
        }

        FriendDto.Invitation pending = friends.findPendingBetween(actorId, recipientId).orElse(null);
        if (pending == null) {
            FriendDto.Invitation created = findInvitation(friends.insertInvitation(actorId, recipientId));
            FriendDto.InvitationResult result = new FriendDto.InvitationResult(created);
            return new Mutation(result, List.of(new Notice(recipientId,
                    new Push(MessageType.FRIEND_REQUEST_NEW.name(), result))));
        }
        if (pending.sender().userId() == actorId) {
            throw conflict("Lời mời kết bạn đang chờ phản hồi.");
        }
        return resolve(pending, FriendDto.InvitationStatus.ACCEPTED);
    }

    @Transactional
    public Mutation respond(ClientSession session, long requestId, FriendDto.InvitationAction action) {
        long actorId = currentUserId(session);
        FriendDto.Invitation initial = findInvitation(requestId);
        boolean cancel = action == FriendDto.InvitationAction.CANCEL;
        long allowedActor = cancel ? initial.sender().userId() : initial.recipient().userId();
        if (allowedActor != actorId) {
            throw missingInvitation();
        }

        long peerId = cancel ? initial.recipient().userId() : initial.sender().userId();
        UserAccount peer = lockPair(session, actorId, peerId, "requestId");
        FriendDto.Invitation latest = findInvitation(requestId);
        FriendDto.InvitationStatus desired = switch (action) {
            case ACCEPT -> FriendDto.InvitationStatus.ACCEPTED;
            case REJECT -> FriendDto.InvitationStatus.REJECTED;
            case CANCEL -> FriendDto.InvitationStatus.CANCELLED;
        };
        if (latest.status() == desired) {
            return new Mutation(new FriendDto.InvitationResult(latest), List.of());
        }
        if (latest.status() != FriendDto.InvitationStatus.PENDING) {
            throw conflict("Lời mời không còn hiệu lực.");
        }
        if (action == FriendDto.InvitationAction.ACCEPT
                && (!isActive(peer) || blocks.existsBetween(actorId, peerId))) {
            throw conflict("Không thể chấp nhận lời mời này.");
        }
        return resolve(latest, desired);
    }

    @Transactional
    public Mutation removeFriend(ClientSession session, long peerId) {
        long actorId = currentUserId(session);
        if (lockPair(session, actorId, peerId, "userId") == null) {
            throw missingUser();
        }
        List<Notice> notices = friends.removeFriendship(actorId, peerId) ? bothSides(actorId, peerId) : List.of();
        return ack(notices);
    }

    @Transactional
    public Mutation block(ClientSession session, long peerId) {
        long actorId = currentUserId(session);
        if (lockPair(session, actorId, peerId, "userId") == null) {
            throw missingUser();
        }

        boolean added = blocks.add(actorId, peerId);
        boolean removedFriend = friends.removeFriendship(actorId, peerId);
        boolean cancelledRequest = friends.cancelPendingBetween(actorId, peerId);
        if (removedFriend || cancelledRequest) {
            return ack(bothSides(actorId, peerId));
        }
        return ack(added ? List.of(listChanged(actorId, peerId)) : List.of());
    }

    @Transactional
    public Mutation unblock(ClientSession session, long peerId) {
        long actorId = currentUserId(session);
        lockPair(session, actorId, peerId, "userId");
        return ack(blocks.remove(actorId, peerId) ? List.of(listChanged(actorId, peerId)) : List.of());
    }

    private UserAccount lockPair(ClientSession session, long actorId, long peerId, String field) {
        if (actorId == peerId) {
            throw new Rejected(ErrorCode.VALIDATION, "Không thể thực hiện thao tác với chính mình.", field);
        }
        long lower = Math.min(actorId, peerId);
        long higher = Math.max(actorId, peerId);
        UserAccount first = users.lockById(lower).orElse(null);
        UserAccount second = users.lockById(higher).orElse(null);
        currentUserId(session);
        requireActiveCaller(actorId == lower ? first : second);
        return actorId == lower ? second : first;
    }

    private long currentUserId(ClientSession session) {
        Long id = session.userId();
        if (id == null || sessions.currentSession(id) != session) {
            throw unauthenticated();
        }
        return id;
    }

    private static boolean isActive(UserAccount account) {
        return account != null && account.deletedAt() == null && "ACTIVE".equals(account.accountStatus());
    }

    private static void requireActiveCaller(UserAccount account) {
        if (!isActive(account)) {
            throw unauthenticated();
        }
        if (!"USER".equals(account.systemRole())) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Tài khoản không có quyền thực hiện thao tác.", null);
        }
    }

    private Mutation resolve(FriendDto.Invitation invitation, FriendDto.InvitationStatus status) {
        if (!friends.resolveInvitation(invitation.requestId(), status)) {
            throw conflict("Lời mời không còn hiệu lực.");
        }
        long senderId = invitation.sender().userId();
        long recipientId = invitation.recipient().userId();
        if (status == FriendDto.InvitationStatus.ACCEPTED) {
            friends.addFriendship(senderId, recipientId);
        }
        return new Mutation(new FriendDto.InvitationResult(findInvitation(invitation.requestId())),
                bothSides(senderId, recipientId));
    }

    private FriendDto.Invitation findInvitation(long requestId) {
        return friends.findInvitation(requestId).orElseThrow(FriendService::missingInvitation);
    }

    private static Mutation ack(List<Notice> notices) {
        return new Mutation(Map.of(), notices);
    }

    private static List<Notice> bothSides(long firstId, long secondId) {
        return List.of(listChanged(firstId, secondId), listChanged(secondId, firstId));
    }

    private static Notice listChanged(long recipientId, long peerId) {
        return new Notice(recipientId, new Push(MessageType.FRIEND_LIST_CHANGED.name(),
                new FriendDto.FriendListChanged(peerId)));
    }

    private static <T> FriendDto.Page<T> page(List<T> items, FriendDto.PageFilter filter) {
        long start = Math.min(filter.page() - 1, items.size()) * filter.pageSize();
        List<T> slice = start >= items.size()
                ? List.of()
                : items.subList((int) start, (int) Math.min(start + filter.pageSize(), items.size()));
        return new FriendDto.Page<>(slice, filter.page(), filter.pageSize(), items.size());
    }

    private static boolean matches(String query, String fullName, String username, boolean ignoreAccents) {
        return query.isEmpty() || normalize(fullName, ignoreAccents).contains(query)
                || normalize(username, ignoreAccents).contains(query);
    }

    private static String normalize(String value, boolean ignoreAccents) {
        if (value == null) {
            return "";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        if (!ignoreAccents) {
            return Normalizer.normalize(lower, Normalizer.Form.NFC);
        }
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return COMBINING_MARKS.matcher(decomposed).replaceAll("").replace('đ', 'd');
    }

    private static Rejected unauthenticated() {
        return new Rejected(ErrorCode.UNAUTHENTICATED, "Phiên đăng nhập không còn hiệu lực.", null);
    }

    private static Rejected missingUser() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy người dùng.", null);
    }

    private static Rejected missingInvitation() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy lời mời kết bạn.", null);
    }

    private static Rejected conflict(String message) {
        return new Rejected(ErrorCode.CONFLICT, message, null);
    }

    public record Mutation(Object payload, List<Notice> notices) {
    }

    public record Notice(long recipientId, Push push) {
    }

    public static final class Rejected extends RuntimeException {
        private final ErrorInfo error;

        public Rejected(ErrorCode code, String message, String field) {
            super(message);
            this.error = new ErrorInfo(code, message, field);
        }

        public ErrorInfo error() {
            return error;
        }
    }
}
