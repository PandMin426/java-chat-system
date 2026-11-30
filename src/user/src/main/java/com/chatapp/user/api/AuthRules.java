package com.chatapp.user.api;

import java.util.regex.Pattern;

/**
 * Quick client-side checks for S02 and S09 (BR-01, BR-02, BR-03). Each method returns the message shown under the field,
 * or {@code null} when the value is fine. The server checks everything again.
 */
public final class AuthRules {

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,30}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    private AuthRules() {
    }

    public static String usernameError(String username) {
        if (username.isEmpty()) {
            return "Nhập tên đăng nhập.";
        }
        return USERNAME.matcher(username).matches() ? null : "3–30 ký tự: chữ cái không dấu, số và dấu _.";
    }

    public static String fullNameError(String fullName) {
        return fullName.isEmpty() ? "Nhập họ tên." : null;
    }

    public static String emailError(String email) {
        if (email.isEmpty()) {
            return "Nhập email.";
        }
        return EMAIL.matcher(email).matches() ? null : "Email không đúng định dạng.";
    }

    public static String passwordError(String password) {
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        return password.length() >= 8 && letter && digit ? null : "Mật khẩu cần ít nhất 8 ký tự, có cả chữ và số.";
    }

    /** UC-06: the new password must differ from the current one. */
    public static String samePasswordError(String current, String next) {
        return current.equals(next) ? "Mật khẩu mới phải khác mật khẩu hiện tại." : null;
    }

    public static String confirmError(String password, String confirm) {
        return password.equals(confirm) ? null : "Mật khẩu nhập lại không khớp.";
    }
}
