package com.chatapp.user.api;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ChatRulesTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 8);

    @Test
    void blankTextCannotBeSentButGetsNoWarning() {
        assertEquals("", ChatRules.textError(null));
        assertEquals("", ChatRules.textError(" \n\t "));
        assertNull(ChatRules.textError(" Chào "));
    }

    @Test
    void textIsLimitedTo2000Characters() {
        assertNull(ChatRules.textError("a".repeat(2000)));
        assertNull(ChatRules.textError("  " + "a".repeat(2000) + "\n"));
        assertEquals("Tin nhắn tối đa 2000 ký tự", ChatRules.textError("a".repeat(2001)));
    }

    @Test
    void daySeparatorNamesTodayAndYesterday() {
        assertEquals("Hôm nay · 08/11/2026", ChatRules.dayLabel(TODAY, TODAY));
        assertEquals("Hôm qua · 07/11/2026", ChatRules.dayLabel(TODAY.minusDays(1), TODAY));
        assertEquals("06/11/2026", ChatRules.dayLabel(TODAY.minusDays(2), TODAY));
    }

    @Test
    void listTimeIsShortForRecentDays() {
        assertEquals("14:25", ChatRules.listTime(LocalDateTime.of(2026, 11, 8, 14, 25), TODAY));
        assertEquals("Hôm qua", ChatRules.listTime(LocalDateTime.of(2026, 11, 7, 23, 59), TODAY));
        assertEquals("04/11", ChatRules.listTime(LocalDateTime.of(2026, 11, 4, 9, 0), TODAY));
        assertEquals("30/12/2025", ChatRules.listTime(LocalDateTime.of(2025, 12, 30, 9, 0), TODAY));
        assertEquals("09:05", ChatRules.time(LocalDateTime.of(2026, 11, 4, 9, 5)));
    }
}
