# FEATURE — group-e2ee

| Field | Value |
|---|---|
| Feature name | `group-e2ee` |
| Created | 15/12/2026 |
| Last updated | 15/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

## 1. DESCRIPTION

S05 exchanges group text encrypted on member devices for User 12.6 and 12.7. The server stores ciphertext and one wrapped key per eligible device and membership period. It checks authorization when issuing grants, storing messages, resolving history and delivering pushes.

## 2. PURPOSE / USE CASE

- **Actor** — A signed-in group member using the registered installation of UserApp.
- **Trigger** — Open or refresh S05, receive a rotation notification, send a message or load older history.
- **Goal** — Read authenticated text during eligible periods and keep later messages inaccessible to former members and replaced devices.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `docs/ai/group-e2ee/plan.md` | Approved scope, trust model, original decisions and verification record. |
| MODIFIED | `docs/ai/work-log.md` | Session entries and progress for this feature. |
| CREATED | `docs/ai/group-e2ee/group-e2ee.md` | Implementation, test evidence and known limits. |
| MODIFIED | `docs/backend/protocol.md` | Wire examples, v2 encoding, command status and rules for reading and sending. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/crypto/CryptoUtil.java` | Encode the v2 header, wrap and open a group key, authenticate text and reject malformed UTF-8. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Name the three key operations and the rotation event. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/dto/GroupDto.java` | Represent recipients, batches, grants, activation and rotation. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Expose epoch and current membership IDs on GROUP summaries. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/handler/GroupHandler.java` | Validate key requests, bind the registered device and schedule notifications after the response. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Check Base64, allowed fields and encrypted sizes. Route GROUP sends and device-aware reads. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/repository/GroupKeyRepository.java` | Query authorized generations, save grants, activate pending epochs and fetch original grants. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | Compute per-device send eligibility, insert encrypted messages and constrain read markers. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/GroupKeyService.java` | Rotate on device registration, check the full recipient set and compare exact retries. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/GroupService.java` | Identify the group to notify after a removal. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Check the active session, generation, epoch and current membership period during a send. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/PushService.java` | Deliver rotation and encrypted message events to eligible live sessions. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Create and release a cryptographic session with the registered device and login ticket. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/GroupApi.java` | Send grant commands on the bound socket and reject oversized frames before transmission. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | Represent an encrypted send separately from a private text request. |
| CREATED | `src/user/src/main/java/com/chatapp/user/crypto/GroupKeyCache.java` | Share in-flight grant lookups within a login and retain the original grant period. |
| CREATED | `src/user/src/main/java/com/chatapp/user/crypto/GroupEncryption.java` | Validate the directory, wrap keys on the client, reload committed grants and encrypt or decrypt asynchronously. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/GroupChatController.java` | Coordinate setup, refresh, drafts, pagination, read state, subscriptions and duplicate suppression. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | Build a message bubble with the authenticated text, sender and timestamp. |
| MODIFIED | `src/common/src/test/java/com/chatapp/common/crypto/CryptoUtilTest.java` | Test context changes, corrupt ciphertext, wrong versions and the largest allowed payload. |
| MODIFIED | `src/server/src/test/java/com/chatapp/server/GroupFlowTest.java` | Exercise real socket commands, transactions, races, cutovers and user/device access boundaries. |
| CREATED | `src/user/src/test/java/com/chatapp/user/crypto/GroupEncryptionTest.java` | Cover local checks, recipients, cache lifecycle, interrupted issuance and text limits. |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/GroupScreensTest.java` | Exercise the S05 composer, lost acknowledgement, unreadable history and stale callbacks. |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Reject registration completion from a revoked login. |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/GroupChatView.fxml` | Wire the composer, refresh button, scroll view and older-page control. |

## 4. DATA AND PROTOCOL

### Database changes

N/A — no migration. The implementation uses the existing `script/schema.sql` tables. A single transaction under the group lock stores `group_key_grants` and activates the current row in `group_key_epochs`. The GROUP insert leaves `messages.text_content` null. Visibility depends on the original `membership_periods` row, the authorized `e2ee_devices` generation and the grant at the time of the message.

### Socket messages

Each socket carries newline-delimited UTF-8 JSON. See [protocol.md](../../backend/protocol.md) for complete frames.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `UPLOAD_PUBLIC_KEY` | UserApp → server | UUID, X.509 RSA public key and format 1 | Authorized device ID, UID, time and format |
| `GET_GROUP_MEMBERS`, `GET_CONVERSATIONS` | UserApp → server | Group ID or existing list filters | GROUP summary includes epoch, status, current period and send eligibility |
| `GET_MEMBER_KEYS` | UserApp → server | Group ID | Pending epoch, start and eligible recipients including offline devices |
| `UPLOAD_KEY_GRANTS` | UserApp → server | Group ID, epoch and all device/period pairs with wrapped key and version 2 | Accepted epoch, status and activation time |
| `GROUP_KEY_ROTATED` | Server → UserApp | Group, epoch and PENDING or ACTIVE | Refresh the current roster and grant state |
| `GET_KEY_GRANTS` | UserApp → server | Group and epoch | Grant for the caller's device with its original period |
| `SEND_MESSAGE` | UserApp → server | GROUP, conversation, epoch, sender device and period, Base64 ciphertext and payload version 2 | Committed message with sender, ID and database time |
| `MESSAGE_NEW` | Server → UserApp | Encrypted message | Decrypt and merge by message ID in the active group |
| `LOAD_HISTORY`, `MARK_READ` | UserApp → server | Group and paging cursor or message ID | Authorized rows and unread count or updated marker |

## 5. HOW TO RUN / TEST

### Prerequisites

Use Java 21, Maven 3.9.9, JavaFX, a desktop session and PostgreSQL 17 initialized with `script/schema.sql` and `script/demo_data.sql`. Use a disposable database, available loopback ports, a temporary device directory and a test-only admin token. Set `chat.mock=false`. The commands below used a cached Maven distribution as `$mvn` and a disposable directory as `$tmp` with a local `chat.properties` file. Offline mode requires the dependencies to be cached.

### How to run

```powershell
$env:MAVEN_OPTS='-XX:TieredStopAtLevel=1'
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" -pl src/server,src/user -am test
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" clean verify
git -c core.safecrlf=false diff --check
```

The pre-change run used an archive of `8ebbe33` and passed 228 tests in the common, user and server modules. The intermediate module run passed 238 tests. The final clean reactor run passed 282 tests (24 common, 167 user, 41 admin and 50 server) with zero skips.

### Integration on 18/12/2026

The integrated #30 branch passed 333 tests with no failures, errors or skips (24 common, 185 UserApp, 67 AdminApp, 57 server). Two JavaFX processes signed in over TCP on a disposable PostgreSQL 17.12 database loaded from #36. An created a group with Bình alone, opened S05 and exchanged messages in both directions. The two rows had different senders, payload version 2, ciphertext and NULL text. Adding Chi closed the first epoch and activated another. Two registered devices received grants. Locking Bình through the admin DAO and issuing ADMIN_KICK returned Bình to login. The test then unlocked the demo account.

### How to test

The live check used four independent JavaFX JVMs with real login forms, S05 controls, the group API for membership changes and a Spring Boot TCP server. A temporary loopback relay inspected application frames in memory, excluding password frames. The last run stored six encrypted messages across five epochs and checked five installation keys, including the replacement for B. The temporary driver and database were outside the project. The following steps also describe how to repeat the scenarios using test accounts.

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | Run ChatFlowTest, GroupFlowTest and GroupEncryptionTest. Mix text with ciphertext, use zero IDs, bad lengths, non-Base64, v1 and a frame larger than 1 MiB. | PRIVATE stays compatible. Invalid GROUP writes fail and oversized batches stay local. | PASS |
| 2 | Compare ChatRules with the composer for whitespace, 2,000 and 2,001 ASCII characters, 2,000 Vietnamese three-byte characters and 1,000 or 1,001 supplementary emoji. Alter context, nonce, ciphertext and tag. | The stripped UTF-16 limit matches PRIVATE. Altered inputs never render as trusted text. | PASS |
| 3 | Register a device, take it offline and issue grants. Supply a wrong local key, malformed RSA data, unknown user or duplicate device. Change installations. | Registered offline devices receive grants, invalid sets stop locally and a replacement triggers a new epoch. | PASS |
| 4 | Call each key command over TCP with a guest, outsider, unbound or incorrect device and with authorized members. | Only eligible callers can issue. A fetch is tied to the authenticated generation and original period. | PASS |
| 5 | Omit, duplicate or add a grant, race different batches, repeat the winner and inject an activation failure. | One full set wins, identical retries succeed and rollback leaves zero partial rows. | PASS |
| 6 | Disconnect before upload and after commit without consuming the ACK. Ignore queued events and refresh S05 manually. | Pending blocks sends. A second device can issue or open the accepted key. | PASS |
| 7 | Register A, B and C, disconnect C, create the group, exchange A/B messages and reconnect C. Inspect S05 bubbles and push/ACK overlap. | Text appears once, labels show sender and time and C can read both messages. | PASS |
| 8 | Search the test frames, decoded server log, stored grants and messages for a unique text marker, raw keys and their Base64 forms. | GROUP text columns are null. No marker, private key or unwrapped epoch key was found in those samples. | PASS |
| 9 | Add D after the first exchange, send, remove D, send again and re-add D. Race a removal and a send in GroupFlowTest. | D sees only messages in eligible periods. No message commits after its sender's period ends. | PASS |
| 10 | Log B in with a fresh device directory and deliver a new message. In GroupFlowTest, register the old installation again. | Each generation gets a different ID. Neither receives earlier grants and revoked devices leave the directory. | PASS |
| 11 | Page more than 50 messages across epochs, switch groups during grant lookup, simulate conflict, missing ACK, corrupted history and revocation. | Drafts survive send errors, no automatic resend occurs and stale or unreadable messages cannot advance the marker. | PASS |
| 12 | Run clean verify, parse all 91 protocol JSON examples and compare local changes with plan section 6. | All modules including login, PRIVATE, group management and S13 pass. Changes stay within the 29 listed paths. | PASS |

## 6. TECHNICAL NOTES

- The client constructs a 48-byte big-endian header from the domain, version, conversation, epoch, user, device and period. RSA-2048 OAEP with SHA-256 and MGF1-SHA-256 wraps the recipient header and AES-256 key. AES-GCM uses the sender header as associated data, a new 12-byte nonce and a 16-byte tag. The public key format remains 1.
- The issuing client discards its candidate and fetches the committed grant. The cache shares pending reads within one login and checks the original period before a send. Logout closes the cache. The UI ignores detached views and replies for previous login tickets.
- The server checks 29–6,028 decoded bytes. Only a client with a key can enforce the text limit. A bad grant or message stays unreadable. S05 waits for older unread pages and stops at an unverified message before advancing the read cursor.
- Networking uses the existing `java.net.Socket` and `java.net.ServerSocket` connection. No WebSocket or new dependency was added.

### Changes from the original plan

Iteration 1 uses automatic issuance on first registration and replacement. S05 applies the existing private-chat rule after stripping surrounding whitespace. A supplementary character occupies two UTF-16 units.

## 7. KNOWN ISSUES / LIMITATIONS

- The directory is trusted to associate another member's public key with that account. Local format and membership checks cannot independently detect a valid substituted key. There is no manual fingerprint confirmation.
- Members share an epoch key. This authenticates encrypted content under that key without providing individual signatures. The server cannot check that a malicious issuer wrapped the same secret for every recipient.
- A replacement installation cannot recover earlier grants. An interrupted rotation requires an eligible client to open or refresh S05. Historical v1 fixture payloads are unsupported by the v2 reader.
