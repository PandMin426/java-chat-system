# PLAN — auth-server

| Field | Value |
|---|---|
| Feature name | `auth-server` |
| Created | 02/12/2026 |
| Owner(s) | Minh |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (02/12/2026) |

---

## 1. SUMMARY

Tracking M2 implements UserApp registration, login, and logout over M1's TCP server. It persists account credentials and successful login history, tracks the current socket for each user, and supplies the first runnable integration flow for Trang.

## 2. INPUT / OUTPUT

### Input

- `REGISTER` with username, full name, email, password, and optional address, birth date, and gender.
- `LOGIN` with username and password on an unauthenticated socket. Usernames are compared case-insensitively.
- `LOGOUT` with an empty payload on the authenticated socket. EOF and I/O failure also end the socket's session.

### Output / Expected result

- `REGISTER` returns `payload.profile` and stores a `USER` account with source `SELF_REGISTERED` and a BCrypt hash. The client then calls `LOGIN` to establish a session.
- `LOGIN` returns `payload.profile`, including `mustChangePassword`, after recording one successful UserApp login. A newer session replaces the old one. The old socket receives `FORCE_LOGOUT` with reason `REPLACED` and is closed.
- `LOGOUT` returns an empty success payload before closing the socket. Invalid registration and login attempts return errors from the merged protocol without creating login history or an authenticated session.

## 3. SCOPE

### In scope

- Implement `REGISTER`, `LOGIN`, `LOGOUT`, and `FORCE_LOGOUT` for UserApp.
- Add shared `AuthDto` and `Passwords`, database repositories, session ownership, and minimal PostgreSQL demo data for one admin and three users.
- Deliver a small TCP `TestClient` and an `AuthFlowTest` with real socket exchanges and PostgreSQL assertions.

### Out of scope

- `UPDATE_PROFILE` and `CHANGE_PASSWORD` are M5. Email reset is M7.
- Friend-recipient resolution and `FRIEND_STATUS` delivery belong to M3. M2 exposes the current session and whether the account is online.
- AdminApp authenticates via JDBC. Admin login history, admin socket commands, automatic reconnect in UserApp, and full demo data or release SQL are separate tasks.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Use the merged [auth protocol](../../protocol.md#đợt-1--tài-khoản-bạn-bè-và-chat-riêng) and the existing `users` and `login_history` tables. | CONFIRMED |
| 2 | ASSUMPTION | UserApp login accepts the USER role. Admin credentials from the demo data are for Trang's AdminApp JDBC flow. Follow the schema rule that `login_history` records UserApp successes. | CONFIRMED |
| 3 | ASSUMPTION | A fresh PostgreSQL dev database with `script/schema.sql` applied is available for the flow test. Write test accounts with unique identifiers and scope cleanup to those accounts. | UNCONFIRMED |
| 4 | QUESTION | Minh approved the proposed handling of password input beyond BCrypt's 72-byte boundary. Validate UTF-8 byte length before hashing, return `VALIDATION` with `field: password` on registration, and coordinate the same rule with M5 and Trang. Verify jBCrypt 0.4 behavior with boundary tests. | RESOLVED |

## 5. APPROACH

### Step 1 — Add auth wire types, validation, and password hashing

- **Action** Add the M2 members of `MessageType` and typed `AuthDto` request and result records. Validate registration fields on the server, including the username format and optional fields. Centralize salted BCrypt hashing and matching in `common/security/Passwords`. Map input errors to `VALIDATION` and field names from the request.
- **Verify** `PasswordsTest` verifies matching and rejection, salt variation, and the confirmed byte-limit behavior. Flow tests cover malformed registration, required fields, nullable profile fields, and the exact response shape.

### Step 2 — Implement registration and login persistence

- **Action** Use parameterized JdbcTemplate SQL in `UserRepository` and `LoginHistoryRepository`. Let the case-insensitive unique indexes arbitrate concurrent registrations and map their violations to `CONFLICT` for `username` or `email`. Verify the password before disclosing LOCKED, check soft deletion and role, and store the successful login snapshot with timestamp and remote IP. Recheck account state under the user-row lock before committing the login transaction.
- **Verify** Query PostgreSQL for the stored hash, canonical profile and login snapshot. Check duplicate identifiers with different casing, including soft-deleted accounts, and assert that wrong passwords and locked/deleted accounts leave no successful-login row.

### Step 3 — Bind authenticated sockets and handle replacement

- **Action** Register the three handlers in `Dispatcher`. Publish the new active session after the successful login transaction is committed. Replace ownership atomically per user and conditionally remove the exact session on logout or disconnection. Have the displaced socket send `FORCE_LOGOUT` best effort and close, without holding the database transaction during a network write. Flush the normal logout acknowledgment before closing.
- **Verify** Client A logs in, client B logs in as the same user, A receives the push and EOF, and B can still log out successfully. Also check cleanup after a disconnect, rejection of unauthenticated logout, and exactly one active session after concurrent login attempts.

### Step 4 — Add demo data and exercise the full flow

- **Action** Add `script/demo_data.sql` with one `ADMIN/INTERNAL` and three `USER/SELF_REGISTERED` demo accounts, generated identity IDs, and usable BCrypt hashes for documented demo-only passwords. Keep the existing SQL fixtures separate. Add a TCP test client with bounded reads and request IDs, run the PostgreSQL integration flow, and update the three implementation markers in the protocol only after successful verification.
- **Verify** Load the schema and demo data into a fresh dev database. Check demo account counts and roles, authenticate a seeded user through the server, run `AuthFlowTest`, and coordinate an S01/S02 test over Trang's real TCP connection. Pass the local config as an absolute `-Dchat.config` path for the Maven test process.

### Alternatives considered

- The active TCP connection carries identity directly, as specified in PR #10. The in-memory registry serves the single server process and introduces no database session table or client token.

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `pom.xml`, `src/common/pom.xml` | Manage jBCrypt and add it to the common module. |
| CREATE | `src/common/src/main/java/com/chatapp/common/security/Passwords.java` | Shared BCrypt helper for server and future AdminApp DAO. |
| CREATE | `src/common/src/test/java/com/chatapp/common/security/PasswordsTest.java` | Hashing, matching, and confirmed password boundary behavior. |
| CREATE | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | M2 command and push constants. |
| CREATE | `src/common/src/main/java/com/chatapp/common/protocol/dto/AuthDto.java` | Request records and public self-profile result. |
| CREATE | `src/server/src/main/java/com/chatapp/server/model/UserAccount.java` | Internal database account representation. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/UserRepository.java` | Create and look up users, and lock a row for login revalidation. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/LoginHistoryRepository.java` | Insert the UserApp login snapshot. |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/AuthService.java` | Validation, password verification, and login/registration transactions. |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/AuthHandler.java` | Handle and map the three socket commands and their outcomes. |
| CREATE | `src/server/src/main/java/com/chatapp/server/net/SessionRegistry.java` | Track active session ownership and handle replacement/cleanup. |
| MODIFY | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java` | Connect M1 transport to the authenticated session lifecycle. The existing dispatcher discovers auth handlers. |
| CREATE | `src/server/src/test/java/com/chatapp/server/TestClient.java` | Exercise the protocol over a real TCP connection. |
| CREATE | `src/server/src/test/java/com/chatapp/server/AuthFlowTest.java` | Verify socket responses, session replacement, and PostgreSQL effects. |
| CREATE | `script/demo_data.sql` | Seed four demo accounts with verified BCrypt hashes. |
| MODIFY | `docs/backend/protocol.md` | Mark verified commands, document the approved BCrypt limit, and align the registration example's nullable gender. |
| CREATE | `docs/backend/ai/auth-server/plan.md`, `docs/backend/ai/auth-server/auth-server.md` | Maintain the plan and the feature description. |
| MODIFY | `docs/ai/work-log.md` | Record actions, verification, and progress. |

## 7. DEPENDENCIES

### Libraries / frameworks

- Java 21, jBCrypt 0.4, Spring JDBC and transactions, PostgreSQL JDBC, and JUnit 5.

### Depends on other features

- [M1 `socket-server`](../socket-server/plan.md) for the protocol codec, dispatcher, TCP listener, and datasource.
- `database-schema` for `users`, the case-insensitive unique indexes, and `login_history`.
- Trang's `socket-client` and `auth-ui` for final UserApp integration coverage. Backend flows can run with `TestClient`.

### Technical constraint check (Rule 8)

- [x] The PostgreSQL-backed flow tests exercised M2 through M1's Java TCP transport.
- [x] The feature adds no WebSocket library or API.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Concurrent registrations and login attempts | HIGH | Use database uniqueness plus atomic registry replacement. Test concurrent requests and stale socket cleanup. |
| Commit succeeds and the socket drops before the login response arrives | MEDIUM | Keep the accepted login snapshot and remove the failed socket's session by identity. The client must reconnect and log in. |
| Password or hash appears in a response or log | HIGH | Separate account rows from public DTOs and check error bodies and logging. |
| Existing SQL fixture passwords cannot validate with BCrypt | MEDIUM | Use dedicated demo data and verify the stored hashes through actual login. |
| Backend and client differ on optional profile field or password validation | MEDIUM | Exercise the merged contract examples and share proposed validation before changing behavior. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | Registration stores a BCrypt hash and returns the expected profile with nullable optional fields. Case-insensitive collisions report the correct field. | `PasswordsTest` and PostgreSQL registration, field validation, duplicate, and concurrent registration cases passed. | PASS |
| 2 | Login is case-insensitive, carries `mustChangePassword`, and records a single snapshot for each accepted login. Rejected attempts add no row. | Successful, wrong-password, locked, deleted, and wrong-role login cases passed. | PASS |
| 3 | Replacement and logout leave correct session ownership and send the expected frames. | Two-client replacement, concurrent login, disconnect, and logout passed over TCP. | PASS |
| 4 | Fresh demo setup produces one admin and three users with working BCrypt passwords. | A fresh PostgreSQL database returned the expected roles and four valid hashes. The three seeded UserApp users authenticated and logged out via the packaged server. | PASS |
| 5 | Existing tests and backend PostgreSQL flow tests pass. | Full Maven `verify` with an explicit test config passed 65 tests, including all six `AuthFlowTest` cases. | PASS |
| 6 | The UserApp auth flow runs end-to-end over the real TCP adapter. | Once Trang's `TcpServerConnection` is available, register via S02, sign in via S01, replace the first session from a second UserApp, then log out. | NOT RUN |
| 7 | A reviewer can run the full authentication integration suite from the documented setup. | Maven on PostgreSQL 17.11 executed all six AuthFlowTest cases, with zero failures, errors, or skips. The full reactor passed 65 tests. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 02/12]

**Reason for change** The M1 dispatcher already discovers handlers, and an authenticated session can remove itself on disconnect. The Maven reactor and UserApp end-to-end checks produce independent results.

**Old approach** Modify the dispatcher, server lifecycle, and client session, then report GUI integration and reactor tests together.

**New approach** Discover `AuthHandler` through the existing dispatcher and connect logout and cleanup through `ClientSession`. Record Maven and UserApp verification separately.

**Impact** M2's transport changes are limited to `ClientSession` and the new `SessionRegistry`. The UserApp check remains pending after the PostgreSQL and TCP suite passed.

## [ITERATION 2 - 08/12]

**Reason for change:** PR #15 review requested reproducible AuthFlowTest setup and a way to detect skipped cases.

**Old approach:** The feature guide provided a full Maven invocation but no shareable database setup sequence or Surefire checks.

**New approach:** Document a disposable PostgreSQL database, optional demo seed, explicit chat.config, and a six-case zero-skip check.

**Impact:** Update README.md and authentication documentation. Rerun backend and record the pending K1 UI check separately.

## [ITERATION 3 - 12/12]

**Reason for change.** PR #15 reported request-duration socket locking, non-repeatable demo data and future birth dates.

**Approved approach.** Serialize frames at the socket, hold pushes only until the initial login response is written, and recheck session ownership before ordinary pushes. Defer FORCE_LOGOUT until any accepted in-flight request has its reply. Keep demo inserts repeatable and validate dates in the Asia/Ho_Chi_Minh timezone.

**Verification.** Exercise the slow-handler and login/replacement socket races, future-date REGISTER validation and repeat demo seeding.

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | Pending UserApp end-to-end verification |
| Commit message to use | `feat(auth-server): implement socket authentication and session replacement` |
| Notes | Backend implementation and PostgreSQL verification are complete. S01/S02 over Trang's real TCP adapter is pending. |

*Feature description: [auth-server.md](./auth-server.md)*
