# FEATURE — auth-server

| Field | Value |
|---|---|
| Feature name | `auth-server` |
| Created | 02/12/2026 |
| Last updated | 08/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

M2 implements UserApp registration, login, and logout over the TCP server. PostgreSQL stores accounts with BCrypt password hashes and records a successful login snapshot. The server tracks one current socket per user and sends `FORCE_LOGOUT` to the displaced socket when a new session replaces it.

## 2. PURPOSE / USE CASE

- **Actor** A guest registering or signing in to UserApp, or a signed-in user ending a session.
- **Trigger** Submit registration or login credentials, log in from another connection, or log out.
- **Goal** Return a public account profile, record successful logins, and keep one active session per user.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `pom.xml`, `src/common/pom.xml` | Manage jBCrypt 0.4 and share it from the common module. |
| CREATED | `security/Passwords.java`, `protocol/MessageType.java`, `protocol/dto/AuthDto.java` under `src/common/src/main/java/com/chatapp/common/` | BCrypt utility, message types, and typed auth requests and profiles. |
| CREATED | `model/UserAccount.java`, `repository/UserRepository.java`, `repository/LoginHistoryRepository.java` under `src/server/src/main/java/com/chatapp/server/` | Internal account rows, JDBC lookup and insertion, and login snapshots. |
| CREATED | `service/AuthService.java`, `handler/AuthHandler.java`, `net/SessionRegistry.java` under `src/server/src/main/java/com/chatapp/server/` | Account transactions and validation, socket command handling, and session ownership. |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java` | Tracks the authenticated user, flushes command responses, and handles logout and replacement. |
| CREATED | `src/common/src/test/java/com/chatapp/common/security/PasswordsTest.java`, `TestClient.java` and `AuthFlowTest.java` under `src/server/src/test/java/com/chatapp/server/` | Password and real-socket PostgreSQL tests. |
| CREATED | `script/demo_data.sql` | One AdminApp account and three UserApp accounts with usable BCrypt hashes. |
| MODIFIED | `docs/backend/protocol.md` | Documents the agreed password byte limit, aligns the example's nullable gender, and records backend command verification. |
| CREATED | `docs/backend/ai/auth-server/plan.md`, `docs/backend/ai/auth-server/auth-server.md` | Implementation plan and feature description. |
| MODIFIED | `docs/ai/work-log.md` | Records implementation and verification. |

## 4. DATA AND PROTOCOL

### Database changes

The existing [schema](../../../../script/schema.sql) supplies `users` and `login_history`. Registration inserts a `USER/SELF_REGISTERED` account. A successful login writes a username and full-name snapshot with its timestamp and remote IP. The [demo script](../../../../script/demo_data.sql) adds four development accounts without changing the schema.

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| [`REGISTER`](../../protocol.md#register) | UserApp → server | `username`, `fullName`, `email`, `password`, optional `address`, `birthDate`, and `gender`. | Public `payload.profile` or a structured validation/conflict error. |
| [`LOGIN`](../../protocol.md#login) | UserApp → server | `username` and `password`. | Public `payload.profile` with `mustChangePassword`, or a structured error. |
| [`LOGOUT`](../../protocol.md#logout) | UserApp → server | Empty object. | An empty success payload followed by socket close, or an error when the connection has no current session. |
| [`FORCE_LOGOUT`](../../protocol.md#push-từ-server) | Server → displaced UserApp | `{"reason":"REPLACED"}`. | N/A. The displaced socket closes after delivery is attempted. |

## 5. HOW TO RUN / TEST

### Prerequisites

- Follow the [M1 setup](../socket-server/socket-server.md#5-how-to-run--test).
- Apply `script/schema.sql` to a fresh development database. Apply `script/demo_data.sql` for the credentials documented in that SQL file. Keep `script/seed.sql` for database verification fixtures.

### How to run AuthFlowTest

Use a fresh PostgreSQL development database and a role that can create the schema and write test fixtures. The example assumes the role `postgres` can connect to the local instance. Run from the repository root.

```powershell
createdb -h localhost -p 5432 -U postgres chat_auth_test
psql -h localhost -p 5432 -U postgres -d chat_auth_test -v ON_ERROR_STOP=1 -f script/schema.sql
$testConfig = Join-Path ([IO.Path]::GetTempPath()) 'java-chat-auth-test.properties'
Copy-Item .\config.example.properties $testConfig
```

Set `db.url=jdbc:postgresql://localhost:5432/chat_auth_test`, `db.user` and `db.password` in the temporary file at `$testConfig`. Set `chat.port` to an unused port from 1 to 65535, for example `chat.port=9999` if available. `AuthFlowTest` creates its own fixture accounts and removes its rows after running. For manual demo logins, additionally load `script/demo_data.sql` with `psql` against the demo database.

```powershell
.\mvnw.cmd -B "-Dchat.config=$testConfig" verify
$report = [xml](Get-Content .\src\server\target\surefire-reports\TEST-com.chatapp.server.AuthFlowTest.xml -Raw -Encoding UTF8)
$report.testsuite | Select-Object tests, failures, errors, skipped
```

The PostgreSQL 17.11 verification on 08/12/2026 returned `tests=6` with zero failures, errors and skips. Without `-Dchat.config`, `AuthFlowTest` is bypassed at setup, so a successful Maven build alone does not verify auth against PostgreSQL.

For a manual smoke test, run `java "-Dchat.config=$testConfig" -jar src/server/target/server-1.0.0-SNAPSHOT.jar`. If you loaded the demo seed, connect a TCP client and send `LOGIN` with a seeded UserApp account, then send `LOGOUT` with a higher `reqId`.

### How to test

| # | Test steps | Expected and observed result | Result |
|---|---|---|---|
| 1 | Run `PasswordsTest` and the registration cases from `AuthFlowTest` with PostgreSQL. | BCrypt boundary handling, nullable profile fields, and case-insensitive conflicts passed, including simultaneous registrations. | PASS |
| 2 | Run the login cases from `AuthFlowTest`. | Case-insensitive login, the profile flag, the successful-login snapshot, and rejection cases passed. | PASS |
| 3 | Run socket replacement, concurrent login, disconnect, and logout cases from `AuthFlowTest`. | One session remained active. The displaced socket received the push, and logout flushed the response before EOF. | PASS |
| 4 | Apply the demo seed to a fresh database and try the three users through the packaged server. | One admin, three users, and all four BCrypt hashes verified. The three UserApp users logged in and out over TCP. | PASS |
| 5 | Run Maven `verify` with the PostgreSQL configuration. | Backend, UserApp, and AdminApp suites passed. | PASS |
| 6 | Register on S02 and sign in from two S01 UserApp instances with the real TCP adapter. | The first UserApp should return to sign-in and the second should stay logged in. | NOT RUN |

## 6. TECHNICAL NOTES

- Registration enforces BCrypt's 72-byte UTF-8 limit and validates the protocol fields. Error responses carry `error.field` when tied to a form field.
- Case-insensitive conflicts use the PostgreSQL unique indexes, which retain identifiers on soft deletion.
- Login checks the password before reporting a locked account. It revalidates the row before inserting the login snapshot, commits the transaction, then claims the authenticated socket.
- Session replacement is atomic per user. Closing a prior socket checks session identity before removing it from the registry.
- All auth traffic uses the plain Java sockets from M1.

### Changes from the original plan

Existing M1 handler discovery and the session lifecycle hook were sufficient for auth registration and cleanup. M2 changed `ClientSession` and added `SessionRegistry`. The plan reports backend Maven verification separately from the UserApp run.

## 7. KNOWN ISSUES / LIMITATIONS

- S01/S02 verification with two UserApp instances awaits Trang's `TcpServerConnection`.
- Friend presence notifications and account profile/password update commands remain tracked under M3 and M5.

## PR #15 follow-up

- Socket responses and pushes share serialized frame writes. The authentication handler runs outside the write monitor. Pushes wait for the first LOGIN reply only while it is pending. A replaced session skips ordinary pushes and receives FORCE_LOGOUT after any in-flight reply, including LOGIN.
- REGISTER rejects birth dates after the current date in Asia/Ho_Chi_Minh with VALIDATION and field birthDate.
- Running script/demo_data.sql again preserves existing accounts, including updated credentials.
- Maven verify passed all 67 tests on PostgreSQL 17.11, including the slow-handler push and concurrent login ordering checks.
