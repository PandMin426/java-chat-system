package com.chatapp.server.net;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class SessionRegistry {
    private final ConcurrentMap<Long, ClientSession> active = new ConcurrentHashMap<>();

    public void replace(long userId, ClientSession session) {
        session.bindUser(userId, () -> active.remove(userId, session),
                () -> currentSession(userId) == session);
        ClientSession previous = active.put(userId, session);
        if (previous != null) {
            session.afterResponse(previous::forceReplacement);
        }
    }

    public ClientSession currentSession(long userId) {
        return active.get(userId);
    }

    public boolean logout(ClientSession session) {
        Long userId = session.userId();
        return userId != null && active.remove(userId, session);
    }
}
