package com.chatapp.server.service;

import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.dto.ChatDto;
import com.chatapp.common.protocol.dto.FriendDto;
import com.chatapp.common.protocol.dto.GroupDto.Rotation;
import com.chatapp.server.net.ClientSession;
import com.chatapp.server.net.SessionRegistry;
import com.chatapp.server.repository.ChatRepository;
import com.chatapp.server.repository.FriendRepository;
import com.chatapp.server.repository.GroupKeyRepository;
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

    private final GroupKeyRepository keys;
    private final ChatRepository chat;

    public PushService(SessionRegistry sessions, FriendRepository friends, UserRepository users,
                       GroupKeyRepository keys, ChatRepository chat) {
        this.keys = keys;
        this.chat = chat;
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

    public void rotation(long group) {
        try {
            keys.epoch(group).ifPresent(epoch -> {
                Push push = new Push(MessageType.GROUP_KEY_ROTATED.name(), new Rotation(group, epoch.id(), epoch.status()));
                for (var target : keys.recipients(group, epoch.id())) {
                    sendCurrent(target.userId(), push, () -> keys.epoch(group)
                                    .filter(current -> current.id() == epoch.id()).isPresent(),
                            () -> bound(target.userId(), target.deviceId()));
                }
            });
        } catch (DataAccessException unavailable) {
            LOG.warn("Could not load rotation recipients for group {}", group);
        }
    }

    public void groupMessage(ChatDto.Message message) {
        long group = message.conversationId();
        Push push = new Push(MessageType.MESSAGE_NEW.name(), new ChatDto.MessageResult(message));
        try {
            for (var target : keys.recipients(group, message.epochId())) {
                long user = target.userId();
                if (user != message.sender().userId()) {
                    sendCurrent(user, push, () -> chat.isVisible(user, target.deviceId(), group, message.messageId()),
                            () -> bound(user, target.deviceId()));
                }
            }
        } catch (DataAccessException unavailable) {
            LOG.warn("Could not load recipients for message {}", message.messageId());
        }
    }

    private boolean bound(long user, long device) {
        ClientSession current = sessions.currentSession(user);
        return current != null && Long.valueOf(device).equals(current.deviceId());
    }
}
