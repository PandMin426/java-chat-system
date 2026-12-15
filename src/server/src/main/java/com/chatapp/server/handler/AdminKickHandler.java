package com.chatapp.server.handler;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import com.chatapp.server.model.UserAccount;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.CommandHandler;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.UserRepository;
import com.chatapp.server.service.ChatService.Rejected;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class AdminKickHandler implements CommandHandler {
    private final SessionRegistry sessions;
    private final UserRepository users;
    private final String token;

    public AdminKickHandler(SessionRegistry sessions, UserRepository users, @Value("${admin.token:}") String token) {
        this.sessions = sessions;
        this.users = users;
        this.token = token;
    }

    @Override
    public Set<String> commandTypes() {
        return Set.of(MessageType.ADMIN_KICK.name());
    }

    @Override
    public Response handle(ClientSession session, Request request) {
        String supplied = request.payload().path("adminToken").textValue();
        if (token.isBlank() || supplied == null || !MessageDigest.isEqual(
                supplied.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            return Response.failure(request, ErrorCode.FORBIDDEN, "Không có quyền quản trị.");
        }
        try {
            ChatHandler.checkFields(request.payload(), Set.of("userId", "adminToken"));
            long userId = ChatHandler.id(request.payload(), "userId");
            // Capture before checking the committed state. Never kick a subsequent login.
            ClientSession target = sessions.currentSession(userId);
            UserAccount account = users.findById(userId).orElse(null);
            if (account == null) {
                return Response.failure(request, ErrorCode.NOT_FOUND, "Không tìm thấy tài khoản.");
            }
            if (account.deletedAt() == null && !"LOCKED".equals(account.accountStatus())) {
                return Response.failure(request, ErrorCode.CONFLICT, "Tài khoản đang hoạt động.");
            }
            sessions.revoke(userId, target, account.deletedAt() != null ? "DELETED" : "LOCKED");
            return Response.success(request);
        } catch (Rejected rejected) {
            return Response.failure(request, rejected.error());
        } catch (DataAccessException unavailable) {
            return Response.failure(request, ErrorCode.UNAVAILABLE, "Không kiểm tra được trạng thái tài khoản.");
        }
    }
}
