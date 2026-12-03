package com.chatapp.server.net;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class Dispatcher {
    private static final Logger LOG = LoggerFactory.getLogger(Dispatcher.class);
    private final Map<String, CommandHandler> handlers = new HashMap<>();

    public Dispatcher(List<CommandHandler> commandHandlers) {
        for (CommandHandler handler : commandHandlers) {
            for (String type : handler.commandTypes()) {
                if (handlers.putIfAbsent(type, handler) != null) {
                    throw new IllegalArgumentException("Duplicate command registration: " + type);
                }
            }
        }
    }

    Response dispatch(ClientSession session, Request request) {
        CommandHandler handler = handlers.get(request.type());
        if (handler == null) {
            return Response.failure(request, ErrorCode.VALIDATION, "Lệnh không được hỗ trợ.");
        }
        try {
            return handler.handle(session, request);
        } catch (RuntimeException exception) {
            LOG.error("Command handler failed for {} ({})", request.type(), exception.getClass().getSimpleName());
            return Response.failure(request, ErrorCode.INTERNAL, "Máy chủ gặp lỗi.");
        }
    }
}
