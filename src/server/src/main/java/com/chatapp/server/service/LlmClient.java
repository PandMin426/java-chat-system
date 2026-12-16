package com.chatapp.server.service;

public interface LlmClient {
    /** Sends one system instruction and one user message and returns the model's text reply. */
    String complete(String instruction, String input);

    final class Unavailable extends RuntimeException {
        public Unavailable(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
