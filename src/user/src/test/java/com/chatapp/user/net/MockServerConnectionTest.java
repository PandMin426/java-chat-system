package com.chatapp.user.net;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockServerConnectionTest {

    private final MockServerConnection mock = new MockServerConnection();

    @AfterEach
    void close() {
        mock.close();
    }

    private static ServerException failure(CompletableFuture<?> future) {
        ExecutionException e = assertThrows(ExecutionException.class, () -> future.get(2, TimeUnit.SECONDS));
        return assertInstanceOf(ServerException.class, e.getCause());
    }

    @Test
    void returnsHandlerResultOffCallerThread() throws Exception {
        mock.handle("ECHO", payload -> "hi " + payload + " from " + Thread.currentThread().getName());

        String result = mock.send("ECHO", "an", String.class).get(2, TimeUnit.SECONDS);

        assertTrue(result.startsWith("hi an from "));
        assertNotEquals(Thread.currentThread().getName(), result.substring("hi an from ".length()));
    }

    @Test
    void unknownTypeFailsWithUnavailable() {
        assertEquals("UNAVAILABLE", failure(mock.send("LOGIN", null, Void.class)).code());
    }

    @Test
    void handlerErrorKeepsItsCode() {
        mock.handle("LOGIN", payload -> {
            throw new ServerException("VALIDATION", "Sai mật khẩu");
        });

        ServerException e = failure(mock.send("LOGIN", null, Void.class));
        assertEquals("VALIDATION", e.code());
        assertEquals("Sai mật khẩu", e.getMessage());
    }

    @Test
    void pushReachesOnlyListenersOfItsType() throws Exception {
        List<String> received = new CopyOnWriteArrayList<>();
        CountDownLatch done = new CountDownLatch(2);
        mock.onPush("MESSAGE_NEW", p -> { received.add("a:" + p); done.countDown(); });
        mock.onPush("MESSAGE_NEW", p -> { received.add("b:" + p); done.countDown(); });
        mock.onPush("FRIEND_STATUS", p -> received.add("other:" + p));

        mock.push("MESSAGE_NEW", "xin chào");

        assertTrue(done.await(2, TimeUnit.SECONDS));
        mock.send("PING", null, Void.class).exceptionally(e -> null).get(2, TimeUnit.SECONDS);
        assertEquals(List.of("a:xin chào", "b:xin chào"), received);
    }

    @Test
    void aPushFromAHandlerArrivesBeforeItsAnswer() throws Exception {
        List<String> order = new CopyOnWriteArrayList<>();
        mock.onPush("MESSAGE_NEW", p -> order.add("push"));
        mock.handle("LOAD_HISTORY", payload -> {
            mock.push("MESSAGE_NEW", "m");
            return "page";
        });

        mock.send("LOAD_HISTORY", null, String.class).thenAccept(page -> order.add("answer")).get(2, TimeUnit.SECONDS);

        assertEquals(List.of("push", "answer"), order);
    }

    @Test
    void removedListenerGetsNoMorePushes() throws Exception {
        List<String> received = new CopyOnWriteArrayList<>();
        Consumer<Object> removed = p -> received.add("removed:" + p);
        mock.onPush("FRIEND_STATUS", removed);
        mock.onPush("FRIEND_STATUS", p -> received.add("kept:" + p));

        mock.offPush("FRIEND_STATUS", removed);
        mock.offPush("MESSAGE_NEW", removed);
        mock.push("FRIEND_STATUS", "online");

        // Commands and pushes share the mock's single thread, so this answer comes after the push was delivered.
        mock.send("PING", null, Void.class).exceptionally(e -> null).get(2, TimeUnit.SECONDS);
        assertEquals(List.of("kept:online"), received);
    }

    @Test
    void closeNotifiesListenersAndRejectsNewCommands() throws Exception {
        CountDownLatch closed = new CountDownLatch(1);
        mock.onClosed(cause -> closed.countDown());

        mock.close();

        assertTrue(closed.await(2, TimeUnit.SECONDS));
        assertEquals("UNAVAILABLE", failure(mock.send("LOGIN", null, Void.class)).code());
    }
}
