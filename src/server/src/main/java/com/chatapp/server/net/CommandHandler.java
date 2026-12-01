package com.chatapp.server.net;

import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;

import java.util.Set;

public interface CommandHandler {
    Set<String> commandTypes();

    Response handle(ClientSession session, Request request);
}
