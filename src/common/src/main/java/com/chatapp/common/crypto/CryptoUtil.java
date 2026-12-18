package com.chatapp.common.crypto;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * Group message encryption helpers (U12.6–12.7, Q8), JDK only. Each device has an RSA-OAEP 2048 key pair; for each
 * group key epoch a member device makes an AES-256 key and wraps it for every member device; members unwrap it and
 * encrypt / decrypt group messages with AES-256-GCM. The server stores only the wrapped keys and ciphertexts.
 */
public final class CryptoUtil {

    /** {@code publicKey}: RSA 2048 public key, X.509 (SubjectPublicKeyInfo) DER. */
    public static final int KEY_FORMAT_VERSION = 1;
    /** {@code wrappedKey}: the 32 AES key bytes encrypted with RSA-OAEP, SHA-256 and MGF1-SHA-256. */
    public static final int ENVELOPE_VERSION = 1;
    /** {@code ciphertext}: 12-byte IV, then the AES-GCM output (UTF-8 text + 16-byte tag). */
    public static final int PAYLOAD_VERSION = 1;

    // Versions 1 above are retained for compatibility tests. Live group traffic requires context binding.
    public static final int GROUP_VERSION = 2;
    public static final int WRAPPED_BYTES = 256;
    public static final int MIN_PAYLOAD = 29;
    public static final int MAX_PAYLOAD = 6028;

    /** Immutable recipient or sender identity. Database IDs are positive and encoded big-endian. */
    public record Context(long conversationId, long epochId, long userId, long deviceId, long periodId) {
        public Context {
            if (conversationId <= 0 || epochId <= 0 || userId <= 0 || deviceId <= 0 || periodId <= 0) {
                throw new IllegalArgumentException("Invalid group context");
            }
        }

        private byte[] header(int domain) {
            return ByteBuffer.allocate(48).putInt(domain).putInt(GROUP_VERSION)
                    .putLong(conversationId).putLong(epochId).putLong(userId).putLong(deviceId).putLong(periodId).array();
        }
    }

    private static final int GRANT = 0x4a43534b;   // JCSK
    private static final int MESSAGE = 0x4a43534d; // JCSM
    private static final int RSA_BITS = 2048;
    private static final int AES_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final String RSA_OAEP = "RSA/ECB/OAEPPadding";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    // Set explicitly: with "OAEPWithSHA-256AndMGF1Padding" Java keeps SHA-1 for MGF1.
    private static final OAEPParameterSpec OAEP_SHA256 = new OAEPParameterSpec(
            "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT);
    private static final SecureRandom RANDOM = new SecureRandom();

    private CryptoUtil() {
    }

    /** A new key pair for this device; the private key never leaves the device. */
    public static KeyPair generateDeviceKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(RSA_BITS, RANDOM);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("RSA not available", e);
        }
    }

    /** Bytes sent as {@code publicKey} ({@link #KEY_FORMAT_VERSION}). */
    public static byte[] encodePublicKey(PublicKey key) {
        return key.getEncoded();
    }

    /** Reads a member's {@code publicKey} received from the server; fails if the bytes are not an RSA key. */
    public static PublicKey decodePublicKey(byte[] encoded) throws GeneralSecurityException {
        return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
    }

    /** A new AES-256 key for one group key epoch. */
    public static SecretKey generateGroupKey() {
        try {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(AES_BYTES * 8, RANDOM);
            return generator.generateKey();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES not available", e);
        }
    }

    /**
     * Bytes sent as {@code wrappedKey} for one member device ({@link #ENVELOPE_VERSION}).
     *
     * @throws IllegalArgumentException if {@code groupKey} is not a 32-byte AES key
     */
    public static byte[] wrapGroupKey(SecretKey groupKey, PublicKey devicePublicKey) {
        byte[] encoded = groupKey.getEncoded();
        if (!"AES".equalsIgnoreCase(groupKey.getAlgorithm()) || encoded == null || encoded.length != AES_BYTES) {
            throw new IllegalArgumentException("Group key must be an AES key of " + AES_BYTES + " bytes");
        }
        try {
            Cipher cipher = Cipher.getInstance(RSA_OAEP);
            cipher.init(Cipher.WRAP_MODE, devicePublicKey, OAEP_SHA256, RANDOM);
            return cipher.wrap(groupKey);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot wrap the group key", e);
        }
    }

    /** Opens a {@code wrappedKey} with this device's private key; fails if it was wrapped for another device. */
    public static SecretKey unwrapGroupKey(byte[] wrappedKey, PrivateKey devicePrivateKey)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(RSA_OAEP);
        cipher.init(Cipher.UNWRAP_MODE, devicePrivateKey, OAEP_SHA256);
        SecretKey key = (SecretKey) cipher.unwrap(wrappedKey, "AES", Cipher.SECRET_KEY);
        if (key.getEncoded().length != AES_BYTES) {
            throw new InvalidKeyException("Group key must be " + AES_BYTES + " bytes");
        }
        return key;
    }

    /** Bytes sent as {@code ciphertext} ({@link #PAYLOAD_VERSION}); a new random IV every call. */
    public static byte[] encrypt(String text, SecretKey groupKey) {
        return seal(text, groupKey, new byte[0]);
    }

    public static byte[] encrypt(String text, SecretKey groupKey, Context sender) {
        return seal(text, groupKey, sender.header(MESSAGE));
    }

    private static byte[] seal(String text, SecretKey groupKey, byte[] header) {
        byte[] iv = new byte[IV_BYTES];
        RANDOM.nextBytes(iv);
        try {
            Cipher cipher = Cipher.getInstance(AES_GCM);
            cipher.init(Cipher.ENCRYPT_MODE, groupKey, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(header);
            byte[] sealed = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
            byte[] payload = Arrays.copyOf(iv, IV_BYTES + sealed.length);
            System.arraycopy(sealed, 0, payload, IV_BYTES, sealed.length);
            return payload;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot encrypt the message", e);
        }
    }

    /** Reads a {@code ciphertext}; fails on a wrong key or any changed byte. */
    public static String decrypt(byte[] payload, SecretKey groupKey) throws GeneralSecurityException {
        return open(payload, groupKey, new byte[0]);
    }

    public static String decrypt(byte[] payload, SecretKey groupKey, Context sender) throws GeneralSecurityException {
        if (payload.length < MIN_PAYLOAD || payload.length > MAX_PAYLOAD) {
            throw new GeneralSecurityException("Invalid message length");
        }
        return open(payload, groupKey, sender.header(MESSAGE));
    }

    private static String open(byte[] payload, SecretKey groupKey, byte[] header) throws GeneralSecurityException {
        if (payload.length < IV_BYTES + TAG_BITS / 8) {
            throw new GeneralSecurityException("Ciphertext too short");
        }
        Cipher cipher = Cipher.getInstance(AES_GCM);
        cipher.init(Cipher.DECRYPT_MODE, groupKey, new GCMParameterSpec(TAG_BITS, payload, 0, IV_BYTES));
        cipher.updateAAD(header);
        byte[] text = cipher.doFinal(payload, IV_BYTES, payload.length - IV_BYTES);
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(text)).toString();
        } catch (CharacterCodingException invalid) {
            throw new GeneralSecurityException("Invalid message encoding", invalid);
        }
    }

    public static byte[] wrapGroupKey(SecretKey key, PublicKey recipient, Context target) throws GeneralSecurityException {
        if (!"AES".equals(key.getAlgorithm()) || key.getEncoded().length != AES_BYTES) {
            throw new InvalidKeyException("Expected AES-256");
        }
        Cipher cipher = Cipher.getInstance(RSA_OAEP);
        cipher.init(Cipher.ENCRYPT_MODE, recipient, OAEP_SHA256, RANDOM);
        cipher.update(target.header(GRANT));
        return cipher.doFinal(key.getEncoded());
    }

    public static SecretKey unwrapGroupKey(byte[] wrapped, PrivateKey device, Context target)
            throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(RSA_OAEP);
        cipher.init(Cipher.DECRYPT_MODE, device, OAEP_SHA256);
        byte[] plain = cipher.doFinal(wrapped);
        try {
            byte[] header = target.header(GRANT);
            if (plain.length != header.length + AES_BYTES ||
                    !Arrays.equals(header, 0, header.length, plain, 0, header.length)) {
                throw new InvalidKeyException("Grant context mismatch");
            }
            return new SecretKeySpec(plain, header.length, AES_BYTES, "AES");
        } finally {
            Arrays.fill(plain, (byte) 0);
        }
    }
}
