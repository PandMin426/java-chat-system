# PLAN — admin-reset-email

| Field | Value |
|---|---|
| Feature name | `admin-reset-email` (T19) |
| Created | 17/12/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (17/12/2026) |

---

## 1. SUMMARY

The S11 "Đặt lại mật khẩu" dialog (S11c) gets a second way to reset: "Gửi mật khẩu ngẫu nhiên qua email". AdminApp sends `RESET_PASSWORD {email}` to ChatServer through `KickClient`; the server makes a random 10-character password, mails it, and only then stores the hash with `must_change_password = true` (M7, PR #33). On success AdminApp writes the `PASSWORD_RESET` audit row like the typed reset does. This covers Excel admin row 1.5 "Khởi tạo lại mật khẩu: random + gửi email" (0.25); the typed reset (D10, row 1.4) stays as it is.

---

## 2. INPUT / OUTPUT

### Input
- A click on "Gửi mật khẩu ngẫu nhiên qua email" in S11c for the selected user (`UserRow.email()`).
- `config.properties`: `chat.host`, `chat.port` (already read by `KickClient.fromConfig`).

### Output / Expected result
- One request line `{"type":"RESET_PASSWORD","reqId":1,"payload":{"email":"<user email>"}}` on a new socket, no `adminToken` (assumption 2).
- ACK: one `admin_audit_log` row `PASSWORD_RESET` for that user with detail `Gửi qua email`, then the dialog closes. The user gets the mail from ChatServer; at next login UserApp forces a password change.
- Error answer or no server: the dialog stays open and shows one line, and nothing is written by AdminApp:
  - `VALIDATION` → "ChatServer từ chối email này: không có tài khoản hoạt động với email này."
  - `UNAVAILABLE` → "ChatServer không gửi được email, thử lại sau. Mật khẩu chưa đổi."
  - `INTERNAL` → "ChatServer đã gửi thư nhưng chưa lưu được mật khẩu mới; mật khẩu trong thư chưa có hiệu lực."
  - anything else (no server, timeout, other code) → "Không kết nối được ChatServer (<lý do>). Mật khẩu chưa đổi."
- A locked user: the email button is disabled with the hint "Tài khoản đang khóa nên không gửi mật khẩu qua email được." (the server would answer `VALIDATION` anyway).

---

## 3. SCOPE

### In scope
- `KickClient.resetPassword(String email)`; `adminToken` is added only for `ADMIN_KICK`.
- `UserDao.logEmailReset(actor, userId)`: the audit row after ACK.
- S11c: the email section, the button, the disabled state for locked users, the error line.
- Tests: `KickClientTest` (request has only `email`, error code), `AdminDaoTest` (audit row, hash untouched), `AdminScreensTest` (ACK closes the dialog + audit; no server shows the error and writes nothing).

### Out of scope
- SMTP inside `admin.jar` (tracking T19 "Không làm"); the server stays the only mail sender.
- Changing the typed reset (D10, row 1.4) or its validation.
- Renaming `KickClient` to a wider name (it would touch T11 code in PR #34; the class comment is updated instead).
- `RATE_LIMITED` handling (cut with M7), retry or a mail-sent history screen.
- Server changes: `RESET_PASSWORD` is used exactly as M7 built it.

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Branch `feature/admin-reset-email` starts from `feature/admin-spam` (f1ae5c5, PR #34) because `KickClient` and `AdminSession.kickClient()` are only there. The PR targets `feature/admin-spam` first and is retargeted to `main` after #34 merges. The server handler is in PR #33; nothing here compiles against it. | CONFIRMED |
| 2 | ASSUMPTION | `RESET_PASSWORD` is sent with `{email}` only. M7's `AuthHandler.checkFields` rejects any other field with `VALIDATION`, so sending `adminToken` (as `KickClient.call` does today for every command) would always fail. protocol.md lists `RESET_PASSWORD` as a pre-login command, so no token is needed. | CONFIRMED |
| 3 | ASSUMPTION | The audit row is written by AdminApp after the ACK, in its own transaction. If that insert fails, the password is already reset and mailed; the dialog then shows "Đã gửi mật khẩu mới nhưng chưa ghi được nhật ký (<lý do>)." No extra recovery. | CONFIRMED |
| 4 | QUESTION | The real check (criterion 6) sends a real mail through Gmail to the selected user's address. Which test account (with an email you can read) should be used, and may the run reset its password? Answer 17/12: use the account with Trang's real email; resetting it for the test is fine; when the mailed password is needed, ask Trang, who reads it from Gmail. | RESOLVED |

All rows of type QUESTION MUST have Status `RESOLVED` before coding starts. Record the user's answer in the Description cell.

---

## 5. APPROACH

### Step 1: `KickClient.resetPassword` and the audit row
- **Action:** `KickClient.call(type, payload)` stops adding `adminToken`; `kick` puts it in its own payload. New `resetPassword(String email)` sends `RESET_PASSWORD {email}`; ACK returns, an error answer throws `IOException` with the code (same as `kick`). `UserDao.logEmailReset(actor, userId)` appends `PASSWORD_RESET` with detail `Gửi qua email` for a `USER` that is not deleted (`requireFound` like `resetPassword`).
- **Verify:** `KickClientTest`: the fake server sees `type = RESET_PASSWORD` and a payload whose only field is `email`; an error answer throws its code; the three existing kick cases still pass. `AdminDaoTest`: one `PASSWORD_RESET` row with that detail, `password_hash` and `must_change_password` unchanged.

### Step 2: S11c email section
- **Action:** `ResetPasswordDialog.fxml`: below the typed-password block, a separator, "Hoặc gửi mật khẩu ngẫu nhiên qua email", the email in mono, a hint ("ChatServer tạo mật khẩu 10 ký tự, gửi tới email này và bắt đổi mật khẩu khi đăng nhập."), and the button `emailButton`. `ResetPasswordController`: `setup` shows `user.email()`, disables the button and shows the locked hint when `user.locked()`; `onSendEmail` disables both action buttons and runs `kickClient().resetPassword(email)` then `logEmailReset` in one `Async` call; success closes the dialog, failure maps the code to the lines in section 2 and re-enables the buttons.
- **Verify:** `AdminScreensTest`: with a fake ChatServer that ACKs, the click closes the dialog and the DB has the audit row; with no ChatServer, the error line shows "Không kết nối được ChatServer" and no audit row is written. `FxmlLoadTest` and `NavigationTest` still pass.

### Step 3: Whole build and real run
- **Action:** Full build. Real run: ChatServer from `wt/reset-ai-spam` (PR #33, Gmail SMTP in the local `config.properties`) + AdminApp from this branch on the same local DB, reset the account from question 4, then sign in to UserApp with the mailed password.
- **Verify:** `./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties` exit 0; real run: the mail arrives, the old password no longer works, the mailed one does and UserApp asks for a new password; or NOT RUN with the manual steps written in `admin-reset-email.md`.

### Alternatives considered
- SMTP in `admin.jar` (AdminApp makes the password and mails it): a second mail setup and the admin would need the SMTP secret; cut in tracking T19 on 12/12.
- Replace the typed reset with the email one: drops Excel row 1.4 (0.25), which is already done.
- Let ChatServer write the audit row: the server does not know which admin asked, and `RESET_PASSWORD` has no admin field in protocol.md.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/net/KickClient.java` | `resetPassword(email)`; `adminToken` only on `ADMIN_KICK`; class comment |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/dao/UserDao.java` | `logEmailReset(actor, userId)` |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/ResetPasswordController.java` | Email section, locked state, error mapping |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/ResetPasswordDialog.fxml` | Email block and button |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/KickClientTest.java` | `RESET_PASSWORD` request and error cases |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/AdminDaoTest.java` | `logEmailReset` case |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | S11c email cases (fake server ACK, no server) |
| CREATE | `docs/frontend/ai/admin-reset-email/admin-reset-email.md` | Feature description (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- No new library. JDBC + HikariCP (`src/admin`), Jackson through `common` `JsonCodec`.

### Depends on other features
- `admin-spam` (T11, PR #34, open): `KickClient`, `AdminSession.kickClient()` / `useKickClient`.
- `reset-ai-spam` (M7, PR #33, open): the server `RESET_PASSWORD` handler and SMTP mailer, for the real run only.
- `admin-user-mgmt` (#23, merged): S11c dialog, `UserDao.resetPassword`, `AuditDao`, `Async`, `TestDb`.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking.
- [x] No WebSocket library or API (`javax.websocket`, `spring-boot-starter-websocket`, Tyrus, Java-WebSocket, Socket.IO, ...) is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Moving `adminToken` out of `call` breaks `ADMIN_KICK` | MEDIUM | `kick` adds it itself; the existing `KickClientTest` token check runs again |
| Mail sending is slow and passes the 5 s read limit while SMTP still succeeds | MEDIUM | The 5 s read limit is shared with kick; if the real run times out, raise the read limit for `RESET_PASSWORD` only and log it as an iteration |
| #33 and #34 both change `docs/ai/work-log.md`; this branch adds a third change | LOW | Append-only entries; resolve when retargeting to `main` |
| Audit insert fails after the server already reset the password | LOW | Assumption 3: the dialog says the mail went out but the log was not written |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | `RESET_PASSWORD` goes out with only `email`; `ADMIN_KICK` still carries `userId` + `adminToken` | `KickClientTest` | PASS 17/12: 5/5 (2 new reset cases, 3 kick cases still send `adminToken`) |
| 2 | After ACK AdminApp writes one `PASSWORD_RESET` audit row and does not touch the hash | `AdminDaoTest` + `AdminScreensTest` | PASS 17/12: AdminDaoTest 14/14, S11c ACK case |
| 3 | No server or an error answer: the dialog shows the mapped line, no audit row | `AdminScreensTest` | PASS 17/12 (no-server case) |
| 4 | Locked user: the email button is disabled with the hint | `AdminScreensTest` | PASS 17/12 (AdminScreensTest 9/9) |
| 5 | Whole build green | `./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties` | PASS 17/12 after iteration 1: exit 0, 282 tests (common 23, server 42, user 150, admin 67), 0 skipped |
| 6 | Real mail arrives and the mailed password signs in with a forced change (Excel admin 1.5) | ChatServer from #33 + AdminApp + UserApp on the local DB (question 4) | PASS 17/12 (second run, after iteration 1): ACK in 4650 ms, hash changed, `must_change_password` true, audit row; old password `UNAUTHENTICATED`; `LOGIN` with the mailed password OK with `mustChangePassword: true`. The first run timed out (iteration 1) |

---

## 10. ITERATION LOG

## [ITERATION 1 - 17/12]
**Reason for change:** The real run (criterion 6) hit the risk in section 8: ChatServer answers `RESET_PASSWORD` only after Gmail SMTP accepts the mail, which took longer than the 5 s read limit. The server reset the password and mailed it, but `KickClient` threw `SocketTimeoutException`, so no audit row was written.
**Old approach:** `RESET_PASSWORD` shares the 3 s connect / 5 s read limit of `ADMIN_KICK`.
**New approach:** `KickClient.call` takes the read limit per command: `ADMIN_KICK` keeps 5 s, `RESET_PASSWORD` waits 30 s (the server's SMTP limit is 10 s per step: connect, read, write). While waiting, the email button reads "Đang gửi email…". A timeout still shows "ChatServer không trả lời kịp; thư có thể đã được gửi…".
**Impact:** `KickClient.java` and `ResetPasswordController.java` only (both already in section 6). Criterion 6 is run again.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 17/12/2026 |
| Commit message to use | `feat(admin-reset-email): send a random password by email from S11` |
| Notes | Criteria 1–6 PASS. Iteration 1: reset read limit 30 s. Tested on a disposable DB with the server from PR #33; works on `main` only after #33 and #34 merge. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [admin-reset-email.md](./admin-reset-email.md)*
