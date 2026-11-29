package com.chatapp.user.net;

/** Error answered by the server: {@code code} is the server's error code (for example {@code VALIDATION}). */
public class ServerException extends RuntimeException {

    private final String code;

    public ServerException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
