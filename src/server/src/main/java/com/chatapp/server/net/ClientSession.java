package com.chatapp.server.net;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.common.protocol.MessageType;
import com.chatapp.common.protocol.Push;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Map;

public final class ClientSession implements AutoCloseable {
    private final Socket socket;
    private final Dispatcher dispatcher;
    private long lastRequestId;
    private volatile Long userId;
    private Runnable disconnectAction;
    private Runnable afterResponse;
    private boolean closeAfterResponse;

    ClientSession(Socket socket, Dispatcher dispatcher) {
        this.socket = socket;
        this.dispatcher = dispatcher;
    }

    void run() {
        try (BufferedInputStream input = new BufferedInputStream(socket.getInputStream())) {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            int next;
            while ((next = input.read()) != -1) {
                if (next == '\n') {
                    if (!handleFrame(frame.toByteArray())) {
                        return;
                    }
                    frame.reset();
                } else {
                    frame.write(next);
                }
            }
        } catch (IOException ignored) {
            // EOF, connection resets and server shutdown all end this session.
        } finally {
            close();
            if (disconnectAction != null) {
                disconnectAction.run();
            }
        }
    }

    private boolean handleFrame(byte[] frame) throws IOException {
        Request request;
        try {
            request = JsonCodec.decodeRequest(frame);
        } catch (JsonCodec.InvalidRequest invalid) {
            request = invalid.request();
            if (request == null) {
                return false;
            }
            lastRequestId = Math.max(lastRequestId, request.reqId());
            send(Response.failure(request, ErrorCode.VALIDATION, "Yêu cầu không hợp lệ."));
            return true;
        }
        if (request.reqId() <= lastRequestId) {
            send(Response.failure(request, ErrorCode.VALIDATION, "reqId phải tăng dần."));
        } else {
            lastRequestId = request.reqId();
            dispatchAndRespond(request);
        }
        return !closeAfterResponse;
    }

    private void dispatchAndRespond(Request request) throws IOException {
        try {
            // A replacement cannot push to this socket ahead of its in-flight login response.
            synchronized (this) {
                send(dispatcher.dispatch(this, request));
            }
        } finally {
            Runnable action = afterResponse;
            afterResponse = null;
            if (action != null) {
                action.run();
            }
        }
    }

    public Long userId() {
        return userId;
    }

    public String remoteAddress() {
        String address = socket.getInetAddress().getHostAddress();
        int scope = address.indexOf('%');
        return scope < 0 ? address : address.substring(0, scope);
    }

    void bindUser(long userId, Runnable disconnectAction) {
        this.disconnectAction = disconnectAction;
        this.userId = userId;
    }

    public void afterResponse(Runnable action) {
        Runnable previous = afterResponse;
        afterResponse = previous == null ? action : () -> {
            try {
                previous.run();
            } finally {
                action.run();
            }
        };
    }

    public void closeAfterResponse() {
        closeAfterResponse = true;
    }

    synchronized void forceReplacement() {
        try {
            send(new Push(MessageType.FORCE_LOGOUT.name(), Map.of("reason", "REPLACED")));
        } catch (IOException ignored) {
            // Ownership has already moved to the replacement session.
        } finally {
            close();
        }
    }

    public synchronized void send(Object message) throws IOException {
        byte[] frame = JsonCodec.encode(message);
        OutputStream output = socket.getOutputStream();
        output.write(frame);
        output.write('\n');
        output.flush();
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // The connection is already unusable.
        }
    }
}
