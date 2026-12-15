package com.chatapp.user.net;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * UserApp's link to server.jar. Screens do not call this directly; they go through the thin classes in {@code api/}.
 * Futures and listeners run off the FX thread, so update the UI inside {@code Platform.runLater(...)}.
 */
public interface ServerConnection {

    /**
     * Sends one command. The future completes with the result, or fails with {@link ServerException}
     * when the server answers with an error.
     */
    <T> CompletableFuture<T> send(String type, Object payload, Class<T> resultType);

    /** Listens for a push the server sends without a request (for example {@code MESSAGE_NEW}). */
    void onPush(String type, Consumer<Object> listener);

    /** Stops a listener given to {@link #onPush}, for example when its screen is closed. */
    void offPush(String type, Consumer<Object> listener);

    /** Called once when the connection ends: {@code null} after {@link #close()}, otherwise the cause. */
    void onClosed(Consumer<Throwable> listener);

    void close();
}
