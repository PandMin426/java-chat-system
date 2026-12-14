# FEATURE — profile-server (M5)

| Field | Value |
|---|---|
| Feature name | `profile-server` |
| Created | 08/12/2026 |
| Last updated | 14/12/2026 |
| Owner | Minh |
| Related plan | [M5 plan and acceptance checks](./plan.md) |

## 1. DESCRIPTION

The UserApp TCP server accepts profile edits and password changes for the active account. Successful password changes store the new BCrypt hash, clear the password-change reminder and end the TCP session after the success response.

## 2. PURPOSE / USE CASE

S09 uses `UPDATE_PROFILE` for the Information tab and `CHANGE_PASSWORD` for the Password tab. See UC-05 and UC-06 in the [use-case specification](../../../ai/requirements-analysis/use-case-specification.md).

## 3. RELATED CLASSES / FILES

| File | Role |
|---|---|
| `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Names of the two commands |
| `src/common/src/main/java/com/chatapp/common/protocol/dto/AuthDto.java` | Profile patch and profile response data |
| `src/server/src/main/java/com/chatapp/server/handler/AuthHandler.java` | Command parsing, error responses and close-after-response |
| `src/server/src/main/java/com/chatapp/server/service/AuthService.java` | Active account checks, credentials and session coordination |
| `src/server/src/main/java/com/chatapp/server/repository/UserRepository.java` | Profile patch SQL and atomic hash/flag update |
| `src/server/src/test/java/com/chatapp/server/ProfileFlowTest.java` | TCP and PostgreSQL coverage for M5 |
| `docs/backend/protocol.md`, `docs/ai/work-log.md` and this feature directory | Protocol, verification record and plan |

## 4. DATA AND PROTOCOL

The feature uses the existing `users` table and case-insensitive email index in [script/schema.sql](../../../../script/schema.sql).

| Command | Request | Result |
|---|---|---|
| `UPDATE_PROFILE` | Any of `fullName`, `email`, `address`, `birthDate`, `gender`. Explicit null clears the nullable fields. | Persisted `profile`. Duplicate email returns `CONFLICT` with `error.field = "email"`. |
| `CHANGE_PASSWORD` | `currentPassword` and `newPassword`. The new password follows the registration rules. | After commit, the registry releases the requesting session. The server replies with `payload: {}` and closes the socket. Invalid passwords return `VALIDATION` on the affected field and preserve the session. |

See the [socket protocol](../../protocol.md) for JSON examples.

## 5. HOW TO RUN / TEST

Use JDK 21 and a disposable PostgreSQL database initialized with `script/schema.sql`. Set `$testConfig` to a properties file with `db.url`, `db.user`, `db.password` and a free nonzero `chat.port`. The rollback case temporarily adds a database constraint.

```powershell
.\mvnw.cmd -B "-Dchat.config=$testConfig" verify
```

| Check | Result |
|---|---|
| Profile patch, field errors, case-insensitive email conflict and session access | PASS |
| Password validation, rollback, ACK before EOF, old-password rejection and new login | PASS |
| Birth date boundary | PASS. Registration and profile updates share the `Asia/Ho_Chi_Minh` date check. A future date returns `VALIDATION` on `birthDate` without persisting other edits. Today and explicit null are accepted. |
| Regression on PostgreSQL 17.11 | PASS on 14/12/2026. All 93 tests passed with zero skips, including 7 profile, 6 auth, 11 friend and 6 private chat flow tests. |
| S09 over real TCP | NOT RUN. The server tests use TCP test clients. |

For S09 acceptance, connect UserApp to the real TCP server. Save a profile edit, check the email error on a duplicate value, then change the password. The app should return to login and accept the new password.

## 6. TECHNICAL NOTES

- Profile writes lock the caller's account row and recheck session ownership. PostgreSQL arbitrates concurrent email claims.
- The password and reminder flag update in one transaction. Login publication and password changes for the same account are serialized across commit so an old-password login cannot publish a session after a successful change.
- The server uses plain Java sockets. Identity-matched registry removal and the existing `closeAfterResponse()` sequence apply to the requesting socket.

## 7. KNOWN LIMITATIONS

Real UserApp S09 acceptance remains pending until the TCP transport is integrated.
