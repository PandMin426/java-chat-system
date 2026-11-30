package com.chatapp.common.crypto;

import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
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
    private static final byte[] AAD = CryptoUtil.messageAad(401, 701);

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
    void anotherDeviceCannotUnwrap() {
        byte[] wrapped = CryptoUtil.wrapGroupKey(CryptoUtil.generateGroupKey(), DEVICE_B.getPublic());

        assertThrows(GeneralSecurityException.class, () -> CryptoUtil.unwrapGroupKey(wrapped, DEVICE_A.getPrivate()));
    }

    @Test
    void encryptedTextDecryptsToTheSameText() throws Exception {
        SecretKey groupKey = CryptoUtil.generateGroupKey();

        byte[] ciphertext = CryptoUtil.encrypt(TEXT, groupKey, AAD);

        assertEquals(TEXT, CryptoUtil.decrypt(ciphertext, groupKey, AAD));
    }

    @Test
    void everyEncryptionUsesANewIvAndHasTheExpectedLength() {
        SecretKey groupKey = CryptoUtil.generateGroupKey();

        byte[] first = CryptoUtil.encrypt(TEXT, groupKey, AAD);
        byte[] second = CryptoUtil.encrypt(TEXT, groupKey, AAD);

        assertFalse(Arrays.equals(first, second));
        assertEquals(12 + TEXT.getBytes(StandardCharsets.UTF_8).length + 16, first.length);
    }

    @Test
    void wrongGroupKeyCannotDecrypt() {
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, CryptoUtil.generateGroupKey(), AAD);

        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(ciphertext, CryptoUtil.generateGroupKey(), AAD));
    }

    @Test
    void ciphertextMovedToAnotherGroupOrEpochCannotDecrypt() {
        SecretKey groupKey = CryptoUtil.generateGroupKey();
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, groupKey, AAD);

        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(ciphertext, groupKey, CryptoUtil.messageAad(402, 701)));
        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(ciphertext, groupKey, CryptoUtil.messageAad(401, 702)));
    }

    @Test
    void anyChangedByteIsDetected() {
        SecretKey groupKey = CryptoUtil.generateGroupKey();
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, groupKey, AAD);

        for (int i : new int[] {0, 12, ciphertext.length - 1}) {
            byte[] changed = ciphertext.clone();
            changed[i] ^= 1;
            assertThrows(GeneralSecurityException.class, () -> CryptoUtil.decrypt(changed, groupKey, AAD),
                    "byte " + i);
        }
    }

    @Test
    void tooShortCiphertextIsRefused() {
        assertThrows(GeneralSecurityException.class,
                () -> CryptoUtil.decrypt(new byte[27], CryptoUtil.generateGroupKey(), AAD));
    }

    @Test
    void deviceAWritesAndDeviceBReadsThroughTheServerFormats() throws Exception {
        // A gets B's public key as bytes from the server, makes the epoch key and wraps it for B.
        PublicKey bFromServer = CryptoUtil.decodePublicKey(CryptoUtil.encodePublicKey(DEVICE_B.getPublic()));
        SecretKey epochKey = CryptoUtil.generateGroupKey();
        byte[] wrappedForB = CryptoUtil.wrapGroupKey(epochKey, bFromServer);
        byte[] ciphertext = CryptoUtil.encrypt(TEXT, epochKey, AAD);

        // B only has its own private key, the wrapped key and the ciphertext.
        SecretKey bEpochKey = CryptoUtil.unwrapGroupKey(wrappedForB, DEVICE_B.getPrivate());

        assertEquals(TEXT, CryptoUtil.decrypt(ciphertext, bEpochKey, AAD));
    }
}
