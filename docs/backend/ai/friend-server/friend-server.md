# FEATURE — friend-server

| Field | Value |
|---|---|
| Feature name | `friend-server` |
| Created | 02/12/2026 |
| Last updated | 08/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |
| Status | Backend implemented and verified · K2 UserApp check pending |

---

## 1. DESCRIPTION

M3 adds nine authenticated friend commands and three realtime pushes to the headless TCP server. UserApp can find people, exchange and resolve invitations, manage friendships and blocks, and see whether friends are online.

## 2. PURPOSE / USE CASE

- **Actor** An authenticated UserApp user.
- **Trigger** Open S06 Friends or S07 Search, respond to an invitation, manage a friendship or block, or observe a friend's online state.
- **Goal** Read and update the caller's relationship data while keeping the affected views current over TCP. [Use cases UC-07 through UC-13](../../../ai/requirements-analysis/use-case-specification.md#62-bạn-bè)

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Lists the M3 command and push names. |
| CREATED | `src/common/src/main/java/com/chatapp/common/protocol/dto/FriendDto.java` | Types the friend lists, invitations, public-user data, and pushes. |
| CREATED | `FriendHandler.java` in `src/server/src/main/java/com/chatapp/server/handler/` | Validates request fields, checks the caller, and dispatches the nine commands. |
| CREATED | `FriendService.java`, `PushService.java` in `src/server/src/main/java/com/chatapp/server/service/` | Read filters, pair transactions, push delivery, and friend presence. |
| CREATED | `FriendRepository.java`, `BlockRepository.java` in `src/server/src/main/java/com/chatapp/server/repository/` | Queries people and social edges and writes the invitation, friendship, and block rows. |
| MODIFIED | `UserRepository.java` in `src/server/src/main/java/com/chatapp/server/repository/` | Adds account lookup and checks eligibility for live push delivery. |
| MODIFIED | `ClientSession.java`, `SessionRegistry.java` in `src/server/src/main/java/com/chatapp/server/net/` | Runs deferred callbacks after the response and emits presence on current-session transitions. |
| MODIFIED | `AuthHandler.java` in `src/server/src/main/java/com/chatapp/server/handler/` | Keeps the M2 switch compatible with the expanded protocol enum. |
| CREATED | `src/server/src/test/java/com/chatapp/server/FriendFlowTest.java` | Runs nine PostgreSQL-backed TCP cases with the existing `TestClient`. |
| MODIFIED | `docs/backend/protocol.md`, `docs/ai/work-log.md` | Records S06 fields and visibility, command verification, and progress. |
| CREATED | `docs/backend/ai/friend-server/plan.md`, `docs/backend/ai/friend-server/friend-server.md` | Plan and feature description. |

## 4. DATA AND PROTOCOL

### Database changes

M3 uses the existing `users`, `friend_requests`, `friendships`, and `user_blocks` schema. Each unordered pair can have one pending request and one ordered friendship row. Blocks are directional. Resolution updates the existing invitation and keeps its history. No DDL changes were required. [PostgreSQL schema](../../../../script/schema.sql)

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GET_FRIENDS` | UserApp → server | Optional `q`, `onlineOnly`, `page`, `pageSize`. | Friends page with `online` and `friendsSince`. |
| `SEARCH_USERS` | UserApp → server | `q` and optional paging. | People page with relation, pending request ID, and caller-side block flags. |
| `FRIEND_REQUEST_SEND` | UserApp → server | `recipientUserId`. | Pending or reciprocally accepted `request`. |
| `FRIEND_REQUEST_RESPOND` | UserApp → server | `requestId` and `action`. | Resulting `request` after `ACCEPT`, `REJECT`, or `CANCEL`. |
| `GET_FRIEND_REQUESTS` | UserApp → server | `direction`, optional `q` and paging. | Caller-owned page of pending requests. |
| `FRIEND_REMOVE` | UserApp → server | `userId`. | Empty success payload, including a repeat after removal. |
| `BLOCK_USER` | UserApp → server | `userId`. | Empty success payload after inserting the directed block and cleaning up the pair. |
| `UNBLOCK_USER` | UserApp → server | `userId`. | Empty success payload after removing the caller's block, including a repeat after removal. |
| `GET_BLOCKED` | UserApp → server | Optional `q` and paging. | Page of the caller's blocked users with `blockedAt`. |
| `FRIEND_STATUS` | Server → online friends | `userId`, `online`. | N/A. Asynchronous presence update. |
| `FRIEND_REQUEST_NEW` | Server → invite recipient | `request`. | N/A. Asynchronous invitation update. |
| `FRIEND_LIST_CHANGED` | Server → affected sockets | `peerUserId` for the other side. | N/A. Asynchronous list refresh. |

[Command contract](../../protocol.md#get_friends) · [Push contract](../../protocol.md#push-từ-server)

### S06 account visibility

- **Locked friend** — An existing friendship appears in All as Offline. Online shows connected friends with active, nondeleted accounts.
- **Soft-deleted friend** — The live friend list excludes the account. Earlier chat history uses `Người dùng đã bị xóa` under D11.
- **Soft-deleted blocked account** — An existing caller-owned block entry has `userId`, `username: null`, and `fullName: "Người dùng đã bị xóa"`. Unblock still works by ID.
- **People search (S07)** — Results include only active USER accounts. A system ADMIN is ineligible to receive a friend invitation and returns `NOT_FOUND`.

[Approved display rules](./plan.md#approved-s06-visibility)

## 5. HOW TO RUN / TEST

### Prerequisites

- Java 21, Maven Wrapper and a disposable PostgreSQL database initialized with `script/schema.sql`.
- A local server/test config with the database and TCP port. [M2 setup](../auth-server/auth-server.md#5-how-to-run--test)

### How to run

From the repository root, point Maven at the disposable PostgreSQL test config. The test class starts the Spring Boot server and exchanges real TCP frames.

```powershell
$testConfig = (Resolve-Path .\friend-test.properties).Path
.\mvnw.cmd -o -B "-Dchat.config=$testConfig" verify
```

To run the feature interactively, launch the packaged server with the local configuration and log in from the socket client. Use the command and push examples in the protocol. [Server startup](../socket-server/socket-server.md#5-how-to-run--test)

### How to test

| # | Test steps | Expected and observed result | Result |
|---|---|---|---|
| 1 | Send valid, malformed, guest, wrong-actor, and replaced-socket requests. | The authenticated actor is enforced. A replaced socket waiting for pair locks receives `UNAUTHENTICATED` and writes no request. | PASS |
| 2 | Search using Vietnamese names, apply online and lifecycle filters, and request normal and out-of-range pages. | Sorting, counts, visibility, tombstone unblock, and 64-bit page handling matched the contract. | PASS |
| 3 | Send reciprocal invites concurrently, race block against accept, and exercise retry, remove and unblock. | The pair retains one relationship outcome. Blocking cancels pending invites and preserves old private messages and shared group membership. | PASS |
| 4 | Check invitation and generic list pushes, then login, replace, logout and disconnect. | Pushes go to the correct users and contain the documented fields. Session replacement preserves presence. | PASS |
| 5 | Run Maven `verify` with the PostgreSQL config and all M1 to M3 runtime changes. | The reactor passed 77 tests, including all ten `FriendFlowTest` cases. The new case verifies search exclusion and invitation rejection for system ADMIN accounts. | PASS |
| 6 | Run K2 with two UserApps using Trang's TCP adapter. | Search, invite, accept, presence, block and unblock should work through the UI. | NOT RUN |

## 6. TECHNICAL NOTES

- Social writers lock both user rows in ascending ID order and re-read session ownership and account eligibility after acquiring those locks. The invitation timestamp uses the later of the database clock and the request timestamp.
- The server folds Vietnamese accents for the list filters and keeps them for people search. It filters and orders before computing pagination metadata.
- Change pushes run after the transaction completes and outside the initiating socket's write monitor. `FRIEND_LIST_CHANGED` exposes the peer ID for each recipient.
- The in-memory registry provides presence. A replacement keeps the account present, and only the current owner can remove the active entry.
- All messages use M1's plain `java.net.Socket` and `java.net.ServerSocket` transport.

### Changes from the original plan

None. The implementation follows the approved TCP, JdbcTemplate, and session-lifecycle plan.

## 7. KNOWN ISSUES / LIMITATIONS

- The K2 UI test awaits Trang's real UserApp TCP adapter and friend UI integration. Backend commands and pushes were verified with `TestClient`.
- M4 owns private chat send authorization. M3 supplies the directional block state and preserves existing chat data.

## PR #16 follow-up

- Push recipients and friendship eligibility are checked with PostgreSQL before taking the socket write monitor. Session ownership and the current presence state are checked again before writing.
- Incoming and outgoing invitation pages exclude locked or soft-deleted peers from items and counts. The stored PENDING row remains available after unlocking. ACCEPT for a stale invitation from an inactive account returns CONFLICT.
- Maven verify passed 76 tests on this branch and 80 in the combined M1–M3 test snapshot. All 11 FriendFlowTest cases passed.
