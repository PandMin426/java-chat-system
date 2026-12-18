package com.chatapp.server.service;

public interface PasswordMailer {
    /** Returns only after the SMTP server accepted the message. */
    void sendNewPassword(String email, String fullName, String username, String password);

    final class Unavailable extends RuntimeException {
        public Unavailable(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
