# FEATURE — group-management

| Field | Value |
|---|---|
| Feature name | `group-management` (M8 + T13) |
| Created | 15/12/2026 |
| Last updated | 18/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

UserApp manages groups through the existing TCP connection. ChatServer persists roles, membership periods and public device identities in PostgreSQL. The group composer stays disabled until M9/T14 implements client-issued keys and authenticated encryption.

---

## 2. PURPOSE / USE CASE

- **Actor** — A signed-in user, a group admin or the AdminApp client for session revocation.
- **Trigger** — Click **Nhóm mới**, use **Tạo nhóm** beside a friend or a search result, or right-click an online avatar. Selecting a group in the conversation list opens S05.
- **Goal** — Create a group with at least one other person. Two users can have both a GROUP and a PRIVATE conversation with separate IDs. Any member can add users. Group admins can rename, change roles and remove other members. The last admin cannot step down.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `docs/ai/group-management/plan.md` | Records the approved boundary, iterations, validation commands and results. |
| MODIFIED | `docs/ai/work-log.md` | Tracks implementation, fixes, verification and commit status. |
| CREATED | `docs/ai/group-management/group-management.md` | Describes the delivered server and client behavior. |
| MODIFIED | `docs/backend/protocol.md` | Defines group requests, device binding, admin ACKs and the remaining E2EE commands. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Adds command identifiers for group management, key registration and admin revocation. |
| CREATED | `src/common/src/main/java/com/chatapp/common/protocol/dto/GroupDto.java` | Defines group results, roster members and the public device response. |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Carries group summaries and ciphertext metadata alongside the existing private records. |
| CREATED | `src/server/src/main/java/com/chatapp/server/handler/GroupHandler.java` | Validates payload fields, role values, unique positive IDs and trimmed group names. |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/GroupService.java` | Serializes membership and role changes and keeps the last admin. |
| CREATED | `src/server/src/main/java/com/chatapp/server/repository/GroupRepository.java` | Stores personal membership state, distinct join periods and current roles. |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/GroupKeyService.java` | Validates RSA public keys, reuses active registrations and rotates affected epochs. |
| CREATED | `src/server/src/main/java/com/chatapp/server/repository/GroupKeyRepository.java` | Locks open groups in ID order and persists device generations and epoch boundaries. |
| CREATED | `src/server/src/main/java/com/chatapp/server/handler/AdminKickHandler.java` | Checks the configured token and committed account status before revocation. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/net/SessionRegistry.java` | Revokes only the captured login and publishes offline presence. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java` | Binds the device ID and delivers a pending logout reason after an in-flight response. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Passes the authenticated session to both conversation reads and shares validation helpers. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Uses the session device for summary, cursor, history and unread queries. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | Applies the same visibility rules before ordering, counting or paging group messages. |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/GroupApi.java` | Provides typed calls to the six management commands and the public-key endpoint. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | Decodes group rows and ciphertext metadata on the existing chat connection. |
| CREATED | `src/user/src/main/java/com/chatapp/user/crypto/DeviceKeyStore.java` | Stores the installation UUID and RSA private key in a restricted per-account file. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Registers keys asynchronously on the login socket and handles logout reasons by ticket. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Starts registration only after the accepted login response. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | Passes a selected invitee, group ID or roster to the target view and closes dialogs at logout. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | Installs the selected group in the existing chat area. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | Routes mixed rows, preserves private chat and adds a context action on online avatars. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | Renders group summaries without a private peer or plaintext preview. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | Preselects the friend in D01. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | Preselects the search result in D01. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/sample/SampleData.java` | Removes six obsolete fixtures and the group-only message factory. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MemberPicker.java` | Filters candidates, tracks selected IDs across searches and ignores late replies. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/CreateGroupController.java` | Checks the group name and invitee count, then opens the created group. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/AddMemberController.java` | Submits the selected batch and refreshes the parent roster. |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/GroupChatController.java` | Displays current members, role-specific actions and ciphertext placeholders. |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/CreateGroupDialog.fxml` | Connects the creation fields, validation and submit action. |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/AddMemberDialog.fxml` | Shows the selected group and binds search, submit and error feedback. |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/GroupChatView.fxml` | Connects group details and disables the composer while key delivery remains pending. |
| CREATED | `src/server/src/test/java/com/chatapp/server/GroupFlowTest.java` | Exercises PostgreSQL, TCP, revocation, races, rollback and device-scoped reads. |
| CREATED | `src/user/src/test/java/com/chatapp/user/GroupScreensTest.java` | Drives JavaFX controls with simulated responses, failures and pushes. |
| CREATED | `src/user/src/test/java/com/chatapp/user/crypto/DeviceKeyStoreTest.java` | Checks local key reuse, isolation, wrapping round-trip and corrupted files. |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Checks D01 minimum selection and removal of a selected chip. |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Tests revocation during registration and preservation of the session after a rejected upload. |

---

## 4. DATA AND PROTOCOL

### Database changes

No schema migration. Group creation and additions write `conversations`, `conversation_members` and `membership_periods` as applicable. Removal ends a period. Rejoining creates a fresh period and retains personal read state. The same transaction closes the previous epoch and inserts a pending row into `group_key_epochs`. Device registration writes `e2ee_devices` and affects every open group of that account. Existing `group_key_grants` determine visibility of encrypted `messages` together with the device, membership and time boundaries in [Q01](../../../script/queries.sql).

### Socket messages

The [protocol](../../backend/protocol.md) uses one UTF-8 JSON frame per line. An authenticated session supplies the actor and registered device. Each response echoes the request ID.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GROUP_CREATE` | User → Server | groupName, one or more distinct memberUserIds excluding the creator | group including the creator's ADMIN role |
| `GET_GROUP_MEMBERS` | User → Server | conversationId | group and items with roles and presence |
| `GROUP_RENAME` | User → Server | conversationId, groupName | group |
| `GROUP_ADD_MEMBER` | User → Server | conversationId, memberUserIds | group after the entire batch commits |
| `GROUP_SET_ADMIN` | User → Server | conversationId, userId, groupRole | member |
| `GROUP_REMOVE_MEMBER` | User → Server | conversationId, userId | empty object |
| `UPLOAD_PUBLIC_KEY` | User → Server | deviceUid, publicKey, keyFormatVersion | deviceId, deviceUid, authorizedAt, keyFormatVersion |
| `GET_CONVERSATIONS` | User → Server | optional ID, type and page fields | mixed page ordered by visible activity and ID |
| `LOAD_HISTORY` | User → Server | conversationId, optional before/after cursor and limit | visible rows, cursors and unread count |
| `MESSAGE_NEW` | Server → User | message | S05 filters by group and deduplicates IDs. Group delivery was simulated. |
| `ADMIN_KICK` | Admin → Server | userId, adminToken | empty object when locked or deleted, including offline retry |
| `FORCE_LOGOUT` | Server → User | reason | closes the old session with LOCKED, DELETED or REPLACED |

---

## 5. HOW TO RUN / TEST

### Prerequisites

- Java 21, Maven 3.9.9, the existing JavaFX dependencies and PostgreSQL 17. Use an isolated test database initialized from [schema.sql](../../../script/schema.sql) and [demo_data.sql](../../../script/demo_data.sql).
- Run from the repository root. Set `$mvn` to the local Maven executable and `$tmp` to the directory holding the disposable `chat.properties`. Provide `db.url`, `db.user`, `db.password`, `chat.host`, a free `chat.port`, `chat.mock=false` and a temporary `chat.deviceDir`. GroupFlowTest supplies its own token. A deployed ChatServer requires a nonblank `admin.token` for T11.
- Offline Maven requires cached artifacts. The integration suites use the explicit configuration to run database tests.

### How to run

```powershell
$env:MAVEN_OPTS = '-XX:TieredStopAtLevel=1'
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" -pl src/server,src/user -am test
& $mvn -B -o '-DargLine=-XX:TieredStopAtLevel=1' "-Dchat.config=$tmp/chat.properties" "-Dmaven.repo.local=$HOME/.m2/repository" clean verify
git -c core.safecrlf=false diff --check
```

### Integration after #32–#35

On 18/12 the combined branch passed 320 tests on PostgreSQL 17.12 (23 common, 175 UserApp, 67 AdminApp and 55 ChatServer) with no skips. The private AI context now uses the same device-free history lookup as private search. Group history still checks the requesting device.

### How to test

On 18/12/2026, `clean verify` passed 270 tests with zero failures, errors or skips (23 common, 157 UserApp, 41 AdminApp and 49 ChatServer). The new TCP test verified that a two-person group can coexist with an existing private chat and that adding a third person rotates the pending epoch.

To reproduce the 18/12 JavaFX check on a fresh demo database, log in as `demo_an`, open **Nhóm mới**, enter a name and search for `demo_binh`. Select only that user. D01 enables creation and S05 shows two members waiting for keys. Add `demo_chi` in D04. S05 now shows three members. This check ran with the actual UserApp and ChatServer over TCP on PostgreSQL 17.12. Message encryption is verified separately in #30.

On 15/12/2026 the module suite passed all 228 tests. Full `clean verify` passed 269 tests on 15/12/2026 with no failures, errors or skips (23 common, 157 UserApp, 41 AdminApp and 48 ChatServer). Three separate JavaFX clients exercised the management sequence against one ChatServer and PostgreSQL. A signed-in AdminApp S13 view verified the final metadata.

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | Open D01 from the sidebar, avatar menu, S06 and S07. Change selections and try whitespace, 50 and 51 characters. Submit twice and retry a rejected request. | The intended user is preselected. One or more invitees and a valid name enable creation. Removing the last invitee disables it. Rejection preserves input. | PASS |
| 2 | In GroupFlowTest, open a PRIVATE chat with B, create a group with B alone and add C. Also try invalid batches and initial creation with both B and C. | The new group has a distinct ID, A as ADMIN and B as MEMBER. Adding C rotates the pending epoch. The PRIVATE ID stays unchanged. Invalid batches save nothing. | PASS |
| 3 | Rename as A. Try again as a member and an outsider. Read the renamed group from S13. | Only the admin succeeds. The outsider cannot read the roster. S13 shows the new name. | PASS |
| 4 | Add D via B’s D04. Try a blocked batch and race two additions. | A member may add one user. An invalid batch adds nobody and concurrent adds create one period. | PASS |
| 5 | Promote B, remove D as B and race the two admins demoting themselves. | The badge follows promotion. Self-removal is rejected. One admin remains and role changes preserve the epoch. | PASS |
| 6 | Remove a reader, insert messages while absent and re-add the reader. | No live roster or sidebar access while absent. The new period retains prior read state and excludes gap messages. | PASS |
| 7 | Reuse and replace identities. Reject a mismatched upload, disconnect during registration and simulate a server rejection. | The original installation is stable. Stale results cannot restore a session. A new generation inherits no grants. A rejected upload preserves login. | PASS |
| 8 | Inspect PENDING rows. Reject plaintext, pending and prior-epoch sends. Fail after inserting an epoch. | No grant is issued. Both membership changes and device registration roll back on failure. | PASS |
| 9 | Seed grant and ciphertext fixtures. Page mixed and tied rows, filter by ID and type and inspect both cursor directions. | Unauthorized records, previews, unread counts and anchors stay hidden. | PASS |
| 10 | Switch groups immediately, repeat incoming IDs, simulate lost access and reopen S05. | The current view renders each ID once, hides the composer actions and discards the inaccessible roster. | PASS |
| 11 | Kick locked and deleted users. Retry offline and after unlock. Exercise bad tokens, missing accounts and repository failure. | Correct ACKs and reasons arrive. A new session survives. A failed status lookup returns UNAVAILABLE. | PASS |
| 12 | Run both Maven suites and exercise three separate JavaFX clients on one server plus a signed-in S13 view. | The three remaining members include two admins after login. S13 agrees and private messaging works. | PASS |

---

## 6. TECHNICAL NOTES

- User rows are locked in ID order before group rows. New epochs start at a database timestamp obtained after locking. Renames and role changes leave the epoch unchanged.
- Key registration runs outside the FX thread. A local file stores the UUID and PKCS#8 private key under `~/.java-chat-system/devices/{server-uuid}/{userId}.key`. The server UUID derives from the configured host and port. File access is restricted to the owner. A corrupt file fails registration without silently replacing the key.
- Only the public key, installation UUID and format version are submitted. The server reuses an identical active registration and rejects a different key under that active UUID. A replacement starts a new generation with no historical grants.
- AdminApp must commit a lock or soft deletion before requesting revocation. The server captures the target connection before reading the account status. It removes only that connection from the registry.
- Networking uses `java.net.Socket` and `java.net.ServerSocket` for chat. No WebSocket is involved.

### Changes from the original plan

Iteration 1 retained a three-person minimum at creation. Iteration 2 made client-issued end-to-end encryption mandatory. Iteration 3 removed only the sample definitions that lost their final caller during the UI integration. Iteration 4 superseded the initial minimum on 18/12. Both D01 and D04 require one selection and supply their own count labels.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Group sending, client-side key distribution, grant retrieval, activation, decryption and group delivery are pending M9/T14. The history fixtures test access checks with synthetic bytes. They do not demonstrate end-to-end delivery.
- S05 shows placeholders for the latest authorized page. It does not mark encrypted messages as read. Other clients refresh membership and roles when they reopen the group. No live management push, self-leave or transfer workflow is included.
- The private key is stored in an owner-restricted file without a separate passphrase. Changing installation or losing the file can make older history unavailable. A failed registration leaves private chat and management usable. Retry by signing in again.
- Only the server half of the T11 revocation flow is included. The existing AdminApp S13 screen was used for read-only verification.
