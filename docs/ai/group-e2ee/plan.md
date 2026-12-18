# PLAN — group-e2ee

| Field | Value |
|---|---|
| Feature name | `group-e2ee` (M9 + T14 and related M14 checks) |
| Created | 15/12/2026 |
| Owner(s) | Minh |
| Branch | `feature/group-e2ee` from `feature/group-management` at `8ebbe33` ([PR #29](https://github.com/PandMin426/java-chat-system/pull/29)) |
| Status | `DONE` |
| Plan approved by user | YES (15/12/2026) |

---

## 1. SUMMARY

Enable encrypted group messaging in S05 for [User 12.6 (1.00) and 12.7 (0.25)](../../tracking.md#L288), covering the chat and encryption flows in [UC-27 and UC-28](../requirements-analysis/use-case-specification.md). Complete the [M8/T13 handoff](../group-management/plan.md) with device-issued keys, real-time delivery, offline history and the related M14 tests. Minh approved iteration 1 on 15/12/2026.

## 2. INPUT / OUTPUT

### Input

Use the existing authenticated Java TCP session, device registration from PR #29, UTF-8 JSON frames and the [protocol](../../backend/protocol.md). A group key epoch is the period during which a specific set of devices can use one group key. A grant is a wrapped copy for one device and membership period.

| Trigger or command | Input | Result |
|---|---|---|
| Open S05 or refresh a group | Existing conversation and roster reads | Add current `epochId` and `myPeriodId` on eligible GROUP rows. Read `epochStatus` and `canSend`. Preserve PRIVATE serialization. |
| `GROUP_KEY_ROTATED` | Server push with `conversationId, epochId, status` | Invalidate the send state and reload authoritative state. Use PENDING on cutover and ACTIVE after a successful batch so waiting devices can fetch grants. |
| `GET_MEMBER_KEYS` | `conversationId` | Return the current PENDING epoch, start time and eligible recipients with `userId, deviceId, periodId, publicKey, keyFormatVersion`. |
| `UPLOAD_KEY_GRANTS` | `conversationId, epochId, grants[]` with `deviceId, periodId, wrappedKey, envelopeVersion` | Commit the complete accepted set and return `epochId, status, activatedAt`. |
| `GET_KEY_GRANTS` | `conversationId, epochId` | Return only the bound device's authorized grant. Include the grant's original `periodId` to unwrap historical keys after rejoining. |
| `SEND_MESSAGE` GROUP | `conversationId, conversationType, ciphertext, payloadVersion, epochId, senderDeviceId, senderPeriodId` | Return the committed encrypted message to the sender. Deliver `MESSAGE_NEW` only to authorized online recipients. |
| `LOAD_HISTORY` and `MARK_READ` | Existing history cursors or `conversationId, messageId` | Read only Q01-visible ciphertext. Advance the read marker for authenticated, displayed messages. |

### Output / Expected result

- A, B and C open the same group. A sends Vietnamese text. B sees A's name and the original text once. C can sign in later on the same registered device and read it. A sees a confirmed message only after the server acknowledges persistence.
- S05 retains the existing layout, lock indicator and member actions. Handle device keys automatically without a confirmation dialog. Show pending, ready, inaccessible and unconfirmed states in Vietnamese. Keep previews neutral. Disable sending until the bound device has successfully opened its current grant.
- The server handles public keys, membership metadata, wrapped keys and ciphertext. No private key, raw AES key or group plaintext crosses the TCP boundary or enters server logs or database rows.

## 3. SCOPE

### In scope

- **M9** — Add the three key commands, notify clients after committed epoch changes, authorize GROUP sends and delivery, and complete device-aware history and read state.
- **T14** — Automatically validate recipient records, create and wrap keys locally, unwrap authorized grants, cache per login, encrypt outgoing messages and authenticate incoming and historical messages. Recover from missed notifications, stale epochs and an interrupted issuer.
- **M14** — Add positive and rejection tests for these commands, verify three real clients and update the affected protocol rows. Keep commits separate by responsibility.

### Out of scope

- Keep the User 12.1 minimum of one other person from #29. No change to role rules, D01/D04 or PRIVATE behavior. No group search, AI, hide/clear commands, leave, successor, closure or new AdminApp screens. UC-27 mentions personal deletion, which lies outside the approved 12.6–12.7 handoff.
- No server-generated group key, plaintext fallback, cross-device key transfer, backup, recovery secret, multi-device expansion, new dependencies or schema migration. No T12, seed, reporting or packaging work.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | The instructor requires E2EE. Minh confirmed this on 15/12. [Baseline §9.5](../../database/design-baseline.md) and PR #29 supersede the server-issued key proposal in tracking and the old CryptoUtil comment. | CONFIRMED |
| 2 | ASSUMPTION | One active device generation per account. The client relies on the existing server for the account-to-device mapping, membership and routing. A shared group key does not independently prove which member authored a message. | CONFIRMED |
| 3 | QUESTION | On 15/12/2026 Minh chose automatic distribution for both first registration and replacement. UserApp validates the recipient data and wraps the key without asking members to compare fingerprints. | RESOLVED |
| 4 | QUESTION | On 15/12/2026 Minh approved the same 2,000-character limit as private chat. S05 reuses `ChatRules.textError` and sends the stripped value. No change to private chat. | RESOLVED |
| 5 | ASSUMPTION | Extend GROUP summaries and grant replies with the missing context and use the existing rotation push for both states, as proposed in section 2. | CONFIRMED |

Both user decisions are recorded. The revised plan is approved. Automatic key distribution also covers registered offline devices. A member without an authorized device becomes eligible only after registration triggers a new epoch. A valid-looking replacement key supplied by a dishonest directory cannot be independently detected without another trust source. The client still validates cryptographic context and never sends raw group keys to ChatServer.

## 5. APPROACH

### Step 1 — Establish the contract and cryptographic context

- **Action** — Run the baseline on the PR #29 code. Review `CryptoUtil`, which currently wraps raw key bytes and encrypts without associated data. Retain the existing helpers for their existing callers. Add versioned context-bound grant and message formats for the live path. Keep public key format 1. Propose envelope and payload version 2 to distinguish them from the context-free test formats. Update wire examples and reject unknown or downgraded versions.
- **Action** — Encode a domain tag, version and positive IDs unambiguously with fixed-width, big-endian fields. Bind each RSA-OAEP grant to group, epoch, recipient user, device and period inside the wrapped payload. Check that context on unwrap. Use AES-256-GCM with a fresh 12-byte nonce and 16-byte tag. Authenticate group, epoch, sender user, device, period and payload version as [associated data](https://www.rfc-editor.org/rfc/rfc5116.html#section-2.1). Never depend on an ID or timestamp assigned only after send. Match [ChatRules.textError](../../../src/user/src/main/java/com/chatapp/user/api/ChatRules.java) after `strip()`. Reject empty or blank input and values above 2,000 UTF-16 code units before encryption. Count internal spaces. Java `String.length()` counts a supplementary emoji as two units. For well-formed UTF-8 the maximum is 6,000 bytes under this rule. Check 29–6,028 decoded ciphertext bytes including nonce and tag on the server. Only a client with the key can enforce the text limit. Validate decrypted content before displaying it. Preserve the 1 MiB request limit and reject an oversized grant set locally before transmission.
- **Verify** — Round-trip Unicode and boundary inputs. Mutate each context field, nonce, sealed text, tag, wrapped recipient and version. The client must reject all mismatches before rendering. Confirm existing PRIVATE frames are unchanged.

### Step 2 — Issue and activate a complete set of grants

- **Action** — Reuse M8’s committed PENDING epoch. Return keys only to a current eligible member on a bound device. Include authorized offline recipients, exclude revoked devices and ended periods, and check epoch start against authorization and join time. UserApp automatically cross-checks recipient IDs against current membership, validates unique device and period pairs, checks the issuer's own device and key against its local registration and decodes each supported RSA public key. Reject inconsistent, duplicate or malformed entries and refresh stale data before retrying. Never silently drop an eligible device. A valid new or replacement key requires no user action. Never send a private key or raw group key.
- **Action** — Generate one fresh AES-256 key on the issuing UserApp. Wrap it once for every eligible recipient including the issuer. On upload follow the existing account-then-group lock order, recheck session, active membership, device generation, epoch and exact recipient set. Reject missing, extra and duplicate pairs, stale epochs, malformed envelopes and competing batches. Store all grants and activate in one transaction using database times after acquiring locks. An identical retry by a still-eligible caller succeeds only while the accepted epoch remains current. The server cannot inspect opaque grants to prove that all wrap the same key.
- **Verify** — Race two issuers. One complete batch wins. Roll back a simulated failure after grant insertion. Exercise an issuer disconnect before upload and a lost ACK after commit. Another eligible client must be able to recover without keeping a database lock across a network wait.

### Step 3 — Obtain keys and handle changes

- **Action** — Notify current eligible sessions after commit and after device binding where applicable. Re-read state on S05 entry, registration completion, a rotation notification, retry or conflict. Coalesce concurrent requests for the same group and epoch. Treat pushes as hints. If a client is waiting, provide a refresh action to recover from missed pushes or an issuer disconnect. When S05 sees PENDING and registration is ready, start issuance automatically. Refresh is a recovery option only.
- **Action** — On ACTIVE fetch only the current device's grant, including after winning or losing issuance. Discard unaccepted candidate keys. Check historical grants against the original period, grant time, device authorization and activated epoch. Never create grants during a read. Keep decrypted keys in memory by login ticket, device generation, group and epoch. Invalidate current send state on rotation. Drop session material and ignore late callbacks on logout, replacement, kick or connection loss.
- **Verify** — Re-login on the same installation, then replace it. Try adding, removing and re-adding a user. Confirm exact history boundaries and no new grants for prior epochs. Verify that a missing key or failed registration leaves private chat usable.

### Step 4 — Send, receive and display authenticated group messages

- **Action** — Use the private composer validation and warning before encrypting off the JavaFX thread. Disable Send for invalid input and make no send request. Server-side, validate identifiers, size and versions. Reject GROUP text and mixed payloads. Under the group lock recheck open membership, current ACTIVE epoch, sender session, bound device, period and grant. Persist ciphertext only. Use a database send time at or after activation. Deliver after commit, checking the live recipient session and exact device grant again at delivery.
- **Action** — S05 merges ACKs, pushes and history by group and message ID. Decrypt with each row's epoch key. Show sender, time and authenticated text or a neutral failure label. Avoid moving the read cursor over an unreadable gap. Reuse cursor pagination, refresh unread totals and keep PRIVATE sending unchanged. A stale epoch preserves the draft for explicit retry. An uncertain response triggers history reconciliation without automatic resend.
- **Verify** — Exercise push/history overlap, older pages, offline recovery, unauthorized anchors, tampering, a group switch during decryption, and a send racing removal. Confirm no stale callbacks render in the wrong group.

### Step 5 — Validate and document the grading evidence

- **Action** — Run section 9 against disposable accounts. Inspect temporary test frames, logs and rows for unique plaintext markers and test key material without recording secrets in the repository. Update only verified protocol entries and document the limits of shared group keys and reliance on the server directory.
- **Verify** — Reconcile all changed paths against section 6. Require zero skipped database tests, passing PRIVATE and group regression tests and three-client evidence before marking User 12.6 and 12.7 complete.

### Alternatives considered

- Server issuance violates the confirmed Q8 requirement. Minh chose automatic distribution to avoid blocking a group on manual checks. The client relies on the server to associate a public key with the right account.
- Reuse the existing pending/active lifecycle and TCP pushes. Avoid a new coordinator service or a fixed issuer that blocks every other client after disconnect.

## 6. FILES TO CREATE / MODIFY

The following paths form the approved implementation boundary. Record an iteration before changing it.

| Action | File path | Description |
|---|---|---|
| CREATE | `docs/ai/group-e2ee/plan.md` | Record this plan and approvals. |
| MODIFY | `docs/ai/work-log.md` | Record work and progress. |
| CREATE | `docs/ai/group-e2ee/group-e2ee.md` | Document delivered behavior, evidence and limitations after verification. |
| MODIFY | `docs/backend/protocol.md` | Align affected commands, errors, versions, push status and test coverage. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java` | Extend existing helpers with context-bound wrapping and authenticated encryption. Correct the old key-issuer comment. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Register key commands and rotation events. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/dto/GroupDto.java` | Add typed recipient, batch, grant and rotation payloads. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Add optional active epoch and caller period to GROUP summaries while keeping private compatibility. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/handler/GroupHandler.java` | Dispatch authorized key reads and writes. Emit notifications only after successful changes. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Parse strict GROUP sends and authorize group read markers separately from PRIVATE. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/repository/GroupKeyRepository.java` | Query eligible devices and historical grants. Lock epochs and insert and activate a complete batch. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | Expose sender context, persist encrypted messages and apply Q01 to read markers and recipient selection. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/GroupKeyService.java` | Recheck eligibility, enforce exact batch equality and scope grant reads to the session. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/GroupService.java` | Return the affected group and epoch information for committed roster changes. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Handle group sends, device-bound delivery targets and read markers. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/PushService.java` | Recheck the current recipient connection and device and route post-commit events. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Retain successful registration metadata per ticket and release keys at session end. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/GroupApi.java` | Call GET_MEMBER_KEYS, UPLOAD_KEY_GRANTS and GET_KEY_GRANTS. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | Decode group context and provide a ciphertext-only send method. |
| CREATE | `src/user/src/main/java/com/chatapp/user/crypto/GroupKeyCache.java` | Cache authorized unwrapped keys and in-flight lookups in memory within the login. |
| CREATE | `src/user/src/main/java/com/chatapp/user/crypto/GroupEncryption.java` | Validate recipient data automatically and coordinate issuance, wrapped grants, local message encryption and authenticated reads. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/GroupChatController.java` | Connect automatic S05 key setup, readiness, private composer validation, paging, retries, read state and push routing. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | Render authenticated group messages and neutral previews using the current styles. |
| MODIFY | `src/common/src/test/java/com/chatapp/common/crypto/CryptoUtilTest.java` | Exercise version separation, context binding, key mismatches and tampering. |
| MODIFY | `src/server/src/test/java/com/chatapp/server/GroupFlowTest.java` | Extend real TCP and PostgreSQL coverage. Update M8 pending-send expectations for valid versioned frames and retain rejected plaintext checks. |
| CREATE | `src/user/src/test/java/com/chatapp/user/crypto/GroupEncryptionTest.java` | Verify automatic offline grants, malformed recipient data, local key mismatch, cache isolation and competing issuers. |
| MODIFY | `src/user/src/test/java/com/chatapp/user/GroupScreensTest.java` | Replace the unconditional disabled-composer expectation with PENDING, ACTIVE and message-length boundary scenarios. |
| MODIFY | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Verify old key and message callbacks cannot survive session replacement. |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/GroupChatView.fxml` | Bind S05 status and composer without adding verification controls or redesigning the screen. |

## 7. DEPENDENCIES

### Libraries / frameworks

Use Java 21, JCA, JavaFX 21, Spring Boot 3.4, Spring JDBC transactions, Jackson, JUnit Jupiter, Maven and PostgreSQL 17 already in the project.

### Depends on other features

- Start from PR #29 while it is open. Recheck the base after merge and keep a future M9/T14 diff limited to this feature. M8 provides the authenticated device ID, groups, membership periods, PENDING rotation and grant-aware history. PR #22 supplies the current cryptographic helpers.
- Keep the existing [schema](../../../script/schema.sql) and [Q01 queries](../../../script/queries.sql). No dependency on T12, M11 seed changes or another person's open PR.
- Use `chat.mock=false` for end-to-end evidence and isolated device directories to distinguish account reuse from device replacement.

### Technical constraint check (Rule 8)

- [x] Application traffic uses the existing `java.net.Socket` and `java.net.ServerSocket` connection.
- [x] No WebSocket library or API is planned.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| A directory supplies a substituted public key | HIGH | Reject invalid key formats, inconsistent memberships, duplicate targets and a mismatch with the issuer's own local identity. Document the residual risk of a valid key substituted for another account by the trusted directory. |
| Concurrent writers mix grants or keep old send rights | HIGH | Serialize on the group row, check the exact set at commit and reject stale batches and sends. |
| A group stalls after a disconnect | HIGH | Permit another eligible device to query the pending state, issue a complete batch or recover the accepted grant. |
| A replaced device or new period reads unauthorized history | HIGH | Use the bound generation and original period for grants, visibility, unread counts and cursors. Never backfill grants. |
| A delayed callback displays plaintext in another session | HIGH | Check group, login ticket and view revision before rendering. Clear secrets and listeners on detach or session end as appropriate. |
| Replayed, substituted or corrupt data appears as a valid message | HIGH | Bind immutable context, authenticate before display and deduplicate by ID. This does not provide individual signatures or detect every replay by a malicious server. |
| A malformed grant blocks reads | MEDIUM | Fail closed per message and report the failure. The server cannot determine whether a member encrypted the correct secret. |

## 9. SUCCESS CRITERIA AND VERIFICATION

Verified on 15/12/2026. The isolated baseline passed 228 module tests. The final clean build passed 282 tests without skips. [Feature evidence](./group-e2ee.md) includes the four-client run, the exact Maven options and the scope check. Run from the repository root with a disposable PostgreSQL 17 database initialized from `script/schema.sql` and `script/demo_data.sql`. Set `$config` to an absolute temporary properties path with local database settings, a free TCP port, `chat.mock=false`, a temporary device directory and a test-only admin token.

```powershell
.\mvnw.cmd -B "-Dchat.config=$config" -pl src/server,src/user -am test
.\mvnw.cmd -B "-Dchat.config=$config" clean verify
git diff --check
```

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | Compatible wire contract | Run the baseline, round-trip PRIVATE and GROUP frames and reject malformed IDs, unknown versions, invalid Base64, wrong lengths, mixed text/ciphertext and oversized batches. | PASS |
| 2 | Message limits and context binding | Compare S04 and S05 after stripping. Reject blank input and 2,001 ASCII characters without a send. Accept 2,000 ASCII characters, 2,000 copies of a three-byte Vietnamese character and 1,000 supplementary emoji. Reject 1,001 such emoji. Change a grant recipient, header, nonce, tag or encrypted byte and verify the client displays no unauthenticated text. | PASS |
| 3 | Automatic distribution | Use a new group with B registered but offline. Check that B receives a grant and can decrypt after login. Replace B's device and verify automatic rotation without a prompt. Inject a malformed public key, wrong issuer key, duplicate pair and unknown member. No inconsistent batch is uploaded. | PASS |
| 4 | Key command permissions | Test one valid and one rejected call per key command over TCP. Check guest, outsider, unbound session, wrong group, revoked device and another device's grant. Return only the authorized grant. | PASS |
| 5 | Atomic issuance | Submit incomplete, duplicate, extra, stale and simultaneous different batches. Inject failure before activation. Expect zero partial rows, one winning set, and idempotent identical retry while eligible and current. | PASS |
| 6 | Recovery and rotation | Disconnect the first issuer before upload and after commit. Recover from another eligible client with S05 refresh. Drop a push. Verify pending blocks sends and the accepted key is fetched once ready. | PASS |
| 7 | Real group messaging (12.6) | Start A, B, C as separate UserApps. Create the group, activate, send in both directions and verify each sender, text and time exactly once. Disconnect C, send again and re-login C on the same device to read history. | PASS |
| 8 | Data boundary (12.7) | Use a unique test marker. Inspect isolated frames, server logs, message and grant rows for the marker, raw group key and private key in raw and encoded forms. Check GROUP text columns are null. Delete temporary evidence after checks. | PASS |
| 9 | Membership boundaries | Add D after an encrypted message, remove D, send another message and re-add D. Verify access only within eligible periods. Race removal with send. Reject previous-epoch sends and pushes to former members. | PASS |
| 10 | Device boundaries | Replace B's device. Verify rotation, no new-device access to earlier grants, no fresh delivery to the old device, and no new grants after returning to a revoked installation for prior periods. | PASS |
| 11 | History and user interface | Page more than 50 messages across epochs. Replay pushes and switch groups while decrypting. Check unread markers, hidden previews, missing-key labels, draft preservation, logout cleanup and no automatic duplicate send. | PASS |
| 12 | Regression | Run clean verify with no skipped database tests. Confirm group management, private chat, login and AdminApp S13 still work. Validate JSON examples and diff scope. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 15/12]

**Reason for change** — Minh chose automatic distribution and confirmed the same 2,000-character rule as private chat.

**Old approach** — Require explicit fingerprint comparison on first use and replacement, store confirmations and count Unicode code points for group text.

**New approach** — Use the existing registration and membership records, validate keys and recipient context automatically and reuse private composer validation before encryption.

**Impact** — Remove the fingerprint store and planned DeviceKeyStore changes from section 6. No extra S05 confirmation controls. Criteria 2 and 3 now cover the private composer boundaries and automatic issuance. The trust limitation is recorded in sections 4 and 8.

## [ITERATION 2 - 18/12]

**Reason for change** — Integrate #30 after the User 12.1 correction and #32–#35.

**Old approach** — The original branch used the earlier #29 minimum and lacked the private chat tools.

**New approach** — Resolve docs/backend/protocol.md, ChatApi.java and docs/ai/work-log.md. Keep the updated group size, rotation events, private actions and encrypted sends together.

**Impact** — Check Maven clean verify and exercise a two-person group with real TCP clients. Verify storage and document the results in group-e2ee.md.

## 11. FINAL RESULT

| Field | Value |
|---|---|
| Completion date | 15/12/2026 |
| Commit message to use | Separate the protocol, device cryptography, server grants, encrypted delivery, S05, tests and documentation. Suggested feature commits include `feat(group-keys): activate client-issued group grants` and `feat(group-e2ee): send and read encrypted group messages`. |
| Notes | All 12 checks passed. Four JavaFX clients exchanged six encrypted messages across five epochs, including device replacement. Automatic issuance trusts the public-key directory. See [implementation and limitations](./group-e2ee.md). No commit created. |
