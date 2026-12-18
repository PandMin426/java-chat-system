# PLAN — group-management

| Field | Value |
|---|---|
| Feature name | `group-management` (M8 + T13) |
| Created | 15/12/2026 |
| Owner(s) | Minh |
| Branch | `feature/group-management` from `origin/main` at `c45a48d` |
| Status | `DONE` |
| Plan approved by user | YES (15/12/2026, iteration 4 approved 18/12/2026) |

## 1. SUMMARY

Connect UserApp's existing D01, D04 and S05 screens to ChatServer and PostgreSQL for [UC-22 through UC-26](../requirements-analysis/use-case-specification.md). Cover [User 12.1–12.5](../../tracking.md) (1.5 points) and the group creation actions shared with User 8.2 and 9. M8 also supplies the server side of `ADMIN_KICK` for Trang's T11.

**Q8 is mandatory.** Group messages require end-to-end encryption (E2EE). M8/T13 establishes device identities and the pending key state. M9/T14 must complete client key distribution and encrypted messaging before User 12.6–12.7 can be marked complete.

## 2. INPUT / OUTPUT

### Input

The client sends the existing newline-delimited JSON requests over TCP. The server derives user identity from the current session. The table describes the changes to [protocol v1](../../backend/protocol.md). IDs are positive and member lists contain distinct IDs.

| Command | Payload | Successful response or effect |
|---|---|---|
| `GROUP_CREATE` | `groupName, memberUserIds` | Require at least one eligible invitee other than the creator. Reject duplicate IDs. Return `group` with the creator as ADMIN and invitees as MEMBER. Open S05 by ID. |
| `GET_GROUP_MEMBERS` | `conversationId` | Return `group, items` with user ID, username, name, group role and presence. Only current members of the open group may read the roster. |
| `GROUP_RENAME` | `conversationId, groupName` | Return the updated `group`. Only a group admin can rename it. |
| `GROUP_ADD_MEMBER` | `conversationId, memberUserIds` | Any current member can add eligible users. Return `group` with the new count. |
| `GROUP_SET_ADMIN` | `conversationId, userId, groupRole` | Return the affected `member`. An admin can grant or revoke the role. Keep at least one admin. |
| `GROUP_REMOVE_MEMBER` | `conversationId, userId` | Admin only, no self-removal. End the target's current membership and acknowledge with `{}`. |
| `UPLOAD_PUBLIC_KEY` | `deviceUid, publicKey, keyFormatVersion` | Return `deviceId, deviceUid, authorizedAt, keyFormatVersion` and bind the device to the authenticated session. See Q8 below. |
| `ADMIN_KICK` | `userId, adminToken` | Verify the configured token and account state. Return `{}` after revocation or if already locked/deleted and offline. |

### Output / Expected result

- **D01** opens empty from **Nhóm mới** or with the intended person selected from S06, S07 or the online strip. Search and select by user ID. **D04** excludes current members.
- **S04/S05** show a mixed list of private and group conversations. S05 displays the selected group's name, creation date, member count, presence, roles and permitted actions. Changes survive reopening or login.
- **History** uses `LOAD_HISTORY` with the same cursor rules as private chat. Group records carry `ciphertext, payloadVersion, epochId, senderDeviceId, senderPeriodId`. Only authorized records appear. S05 routes group `MESSAGE_NEW` by conversation ID and deduplicates by message ID. Until T14, show a neutral encrypted-message placeholder and disable group sending.
- **Admin handoff** returns the existing error envelope or ACK. Affected clients see the correct `FORCE_LOGOUT` reason. No AdminApp UI change here.

## 3. SCOPE

### In scope

- M8 handles the six group commands, group reads in `GET_CONVERSATIONS` and `LOAD_HISTORY`, and server-side `ADMIN_KICK`. T13 connects the prototype dialogs, sidebar, S05 and post-login device registration.
- M8/T13 includes the public device registration endpoint needed by T13 and the atomic transition to a new `PENDING` epoch on creation, membership changes or device changes. ChatServer manages authorization and epoch state. Only member devices generate, wrap or unwrap group keys and encrypt or decrypt group text.
- M14 covers the affected protocol rows and positive and rejected requests in `GroupFlowTest`. Use the existing admin group list as a read-only integration check.

### Out of scope

- M9/T14 owns client key issuance, grant retrieval, epoch activation, rotation notifications, key cache, encrypted group sending, delivery and local decryption. These are required follow-up tasks. No plaintext fallback or group search, AI, hide or clear operations.
- `GROUP_LEAVE`, D06, successor selection, automatic group closure, `ADMIN_ONLINE_USERS`, T11 client actions and M11 seed changes. Omit the optional `GROUP_UPDATED` and `GROUP_REMOVED_YOU` pushes. Refresh on entry, successful mutation or loss of access.
- No schema migration, new dependencies, JavaFX redesign, T12 changes or unrelated cleanup.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | QUESTION | **Minimum size.** On 18/12/2026 Minh approved the course minimum for D01 and [baseline §9.4](../../database/design-baseline.md). Creation requires the creator plus **one or more distinct eligible invitees**. Apply this minimum only at creation. D04 still allows adding one user. | RESOLVED |
| 2 | QUESTION | **Q8.** On 15/12/2026 Minh reported that the instructor explicitly requires group E2EE. Follow [baseline §9.5](../../database/design-baseline.md) and [protocol v1](../../backend/protocol.md). Keep device private keys, raw group keys and group message plaintext on member devices. This decision supersedes the server-generated key proposal in [tracking](../../tracking.md) for M9, T14 and C6. | RESOLVED |
| 3 | ASSUMPTION | Use group roles for permissions. An application-wide ADMIN has no implicit group rights. Check blocks in either direction between the acting inviter and each invitee. Existing shared groups remain accessible after a block. | CONFIRMED |
| 4 | ASSUMPTION | Follow the [M8/T13 allocation](../../tracking.md). Keep the existing layout and private chat actions. Reuse supported history rights after removal without providing access to later messages or the live roster. | CONFIRMED |

Both requirements are settled. Iteration 4 supersedes iteration 1 for the minimum group size.

### Required M9/T14 handoff for Q8

1. **M8/T13** — Register only the device public key. Commit the membership or device change with a new `PENDING` epoch. Return `canSend=false` and display a waiting state. Management remains usable. No group message is accepted while pending.
2. **M9/T14** — On `GROUP_KEY_ROTATED` or opening a pending group, an eligible member device calls `GET_MEMBER_KEYS` for the epoch and current recipients. Verify the recipient identities and device keys before distributing secrets. Include registered offline devices and exclude revoked devices and former members.
3. **T14** — UserApp generates one fresh AES-256 key locally with `CryptoUtil`, wraps a copy for each eligible device using RSA-OAEP and calls `UPLOAD_KEY_GRANTS`. The request contains only identifiers, versions and wrapped copies. Never transmit the raw key or device private keys to ChatServer.
4. **M9** — Under the group lock, recheck the caller, pending epoch and exact set of device and membership-period pairs. Reject stale, incomplete or competing batches. Store the complete batch and set `ACTIVE` atomically. If the issuing client disconnects, another eligible device can resume from the current pending epoch. Discard losing keys and fetch the accepted grant.
5. **M9/T14** — Each device obtains only its own authorized `GET_KEY_GRANTS` result and unwraps it locally. Encrypt before sending and authenticate before displaying with AES-GCM. ChatServer checks the current epoch, device and sender period, then stores and forwards ciphertext. A stale send requires a refresh and explicit retry. Never send plaintext or reuse a prior epoch for new messages.

**Required integration evidence for M9/T14** — With real clients A, B and C, demonstrate encrypted send, receive and history. Inspect test frames, server logs and database rows for absence of group plaintext and raw keys. Verify a new member cannot decrypt earlier messages and a removed member or revoked device cannot decrypt subsequent messages. Reject tampered payloads and stale, incomplete or conflicting grant batches. Verify recovery when the first issuer disconnects. These checks remain pending until M9/T14.

## 5. APPROACH

### Step 1 — Align the contract and establish a baseline

- **Action** — Run the baseline tests. Update the group and admin sections of the protocol with the approved decisions, remove obsolete obligations from the active command list and label remaining M9 work as pending. Preserve existing PRIVATE wire fields and constructors. Register new Spring handlers through `CommandHandler` and the existing dispatcher.
- **Verify** — Round-trip PRIVATE and GROUP JSON, verify malformed IDs, invalid roles and unauthenticated group requests fail. Keep private clients and the mock compatible.

### Step 2 — Register devices and prepare pending epochs

- **Action** — Use `CryptoUtil` to create a persistent RSA key pair and device UUID per account and installation outside the repository. Keep the private key local with owner-only access. On successful login, register the public key on the same connection off the FX thread. Check the login ticket before publishing results. On failure, preserve private chat, report the group limitation and allow retry on the next login.
- **Action** — Reuse the current installation for an identical upload. Reject a mismatched key for the same active UID. A new generation revokes the old one and starts a new epoch for every affected open group. Close any unended epoch and create exactly one `PENDING` epoch in the same transaction. Choose a cutover at or after the new device authorization and membership start. Grant issuance and activation happen later in a separate transaction consistent with [Q01](../../../script/queries.sql). Never backfill historical grants.
- **Verify** — Exercise same-device login, first registration after joining, replacement and rollback. Check that only public key material leaves the device at login, superseded epochs are closed, new epochs have no grants and the server rejects early sends.

### Step 3 — Implement group management and reads

- **Action** — Use `FriendService.requireCaller`, recheck the session and account under lock, and validate trimmed names of 1–50 characters. Lock affected users in ID order and then open groups in ID order, consistent with account operations. Require one or more distinct invitees, excluding the creator. Recheck membership, role, target eligibility and `BlockRepository.existsBetween` before writing.
- **Action** — Within one transaction write `conversations`, durable `conversation_members` and current `membership_periods`. On rejoin open a new period and retain personal state. Reject the entire batch if any target fails. Start one pending epoch on creation, batch addition or removal. Commit the change without waiting for a client to issue keys. Renaming and role changes leave keys unchanged.
- **Action** — Merge accessible PRIVATE and GROUP summaries before sorting and paging by last visible activity, falling back to creation time, then descending ID. Support type and ID filters, include new groups without messages and compute unread counts from visible rows before paging. Adapt Q01 grant, device, membership, time, clear and hide checks to history, anchors and previews. Removed users lose live access. Only previously authorized history may be read by ID.
- **Verify** — Compare socket results to committed rows, including simultaneous additions, conflicting role changes, invalid batches, removal and rejoin. Exercise mixed pages and both history directions without leaking message metadata.

### Step 4 — Support the T11 admin request

- **Action** — Read `admin.token` through existing Spring configuration, reject missing, blank or mismatched tokens and never log them. Capture the target session, verify locked or soft-deleted status in PostgreSQL and conditionally remove only that session. Preserve in-flight reply ordering and offline presence notification. Send `FORCE_LOGOUT` with LOCKED or DELETED and close that socket. Preserve REPLACED for normal login replacement.
- **Verify** — Check FORBIDDEN for an invalid token, NOT_FOUND for a missing account, UNAVAILABLE on a database failure and CONFLICT for an active account. Test offline retry, locked and deleted targets. A delayed retry after unlock must leave the new session connected.

### Step 5 — Wire T13 without changing the prototype layout

- **Action** — Pass the selected user or conversation ID through `Navigator` and `MainController`. Preserve the direct-chat action on the online strip and expose **Tạo nhóm** alongside it. Populate `MemberPicker` from `FriendApi.friends()` and `FriendApi.search()`. Deduplicate chips by ID across searches, exclude self and current members, disable duplicate submissions and keep input on failure.
- **Action** — Replace the S04 PRIVATE-only filter and S05 sample rows. Handle GROUP before dereferencing `peer`, including first selection. Open the returned group after a successful create. Bind D04, rename, role changes and confirmed removal to the correct group. Hide unauthorized actions and the unsupported leave flow. Show “Đang chờ thiết lập khóa nhóm” while pending. Keep sending disabled until M9/T14 is integrated and the current device has its valid grant.
- **Action** — Dispatch callbacks on the FX thread. Ignore stale searches, login tickets and responses for a previous group. Detach push listeners when a screen closes. Refresh the list after access loss instead of displaying a stale roster.
- **Verify** — Drive the JavaFX controls with mock responses, then repeat the same actions with three UserApp sessions, a real ChatServer and a disposable database. Verify group IDs, roles and persisted state after reopening.

### Step 6 — Verify and document

- **Action** — Run the checks in section 9. Record actual results, update the protocol implementation table and document the T11 and M9/T14 handoffs. Split implementation commits by responsibility as requested for T12.
- **Verify** — Reconcile the changed files against section 6, inspect test counts and confirm no database tests were skipped. Keep the encrypted send and decrypt milestones open for M9/T14.

### Alternatives considered

- A single preselected invitee must enable creation with a valid name. Keep D01 and D04 count labels distinct.
- Rejected server-issued group keys because even transient access to a raw key violates the confirmed E2EE requirement.
- Reopening the roster after changes avoids two optional push commands. Other clients may need to reopen S05 to see membership updates.

## 6. FILES TO CREATE / MODIFY

Paths are relative to the repository root. Record an iteration before adding other paths.

| Action | File path | Description |
|---|---|---|
| CREATE | `docs/ai/group-management/plan.md` | Decisions and acceptance criteria. |
| MODIFY | `docs/ai/work-log.md` | Session entries and tracker. |
| CREATE | `docs/ai/group-management/group-management.md` | Usage, limits and verification after implementation. |
| MODIFY | `docs/backend/protocol.md` | Command contracts, Q8 decision, exclusions and test status. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Register the six group commands, device upload and admin kick. |
| CREATE | `src/common/src/main/java/com/chatapp/common/protocol/dto/GroupDto.java` | Group, role, roster and device payloads. |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Extend conversation and history records while preserving PRIVATE fields. |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/GroupHandler.java` | Validate and dispatch group and device requests. |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/GroupService.java` | Enforce permissions and transact group changes. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/GroupRepository.java` | Persist memberships, periods, names and roles. |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/GroupKeyService.java` | Authorize device binding and pending epoch transitions only. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/GroupKeyRepository.java` | Persist public device registrations and pending epoch changes. |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/AdminKickHandler.java` | Authenticate T11 calls and verify target status. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/net/SessionRegistry.java` | Conditional revocation of the captured session. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java` | Device binding and reason-aware forced logout. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Pass authenticated session context to list and history operations. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Authorize mixed lists and device-scoped history. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | Page mixed summaries and apply Q01 to group messages. |
| CREATE | `src/user/src/main/java/com/chatapp/user/api/GroupApi.java` | Typed calls for group management and public key upload. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | Read group summary and encrypted payload fields. |
| CREATE | `src/user/src/main/java/com/chatapp/user/crypto/DeviceKeyStore.java` | Persist an account-specific device identity outside the checkout. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Scope registration to the login ticket and handle logout reasons. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Start device registration after successful authentication. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | Open a specific group or dialog with typed context. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | Pass the selected conversation to S05. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | Handle mixed conversations, group pushes and online-strip actions. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | Share group and private sidebar rendering. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | Preselect the S06 user. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | Preselect the S07 user. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/sample/SampleData.java` | Remove only fixtures orphaned by wiring S05, D01 and D04. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MemberPicker.java` | Live suggestions and selected IDs. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/CreateGroupController.java` | Validate and create the group. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/AddMemberController.java` | Submit a batch to the selected group. |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/GroupChatController.java` | Load roster and history, apply permissions and refresh state. |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/CreateGroupDialog.fxml` | Bind name, search, minimum selection and error text. |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/AddMemberDialog.fxml` | Bind target, search, submit and feedback. |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/GroupChatView.fxml` | Bind group details, actions and pending chat state. |
| CREATE | `src/server/src/test/java/com/chatapp/server/GroupFlowTest.java` | Real TCP and PostgreSQL checks including kick and device transitions. |
| CREATE | `src/user/src/test/java/com/chatapp/user/GroupScreensTest.java` | MockServerConnection handlers and JavaFX controls for group flows. |
| CREATE | `src/user/src/test/java/com/chatapp/user/crypto/DeviceKeyStoreTest.java` | Temporary directory tests for key reuse and account separation. |
| MODIFY | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Check the transition from zero to one invitee and back to zero. |
| MODIFY | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Exercise stale registration and force-logout callbacks. |

## 7. DEPENDENCIES

### Libraries / frameworks

Use existing Java 21, JavaFX 21.0.6, Spring Boot 3.4.1, Spring JDBC transactions, Jackson, JCA through `CryptoUtil`, PostgreSQL 17 and JUnit Jupiter 5.11.4. No new Maven dependencies.

### Depends on other features

- M2/M3 supply session ownership, account status, blocks, presence and search. M4 supplies conversation paging and history. Keep M6 private search unchanged.
- PR #22 supplies `CryptoUtil`. Existing [schema](../../../script/schema.sql) supports device generations, membership periods and grants. Message checks require GROUP ciphertext and a matching sender grant. The server-generation comment in `CryptoUtil` is superseded by Q8. M9/T14 must align the client codec and its documentation with the authenticated context in baseline §9.5.
- T11 consumes the kick ACK. M11 can seed member-only groups without ciphertext. M9/T14 own client-issued grants, activation, encrypted sending, delivery and decryption. This work does not depend on T12 or PR #28.

### Technical constraint check (Rule 8)

- [x] Application messages use the existing `java.net.Socket` and `java.net.ServerSocket` TCP connection.
- [x] No WebSocket library or API is planned.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| An unverified device key could receive group secrets | HIGH | M9/T14 must define how clients authenticate the association between a member and a device key, including changes. Test rejection of a substituted key before issuing grants. |
| A group remains pending after the issuer disconnects | HIGH | Keep sends disabled. M9/T14 retries issuance from another eligible client when the group is opened and checks that only one batch wins. |
| A failed batch leaves a partial roster or obsolete grants | HIGH | Lock in a consistent order, use one transaction and inject a failure before commit. |
| A late login or kick affects a replacement session | HIGH | Match the original connection and login ticket, revoke by identity and exercise concurrent replacement. |
| A preview, unread count or cursor exposes unauthorized history | HIGH | Use the same Q01 visibility predicates for each read and test membership gaps and device changes. |
| Group rows have no private peer | MEDIUM | Branch on conversation type before rendering or auto-opening. Test a group as the first and only row. |
| An invitee has never uploaded a key | MEDIUM | Allow membership, omit the grant and rotate when the first device registers. Never issue keys for earlier messages. |

## 9. SUCCESS CRITERIA AND VERIFICATION

Use separate test accounts and a disposable PostgreSQL 17 database initialized from `script/schema.sql` and `script/demo_data.sql`. Set `$config` to the absolute path of a temporary properties file with the test database, an available TCP port, `chat.mock=false` and a nonblank test-only `admin.token`. Run from the repository root.

```powershell
.\mvnw.cmd -B "-Dchat.config=$config" -pl src/server,src/user -am test
.\mvnw.cmd -B "-Dchat.config=$config" clean verify
git diff --check
```

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | D01 requires at least one invitee. | Open from S04, S06, S07 and an online avatar. With a valid name, check that zero invitees disable creation, one or more enable it and removing the last disables it again. Test whitespace and 50/51-character names. Confirm one request per submission. | PASS |
| 2 | Creation is atomic. | Reject zero invitees, self, duplicates, blocked, missing, locked or deleted accounts over TCP. Invalid batches insert nothing. Create as A with B and C. Verify one group, A as ADMIN, B and C as MEMBER and three open membership periods. Also create with B alone alongside an existing PRIVATE pair, then add C. | PASS |
| 3 | Live roster and roles reflect server permissions. | A and B open S05. A renames. B and outsider D cannot rename, and D cannot fetch the roster. Confirm the new name in S13 without modifying AdminApp. | PASS |
| 4 | Members can add eligible users. | B adds D alone through D04. Reject duplicates and a batch containing one blocked target. Race two adds for the same user. Check a single open period and one rotation per successful batch. | PASS |
| 5 | Only group admins can change roles and remove others. | Reject a direct member request. Promote B, verify the badge and remove D as B. Reject self-removal and demotion of the last admin. Verify rename and role changes do not rotate keys. | PASS |
| 6 | Removal and rejoin preserve access boundaries. | Confirm D loses sidebar and roster access. Re-add D. Verify a fresh period, preserved private state and no visible messages or grants from the gap. | PASS |
| 7 | Device registration respects account and session boundaries. | Use a temporary key directory. Test same-device reuse, mismatched key, a late login reply, registration failure and device replacement. Check that the new device receives no historical grants and the old generation cannot fetch new history. | PASS |
| 8 | Membership changes and pending epochs commit together. | After group creation, an add, removal or device change, verify one unended PENDING epoch, zero grants for it, `canSend=false` and rejection of plaintext, pending and previous-epoch sends. Force epoch creation to fail and verify the membership or device change rolls back. | PASS |
| 9 | Mixed lists and group history respect Q01. | Seed authorized encrypted fixtures with different visibility. Test empty groups, type/ID filters, tied timestamps, unread totals, both cursor directions and inaccessible anchors. No group plaintext or private preview leaks. | PASS |
| 10 | S05 handles the correct conversation. | Simulate duplicate group pushes, switch groups during a request and reopen S05. Expect one placeholder per visible ID, no stale rows, no duplicated listeners and no group send. Private chat still works. | PASS |
| 11 | Kick is authorized, idempotent and session-specific. | Check valid lock/delete, offline retry, blank/wrong token, active and missing targets, database failure and unlock/relogin. Observe ACK, reason and session ownership. | PASS |
| 12 | Regression and manual integration pass. | Run both Maven commands with no skipped DB tests. Exercise create, add, promote, rename and remove with three real clients. Reopen after login, inspect S13 and rerun private chat and navigation checks. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 15/12]

**Reason for change** — Minh confirmed the existing creation rule during plan review.

**Old approach** — The draft proposed accepting a single invitee.

**New approach** — Keep the creator plus at least two other eligible users in D01 and on the server.

**Impact** — Criteria 1–6 use A, B and C as founding members and D as the later invitee. No additional implementation files are required. Q8 was still open at this iteration.

## [ITERATION 2 - 15/12]

**Reason for change** — Minh relayed the instructor's explicit E2EE requirement.

**Old approach** — ChatServer would generate the group key, wrap it and activate an epoch during each membership transaction.

**New approach** — ChatServer commits a pending epoch. An eligible member device prepares the wrapped keys. ChatServer activates the epoch only after accepting a complete batch. Group plaintext and unwrapped keys remain on member devices.

**Impact** — M8/T13 covers registration, membership and pending epochs. Criteria 7–8 test that boundary. Section 4 specifies the M9/T14 handoff and the remaining E2EE checks. The creation minimum and M8/T13 file list are unchanged.

## [ITERATION 3 - 15/12]

**Reason for change** — The live screens removed the last callers of six group and sidebar fixtures and one message factory. Rule 11 requires removing newly unused code.

**Old approach** — Leave all of SampleData unchanged.

**New approach** — Delete only these newly orphaned definitions. Preserve the transfer-admin fixtures and unrelated samples.

**Impact** — Add SampleData.java to section 6. No new behavior or command.

## [ITERATION 4 - 18/12]

**Reason for change** — Trang reproduced a rejection for User 12.1 in [PR #29](https://github.com/PandMin426/java-chat-system/pull/29#issuecomment-7812423188). Minh approved the [course requirement](../../Final_Project_He_Thong_Chat_Chi_Tiet.md#L295) on 18/12.

**Old approach** — Require two invitees. D01 and D04 also inferred their count labels from the minimum, so changing only the threshold would change the D01 label.

**New approach** — Both dialogs require a selection. Pass the count label explicitly. Keep server eligibility checks, GROUP identity, the creator's ADMIN role and the PENDING epoch. GroupHandler rejects an empty list before the service. Update its error text and rely on the shared checkInvites validation in the service. No schema, dependency or E2EE changes.

**Impact** — Recheck criteria 1 and 2. Keep the 15/12 evidence for unchanged features. Add the following work to section 6.

1. Reproduce the old behavior in GroupFlowTest.java, GroupScreensTest.java and NavigationTest.java. Check a single invitee, rejection of empty, self and duplicate selections, PRIVATE coexistence, roles, PENDING and adding a third member.
2. Update GroupHandler.java, GroupService.java, CreateGroupController.java, MemberPicker.java, AddMemberController.java and CreateGroupDialog.fxml. Verify the affected tests, real UserApp flow and PostgreSQL 17 Maven clean verify with no skipped tests.
3. Align docs/backend/protocol.md, docs/database/design-baseline.md, docs/ai/requirements-analysis/use-case-specification.md, docs/project_roadmap.md, docs/tracking.md, both group-management documents and docs/ai/work-log.md. Check active rules and distinguish #29 from #30. Defer integration with other branches.

## [ITERATION 5 - 18/12]

**Reason for change** — Minh approved integration after #32–#35. Both branches add commands, navigation and screen state.

**Old approach** — Verify the creation fix on the isolated #29 branch.

**New approach** — Merge main while retaining search navigation and group actions in Navigator.java and MainController.java, both states in ChatController.java, shared reads in ChatApi.java and the combined command list in MessageType.java and docs/backend/protocol.md. Update ChatService.recent for the private history signature. Merge docs/ai/work-log.md with all entries.

**Impact** — Run clean verify with PostgreSQL 17.12 before merging. Record results in the feature notes. Leave key distribution to #30.

## 11. FINAL RESULT

| Field | Value |
|---|---|
| Completion date | 15/12/2026, iteration 4 verified 18/12/2026 |
| Commit messages to use | `feat(group-server): manage group membership and roles over TCP` and `feat(group-ui): connect D01, D04 and S05 to group commands`. Keep device registration, admin kick, tests and documentation separate. |
| Iteration 4 | On 18/12, clean verify passed all 270 tests. A real UserApp connected over TCP to ChatServer on PostgreSQL 17.12 and created a group with one invitee, then added another. |
| Original results | Approved M8 and T13 scope verified on PostgreSQL 17 with three UserApp processes and a signed-in S13 view. The module suite passed 228 tests and clean verify passed 269 with zero skips. Client-issued group grants and encrypted send/receive remain mandatory in M9/T14. |

See [the feature description](./group-management.md) for the implemented command contracts and verification evidence.
