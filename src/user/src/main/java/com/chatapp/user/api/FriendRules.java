package com.chatapp.user.api;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/** Client-side checks for S06 and S07. The S06 filter runs only here; S07 searching is done by the server. */
public final class FriendRules {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");

    private FriendRules() {
    }

    /** UC-07: S06 filter on full name or username, ignoring case and Vietnamese accents. Empty filter = all. */
    public static boolean matches(String filter, String fullName, String username) {
        String f = fold(filter.trim());
        return f.isEmpty() || fold(fullName).contains(f) || fold(username).contains(f);
    }

    /** UC-08 step 1: a keyword needs at least 2 characters. */
    public static String searchError(String query) {
        return query.trim().length() < 2 ? "Nhập ít nhất 2 ký tự." : null;
    }

    /** Lower case without accents: "Đỗ Hà" → "do ha". NFD does not split đ, so it is replaced first. */
    private static String fold(String text) {
        String plain = text.replace('đ', 'd').replace('Đ', 'D');
        return MARKS.matcher(Normalizer.normalize(plain, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
