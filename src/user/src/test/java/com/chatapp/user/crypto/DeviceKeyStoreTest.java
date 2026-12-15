package com.chatapp.user.crypto;

import com.chatapp.common.crypto.CryptoUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DeviceKeyStoreTest {
    @TempDir
    Path root;

    @Test
    void reopensTheSameKeyOnlyForTheSameAccountAndInstallation() throws Exception {
        var first = DeviceKeyStore.load(root, 1);
        var again = DeviceKeyStore.load(root, 1);
        var other = DeviceKeyStore.load(root, 2);
        assertEquals(first.uid(), again.uid());
        assertNotEquals(first.uid(), other.uid());
        assertNotEquals(first.uid(), DeviceKeyStore.load(root.resolve("new"), 1).uid());
        var key = CryptoUtil.generateGroupKey();
        var wrapped = CryptoUtil.wrapGroupKey(key, first.keys().getPublic());
        assertEquals(key, CryptoUtil.unwrapGroupKey(wrapped, again.keys().getPrivate()));
        assertThrows(java.security.GeneralSecurityException.class,
                () -> CryptoUtil.unwrapGroupKey(wrapped, other.keys().getPrivate()));
    }

    @Test
    void doesNotSilentlyReplaceBrokenKeys() throws Exception {
        Files.writeString(root.resolve("2.key"), "bad");
        assertThrows(IOException.class, () -> DeviceKeyStore.load(root, 2));
        assertEquals("bad", Files.readString(root.resolve("2.key")));
    }
}
