# PLAN — friend-server

| Field | Value |
|---|---|
| Feature name | `friend-server` |
| Created | 02/12/2026 |
| Owner(s) | Minh |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (02/12/2026) |

---

## 1. SUMMARY

Tracking M3 implements the friend, request, block, and presence flows for UserApp. It builds on M1 TCP transport and M2 session ownership and covers [UC-07 through UC-13](../../../ai/requirements-analysis/use-case-specification.md#62-bạn-bè) from the agreed use-case specification.

## 2. INPUT / OUTPUT

### Input

- An authenticated UserApp socket. Resolve the acting user from M2's current session registry and use payload IDs as targets.
- `GET_FRIENDS`, `SEARCH_USERS`, `GET_FRIEND_REQUESTS`, and `GET_BLOCKED` with their documented filters and optional pagination.
- `FRIEND_REQUEST_SEND`, `FRIEND_REQUEST_RESPOND`, `FRIEND_REMOVE`, `BLOCK_USER`, and `UNBLOCK_USER` with their documented target IDs or request and action.
- Login, logout, and disconnection events that change whether a user has a current socket.

### Output / Expected result

- List commands return `items`, `page`, `pageSize`, and the filtered `totalItems`. Every response retains the request `type` and `reqId`.
- Invitations return the resulting request, including its terminal status when applicable. Remove, block, and unblock return an empty success object for supported repeat operations.
- Committed changes produce `FRIEND_REQUEST_NEW` or `FRIEND_LIST_CHANGED` for the appropriate current sockets. Actual online/offline transitions produce `FRIEND_STATUS` for online friends.

## 3. SCOPE

### In scope

- Implement the nine M3 socket commands and three pushes from the [merged friend protocol](../../protocol.md#get_friends).
- Query and write the existing `users`, `friend_requests`, `friendships`, and `user_blocks` tables. Enforce actor rights, normalize unordered pairs, and serialize concurrent pair updates.
- Extend the M2 session lifecycle for friend presence while preserving single-session replacement.
- Verify positive, rejected, and concurrent cases through PostgreSQL-backed `FriendFlowTest` and the existing `TestClient`. Coordinate the K2 UserApp check with Trang.

### Out of scope

- UserApp S06/S07/D05 controllers and the TCP adapter belong to Trang's UI work.
- Private chat authorization and delivery belong to M4. M3 stores the directed block edges for M4 to check in either direction.
- Group membership, reporting, admin kick, schema migrations, and release demo data belong to later tasks.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | M2 commit `c01b728` supplies `SessionRegistry`, authenticated sockets, and `TestClient`. The M3 planning branch starts from that commit while PR #15 awaits review. | CONFIRMED |
| 2 | ASSUMPTION | The committed schema and indexes cover M3. Reuse the Q08 eligibility and asymmetric block rules for `SEARCH_USERS`. | CONFIRMED |
| 3 | ASSUMPTION | Use the server's current session state when ordering friends and filtering online-only results. For course-sized data, use Java case and accent normalization for the relevant filters before paging, using the rules in the protocol. The PostgreSQL-backed flow tests verified both modes. | CONFIRMED |
| 4 | QUESTION | Minh approved the S06 display rules on 02/12/2026. Keep an existing locked friend in All as Offline. Omit soft-deleted friends from the live friend lists. Keep a soft-deleted target in Blocked if the caller's block edge still exists, with the D11 display identity and an Unblock action by `userId`. | RESOLVED |

### Approved S06 visibility

| Surface | Rule |
|---|---|
| All friends (`GET_FRIENDS`) | An existing locked friend appears with the normal name and `online: false`, even while an earlier socket is being revoked. Soft-deleted friends are excluded before counting and paging. |
| Online friends (`GET_FRIENDS` with `onlineOnly: true`) | Include connected friends with active, nondeleted accounts. |
| Blocked (`GET_BLOCKED`) | Keep the caller's existing edge to a soft-deleted account. Return its `userId`, `username: null`, and `fullName: "Người dùng đã bị xóa"`. `UNBLOCK_USER` can remove that edge by `userId`. |
| S07 people search (`SEARCH_USERS`) | Exclude locked and soft-deleted accounts under the agreed search rules. |

Existing message history continues to use the D11 display identity for soft-deleted accounts. [Use cases](../../../ai/requirements-analysis/use-case-specification.md#62-bạn-bè) · [D11 identity convention](../../protocol.md#kiểu-dữ-liệu-và-quy-ước-dùng-chung)

## 5. APPROACH

### Step 1 — Route and authorize the nine commands

- **Action** Add `FriendDto`, the M3 message types, and `FriendHandler` through the existing `Dispatcher`. Adapt the M2 auth switch to remain exhaustive after the enum grows. Apply the protocol field names, required types, positive IDs, and page defaults of 1 and 50. Verify that the socket is the current session and that the calling account is eligible before handling each command.
- **Verify** Missing and revoked sessions receive `UNAUTHENTICATED`, invalid fields receive the protocol validation error, and the existing M2 auth tests still pass.

### Step 2 — Implement the four reads

- **Action** Use the approved Q08 access rules for people search. Exclude the caller, locked/deleted targets, and users who blocked the caller. Keep the caller-created edge in `blockedByMe` and apply the private chat eligibility flag without exposing reverse block details. Use a case-insensitive, accent-sensitive substring for `SEARCH_USERS` with at least two trimmed characters. Apply optional accent-insensitive filtering for `GET_FRIENDS`, `GET_FRIEND_REQUESTS`, and `GET_BLOCKED`. Restrict each list to the caller's records and filter/order before counting and paging.
- **Action** Apply the approved S06 visibility rules before computing `totalItems`. Use the D11 display identity for a soft-deleted blocked target so filtering and rendering use the same public data.
- **Verify** Use Vietnamese names, both block directions, empty pages, and more than one page. Check online-first order and `onlineOnly`, a locked friend shown Offline, a soft-deleted friend omitted from results and counts, and a soft-deleted blocked target that remains removable by ID. Verify the pending-only inbox/outbox and stable tie-breaks from the protocol.

### Step 3 — Apply relationship changes in PostgreSQL

- **Action** Use JdbcTemplate and transactional service methods. For pair mutations lock both existing user rows in ascending `user_id` order, then recheck session ownership, account eligibility and current relationship state. Reuse the canonical friendship pair and the unordered partial unique index for a pending invitation. Set `resolved_at` at or after `requested_at`, including a transaction that waited on a pair lock.
- **Action** Accept one opposite pending invite and write one friendship in the same transaction. Handle recipient accept/reject, sender cancel, compatible retries, and response privacy. Block inserts the caller's directional edge, removes the friendship, and cancels pending invites both ways atomically. Unblock removes only the caller's edge. Preserve existing chat and group rows and resolved request history.
- **Verify** Test two simultaneous opposite sends, an overlapping block and accept, same-direction duplicates, wrong actors, compatible and incompatible retries, unfriend, block and unblock. Compare the resultant rows against the protocol and schema constraints.

### Step 4 — Send the three pushes from the committed state

- **Action** Send `FRIEND_REQUEST_NEW` to the recipient only for a newly persisted pending invitation. Send `FRIEND_LIST_CHANGED` with the other user's `peerUserId` for each affected online side. Block pushes carry the ordinary list-change payload. Unblock notifies only the actor. Emit no change event for a rolled-back transaction or an unchanged retry.
- **Action** Extend `ClientSession`'s deferred callbacks so delivery runs after commit and outside the dispatching session's write monitor. Detect online/offline transitions in `SessionRegistry` when the current ownership changes between present and absent. Reuse M2's identity-checked cleanup so a displaced socket's close leaves its replacement online. Publish presence after the login response or final session removal and recheck current relationships and session ownership at delivery.
- **Verify** Two clients get the correct push payloads and recipients. Simultaneous actions complete without cross-socket lock contention causing a deadlock. First login and final disconnect change presence. Login on a second socket produces `FORCE_LOGOUT` on the old socket without a false offline notification.

### Step 5 — Verify the backend and UserApp handoff

- **Action** Run the configured reactor against disposable PostgreSQL with `script/schema.sql` applied. Use test-owned users and edges, cleaning their rows in foreign-key order. Update the command verification table only after the corresponding flow passes. Review any remaining integration differences with Trang.
- **Verify** `FriendFlowTest`, the existing auth and socket cases, and the full Maven reactor pass. Run K2 with two UserApps when Trang's real TCP adapter and friend UI are available.

### Alternatives considered

- The existing PostgreSQL tables and one transaction per pair mutation supply the required integrity. Existing socket callbacks support best-effort notifications, with read commands providing current state after reconnect.

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Add nine M3 command names and three push names. |
| CREATE | `src/common/src/main/java/com/chatapp/common/protocol/dto/FriendDto.java` | Define request, public-user, list, invitation, and push records against the documented wire shapes. |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/FriendHandler.java` | Validate payloads, authenticate current sockets, route commands, and map responses. |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/FriendService.java` | Apply friend search rules, invite transitions, authorization, and pair mutations. |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/PushService.java` | Deliver committed friend changes and presence to current sockets. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/FriendRepository.java` | Query people and relationships, and read/write invitations and friendships. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/BlockRepository.java` | Query directional blocks and insert/remove only the intended edge. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/repository/UserRepository.java` | Reuse `lockById` for ordered pair locks and add the account lookup needed for authenticated M3 reads. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java`, `SessionRegistry.java` in the same package | Compose deferred notifications and publish presence on current-session transitions. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/handler/AuthHandler.java` | Keep the auth command switch compatible with the extended message enum. |
| CREATE | `src/server/src/test/java/com/chatapp/server/FriendFlowTest.java` | Exercise the nine commands and three pushes over real TCP and verify PostgreSQL state. |
| MODIFY | `docs/backend/protocol.md` | Document the approved S06 visibility rules in the M3 PR and update command verification markers after the corresponding flows pass. |
| CREATE | `docs/backend/ai/friend-server/plan.md`, `docs/backend/ai/friend-server/friend-server.md` | Record the plan and feature description. |
| MODIFY | `docs/ai/work-log.md` | Record actions and update the M3 tracker. |

## 7. DEPENDENCIES

### Libraries / frameworks

- Java 21, the existing Spring Boot 3.4.1 and Spring JDBC setup, PostgreSQL 17, Jackson, and JUnit 5.

### Depends on other features

- [M1 socket-server](../socket-server/socket-server.md) for plain TCP, JSON envelopes, and handler discovery.
- [M2 auth-server](../auth-server/auth-server.md) for context, current session ownership, and the TCP test client.
- The committed [PostgreSQL schema](../../../../script/schema.sql) for friend, invitation, and block constraints.
- Trang's UserApp TCP and friend UI for the K2 end-to-end check.

### Technical constraint check (Rule 8)

- [x] The PostgreSQL-backed flow tests use M1's `java.net.Socket` and `java.net.ServerSocket`.
- [x] M3 adds no WebSocket dependency or API.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Reciprocal sends or concurrent block/accept leave inconsistent rows | HIGH | Use pair locks in ascending user ID order, re-read state inside the transaction, and test races with two clients. |
| Friends see a false offline event on session replacement | HIGH | Emit presence only for actual changes in current ownership and ignore displaced-socket cleanup. |
| Push delivery leaks the reason for a block or stalls a concurrent writer | HIGH | Use the generic change payload, validate recipient eligibility, and send outside the originating socket write monitor after commit. |
| Search and badge totals differ between client and server | MEDIUM | Check the two normalization modes, exact ordering, and pre-pagination counts against the protocol. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | The nine commands enforce the authenticated actor and validate payloads. | `FriendFlowTest` exercised valid, malformed, guest, wrong-actor, and replaced-socket requests over real TCP. | PASS |
| 2 | All four lists respect visibility, filtering, order, counts and pagination, including S06 account lifecycle rules. | Verified Offline for locked friends, exclusion of soft-deleted friends, tombstone unblock, and S07 exclusions, along with Vietnamese search, ordering, directional blocks, and a page at `Long.MAX_VALUE`. | PASS |
| 3 | Friend/request/block mutations are atomic and safe to retry where the contract permits. | Verified reciprocal sends, concurrent block/accept, accept/reject/cancel, retries, removal, cancellation of a pending invite, and unblock. An old private message and shared group membership were retained. | PASS |
| 4 | Pushes preserve privacy and actual session ownership. | Verified recipient-only invitations, generic list changes, the correct `peerUserId`, first login, logout, disconnect, and session replacement over TCP. | PASS |
| 5 | The server and existing suites pass with PostgreSQL enabled. | `.\mvnw.cmd -o -B "-Dchat.config=$testConfig" verify` passed all 74 tests against PostgreSQL 17.11, including nine `FriendFlowTest` cases. | PASS |
| 6 | K2 works on the real UserApp transport. | With Trang's TCP/JFX integration, search A/B, send and accept an invite, check presence, then block and unblock a third user. | NOT RUN |
| 7 | System ADMIN accounts are excluded from people search and invitation targets. | The regression verified no search results or stored invitations for ADMIN, NOT_FOUND on invitation, and normal behavior for USER. Combined Maven verify passed 77 tests with all M1 to M3 runtime changes applied. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 08/12]

**Reason for change:** PR #16 review found that system ADMIN accounts could appear in people search and receive friend invitations.

**Old approach:** Search and invitation targets were filtered by account state only.

**New approach:** Select active USER accounts in search and reject non-USER invite recipients as NOT_FOUND within the pair transaction.

**Impact:** Change FriendRepository, FriendService, FriendFlowTest, and protocol documentation. Verify no invitation is persisted for ADMIN and normal USER behavior passes.

## [ITERATION 2 - 12/12]

**Reason for change.** PR #16 reported database checks under the recipient session monitor and pending invitations still visible for locked or deleted peers.

**Approved approach.** Move database reads outside the write monitor. Recheck the current recipient and presence at write time. Filter locked and deleted invitation peers in both directions before counting and paging, while retaining the stored invitation.

**Verification.** Exercise push delivery and both invitation directions, counts, stale acceptance and restoration after unlocking on the combined M2/M3 backend.

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | Pending K2 UserApp verification |
| Commit message to use | `feat(friend-server): implement friends, blocking, and presence` |
| Notes | Backend implementation and PostgreSQL/TCP verification passed. K2 awaits Trang's UserApp TCP adapter and friend UI integration. |

*Feature description: [friend-server.md](./friend-server.md)*
