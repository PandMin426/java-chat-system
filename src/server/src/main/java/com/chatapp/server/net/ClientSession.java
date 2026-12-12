package com.chatapp.server.net;

import com.chatapp.common.protocol.ErrorCode;
import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.common.protocol.Request;
import com.chatapp.common.protocol.Response;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;

public final class ClientSession implements AutoCloseable {
    private static final int MAX_FRAME_BYTES = 1024 * 1024;

    private final Socket socket;
    private final Dispatcher dispatcher;
    private long lastRequestId;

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
            send(dispatcher.dispatch(this, request));
        }
        return true;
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
