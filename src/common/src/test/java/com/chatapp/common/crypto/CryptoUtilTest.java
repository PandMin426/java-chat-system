package com.chatapp.common.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CryptoUtilTest {

    private static final String TEXT = "Mai họp nhóm lúc 8h nhé 👍";

    // RSA key generation is slow; the tests only need two devices.
    private static final KeyPair DEVICE_A = CryptoUtil.generateDeviceKeyPair();
    private static final KeyPair DEVICE_B = CryptoUtil.generateDeviceKeyPair();

    @Test
    void deviceKeyIsRsa2048AndSurvivesEncoding() throws Exception {
        PublicKey decoded = CryptoUtil.decodePublicKey(CryptoUtil.encodePublicKey(DEVICE_A.getPublic()));

        assertEquals(2048, ((RSAPublicKey) DEVICE_A.getPublic()).getModulus().bitLength());
        assertEquals(DEVICE_A.getPublic(), decoded);
    }

    @Test
    void publicKeyThatIsNotRsaIsRefused() {
        assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decodePublicKey(new byte[] {1, 2, 3, 4}));
    }

    @Test
    void groupKeyIs32Bytes() {
        assertEquals(32, CryptoUtil.generateGroupKey().getEncoded().length);
    }

    @Test
    void wrappedGroupKeyOpensWithTheDevicePrivateKey() throws Exception {
        SecretKey groupKey = CryptoUtil.generateGroupKey();

        byte[] wrapped = CryptoUtil.wrapGroupKey(groupKey, DEVICE_B.getPublic());

        assertArrayEquals(groupKey.getEncoded(),
                CryptoUtil.unwrapGroupKey(wrapped, DEVICE_B.getPrivate()).getEncoded());
    }

    @Test
    void wrapAcceptsOnly32ByteGroupKeys() throws Exception {
        for (int size : new int[] {16, 24}) {
            SecretKey shortKey = new SecretKeySpec(new byte[size], "AES");
            assertThrows(IllegalArgumentException.class, () -> CryptoUtil.wrapGroupKey(shortKey, DEVICE_B.getPublic()),
                    size + " bytes");
        }

        byte[] raw = new byte[32];
        Arrays.fill(raw, (byte) 7);
        byte[] wrapped = CryptoUtil.wrapGroupKey(new SecretKeySpec(raw, "AES"), DEVICE_B.getPublic());

        assertArrayEquals(raw, CryptoUtil.unwrapGroupKey(wrapped, DEVICE_B.getPrivate()).getEncoded());
    }

    @Test
    void anotherDeviceCannotUnwrap() {
        byte[] wrapped = CryptoUtil.wrapGroupKey(CryptoUtil.generateGroupKey(), DEVICE_B.getPublic());

        assertThrows(GeneralSecurityException.class, () -> CryptoUtil.unwrapGroupKey(wrapped, DEVICE_A.getPrivate()));
    }

    @Test
    void encryptedTextDecryptsToTheSameText() throws Exception {
        SecretKey groupKey = CryptoUtil.generateGroupKey();

        byte[] ciphertext = CryptoUtil.encrypt(TEXT, groupKey);

        assertEquals(TEXT, CryptoUtil.decrypt(ciphertext, groupKey));
    }

    @Test
    void everyEncryptionUsesANewIvAndHasTheExpectedLength() {
        SecretKey groupKey = CryptoUtil.generateGroupKey();

        byte[] first = CryptoUtil.encrypt(TEXT, groupKey);
        byte[] second = CryptoUtil.encrypt(TEXT, groupKey);

        assertFalse(Arrays.equals(first, second));
        assertEquals(12 + TEXT.getBytes(StandardCharsets.UTF_8).length + 16, first.length);
    }

    @Test
    void wrongGroupKeyCannotDecrypt() {
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, CryptoUtil.generateGroupKey());

        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(ciphertext, CryptoUtil.generateGroupKey()));
    }

    @Test
    void anyChangedByteIsDetected() {
        SecretKey groupKey = CryptoUtil.generateGroupKey();
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, groupKey);

        for (int i : new int[] {0, 12, ciphertext.length - 1}) {
            byte[] changed = ciphertext.clone();
            changed[i] ^= 1;
            assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decrypt(changed, groupKey),
                    "byte " + i);
        }
    }

    @Test
    void tooShortCiphertextIsRefused() {
        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(new byte[27], CryptoUtil.generateGroupKey()));
    }

    @Test
    void serverWrapsTheEpochKeyAndMembersReadEachOther() throws Exception {
        // The server has A's and B's public keys as uploaded bytes, makes the epoch key and wraps it for each.
        SecretKey epochKey = CryptoUtil.generateGroupKey();
        byte[] wrappedForA = CryptoUtil.wrapGroupKey(epochKey,
                CryptoUtil.decodePublicKey(CryptoUtil.encodePublicKey(DEVICE_A.getPublic())));
        byte[] wrappedForB = CryptoUtil.wrapGroupKey(epochKey,
                CryptoUtil.decodePublicKey(CryptoUtil.encodePublicKey(DEVICE_B.getPublic())));

        // Each device only has its own private key, its wrapped key and the ciphertext.
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, CryptoUtil.unwrapGroupKey(wrappedForA, DEVICE_A.getPrivate()));
        SecretKey bEpochKey = CryptoUtil.unwrapGroupKey(wrappedForB, DEVICE_B.getPrivate());

        assertEquals(TEXT, CryptoUtil.decrypt(ciphertext, bEpochKey));
    }

    @Test
    void groupContextCannotBeSwappedOrDowngraded() throws Exception {
        var key = CryptoUtil.generateGroupKey();
        var context = new CryptoUtil.Context(1, 2, 3, 4, 5);
        byte[] grant = CryptoUtil.wrapGroupKey(key, DEVICE_A.getPublic(), context);
        assertEquals(key, CryptoUtil.unwrapGroupKey(grant, DEVICE_A.getPrivate(), context));
        byte[] payload = CryptoUtil.encrypt(TEXT, key, context);
        assertEquals(TEXT, CryptoUtil.decrypt(payload, key, context));
        for (var changed : java.util.List.of(new CryptoUtil.Context(8, 2, 3, 4, 5),
                new CryptoUtil.Context(1, 8, 3, 4, 5), new CryptoUtil.Context(1, 2, 8, 4, 5),
                new CryptoUtil.Context(1, 2, 3, 8, 5), new CryptoUtil.Context(1, 2, 3, 4, 8))) {
            assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decrypt(payload, key, changed));
            assertThrows(GeneralSecurityException.class, () -> CryptoUtil.unwrapGroupKey(grant, DEVICE_A.getPrivate(), changed));
        }
        for (int index : new int[]{0, 12, payload.length - 1}) {
            byte[] corrupt = payload.clone();
            corrupt[index] ^= 1;
            assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decrypt(corrupt, key, context));
        }
        assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decrypt(CryptoUtil.encrypt(TEXT, key), key, context));
        assertThrows(GeneralSecurityException.class, () -> CryptoUtil.unwrapGroupKey(
                CryptoUtil.wrapGroupKey(key, DEVICE_A.getPublic()), DEVICE_A.getPrivate(), context));
        assertEquals(CryptoUtil.MAX_PAYLOAD, CryptoUtil.encrypt("ệ".repeat(2000), key, context).length);
    }
}
