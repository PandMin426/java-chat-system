package com.chatapp.server.service;

import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.dto.FriendDto;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.FriendRepository;
import com.chatapp.server.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.function.BooleanSupplier;

@Service
public class PushService {
    private static final Logger LOG = LoggerFactory.getLogger(PushService.class);

    private final SessionRegistry sessions;
    private final FriendRepository friends;
    private final UserRepository users;

    public PushService(SessionRegistry sessions, FriendRepository friends, UserRepository users) {
        this.sessions = sessions;
        this.friends = friends;
        this.users = users;
    }

    public void deliver(List<FriendService.Notice> notices) {
        for (FriendService.Notice notice : notices) {
            deliver(notice.recipientId(), notice.push());
        }
    }

    public void deliver(long recipientId, Push push) {
        sendCurrent(recipientId, push, () -> true);
    }

    @EventListener
    public void presenceChanged(SessionRegistry.PresenceChanged event) {
        try {
            Push push = new Push(MessageType.FRIEND_STATUS.name(),
                    new FriendDto.FriendStatus(event.userId(), event.online()));
            for (FriendRepository.FriendRow friend : friends.findFriends(event.userId())) {
                if (!friend.active()) {
                    continue;
                }
                long recipientId = friend.user().userId();
                sendCurrent(recipientId, push,
                        () -> (!event.online() || users.isActiveUser(event.userId()))
                                && friends.areFriends(event.userId(), recipientId),
                        () -> (sessions.currentSession(event.userId()) != null) == event.online());
            }
        } catch (DataAccessException unavailable) {
            LOG.warn("Could not resolve presence recipients for user {}", event.userId());
        }
    }

    private void sendCurrent(long recipientId, Push push, BooleanSupplier databaseRelevant) {
        sendCurrent(recipientId, push, databaseRelevant, () -> true);
    }

    private void sendCurrent(long recipientId, Push push, BooleanSupplier databaseRelevant,
                             BooleanSupplier presenceCurrent) {
        ClientSession session = sessions.currentSession(recipientId);
        if (session == null) {
            return;
        }
        try {
            if (!presenceCurrent.getAsBoolean() || !databaseRelevant.getAsBoolean()
                    || !users.isActiveUser(recipientId)) {
                return;
            }
            synchronized (session) {
                if (sessions.currentSession(recipientId) == session && presenceCurrent.getAsBoolean()) {
                    session.send(push);
                }
            }
        } catch (IOException disconnected) {
            session.close();
        } catch (DataAccessException unavailable) {
            LOG.warn("Could not verify push recipient {}", recipientId);
        }
    }
}
