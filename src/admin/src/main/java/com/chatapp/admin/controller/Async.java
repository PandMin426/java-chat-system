package com.chatapp.admin.controller;

import com.chatapp.admin.dao.DaoException;
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException;
import javafx.application.Platform;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

/** Runs a database call off the FX thread and hands the result or the error back on the FX thread. */
final class Async {

    static final String NO_DATABASE = "Không kết nối được CSDL. Kiểm tra db.* trong config.properties.";

    @FunctionalInterface
    interface Call<T> {
        T call() throws Exception;
    }

    private Async() {
    }

    static <T> void run(Call<T> call, Consumer<T> onDone, Consumer<Throwable> onError) {
        CompletableFuture.supplyAsync(() -> {
            try {
                return call.call();
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }).whenComplete((value, error) -> Platform.runLater(() -> {
            if (error == null) {
                onDone.accept(value);
            } else {
                onError.accept(error instanceof CompletionException ? error.getCause() : error);
            }
        }));
    }

    /** Vietnamese text for the error line. */
    static String message(Throwable error) {
        if (error instanceof DaoException refusal) {
            return refusal.getMessage();
        }
        if (error instanceof SQLTransientConnectionException || error instanceof PoolInitializationException
                || error instanceof IllegalStateException
                || error instanceof SQLException sql && sql.getSQLState() != null && sql.getSQLState().startsWith("08")) {
            return NO_DATABASE;
        }
        error.printStackTrace();
        return "Lỗi CSDL, thử lại sau.";
    }

    /** Form field the error belongs to, or null. */
    static String field(Throwable error) {
        return error instanceof DaoException refusal ? refusal.field() : null;
    }
}
