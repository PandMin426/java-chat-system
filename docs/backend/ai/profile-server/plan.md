# PLAN — profile-server (M5)

| Field | Value |
|---|---|
| Feature name | `profile-server` |
| Created | 08/12/2026 |
| Owner | Minh |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (08/12/2026) |

## 1. SUMMARY

Implement the server commands for UserApp S09, covering UC-05 profile editing and UC-06 password changes. A successful password change revokes the current session and requires a fresh login. [Use-case specification](../../../ai/requirements-analysis/use-case-specification.md)

## 2. INPUT / OUTPUT

| Command | Input | Success |
|---|---|---|
| `UPDATE_PROFILE` | At least one of `fullName`, `email`, `address`, `birthDate`, `gender` | `payload.profile` contains the persisted profile. |
| `CHANGE_PASSWORD` | `currentPassword`, `newPassword` | `ok: true` and `payload: {}`, followed by TCP EOF. |

Use the existing JSON-line envelope, the original `reqId` and `error.field` for field-specific failures. [Socket protocol](../../protocol.md)

## 3. SCOPE

M5 covers the active UserApp user's profile, credential change and session revocation. The S09 screen consumes the protocol. Password reset by email and AdminApp credential changes have their own milestones.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| Type | Decision | Status |
|---|---|---|
| Decision | Minh approved both commands and required session revocation on successful password change. | CONFIRMED |
| Assumption | Send the existing success ACK before closing the requesting socket, following M2 logout. The ACK and EOF drive re-login. The command failure leaves the session active. | RECORDED |
| Assumption | Base `feature/profile-server` on M2 `feature/auth-server` at `804e225`. Run backend tests against that base and coordinate real S09 verification with Trang. | RECORDED |
| Question | No remaining question about the M5 server contract. The generic session idle timeout stays a separate protocol topic. | RESOLVED |

## 5. APPROACH

| Step | Action | Verify |
|---|---|---|
| 1. Authenticate and route | Extend `MessageType` and the existing `AuthHandler`. Resolve the user only from the current `SessionRegistry` entry. After taking the user row lock in the write transaction, recheck session ownership, active status and USER role. | A guest, replaced session, locked account or deleted account cannot write. Existing `REGISTER`, `LOGIN` and `LOGOUT` still work. |
| 2. Patch the profile | Distinguish omitted fields from explicit `null`. Accept `null` for address, birth date and gender. Validate supplied name, email, ISO date and gender using existing registration rules where shared. Reject empty or unknown-field requests, including `username`. Within a row-locked transaction update and return the persisted profile. Let the PostgreSQL case-insensitive unique email index arbitrate concurrent writes and map its conflict to `error.field = "email"`. | Patch one field and reload it after login. Clear each nullable field, preserve omitted and legacy values, and test invalid types or dates. Competing claims for the same email produce one success and one `CONFLICT` without partial writes. |
| 3. Change the password and end the session | Check the current BCrypt hash and apply the registration password policy to the new password. Store the new hash and set `must_change_password = false` atomically. Once the transaction commits, remove the requesting session using identity-matched registry removal and reuse `closeAfterResponse()` so the ACK can flush. Check the registration of a concurrent login against the persisted credential change so an old-password login cannot leave a usable session after the change. | Wrong current password or invalid/unchanged new password gives the correct field, preserves the flag/hash and leaves the socket usable. Successful change yields ACK then EOF. The old password fails, the new password works and the new profile has the flag cleared. Exercise a concurrent login or replacement so cleanup cannot close a valid new session. |
| 4. Verify S09 and document the contract | Add PostgreSQL-backed `ProfileFlowTest`, rerun `AuthFlowTest`, and update the protocol and feature description with the verified behavior. Coordinate the S09 UI check once the UserApp TCP transport is available. | Verify a profile edit and a duplicate-email error in S09. Change the password, confirm navigation to login and log back in with the new password. |

**Alternative considered.** The existing logout ACK and socket-close sequence supplies the client outcome. A new push reason would add a protocol and client change for the same flow.

## 6. FILES TO CREATE / MODIFY

Server Java paths use `src/server/src/main/java/com/chatapp/server/` as the package root.

| Action | File | Purpose |
|---|---|---|
| Modify | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java`, `src/common/src/main/java/com/chatapp/common/protocol/dto/AuthDto.java` | Add the command names and any required profile or password request data. |
| Modify | `handler/AuthHandler.java`, `service/AuthService.java`, `repository/UserRepository.java` | Parse PATCH input, reuse authentication rules and persist profile or credential changes. |
| Create | `src/server/src/test/java/com/chatapp/server/ProfileFlowTest.java` | Real TCP tests with PostgreSQL and session checks. |
| Modify | `docs/backend/protocol.md`, `docs/ai/work-log.md` | Record the confirmed revocation rule and verification. |
| Create | `docs/backend/ai/profile-server/plan.md`, `docs/backend/ai/profile-server/profile-server.md` | Record the approved design and eventual implementation. |

## 7. DEPENDENCIES

Reuse M2's `AuthDto.Profile`, `UserRepository`, `SessionRegistry`, `ClientSession`, `Passwords` and Spring JDBC transactions. The [existing schema](../../../../script/schema.sql) provides the profile fields, BCrypt hash, password flag and case-insensitive email index. Use plain Java sockets. S09 acceptance requires a UserApp with the real TCP transport.

## 8. RISKS

| Risk | Planned check |
|---|---|
| A PATCH accidentally clears omitted data | Exercise mixed updates with omitted fields and explicit nulls. |
| Two users claim the same email at once | Verify the database constraint rejects one write and the protocol identifies email. |
| ACK is lost because the server closes early or the wrong session is removed | Assert ACK before EOF, and verify an independently authenticated replacement session survives cleanup. |
| Old credentials remain usable around the change | Test fresh old-password login after ACK and a login racing the password update. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| Criterion | Verification | Result |
|---|---|---|
| Profile PATCH and uniqueness match the protocol | Run `ProfileFlowTest` with concurrent email claims, null/omitted fields and account checks. | PASS |
| Password change sends ACK before closing the revoked session | Assert hash/flag persistence, exact error fields, ACK followed by EOF and re-login with new credentials. | PASS |
| Full regression passes | With a disposable PostgreSQL schema and a free nonzero TCP port, run `.\mvnw.cmd -B "-Dchat.config=$testConfig" verify`. Check that `AuthFlowTest` and `ProfileFlowTest` run with zero failures, errors and skips. | PASS |
| S09 works over TCP | Change profile and password from the UI and confirm navigation to login after ACK/EOF. | NOT RUN |

## 10. ITERATION LOG

Initial approved plan recorded on 08/12/2026. The approved version requires session revocation after a successful password change.

### Iteration 1 — 08/12/2026

Serialized login publication and password changes for the same account in `AuthService`. This closes the gap between credential validation and publishing the session in `SessionRegistry`. The service releases the requesting session after commit. `ClientSession` flushes the ACK before closing the socket.

### Iteration 2 — 14/12/2026

Integrate main at `831217b` into PR #25 and retain the M3 and M4 commands and verification history. Use the same `AuthHandler.birthDate` validation for both registration and profile edits. In `ProfileFlowTest`, reject tomorrow in Asia/Ho_Chi_Minh with `VALIDATION` on `birthDate`, verify that neither submitted field was written, then accept today on the same connection. Recheck nullable dates and the M2–M5 flows against a fresh PostgreSQL database.

## 11. FINAL RESULT

M5 backend implemented on 08/12/2026. After integrating main on 14/12/2026, Maven clean verify passed all 93 tests against PostgreSQL 17.11, including seven `ProfileFlowTest` cases. Tomorrow was rejected without changing either submitted field and today was accepted on the same connection. S09 over real TCP remains pending. See [M5 verification](./profile-server.md).
