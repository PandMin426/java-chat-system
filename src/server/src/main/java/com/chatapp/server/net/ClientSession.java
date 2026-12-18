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
import java.net.SocketException;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class ClientSession implements AutoCloseable {
    private static final int MAX_FRAME_BYTES = 1024 * 1024;

    private final Socket socket;
    private final Dispatcher dispatcher;
    private long lastRequestId;
    private volatile Long userId;
    private Runnable disconnectAction;
    private boolean loginReplyPending;
    private boolean dispatchInFlight;
    private String pendingLogoutReason;
    private volatile Long deviceId;

    private BooleanSupplier currentSession;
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
                    if (frame.size() >= MAX_FRAME_BYTES) {
                        return;
                    }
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
        return !closeAfterResponse && !socket.isClosed();
    }

    private void dispatchAndRespond(Request request) throws IOException {
        beginDispatch();
        try {
            respond(request, dispatcher.dispatch(this, request));
        } catch (IOException disconnected) {
            close();
            throw disconnected;
        } finally {
            Runnable action = afterResponse;
            afterResponse = null;
            if (action != null) {
                action.run();
            }
        }
    }

    private synchronized void beginDispatch() {
        dispatchInFlight = true;
    }

    private synchronized void respond(Request request, Response response) throws IOException {
        writeFrame(response);
        dispatchInFlight = false;
        if (MessageType.LOGIN.name().equals(request.type())) {
            finishLoginReply();
        }
        if (pendingLogoutReason != null) {
            forceLogout(pendingLogoutReason);
        }
    }

    public Long deviceId() {
        return deviceId;
    }

    public void bindDevice(long deviceId) {
        this.deviceId = deviceId;
    }

    public Long userId() {
        return userId;
    }

    public String remoteAddress() {
        String address = socket.getInetAddress().getHostAddress();
        int scope = address.indexOf('%');
        return scope < 0 ? address : address.substring(0, scope);
    }

    synchronized void bindUser(long userId, Runnable disconnectAction, BooleanSupplier currentSession) {
        this.disconnectAction = disconnectAction;
        this.currentSession = currentSession;
        loginReplyPending = true;
        this.userId = userId;
    }

    private synchronized void finishLoginReply() {
        loginReplyPending = false;
        notifyAll();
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

    void forceReplacement() {
        forceLogout("REPLACED");
    }

    synchronized void forceLogout(String reason) {
        if (dispatchInFlight) {
            // Reply to the accepted request before notifying the replaced socket.
            pendingLogoutReason = reason;
            return;
        }
        try {
            writeFrame(new Push(MessageType.FORCE_LOGOUT.name(), Map.of("reason", reason)));
        } catch (IOException ignored) {
            // The session has already been revoked.
        } finally {
            close();
        }
    }

    public synchronized void send(Object message) throws IOException {
        if (message instanceof Push) {
            awaitLoginReply();
            if (currentSession != null && !currentSession.getAsBoolean()) {
                return;
            }
        }
        writeFrame(message);
    }

    private void awaitLoginReply() throws IOException {
        while (loginReplyPending && !socket.isClosed()) {
            try {
                // wait releases the write monitor so the LOGIN response can be sent.
                wait();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while waiting for the login response", interrupted);
            }
        }
        if (socket.isClosed()) {
            throw new SocketException("Session socket is closed");
        }
    }

    private void writeFrame(Object message) throws IOException {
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
        } finally {
            finishLoginReply();
        }
    }
}
