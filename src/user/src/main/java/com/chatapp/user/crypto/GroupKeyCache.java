package com.chatapp.user.crypto;

import javax.crypto.SecretKey;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** One cache per login and bound device. Failed reads may be retried after a refresh. */
final class GroupKeyCache {
    record Epoch(long group, long epoch) {
    }

    record Unwrapped(long period, SecretKey key) {
    }

    private final Map<Epoch, CompletableFuture<Unwrapped>> keys = new HashMap<>();

    synchronized CompletableFuture<Unwrapped> get(Epoch epoch, Supplier<CompletableFuture<Unwrapped>> load) {
        var existing = keys.get(epoch);
        if (existing != null && !existing.isCompletedExceptionally()) {
            return existing;
        }
        var future = load.get();
        keys.put(epoch, future);
        return future;
    }

    synchronized void clear() {
        keys.values().forEach(future -> future.cancel(false));
        keys.clear();
    }
}
