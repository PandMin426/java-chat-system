package com.chatapp.server.net;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class SessionRegistry {
    private final ConcurrentMap<Long, ClientSession> active = new ConcurrentHashMap<>();
    private final ApplicationEventPublisher events;

    public SessionRegistry(ApplicationEventPublisher events) {
        this.events = events;
    }

    public void replace(long userId, ClientSession session) {
        session.bindUser(userId, () -> {
            if (active.remove(userId, session)) {
                events.publishEvent(new PresenceChanged(userId, false));
            }
        }, () -> currentSession(userId) == session);
        ClientSession previous = active.put(userId, session);
        if (previous == null) {
            session.afterResponse(() -> events.publishEvent(new PresenceChanged(userId, true)));
        } else {
            session.afterResponse(previous::forceReplacement);
        }
    }

    public ClientSession currentSession(long userId) {
        return active.get(userId);
    }

    public Set<Long> onlineUserIds() {
        return Set.copyOf(active.keySet());
    }

    public void revoke(long userId, ClientSession expected, String reason) {
        if (expected != null && active.remove(userId, expected)) {
            expected.forceLogout(reason);
            events.publishEvent(new PresenceChanged(userId, false));
        }
    }

    public boolean logout(ClientSession session) {
        Long userId = session.userId();
        if (userId == null || !active.remove(userId, session)) {
            return false;
        }
        session.afterResponse(() -> events.publishEvent(new PresenceChanged(userId, false)));
        return true;
    }

    public record PresenceChanged(long userId, boolean online) {
    }
}
