package com.chatapp.user.crypto;

import com.chatapp.common.crypto.CryptoUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/** One local identity per server/account. Never rotate silently on a corrupt or unreadable file. */
public final class DeviceKeyStore {
    public record Identity(UUID uid, KeyPair keys) {
    }

    private DeviceKeyStore() {
    }

    public static Identity loadForServer(String base, String hostAndPort, long userId)
            throws IOException, GeneralSecurityException {
        UUID server = UUID.nameUUIDFromBytes(hostAndPort.getBytes(StandardCharsets.UTF_8));
        return load(Path.of(base, server.toString()), userId);
    }

    static synchronized Identity load(Path directory, long userId) throws IOException, GeneralSecurityException {
        Files.createDirectories(directory);
        Path file = directory.resolve(userId + ".key");
        if (Files.notExists(file)) {
            UUID uid = UUID.randomUUID();
            byte[] privateKey = CryptoUtil.generateDeviceKeyPair().getPrivate().getEncoded();
            byte[] data = ByteBuffer.allocate(16 + privateKey.length)
                    .putLong(uid.getMostSignificantBits()).putLong(uid.getLeastSignificantBits()).put(privateKey).array();
            Path temp = Files.createTempFile(directory, "device-", ".tmp");
            try {
                restrict(temp);
                Files.write(temp, data);
                Files.move(temp, file);
            } catch (FileAlreadyExistsException raced) {
                // Another instance finished first. Use its identity.
            } finally {
                Files.deleteIfExists(temp);
            }
        }
        if (Files.isSymbolicLink(file) || Files.size(file) <= 16 || Files.size(file) > 8192) {
            throw new IOException("Invalid device identity");
        }
        ByteBuffer data = ByteBuffer.wrap(Files.readAllBytes(file));
        UUID uid = new UUID(data.getLong(), data.getLong());
        byte[] der = new byte[data.remaining()];
        data.get(der);
        KeyFactory rsa = KeyFactory.getInstance("RSA");
        RSAPrivateCrtKey key = (RSAPrivateCrtKey) rsa.generatePrivate(new PKCS8EncodedKeySpec(der));
        return new Identity(uid, new KeyPair(rsa.generatePublic(
                new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent())), key));
    }

    private static void restrict(Path file) throws IOException {
        AclFileAttributeView acl = Files.getFileAttributeView(file, AclFileAttributeView.class);
        if (acl == null) {
            Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
        } else {
            acl.setAcl(List.of(AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(acl.getOwner())
                    .setPermissions(EnumSet.allOf(AclEntryPermission.class)).build()));
        }
    }
}
