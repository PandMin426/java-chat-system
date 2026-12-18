package com.chatapp.user.api;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Client-side checks and time labels for S04 (UC-15, UC-16, BR-15: the machine's time zone). */
public final class ChatRules {

    public static final int MAX_LENGTH = 2000;
    /** Characters kept before a search hit in a result line. */
    public static final int HIT_CONTEXT = 30;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private ChatRules() {
    }

    /**
     * {@code null} when the text can be sent (after {@code strip()}); {@code ""} when it is blank, so Gửi is just
     * disabled; otherwise the warning to show (UC-15 2a).
     */
    public static String textError(String text) {
        String value = text == null ? "" : text.strip();
        if (value.isEmpty()) {
            return "";
        }
        return value.length() > MAX_LENGTH ? "Tin nhắn tối đa " + MAX_LENGTH + " ký tự" : null;
    }

    public static LocalDateTime local(Instant at) {
        return LocalDateTime.ofInstant(at, ZoneId.systemDefault());
    }

    /** Day separator in a chat: "Hôm nay · 08/11/2026", "Hôm qua · 07/11/2026", otherwise "06/11/2026". */
    public static String dayLabel(LocalDate day, LocalDate today) {
        if (day.equals(today)) {
            return "Hôm nay · " + DATE.format(day);
        }
        return day.equals(today.minusDays(1)) ? "Hôm qua · " + DATE.format(day) : DATE.format(day);
    }

    /** Time in the conversation list: "14:25" today, "Hôm qua", "07/11" this year, else "07/11/2025". */
    public static String listTime(LocalDateTime at, LocalDate today) {
        LocalDate day = at.toLocalDate();
        if (day.equals(today)) {
            return TIME.format(at);
        }
        if (day.equals(today.minusDays(1))) {
            return "Hôm qua";
        }
        return day.getYear() == today.getYear() ? DAY_MONTH.format(day) : DATE.format(day);
    }

    /** Time under a message bubble; the day separator above it gives the date. */
    public static String time(LocalDateTime at) {
        return TIME.format(at);
    }

    /** Time of a search result: "14:25" today, otherwise the list label and the time, "Hôm qua 21:50". */
    public static String resultTime(LocalDateTime at, LocalDate today) {
        String day = listTime(at, today);
        return at.toLocalDate().equals(today) ? day : day + " " + TIME.format(at);
    }

    /**
     * A message split as {text before, hit, text after}, the hit found like the server does (case-insensitive,
     * first match). Text before the hit keeps its last {@code context} characters after "…"; {@code hit} is
     * {@code null} when the query is not in the text.
     */
    public static String[] hitParts(String text, String query, int context) {
        String q = query.strip();
        for (int i = 0; i + q.length() <= text.length(); i++) {
            if (text.regionMatches(true, i, q, 0, q.length())) {
                String before = text.substring(0, i);
                if (before.length() > context) {
                    before = "…" + before.substring(before.length() - context);
                }
                return new String[]{before, text.substring(i, i + q.length()), text.substring(i + q.length())};
            }
        }
        return new String[]{text, null, ""};
    }
}
