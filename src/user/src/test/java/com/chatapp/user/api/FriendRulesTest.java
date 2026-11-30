package com.chatapp.user.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FriendRulesTest {

    @Test
    void filterIgnoresCaseAndAccents() {
        assertTrue(FriendRules.matches("nguyen", "Nguyễn Khang", "khang_nguyen"));
        assertTrue(FriendRules.matches("DO HA", "Đỗ Hà", "ha_do"));
        assertTrue(FriendRules.matches("Bích", "Trần Thị Bích", "bich_tran"));
    }

    @Test
    void filterLooksAtUsernameToo() {
        assertTrue(FriendRules.matches("kevin_", "Kevin Trần", "kevin_tran"));
        assertFalse(FriendRules.matches("minh", "Trần Thị Bích", "bich_tran"));
    }

    @Test
    void emptyFilterKeepsEveryone() {
        assertTrue(FriendRules.matches("  ", "Võ Minh", "minh_vo"));
    }

    @Test
    void searchNeedsTwoCharacters() {
        assertEquals("Nhập ít nhất 2 ký tự.", FriendRules.searchError("x"));
        assertEquals("Nhập ít nhất 2 ký tự.", FriendRules.searchError(" x "));
        assertNull(FriendRules.searchError(" ab "));
    }
}
