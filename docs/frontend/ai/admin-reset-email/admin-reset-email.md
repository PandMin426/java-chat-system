# FEATURE — admin-reset-email

| Field | Value |
|---|---|
| Feature name | `admin-reset-email` (T19) |
| Created | 17/12/2026 |
| Last updated | 17/12/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

The S11 "Đặt lại mật khẩu" dialog (S11c) has a second action, "Gửi mật khẩu ngẫu nhiên qua email". AdminApp asks ChatServer to run `RESET_PASSWORD` for the user's email: the server makes a random 10-character password, mails it, and only then stores the hash with `must_change_password = true`. After the ACK AdminApp writes the `PASSWORD_RESET` audit row. This is Excel admin row 1.5; the typed reset (D10, row 1.4) is unchanged.

---

## 2. PURPOSE / USE CASE

- **Actor:** Admin
- **Trigger:** On S11 the admin selects a user, clicks "Đặt lại mật khẩu", then "Gửi mật khẩu ngẫu nhiên qua email".
- **Goal:** The user gets a new random password by email and must change it at the next login; the admin action is in the audit log.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/net/KickClient.java` | `resetPassword(email)` sends `RESET_PASSWORD {email}`; `adminToken` is now added only by `kick`; read limit per command (kick 5 s, reset 30 s) |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/dao/UserDao.java` | `logEmailReset(actor, userId)`: checks the user is a non-deleted `USER`, appends `PASSWORD_RESET` with detail `Gửi qua email` |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/ResetPasswordController.java` | `onSendEmail` (reset then audit in one `Async` call), error mapping, button disabled for locked users, "Đang gửi email…" while waiting; `setBusy` / `showError` shared with the typed reset |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/ResetPasswordDialog.fxml` | Separator, email block (`emailLabel`, `emailButton`, `lockedHint`); `errorLabel` moved below both blocks |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/KickClientTest.java` | `resetPasswordSendsOnlyTheEmail`, `resetPasswordErrorThrowsItsCode` |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/AdminDaoTest.java` | `emailResetOnlyWritesTheAuditRow` |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | S11c cases: fake ChatServer ACK, no ChatServer, locked user |
| CREATED | `docs/frontend/ai/admin-reset-email/plan.md` | Plan (iteration 1: reset read limit) |
| CREATED | `docs/frontend/ai/admin-reset-email/admin-reset-email.md` | This document |
| MODIFIED | `docs/ai/work-log.md` | Log entries and tracker row |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - no schema change. AdminApp inserts one `admin_audit_log` row (`event_type = 'PASSWORD_RESET'`, `detail = 'Gửi qua email'`); the password columns are written by ChatServer (M7).

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `RESET_PASSWORD` | AdminApp -> ChatServer (new `java.net.Socket`, one line each way) | `{"type":"RESET_PASSWORD","reqId":1,"payload":{"email":"<user email>"}}`, no `adminToken` (M7's `AuthHandler` rejects unknown fields) | `ok: true` after the mail is accepted and the hash committed; `ok: false` with `VALIDATION`, `UNAVAILABLE` or `INTERNAL` (protocol.md) |

Dialog line per outcome: `VALIDATION` → "ChatServer từ chối email này: không có tài khoản hoạt động với email này."; `UNAVAILABLE` → "ChatServer không gửi được email, thử lại sau. Mật khẩu chưa đổi."; `INTERNAL` → "ChatServer đã gửi thư nhưng chưa lưu được mật khẩu mới; mật khẩu trong thư chưa có hiệu lực."; no server → "Không kết nối được ChatServer. Mật khẩu chưa đổi."; read timeout → "ChatServer không trả lời kịp; thư có thể đã được gửi. Hỏi người dùng trước khi gửi lại."; audit insert failed after ACK → "Đã gửi mật khẩu mới nhưng chưa ghi được nhật ký (<lý do>)."

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21+, PostgreSQL 17 with a database loaded from `script/schema.sql` + `script/demo_data.sql`.
- ChatServer with `RESET_PASSWORD` (branch `feature/reset-ai-spam`, PR #33) and working `smtp.*` in its `config.properties`.
- AdminApp `config.properties` with `chat.host` / `chat.port` pointing at that server.

### How to run
```bash
# automated
./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties

# real run on 17/12 (disposable database chat_t19_test, chat.port=9419)
createdb -h localhost -U postgres chat_t19_test
psql -h localhost -U postgres -d chat_t19_test -v ON_ERROR_STOP=1 -f script/schema.sql -f script/demo_data.sql
# user t19_mail_db25c8 whose email is a +alias of Trang's Gmail (password DemoAn2026)
java -Dchat.config=<t19.properties> -jar src/server/target/server-1.0.0-SNAPSHOT.jar   # from feature/reset-ai-spam
# then the two calls of ResetPasswordController.onSendEmail: KickClient.resetPassword(email), UserDao.logEmailReset
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `KickClientTest` | `RESET_PASSWORD` payload has only `email`; error answer throws its code; the 3 kick cases still send `adminToken` | PASS (5/5) |
| 2 | `AdminDaoTest.emailResetOnlyWritesTheAuditRow`, `AdminScreensTest.resetDialogSendsTheEmailThroughChatServer` | One `PASSWORD_RESET` row with `Gửi qua email`; hash and flag untouched by AdminApp; dialog closes on ACK | PASS |
| 3 | `AdminScreensTest.resetDialogEmailShowsTheErrorWithoutAChatServer` | "Không kết nối được ChatServer. Mật khẩu chưa đổi.", no audit row | PASS |
| 4 | `AdminScreensTest.resetDialogDisablesEmailForALockedUser` | Button disabled, locked hint shown | PASS |
| 5 | `./mvnw -q -o -B clean verify` | Exit 0 | PASS: 282 tests (common 23, server 42, user 150, admin 67), 0 skipped |
| 6 | Real run against ChatServer from PR #33 with Gmail SMTP | ACK, hash changed, `must_change_password = true`, audit row; old password refused; mailed password signs in with a forced change | PASS 17/12 (second run): ACK in 4650 ms, hash changed, flag true, audit row written, old password `UNAUTHENTICATED`, `LOGIN` with the mailed password OK with `mustChangePassword: true` |

---

## 6. TECHNICAL NOTES

- ChatServer is the only mail sender; `admin.jar` has no SMTP settings.
- The audit row is written after the ACK in its own transaction; if it fails the password is already changed and the dialog says so (no recovery).
- `RESET_PASSWORD` is answered only after SMTP accepts the mail, so its read limit is 30 s (server SMTP limit 10 s per step); `ADMIN_KICK` keeps 5 s.
- A locked account is refused by the server (`VALIDATION`), so the button is disabled for it up front.
- Networking: only plain `java.net.Socket` (client) and, in tests, `java.net.ServerSocket` as a fake ChatServer; no WebSocket.

### Changes from the original plan
- Iteration 1 (17/12): the first real run timed out at 5 s while Gmail was still sending; the read limit became per command (reset 30 s) and the button shows "Đang gửi email…" while waiting.
- A read timeout gets its own line ("thư có thể đã được gửi") instead of "Mật khẩu chưa đổi", since the server may already have reset the password.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `KickClient` now sends two commands but keeps its T11 name (renaming would touch PR #34).
- No rate limit or retry: each click sends one more mail. After a timeout the admin should ask the user before sending again.
- Requires PR #33 (server `RESET_PASSWORD`) and PR #34 (`KickClient`) merged before it works on `main`.
