package com.chatapp.user.api;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthRulesTest {

    @Test
    void usernameFollowsBr01() {
        assertNull(AuthRules.usernameError("an_nguyen"));
        assertNull(AuthRules.usernameError("AB1"));
        assertNull(AuthRules.usernameError("a".repeat(30)));
        assertNotNull(AuthRules.usernameError(""));
        assertNotNull(AuthRules.usernameError("ab"));
        assertNotNull(AuthRules.usernameError("a".repeat(31)));
        assertNotNull(AuthRules.usernameError("an.nguyen"));
        assertNotNull(AuthRules.usernameError("đức"));
        assertNotNull(AuthRules.usernameError("an nguyen"));
    }

    @Test
    void fullNameIsRequired() {
        assertNull(AuthRules.fullNameError("Nguyễn Văn An"));
        assertNotNull(AuthRules.fullNameError(""));
    }

    @Test
    void emailNeedsAtAndDomain() {
        assertNull(AuthRules.emailError("an.nguyen@gmail.com"));
        assertNotNull(AuthRules.emailError(""));
        assertNotNull(AuthRules.emailError("an.nguyen"));
        assertNotNull(AuthRules.emailError("an@gmail"));
        assertNotNull(AuthRules.emailError("an nguyen@gmail.com"));
    }

    @Test
    void passwordFollowsBr03() {
        assertNull(AuthRules.passwordError("matkhau123"));
        assertNull(AuthRules.passwordError("12345abc"));
        assertNotNull(AuthRules.passwordError("abc123"));
        assertNotNull(AuthRules.passwordError("matkhaumoi"));
        assertNotNull(AuthRules.passwordError("12345678"));
    }

    @Test
    void newPasswordMustDifferFromCurrent() {
        assertNull(AuthRules.samePasswordError("matkhau123", "matkhau456"));
        assertNotNull(AuthRules.samePasswordError("matkhau123", "matkhau123"));
    }

    @Test
    void confirmMustMatch() {
        assertNull(AuthRules.confirmError("matkhau123", "matkhau123"));
        assertNotNull(AuthRules.confirmError("matkhau123", "matkhau124"));
    }
}
