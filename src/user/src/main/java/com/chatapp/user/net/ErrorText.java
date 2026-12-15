package com.chatapp.user.net;

import java.util.concurrent.CompletionException;

/** Turns a failed command into what the user reads. Screens handle their own special codes first. */
public final class ErrorText {

    private ErrorText() {
    }

    /** The server's error behind {@code error}, or {@code null} when the failure is not a server answer. */
    public static ServerException server(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        return cause instanceof ServerException e ? e : null;
    }

    public static String of(Throwable error) {
        ServerException e = server(error);
        if (e == null) {
            return "Không kết nối được máy chủ. Thử lại.";
        }
        return switch (e.code()) {
            case "LOCKED" -> "Tài khoản đã bị khóa. Liên hệ quản trị viên.";
            case "FORBIDDEN" -> "Tài khoản quản trị chỉ dùng AdminApp.";
            case "RATE_LIMITED" -> "Bạn thao tác quá nhanh. Thử lại sau ít phút.";
            case "UNAVAILABLE" -> "Không kết nối được máy chủ. Thử lại.";
            default -> "Có lỗi xảy ra. Thử lại.";
        };
    }
}
