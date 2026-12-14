# PLAN — e2ee-client

| Field | Value |
|---|---|
| Feature name | `e2ee-client` |
| Created | 30/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (30/11/2026) |

---

## 1. SUMMARY

Round 1 of `e2ee-client` (roadmap 02/12, done early on 30/11): `common/crypto/CryptoUtil`, the set of JDK-only functions that group end-to-end encryption needs. It creates a device key pair (RSA-OAEP 2048) and a group key (AES-256), wraps / unwraps the group key for each member's device, and encrypts / decrypts a group message (AES-256-GCM). It has unit tests and no network or UI. Serves U12.f–g (SD11). The device key store, the group key flow and the group chat screens are later rounds (05/12–06/12).

---

## 2. INPUT / OUTPUT

### Input
- Message text, a group key, the group's `conversationId` and the key epoch's `epochId`.
- A group key and a member device's public key (to wrap), or the wrapped bytes and the device's private key (to unwrap).
- Public key bytes received from the server (`GET_MEMBER_KEYS`).

### Output / Expected result
- `encrypt` gives the bytes sent as `ciphertext` with `payloadVersion = 1`; `decrypt` gives back the same text, or fails when the key, the group/epoch or a single byte is wrong.
- `wrapGroupKey` gives the bytes sent as `wrappedKey` with `envelopeVersion = 1`; only the matching private key unwraps it.
- `encodePublicKey` gives the bytes sent as `publicKey` with `keyFormatVersion = 1`; `decodePublicKey` reads them back.

---

## 3. SCOPE

### In scope
- `src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java`: `generateDeviceKeyPair`, `encodePublicKey`, `decodePublicKey`, `generateGroupKey`, `wrapGroupKey`, `unwrapGroupKey`, `messageAad`, `encrypt`, `decrypt`, version constants.
- `CryptoUtilTest` (JUnit 5) in `common`.
- `junit-jupiter` test dependency in `src/common/pom.xml` (managed version from the parent POM).

### Out of scope
- Saving the private key on the device (`DeviceKeyStore`, 05/12), `E2eeApi`, the group key flow (`GROUP_KEY_ROTATED`, grants, epochs), encrypting / decrypting in the group chat screen (06/12).
- Making `javafx-controls` optional in `common` (already done on `feature/socket-client`).
- Any server code, protocol text, or private-key encoding.
- 1-1 chat encryption (not required: E2EE is for group chats, U12.g).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Algorithms as in the roadmap code map: RSA-OAEP 2048 for device keys, AES-256-GCM for messages, JDK `javax.crypto` / `java.security` only. | CONFIRMED |
| 2 | ASSUMPTION | `payloadVersion = 1`: `ciphertext` = 12 random bytes (IV) followed by the AES-GCM output (encrypted text + 16-byte tag). The draft protocol has a single `ciphertext` field, so the IV travels inside it. Plaintext = the message text in UTF-8. | CONFIRMED |
| 3 | ASSUMPTION | `keyFormatVersion = 1`: `publicKey` = RSA 2048 public key in X.509 (SubjectPublicKeyInfo) DER, what Java's `getEncoded()` gives. | CONFIRMED |
| 4 | ASSUMPTION | `envelopeVersion = 1`: `wrappedKey` = the 32 AES key bytes encrypted with RSA-OAEP, SHA-256 and MGF1-SHA-256, set explicitly with `OAEPParameterSpec` (Java's default MGF1 hash is SHA-1). | CONFIRMED |
| 5 | ASSUMPTION | Each message is bound to its group and key epoch: AAD = UTF-8 of `"<conversationId>:<epochId>"`. A ciphertext copied into another group or epoch does not decrypt. | REPLACED (iteration 2: no AAD) |
| 6 | ASSUMPTION | `decrypt` and `unwrapGroupKey` throw `GeneralSecurityException` when the data is wrong or was changed, so the screen can show "cannot decrypt" later. Errors that cannot happen on a standard JDK (missing algorithm) become `IllegalStateException`. | CONFIRMED |
| 7 | ASSUMPTION | Branch `feature/e2ee-client` is created from `main` (not from the UI branches), so the PR does not wait for them. `src/common/pom.xml` gets the same `junit-jupiter` lines as `feature/socket-client`; a small merge conflict there is expected and kept trivial. | CONFIRMED |
| 8 | QUESTION | Assumptions 2–5 fix byte formats Minh's server stores and his `TestClient` will use (04/12). Tell Minh on PR #10 (round 3 is his file)? User 30/11: Trang tells Minh directly, nothing more is posted on PR #10. | RESOLVED |

---

## 5. APPROACH

### Step 1: Test dependency
- **Action:** add `junit-jupiter` (test scope, version from the parent) to `src/common/pom.xml`.
- **Verify:** `./mvnw -q -o -pl src/common test` runs (0 tests is fine at this point).

### Step 2: `CryptoUtil`
- **Action:** a `final` class with static methods and constants `KEY_FORMAT_VERSION = 1`, `ENVELOPE_VERSION = 1`, `PAYLOAD_VERSION = 1`. One shared `SecureRandom`. `Cipher` instances created per call (they are not thread-safe).
- **Verify:** compiles with `./mvnw -q -o -pl src/common compile`.

### Step 3: Unit tests
- **Action:** `CryptoUtilTest`: (a) RSA key is 2048 bits and the public key survives encode/decode; (b) group key is 32 bytes; (c) wrap → unwrap gives the same key; (d) another device's private key cannot unwrap; (e) encrypt → decrypt gives the same Vietnamese text with emoji; (f) two encryptions of the same text differ (random IV) and the length is 12 + text bytes + 16; (g) wrong key fails; (h) wrong group or epoch (AAD) fails; (i) one changed byte fails; (j) data shorter than an IV + tag fails; (k) full flow: A wraps the key for B's decoded public key, B unwraps and reads A's message.
- **Verify:** `CryptoUtilTest` all pass; `./mvnw -q -o verify` exit 0 (all old tests still pass).

### Alternatives considered
- Separate `iv` field in the protocol: rejected for now, the draft has one `ciphertext` field and the version number covers the layout.
- No AAD: simpler, but a server bug could show one group's message in another; AAD costs one parameter.
- Bouncy Castle or another library: not needed, the JDK has everything; the roadmap says JDK only.

---

## 6. FILES TO CREATE / MODIFY

This list is the boundary of the change (Rule 11). To touch a file that is not listed, first add an iteration entry in section 10 and update this table.

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/common/pom.xml` | `junit-jupiter` test dependency |
| CREATE | `src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java` | Key pair, group key, wrap/unwrap, encrypt/decrypt, AAD, versions |
| DELETE | `src/common/src/main/java/com/chatapp/common/crypto/.gitkeep` | Folder no longer empty |
| CREATE | `src/common/src/test/java/com/chatapp/common/crypto/CryptoUtilTest.java` | Unit tests (a)–(k) |
| CREATE | `docs/frontend/ai/e2ee-client/e2ee-client.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- JDK 21 `java.security`, `javax.crypto` — RSA, OAEP, AES-GCM, `SecureRandom`.
- JUnit 5.11.4 (already managed in the parent POM) — tests.

### Depends on other features
- None. Later rounds depend on Minh's protocol round 3 and `e2ee-server`.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (it does no networking at all).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Minh picks other byte formats for round 3 | MEDIUM | Formats are named by version numbers in one class; question 8 tells him early |
| OAEP hash mismatch between Java defaults and other code | LOW | `OAEPParameterSpec` set explicitly; test (k) runs the full wrap → unwrap path |
| IV reused with the same key (breaks GCM) | HIGH if it happened | New random 12-byte IV for every `encrypt`; test (f) checks two encryptions differ |
| Merge conflict in `src/common/pom.xml` with `feature/socket-client` | LOW | Same lines on both branches; resolve by keeping one copy |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

The feature is DONE only when every criterion below has Result `PASS`. Run each check for real (Rule 12). If a check cannot be run, keep `NOT RUN`, state why, and give the user the exact manual steps.

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Keys, wrap/unwrap and encrypt/decrypt behave as in 2 (cases a–k) | `CryptoUtilTest` passes | PASS (12/12) |
| 2 | Wrong key, changed byte and too-short data are refused; wrap refuses a group key that is not 32 bytes | `CryptoUtilTest` cases g, i, j and the wrap check | PASS (iteration 2; mutation check: without the wrap check the 16-byte case fails) |
| 3 | Whole project builds, old tests pass | `./mvnw -q -o verify` exits 0 | PASS (`clean verify`) |

Allowed Result values: `NOT RUN` / `PASS` / `FAIL`. Update the Result as soon as a check is done.

---

## 10. ITERATION LOG

## [ITERATION 1 - 30/11]
**Reason for change:** `decodePublicKey` reads bytes received from the server, which can be wrong just like a ciphertext or a wrapped key.
**Old approach:** only `decrypt` and `unwrapGroupKey` throw `GeneralSecurityException` (assumption 6).
**New approach:** `decodePublicKey` throws it too; one more test (non-RSA bytes are refused), 12 tests instead of 11.
**Impact:** no new file; criteria unchanged.

## [ITERATION 2 - 14/12]
**Reason for change:** Q8 agreed in PR #26: the server makes the group key and wraps it for each member device (M9); clients only unwrap and encrypt / decrypt (T14). Tracking T3 drops AAD. Minh's review on PR #22: wrap accepted a 16-byte key that unwrap then refused.
**Old approach:** AAD `"<conversationId>:<epochId>"` (assumption 5); only `unwrapGroupKey` checked the key length.
**New approach:** `messageAad` removed, `encrypt(text, key)` / `decrypt(payload, key)`; `wrapGroupKey` throws `IllegalArgumentException` unless the key is a 32-byte AES key. Tests: the group/epoch test removed; new test wraps 16 / 24 bytes (refused) and 32 bytes (round trip); the A → B test now has the server wrap the epoch key for both devices. Still 12 tests.
**Impact:** same files; criterion 2 reworded. `main` merged in (work-log conflict only; `junit-jupiter` in `src/common/pom.xml` already came from #17).

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 30/11/2026 |
| Commit message to use | `feat(e2ee-client): add CryptoUtil for group key wrapping and AES-GCM message encryption` |
| Notes | Round 1 done: CryptoUtil + 12 unit tests, JDK only. Byte formats to confirm with Minh (Trang tells him directly). Not done: DeviceKeyStore, E2eeApi, group key flow, group chat (05/12–06/12). |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [e2ee-client.md](./e2ee-client.md)*
