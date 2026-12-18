package com.chatapp.server.service;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.ErrorInfo;
import com.chatapp.common.protocol.dto.SpamDto;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.ChatRepository;
import com.chatapp.server.repository.SpamRepository;
import com.chatapp.server.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SpamService {
    private final SpamRepository spam;
    private final ChatRepository chat;
    private final UserRepository users;
    private final FriendService friends;
    private final SessionRegistry sessions;

    public SpamService(SpamRepository spam, ChatRepository chat, UserRepository users, FriendService friends,
                       SessionRegistry sessions) {
        this.spam = spam;
        this.chat = chat;
        this.users = users;
        this.friends = friends;
        this.sessions = sessions;
    }

    /** Files the report and, when asked, blocks the peer in the same transaction. */
    @Transactional
    public Filed report(ClientSession session, long actor, long conversation, Set<SpamDto.Reason> reasons,
                        boolean blockUser) {
        long peer = chat.findPeer(actor, conversation).orElseThrow(SpamService::notFound);
        // Same lock order as BLOCK_USER and SEND_MESSAGE: lower user ID first.
        UserAccount first = users.lockById(Math.min(actor, peer)).orElse(null);
        UserAccount second = users.lockById(Math.max(actor, peer)).orElse(null);
        UserAccount caller = actor < peer ? first : second;
        UserAccount reported = actor < peer ? second : first;
        if (sessions.currentSession(actor) != session || caller == null || caller.deletedAt() != null
                || !"ACTIVE".equals(caller.accountStatus())) {
            throw new Rejected(ErrorCode.UNAUTHENTICATED, "Phiên đăng nhập không còn hiệu lực.", null);
        }
        if (reported == null || reported.deletedAt() != null) {
            throw notFound();
        }
        if (!spam.hasPrivateMessageFrom(conversation, peer)) {
            throw new Rejected(ErrorCode.VALIDATION, "Chỉ báo cáo được người đã nhắn tin cho bạn.", "conversationId");
        }

        String reason = reasons.isEmpty() ? null
                : reasons.stream().map(SpamDto.Reason::label).collect(Collectors.joining("; "));
        long reportId = spam.insertPending(actor, peer, reason).orElseThrow(() -> new Rejected(
                ErrorCode.CONFLICT, "Bạn đã báo cáo người này, báo cáo đang chờ xử lý.", null));
        List<FriendService.Notice> notices = blockUser ? friends.block(session, peer).notices() : List.of();
        return new Filed(new SpamDto.ReportResult(spam.find(reportId)), notices);
    }

    private static Rejected notFound() {
        return new Rejected(ErrorCode.NOT_FOUND, "Không tìm thấy dữ liệu trong phạm vi truy cập.", null);
    }

    public record Filed(SpamDto.ReportResult result, List<FriendService.Notice> notices) {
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
