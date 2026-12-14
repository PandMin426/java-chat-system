# FEATURE — e2ee-client

| Field | Value |
|---|---|
| Feature name | `e2ee-client` |
| Created | 30/11/2026 |
| Last updated | 14/12/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Round 1 of `e2ee-client`: `CryptoUtil` in `common`, the JDK-only toolbox for group end-to-end encryption. It makes a device key pair (RSA 2048), a group key (AES-256), wraps the group key for one member device with RSA-OAEP, and encrypts / decrypts a group message with AES-256-GCM. Nothing is sent or shown yet. Since Q8 (agreed in PR #26, 14/12) the server makes and wraps the group key in `e2ee-server` (M9); clients only unwrap it and encrypt / decrypt (T13 device key store, T14 group chat).

---

## 2. PURPOSE / USE CASE

- **Actor:** System (UserApp on each member's device); Minh's `TestClient` for server tests.
- **Trigger:** a device logs in for the first time (key pair), a group key epoch starts (group key + wrap for each member), a member reads the epoch key (unwrap), a group message is sent or received (encrypt / decrypt).
- **Goal:** U12.f–g, SD11: group messages are readable only by member devices; the server stores bytes it cannot read.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/common/pom.xml` | `junit-jupiter` test dependency (version from the parent POM) |
| CREATED | `src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java` | `generateDeviceKeyPair`, `encodePublicKey`, `decodePublicKey`, `generateGroupKey`, `wrapGroupKey`, `unwrapGroupKey`, `encrypt`, `decrypt`; constants `KEY_FORMAT_VERSION`, `ENVELOPE_VERSION`, `PAYLOAD_VERSION` (all 1) |
| DELETED | `src/common/src/main/java/com/chatapp/common/crypto/.gitkeep` | Folder no longer empty |
| CREATED | `src/common/src/test/java/com/chatapp/common/crypto/CryptoUtilTest.java` | 12 unit tests |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - no schema change. The bytes below fit the existing `bytea` columns `e2ee_devices.public_key`, `group_key_grants.wrapped_key` and `messages.ciphertext` and their version columns.

### Socket messages
N/A - `CryptoUtil` sends nothing. It fixes the byte formats of these fields in protocol round 3 (sent Base64 in JSON); the paragraph for `protocol.md` goes in with M9:

| Field (command) | Version field = 1 means | Made by |
|---|---|---|
| `publicKey` (`UPLOAD_PUBLIC_KEY`) | `keyFormatVersion`: RSA 2048 public key, X.509 (SubjectPublicKeyInfo) DER | client `encodePublicKey`, server `decodePublicKey` |
| `wrappedKey` (`GET_KEY_GRANTS`) | `envelopeVersion`: 32-byte AES key, RSA-OAEP with SHA-256 and MGF1-SHA-256 | server `generateGroupKey` + `wrapGroupKey`, client `unwrapGroupKey` |
| `ciphertext` (`SEND_MESSAGE` GROUP, `MESSAGE_NEW`) | `payloadVersion`: 12-byte random IV, then AES-GCM output (UTF-8 text + 16-byte tag); no AAD | client `encrypt` / `decrypt` |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21, Maven wrapper dependencies already downloaded (`~/.m2`).

### How to run
```bash
./mvnw -q -o -pl src/common test   # CryptoUtilTest only
./mvnw -q -o verify                # whole project
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `CryptoUtilTest` | 12/12 pass: RSA 2048 and public key encode/decode; non-RSA bytes refused; 32-byte group key; wrap/unwrap; wrap refuses 16- and 24-byte keys, a 32-byte key comes back unchanged; other device cannot unwrap; encrypt/decrypt Vietnamese text with emoji; new IV each time and length 12 + text + 16; wrong key, changed byte (IV, body, tag) and too-short data refused; server wraps the epoch key for A and B, A writes, B reads | PASS |
| 2 | `./mvnw -o clean verify` | exit 0; other modules' tests still pass | PASS |
| 3 | Mutation check: disable the key check in `wrapGroupKey`, run `CryptoUtilTest` | `wrapAcceptsOnly32ByteGroupKeys` fails; code restored and tests pass again | PASS |

---

## 6. TECHNICAL NOTES

- OAEP parameters are set with `OAEPParameterSpec` because Java's `OAEPWithSHA-256AndMGF1Padding` keeps SHA-1 for MGF1; another implementation would not open the wrapped key.
- A new random 12-byte IV is made for every `encrypt`; reusing an IV with the same GCM key would break the encryption.
- `decodePublicKey`, `unwrapGroupKey` and `decrypt` read data from outside and throw `GeneralSecurityException` when it is wrong (the later group chat screen can show "cannot decrypt"). Key generation, wrap and encrypt only fail if the JDK lacks RSA/AES, so they throw `IllegalStateException`.
- `wrapGroupKey` refuses a key that is not a 32-byte AES key with `IllegalArgumentException` (caller error); `unwrapGroupKey` also refuses one, as data from outside.
- One shared `SecureRandom`; a new `Cipher` per call (Cipher is not thread-safe).
- Networking: none. No WebSocket.

### Changes from the original plan
Iteration 1: `decodePublicKey` also throws `GeneralSecurityException` (it reads server data), and a 12th test checks that non-RSA bytes are refused.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Q8: the server makes the group key, so this is not end-to-end in the strict sense; the report says so. Byte limits for server-side checks are written into `protocol.md` with M9.
- The private key is not saved anywhere yet (`DeviceKeyStore`, T13); a key pair lives only in memory.
- Not wired to any screen or command yet (M9 server, T14 group chat).
