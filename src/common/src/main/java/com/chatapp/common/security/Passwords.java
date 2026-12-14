package com.chatapp.common.security;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public final class Passwords {
    public static final int MAX_UTF8_BYTES = 72;

    private static final Pattern BCRYPT_HASH = Pattern.compile("\\$2a\\$\\d{2}\\$[./A-Za-z0-9]{53}");

    private Passwords() {
    }

    public static boolean fitsBcrypt(String password) {
        return password != null
                && StandardCharsets.UTF_8.newEncoder().canEncode(password)
                && password.getBytes(StandardCharsets.UTF_8).length <= MAX_UTF8_BYTES;
    }

    public static String hash(String password) {
        if (!fitsBcrypt(password)) {
            throw new IllegalArgumentException("Password cannot be encoded within the BCrypt byte limit");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public static boolean matches(String password, String hash) {
        if (!fitsBcrypt(password) || hash == null || !BCRYPT_HASH.matcher(hash).matches()) {
            return false;
        }
        try {
            return BCrypt.checkpw(password, hash);
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
