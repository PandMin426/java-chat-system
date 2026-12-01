package com.chatapp.common.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordsTest {
    @Test
    void generatesSaltedHashesAndRejectsWrongPasswordsOrInvalidHashes() {
        String password = "DemoPassword1";
        String first = Passwords.hash(password);
        String second = Passwords.hash(password);
        assertNotEquals(first, second);
        assertTrue(Passwords.matches(password, first));
        assertTrue(Passwords.matches(password, second));
        assertFalse(Passwords.matches(password + "X", first));
        assertFalse(Passwords.matches(password, "DB_FIXTURE_NOT_BCRYPT"));
    }

    @Test
    void enforcesTheUtf8BoundaryOnHashAndMatch() {
        String atLimit = "Demo1!" + "é".repeat(33);
        String beyondLimit = atLimit + "x";
        String hash = Passwords.hash(atLimit);
        assertTrue(Passwords.matches(atLimit, hash));
        assertFalse(Passwords.matches(beyondLimit, hash));
        assertThrows(IllegalArgumentException.class, () -> Passwords.hash(beyondLimit));
    }
}
