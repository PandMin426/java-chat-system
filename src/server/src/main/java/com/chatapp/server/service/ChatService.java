package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.ErrorInfo;
import com.chatapp.common.protocol.dto.ChatDto.ConversationType;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.FriendDto;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.BlockRepository;
import com.chatapp.server.repository.ChatRepository;
import com.chatapp.server.repository.GroupKeyRepository;
import com.chatapp.server.repository.GroupRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class ChatService {
    private final ChatRepository chat;
    private final UserRepository users;
    private final BlockRepository blocks;
    private final SessionRegistry sessions;
    private final GroupRepository groups;
    private final GroupKeyRepository keys;

    public ChatService(ChatRepository chat, UserRepository users, BlockRepository blocks, SessionRegistry sessions,
                       GroupRepository groups, GroupKeyRepository keys) {
        this.groups = groups;
        this.keys = keys;
        this.chat = chat;
        this.users = users;
        this.blocks = blocks;
        this.sessions = sessions;
    }

    @Transactional
    public ChatDto.Opened open(ClientSession session, long actor, long peer) {
        if (actor == peer) {
            throw Rejected.validation("peerUserId", "Không thể mở hội thoại với chính mình.");
        }
        LockedPair pair = lockPair(session, actor, peer);
        long low = Math.min(actor, peer);
        long high = Math.max(actor, peer);
        Long existing = chat.findPair(low, high).orElse(null);
        if (existing != null) {
            return new ChatDto.Opened(summary(actor, existing), false);
        }

        if (!activeUser(pair.peer())) {
            throw notFound();
        }
        requireUnblocked(actor, peer);
        return new ChatDto.Opened(summary(actor, chat.createPair(actor, low, high)), true);
    }

    @Transactional
    public Sent send(ClientSession session, long actor, long conversation, String text) {
        long peer = requireConversation(actor, conversation);
        // Ordered pair locks also serialize message IDs and commits within this PRIVATE conversation.
        LockedPair pair = lockPair(session, actor, peer);
        requireUnblocked(actor, peer);
        if (!activeUser(pair.peer())) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Không thể gửi tin nhắn tới tài khoản này.", null);
        }
        long period = chat.openPeriod(actor, conversation, ConversationType.PRIVATE)
                .orElseThrow(ChatService::notFound);
        UserAccount account = pair.actor();
        FriendDto.PublicUser sender = new FriendDto.PublicUser(actor, account.username(), account.fullName());
        return new Sent(chat.insertMessage(conversation, period, sender, text), peer);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public FriendDto.Page<ChatDto.Conversation> list(ClientSession session, long actor, Long conversation, ConversationType type,
                                                   long page, int size) {
        String filter = type == null ? null : type.name();
        Long device = session.deviceId();
        if (conversation != null) {
            var rows = chat.conversations(actor, device, conversation, filter, 1, 0, sessions.onlineUserIds());
            if (rows.isEmpty()) {
                throw notFound();
            }
            return new FriendDto.Page<>(rows, 1, size, 1);
        }
        long total = chat.countConversations(actor, device, filter);
        if (total == 0 || page - 1 > (total - 1) / size) {
            return new FriendDto.Page<>(List.of(), page, size, total);
        }
        return new FriendDto.Page<>(chat.conversations(actor, device, null, filter, size, (page - 1) * size,
                sessions.onlineUserIds()), page, size, total);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChatDto.History history(ClientSession session, long actor, long conversation,
                                   Long before, Long after, int limit) {
        Long device = session.deviceId();
        list(session, actor, conversation, null, 1, 1);
        Long cursor = before == null ? after : before;
        if (cursor != null && !chat.isVisible(actor, device, conversation, cursor)) {
            throw notFound();
        }

        List<ChatDto.Message> items = chat.history(actor, device, conversation, before, after, limit);
        long unread = chat.unreadCount(actor, device, conversation);
        if (items.isEmpty()) {
            return new ChatDto.History(items, null, null, unread);
        }
        long first = items.getFirst().messageId();
        long last = items.getLast().messageId();
        long oldest = Math.min(first, last);
        long newest = Math.max(first, last);
        return new ChatDto.History(items,
                chat.hasMessagesBeyond(actor, device, conversation, oldest, false) ? oldest : null,
                chat.hasMessagesBeyond(actor, device, conversation, newest, true) ? newest : null,
                unread);
    }

    @Transactional
    public ChatDto.ReadState markRead(ClientSession session, long actor, long conversation, long message) {
        Long device = session.deviceId();
        long marker = chat.markRead(actor, device, conversation, message).orElseThrow(ChatService::notFound);
        return new ChatDto.ReadState(marker, chat.unreadCount(actor, device, conversation));
    }

    @Transactional
    public void hide(ClientSession session, long actor, long conversation, Set<Long> ids) {
        requireActiveSession(session, actor, users.lockById(actor).orElse(null));
        requireConversation(actor, conversation);
        if (!chat.hideMessages(actor, conversation, ids)) {
            throw notFound();
        }
    }

    @Transactional
    public ChatDto.ClearedHistory clear(ClientSession session, long actor, long conversation) {
        // Both private senders lock this user before allocating a message ID.
        requireActiveSession(session, actor, users.lockById(actor).orElse(null));
        requireConversation(actor, conversation);
        return chat.clearHistory(actor, conversation);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChatDto.SearchResult search(long actor, Long conversation, String query, Long before, int limit) {
        if (conversation != null) {
            requireConversation(actor, conversation);
        }

        ChatRepository.SearchCount count = chat.countSearchMatches(actor, conversation, query, before);
        if (before != null && !count.cursorFound()) {
            throw notFound();
        }
        if (count.total() == 0) {
            return new ChatDto.SearchResult(List.of(), null, 0);
        }

        List<ChatDto.SearchMatch> page = chat.search(actor, conversation, query, before, limit + 1);
        if (page.size() <= limit) {
            return new ChatDto.SearchResult(page, null, count.total());
        }
        List<ChatDto.SearchMatch> items = List.copyOf(page.subList(0, limit));
        return new ChatDto.SearchResult(items, items.getLast().message().messageId(), count.total());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChatDto.Around around(long actor, long conversation, long anchorId, int limit) {
        requireConversation(actor, conversation);
        ChatDto.Message anchor = chat.visibleMessage(actor, conversation, anchorId).orElseThrow(ChatService::notFound);
        int olderLimit = (limit - 1) / 2;
        int newerLimit = limit - 1 - olderLimit;
        List<ChatDto.Message> items = new ArrayList<>(limit);
        if (olderLimit > 0) {
            items.addAll(chat.history(actor, null, conversation, anchorId, null, olderLimit).reversed());
        }
        items.add(anchor);
        if (newerLimit > 0) {
            items.addAll(chat.history(actor, null, conversation, null, anchorId, newerLimit));
        }
        return new ChatDto.Around(anchorId, items);
    }

    /** Checks that the caller belongs to this PRIVATE conversation. */
    @Transactional(readOnly = true)
    public void requirePrivate(long actor, long conversation) {
        requireConversation(actor, conversation);
    }

    /** The newest messages the caller can still see, oldest first. */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<ChatDto.Message> recent(long actor, long conversation, int limit) {
        requireConversation(actor, conversation);
        return chat.history(actor, null, conversation, null, null, limit).reversed();
    }

    private ChatDto.Conversation summary(long actor, long conversation) {
        return chat.conversations(actor, null, conversation, "PRIVATE", 1, 0, sessions.onlineUserIds())
                .stream().findFirst().orElseThrow(ChatService::notFound);
    }

    private long requireConversation(long actor, long conversation) {
        return chat.findPeer(actor, conversation).orElseThrow(ChatService::notFound);
    }

    private LockedPair lockPair(ClientSession session, long actor, long peer) {
        long low = Math.min(actor, peer);
        UserAccount first = users.lockById(low).orElse(null);
        UserAccount second = users.lockById(Math.max(actor, peer)).orElse(null);
        UserAccount caller = actor == low ? first : second;
        requireActiveSession(session, actor, caller);
        return new LockedPair(caller, actor == low ? second : first);
    }

    private void requireActiveSession(ClientSession session, long actor, UserAccount caller) {
        if (sessions.currentSession(actor) != session || !activeUser(caller)) {
            throw new Rejected(ErrorCode.UNAUTHENTICATED, "Phiên đăng nhập không còn hiệu lực.", null);
        }
    }

    private void requireUnblocked(long actor, long peer) {
        if (blocks.existsBetween(actor, peer)) {
            throw new Rejected(ErrorCode.BLOCKED, "Không thể thực hiện thao tác với người dùng này.", null);
        }
    }

    private static boolean activeUser(UserAccount account) {
        return account != null && account.deletedAt() == null && "ACTIVE".equals(account.accountStatus())
                && "USER".equals(account.systemRole());
    }

    private static Rejected notFound() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy dữ liệu trong phạm vi truy cập.", null);
    }

    public record Sent(ChatDto.Message message, long recipientId) {
    }

    private record LockedPair(UserAccount actor, UserAccount peer) {
    }

    public static final class Rejected extends RuntimeException {
        private final ErrorInfo error;

        Rejected(ErrorCode code, String message, String field) {
            super(message);
            this.error = new ErrorInfo(code, message, field);
        }

        public static Rejected validation(String field, String message) {
            return new Rejected(ErrorCode.VALIDATION, message, field);
        }

        public ErrorInfo error() {
            return error;
        }
    }

    @Transactional
    public ChatDto.Message sendGroup(ClientSession session, long actor, long group, long epochId,
                                     long device, long period, byte[] ciphertext, int version) {
        UserAccount account = users.lockById(actor).orElse(null);
        if (!groups.lockOpen(group) || groups.role(group, actor) == null) {
            throw notFound();
        }
        requireActiveSession(session, actor, account);
        if (session.deviceId() == null || session.deviceId() != device) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Thiết bị gửi không hợp lệ.", "senderDeviceId");
        }
        var epoch = keys.epoch(group).orElseThrow(ChatService::notFound);
        if (epoch.id() != epochId || !"ACTIVE".equals(epoch.status())) {
            throw new Rejected(ErrorCode.CONFLICT, "Khóa nhóm đã thay đổi.", "epochId");
        }
        var grant = keys.grant(group, epochId, actor, device).orElseThrow(ChatService::notFound);
        if (grant.periodId() != period || grant.envelopeVersion() != version
                || chat.openPeriod(actor, group, ConversationType.GROUP).orElseThrow(ChatService::notFound) != period) {
            throw new Rejected(ErrorCode.FORBIDDEN, "Quyền gửi không hợp lệ.", "senderPeriodId");
        }
        var sender = new FriendDto.PublicUser(actor, account.username(), account.fullName());
        return chat.insertGroup(group, epochId, device, period, sender, ciphertext, version);
    }
}
