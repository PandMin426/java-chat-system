package com.chatapp.admin.dao;

/**
 * A refusal the admin can act on, already in Vietnamese. {@code field} names the form field it belongs to
 * ({@code username}, {@code email}, {@code password}…) or is null for a message on the whole screen.
 */
public class DaoException extends RuntimeException {

    private final String field;

    public DaoException(String message, String field) {
        super(message);
        this.field = field;
    }

    public DaoException(String message) {
        this(message, null);
    }

    public String field() {
        return field;
    }
}
