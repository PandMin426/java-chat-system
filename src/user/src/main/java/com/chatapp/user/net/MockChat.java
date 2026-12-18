package com.chatapp.user.net;

import com.chatapp.common.protocol.dto.ChatDto.RewriteStyle;
import com.chatapp.user.api.ChatApi;
import com.chatapp.user.api.ChatApi.Around;
import com.chatapp.user.api.ChatApi.AroundRequest;
import com.chatapp.user.api.ChatApi.ChatMessage;
import com.chatapp.user.api.ChatApi.ClearRequest;
import com.chatapp.user.api.ChatApi.Cleared;
import com.chatapp.user.api.ChatApi.Conversation;
import com.chatapp.user.api.ChatApi.ConversationPage;
import com.chatapp.user.api.ChatApi.HideRequest;
import com.chatapp.user.api.ChatApi.HistoryRequest;
import com.chatapp.user.api.ChatApi.History;
import com.chatapp.user.api.ChatApi.MarkRead;
import com.chatapp.user.api.ChatApi.MessageNew;
import com.chatapp.user.api.ChatApi.OpenRequest;
import com.chatapp.user.api.ChatApi.Opened;
import com.chatapp.user.api.ChatApi.PageRequest;
import com.chatapp.user.api.ChatApi.PublicUser;
import com.chatapp.user.api.ChatApi.ReadState;
import com.chatapp.user.api.ChatApi.ReportRequest;
import com.chatapp.user.api.ChatApi.Rewrite;
import com.chatapp.user.api.ChatApi.RewriteRequest;
import com.chatapp.user.api.ChatApi.SearchMatch;
import com.chatapp.user.api.ChatApi.SearchRequest;
import com.chatapp.user.api.ChatApi.SearchResult;
import com.chatapp.user.api.ChatApi.SendRequest;
import com.chatapp.user.api.ChatApi.Sent;
import com.chatapp.user.api.ChatApi.SuggestRequest;
import com.chatapp.user.api.ChatApi.Suggestions;
import com.chatapp.user.api.ChatRules;
import com.chatapp.user.sample.SampleData;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mock answers for the 1-1 chat commands, seen from {@code an_nguyen}. Conversations follow the V1 sample list;
 * people and blocks come from {@link MockFriends}, so blocking in S06 also blocks the chat (BR-06).
 * {@code MOCK_RECEIVE} exists only here: it plays the other person sending me a message, then pushes
 * {@code MESSAGE_NEW}, which the real server does when someone else sends. The AI commands answer canned texts
 * instead of calling an LLM. Changes live only while the app runs.
 */
public final class MockChat {

    /** Payload of the mock-only {@code MOCK_RECEIVE} command. */
    public record Receive(long peerUserId, String text) {
    }

    /** A 1-1 conversation; the server sends no GROUP conversation before M8, so neither does the mock. */
    private static final class Conv {
        final long id;
        final long peer;
        final Instant createdAt;
        final List<ChatMessage> messages = new ArrayList<>();
        /** My own view: hidden messages (UC-18) and everything up to the clear mark (UC-17) are gone. */
        final Set<Long> hidden = new HashSet<>();
        long clearedThrough;
        long lastRead;

        Conv(long id, long peer, Instant createdAt) {
            this.id = id;
            this.peer = peer;
            this.createdAt = createdAt;
        }
    }

    // Handlers all run on the mock's single thread, so plain collections are enough.
    private final Map<Long, Conv> conversations = new LinkedHashMap<>();
    /** People I reported whose report is still PENDING (one per person, UC-14). */
    private final Set<Long> reported = new HashSet<>();
    private final MockFriends people;
    private final PublicUser me;
    private long nextMessageId = 500;

    private MockChat(MockFriends people) {
        this.people = people;
        this.me = publicUser(people.idOf("an_nguyen"));
        Instant now = Instant.now();

        Conv bich = privateChat("bich_tran", now.minus(Duration.ofDays(30)));
        Instant old = now.minus(Duration.ofDays(2)).minus(Duration.ofMinutes(10L * 54));
        for (int i = 1; i <= 54; i++) {
            add(bich, i % 2 == 0, "Tin nhắn cũ số " + i, old.plus(Duration.ofMinutes(10L * i)));
        }
        add(bich, false, "Chào An, phần màn hình đăng nhập xong chưa?", now.minus(Duration.ofMinutes(300)));
        add(bich, true, "Xong rồi, mình đang chỉnh lại giao diện phần đăng ký.", now.minus(Duration.ofMinutes(298)));
        add(bich, false, "Ok, nhớ thêm thông báo lỗi khi trùng tên đăng nhập nhé.", now.minus(Duration.ofMinutes(297)));
        add(bich, true, "Đã thêm. Màn hình quên mật khẩu cũng có rồi.", now.minus(Duration.ofMinutes(292)));
        add(bich, false, "Tối nay mình ghép giao diện với socket server được không?", now.minus(Duration.ofMinutes(8)));
        add(bich, false, "Mình đẩy code lên nhánh feature/socket-client rồi.", now.minus(Duration.ofMinutes(5)));
        readAll(bich);

        Conv ly = privateChat("camly_le", now.minus(Duration.ofDays(10)));
        add(ly, true, "Mai nhóm mình họp nhé.", now.minus(Duration.ofHours(4)));
        readAll(ly);
        add(ly, false, "Chào An, mình là Ly nè.", now.minus(Duration.ofHours(3)).minus(Duration.ofMinutes(5)));
        add(ly, false, "Bạn gửi giúp mình tài liệu đồ án với", now.minus(Duration.ofHours(3)));

        Conv dung = privateChat("dung_pham", now.minus(Duration.ofDays(20)));
        add(dung, false, "Báo cáo phần CSDL xong chưa bạn?", now.minus(Duration.ofDays(1)).minus(Duration.ofMinutes(30)));
        add(dung, true, "Mai gửi bạn bản báo cáo nhé", now.minus(Duration.ofDays(1)));
        readAll(dung);

        Conv hoa = privateChat("hoa_nguyen", now.minus(Duration.ofDays(3)));
        add(hoa, false, "Chào bạn, cho mình hỏi lịch nộp đồ án Java với", now.minus(Duration.ofDays(3)));

        Conv kevin = privateChat("kevin_tran", now.minus(Duration.ofDays(4)));
        add(kevin, false, "Nhận code hộ đồ án giá rẻ, inbox ngay", now.minus(Duration.ofDays(4)));
        readAll(kevin);

        // Hùng blocked me after this chat: the history stays, but neither side can send (BR-06).
        Conv hung = privateChat("hung_nguyen", now.minus(Duration.ofDays(6)));
        add(hung, true, "Hùng ơi, mai bạn có lên lớp không?", now.minus(Duration.ofDays(5)).minus(Duration.ofMinutes(20)));
        add(hung, false, "Có nha", now.minus(Duration.ofDays(5)));
        readAll(hung);
    }

    public static void install(MockServerConnection mock, MockFriends people) {
        new MockChat(people).register(mock);
    }

    private void register(MockServerConnection mock) {
        mock.handle("GET_CONVERSATIONS", payload -> {
            PageRequest page = (PageRequest) payload;
            List<Conversation> items = conversations.values().stream()
                    .sorted(Comparator.comparing(this::lastAt).thenComparing(c -> c.id).reversed())
                    .map(this::view)
                    .toList();
            int from = (int) Math.min(items.size(), (page.page() - 1) * page.pageSize());
            return new ConversationPage(items.subList(from, Math.min(items.size(), from + page.pageSize())),
                    page.page(), page.pageSize(), items.size());
        });
        mock.handle("OPEN_CONVERSATION", payload -> {
            long peer = ((OpenRequest) payload).peerUserId();
            Conv existing = privateWith(peer);
            if (existing != null) {
                return new Opened(view(existing), false);
            }
            if (!people.findable(peer)) {
                throw new ServerException("NOT_FOUND", "Không tìm thấy người dùng.");
            }
            if (blocked(peer)) {
                throw new ServerException("BLOCKED", "Không thể nhắn tin với người này.");
            }
            return new Opened(view(newPrivate(peer, Instant.now())), true);
        });
        mock.handle("LOAD_HISTORY", payload -> {
            HistoryRequest request = (HistoryRequest) payload;
            if (request.beforeMessageId() != null && request.afterMessageId() != null) {
                throw new ServerException("VALIDATION", "Chỉ dùng một mốc tải lịch sử.");
            }
            Conv c = conversation(request.conversationId());
            int limit = Math.min(Math.max(request.limit(), 1), ChatApi.PAGE_SIZE);
            if (request.afterMessageId() != null) {
                // Newer than the mark, oldest first.
                List<ChatMessage> newer = visible(c).stream()
                        .filter(m -> m.messageId() > request.afterMessageId())
                        .sorted(Comparator.comparingLong(ChatMessage::messageId))
                        .toList();
                List<ChatMessage> page = newer.subList(0, Math.min(limit, newer.size()));
                Long nextAfter = newer.size() > page.size() ? page.get(page.size() - 1).messageId() : null;
                return new History(page, page.isEmpty() ? null : page.get(0).messageId(), nextAfter, unread(c));
            }
            List<ChatMessage> older = visible(c).stream()
                    .filter(m -> request.beforeMessageId() == null || m.messageId() < request.beforeMessageId())
                    .sorted(Comparator.comparingLong(ChatMessage::messageId).reversed())
                    .toList();
            List<ChatMessage> page = older.subList(0, Math.min(limit, older.size()));
            Long next = older.size() > page.size() ? page.get(page.size() - 1).messageId() : null;
            Long nextAfter = request.beforeMessageId() != null && !page.isEmpty() ? page.get(0).messageId() : null;
            return new History(page, next, nextAfter, unread(c));
        });
        mock.handle("SEND_MESSAGE", payload -> {
            SendRequest request = (SendRequest) payload;
            Conv c = conversation(request.conversationId());
            if (ChatRules.textError(request.text()) != null) {
                throw new ServerException("VALIDATION", "Nội dung tin nhắn không hợp lệ.", "text");
            }
            if (blocked(c.peer)) {
                throw new ServerException("BLOCKED", "Không thể gửi tin nhắn tới người này.");
            }
            ChatMessage message = add(c, true, request.text(), Instant.now());
            c.lastRead = message.messageId();
            return new Sent(message);
        });
        mock.handle("MARK_READ", payload -> {
            MarkRead request = (MarkRead) payload;
            Conv c = conversation(request.conversationId());
            if (c.messages.stream().noneMatch(m -> m.messageId() == request.messageId())) {
                throw new ServerException("NOT_FOUND", "Không tìm thấy tin có thể đánh dấu đã đọc.");
            }
            c.lastRead = Math.max(c.lastRead, request.messageId());
            return new ReadState(c.lastRead, unread(c));
        });
        mock.handle("HIDE_MESSAGES", payload -> {
            HideRequest request = (HideRequest) payload;
            Conv c = conversation(request.conversationId());
            if (request.messageIds().isEmpty() || Set.copyOf(request.messageIds()).size() != request.messageIds().size()) {
                throw new ServerException("VALIDATION", "Cần chọn ít nhất một tin nhắn, không trùng.", "messageIds");
            }
            // Hiding again is fine; one message from elsewhere and nothing is hidden.
            if (!request.messageIds().stream().allMatch(id -> c.messages.stream().anyMatch(m -> m.messageId() == id))) {
                throw new ServerException("NOT_FOUND", "Không tìm thấy tin nhắn.");
            }
            c.hidden.addAll(request.messageIds());
            return null;
        });
        mock.handle("CLEAR_HISTORY", payload -> {
            Conv c = conversation(((ClearRequest) payload).conversationId());
            if (c.messages.isEmpty()) {
                return new Cleared(Instant.now(), null);
            }
            c.clearedThrough = c.messages.get(c.messages.size() - 1).messageId();
            return new Cleared(Instant.now(), c.clearedThrough);
        });
        mock.handle("SEARCH_MESSAGES", payload -> {
            SearchRequest request = (SearchRequest) payload;
            if (request.q() == null || request.q().isBlank()) {
                throw new ServerException("VALIDATION", "Từ khóa tìm kiếm không hợp lệ.", "q");
            }
            List<Conv> scope = request.conversationId() == null
                    ? List.copyOf(conversations.values()) : List.of(conversation(request.conversationId()));
            List<SearchMatch> matches = scope.stream()
                    .flatMap(c -> visible(c).stream().map(m -> new SearchMatch(m, publicUser(c.peer))))
                    .filter(m -> ChatRules.hitParts(m.message().text(), request.q(), 0)[1] != null)
                    .filter(m -> request.beforeMessageId() == null
                            || m.message().messageId() < request.beforeMessageId())
                    .sorted(Comparator.comparingLong((SearchMatch m) -> m.message().messageId()).reversed())
                    .toList();
            int limit = Math.min(Math.max(request.limit(), 1), ChatApi.PAGE_SIZE);
            List<SearchMatch> page = matches.subList(0, Math.min(limit, matches.size()));
            Long next = matches.size() > page.size() ? page.get(page.size() - 1).message().messageId() : null;
            return new SearchResult(page, next, matches.size());
        });
        mock.handle("LOAD_AROUND", payload -> {
            AroundRequest request = (AroundRequest) payload;
            List<ChatMessage> items = visible(conversation(request.conversationId()));
            int at = -1;
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).messageId() == request.messageId()) {
                    at = i;
                }
            }
            if (at < 0) {
                throw new ServerException("NOT_FOUND", "Không tìm thấy tin nhắn.");
            }
            // The mark is one of the limit; the odd one out goes to the newer side; a short edge gives fewer.
            int limit = Math.min(Math.max(request.limit(), 1), ChatApi.PAGE_SIZE);
            int older = (limit - 1) / 2;
            int from = Math.max(0, at - older);
            int to = Math.min(items.size(), at + 1 + (limit - 1 - older));
            return new Around(request.messageId(), List.copyOf(items.subList(from, to)));
        });
        mock.handle("MOCK_RECEIVE", payload -> {
            Receive receive = (Receive) payload;
            if (blocked(receive.peerUserId())) {
                throw new ServerException("BLOCKED", "Không thể gửi tin nhắn tới người này.");
            }
            Conv c = privateWith(receive.peerUserId());
            if (c == null) {
                c = newPrivate(receive.peerUserId(), Instant.now());
            }
            mock.push("MESSAGE_NEW", new MessageNew(add(c, false, receive.text(), Instant.now())));
            return null;
        });
        mock.handle("LLM_SUGGEST", payload -> {
            conversation(((SuggestRequest) payload).conversationId());
            return new Suggestions(SampleData.AI_SUGGESTIONS);
        });
        mock.handle("LLM_REWRITE", payload -> {
            RewriteRequest request = (RewriteRequest) payload;
            conversation(request.conversationId());
            if (ChatRules.textError(request.draft()) != null) {
                throw new ServerException("VALIDATION", "Bản nháp cần từ 1 đến 2000 ký tự hợp lệ và có nội dung.",
                        "draft");
            }
            return new Rewrite(rewrite(request.draft().strip(), request.style()));
        });
        mock.handle("REPORT_SPAM", payload -> {
            ReportRequest request = (ReportRequest) payload;
            Conv c = conversation(request.conversationId());
            if (c.messages.stream().noneMatch(m -> m.sender().userId() == c.peer)) {
                throw new ServerException("VALIDATION", "Chỉ báo cáo được người đã nhắn tin cho bạn.",
                        "conversationId");
            }
            if (!reported.add(c.peer)) {
                throw new ServerException("CONFLICT", "Bạn đã báo cáo người này, báo cáo đang chờ xử lý.");
            }
            if (request.blockUser()) {
                people.block(c.peer);
            }
            return null;
        });
    }

    /** A visible stand-in for the LLM: each style changes the draft in its own simple way. */
    private static String rewrite(String draft, RewriteStyle style) {
        return switch (style) {
            case SPELLING -> Character.toUpperCase(draft.charAt(0)) + draft.substring(1)
                    + (draft.matches(".*[.!?]$") ? "" : ".");
            case POLITE -> "Bạn ơi, " + draft + " Cảm ơn bạn nhiều!";
            case SHORTER -> draft.split("(?<=[.!?])\\s+")[0];
        };
    }

    private Conversation view(Conv c) {
        List<ChatMessage> shown = visible(c);
        ChatMessage last = shown.isEmpty() ? null : shown.get(shown.size() - 1);
        boolean blockedByMe = people.blockedByMe(c.peer);
        boolean peerWrote = c.messages.stream().anyMatch(m -> m.sender().userId() == c.peer);
        boolean friend = people.friend(c.peer);
        return new Conversation(c.id, ChatApi.PRIVATE, publicUser(c.peer), c.createdAt,
                last == null ? null : last.messageId(), last == null ? null : last.sentAt(),
                last == null ? null : last.text(), unread(c), friend, friend ? people.user(c.peer).online() : null,
                blockedByMe, peerWrote);
    }

    /** The messages I still see, oldest first. */
    private static List<ChatMessage> visible(Conv c) {
        return c.messages.stream()
                .filter(m -> m.messageId() > c.clearedThrough && !c.hidden.contains(m.messageId()))
                .toList();
    }

    private Instant lastAt(Conv c) {
        return c.messages.isEmpty() ? c.createdAt : c.messages.get(c.messages.size() - 1).sentAt();
    }

    private long unread(Conv c) {
        return c.messages.stream().filter(m -> m.messageId() > c.lastRead && m.sender().userId() == c.peer).count();
    }

    /** BR-06: a block in either direction stops 1-1 messages both ways. */
    private boolean blocked(long peer) {
        return people.blockedByMe(peer) || people.blockedMe(peer);
    }

    private Conv conversation(long id) {
        Conv c = conversations.get(id);
        if (c == null) {
            throw new ServerException("NOT_FOUND", "Không tìm thấy cuộc trò chuyện.");
        }
        return c;
    }

    private Conv privateWith(long peer) {
        return conversations.values().stream().filter(c -> c.peer == peer).findFirst().orElse(null);
    }

    private Conv privateChat(String username, Instant createdAt) {
        return newPrivate(people.idOf(username), createdAt);
    }

    private Conv newPrivate(long peer, Instant createdAt) {
        Conv c = new Conv(300L + conversations.size(), peer, createdAt);
        conversations.put(c.id, c);
        return c;
    }

    private ChatMessage add(Conv c, boolean mine, String text, Instant sentAt) {
        PublicUser sender = mine ? me : publicUser(c.peer);
        ChatMessage message = new ChatMessage(nextMessageId++, c.id, ChatApi.PRIVATE, sender, sentAt, text);
        c.messages.add(message);
        return message;
    }

    private static void readAll(Conv c) {
        c.lastRead = c.messages.get(c.messages.size() - 1).messageId();
    }

    private PublicUser publicUser(long id) {
        MockFriends.User u = people.user(id);
        return new PublicUser(u.id(), u.username(), u.fullName());
    }
}
