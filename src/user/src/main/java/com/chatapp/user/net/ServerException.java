package com.chatapp.user.net;

/**
 * Error answered by the server: {@code code} is the server's error code (for example {@code VALIDATION}) and
 * {@code field} names the input it refers to ({@code error.field}), or is {@code null}.
 */
public class ServerException extends RuntimeException {

    private final String code;
    private final String field;

    public ServerException(String code, String message) {
        this(code, message, null);
    }

    public ServerException(String code, String message, String field) {
        super(message);
        this.code = code;
        this.field = field;
    }

    public String code() {
        return code;
    }

    public String field() {
        return field;
    }
}
