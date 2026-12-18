# FEATURE — admin-spam

| Field | Value |
|---|---|
| Feature name | `admin-spam` (T11, Excel admin 4.1–4.3) |
| Created | 17/12/2026 |
| Last updated | 17/12/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

## 1. DESCRIPTION

S14 Báo cáo spam of AdminApp now reads `spam_reports` from PostgreSQL. The admin filters reports by date range and by the reported username or email, sorts them by time or by the reported username (in the database, across pages) and pages through them 50 at a time. "Bỏ qua" closes one report. "Khóa tài khoản" locks the reported account and closes every pending report about that user in one transaction, then asks ChatServer to end that user's session with `ADMIN_KICK`. "Khóa" on S11 sends the same `ADMIN_KICK`. If ChatServer does not acknowledge, the screen shows one warning line; nothing is retried or logged for the kick.

## 2. PURPOSE / USE CASE

Sign in as an administrator and open **Báo cáo spam** (UC-41, UC-35, D38).

- **Lọc (4.2).** Pick **Từ** and **Đến** (Vietnam-local days, default: first day of this month → today) and type part of the reported username or email (the email is shown after the full name). The count label shows "n báo cáo"; the pager shows "Hiển thị a–b / n".
- **Sắp xếp (4.1).** Click **Thời gian** (default newest first) or **Người bị báo cáo** (username A→Z / Z→A, then newest first).
- **Bỏ qua.** The report becomes "Đã bỏ qua". Other reports about the same user stay pending.
- **Khóa tài khoản (4.3).** Confirm, with an optional reason. Every pending report about that user becomes "Đã xử lý · đã khóa". If ChatServer is not running or answers with an error, the line "Đã khóa <username> nhưng chưa ngắt được phiên đang mở (<lý do>). Người này bị chặn ở lệnh kế tiếp hoặc lần đăng nhập sau." appears above the table.
- **S11 Khóa.** Same lock as before, plus the same `ADMIN_KICK` and warning line under the toolbar. Unlock and soft delete send nothing.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/admin/src/main/java/com/chatapp/admin/model/SpamRow.java` | One S14 row: report id, time, reporter, reported user, reason, status. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/SpamDao.java` | `page` (Q07 date window, reported username-or-email filter, four sorts, count + `LIMIT/OFFSET`) and `dismiss` (PENDING → DISMISSED + `SPAM_DISMISSED`, refused when already handled). |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/dao/AuditDao.java` | Overload of `append` with `targetReportId`; the old signature calls it with null. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/dao/UserDao.java` | `setLocked`: the resolve `UPDATE` returns the report ids and writes one `SPAM_RESOLVED` per report after `USER_LOCKED`; comment points to `KickClient`. |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/net/KickClient.java` | `kick(userId)`: new `java.net.Socket` per call (3 s connect, 5 s read), one `Request` JSON line with `userId` + `adminToken`, one response line; `ok: false` → `IOException` with the error code. `fromConfig` reads `chat.host`, `chat.port`, `admin.token`. |
| DELETED | `src/admin/src/main/java/com/chatapp/admin/net/.gitkeep` | The folder now has a class. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/AdminSession.java` | `kickClient()` (lazy from config) and `useKickClient(...)` for tests. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/SpamController.java` | S14 on the DB (dates, search, DB-side sort, pager, error label), row buttons, lock dialog, `kickAfterLock` (shared with S11) and the warning line. |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/SpamView.fxml` | `fx:id`s for search, count, error, pager and the warning label; "Thử lại" removed from the note. |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/UsersController.java` | After "Khóa", calls `SpamController.kickAfterLock` in the same background call; `keepWarning` keeps the warning visible after the page reload. |
| DELETED | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | Its last user (S14) now reads the database. |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/SpamDaoTest.java` | 5 DAO tests on a throw-away schema. |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/KickClientTest.java` | 3 tests against a fake `ServerSocket`. |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | S14 case and S11 lock case with no ChatServer; helpers that lay out table cells and confirm a blocking dialog. |
| CREATED | `docs/frontend/ai/admin-spam/plan.md` | Plan (rewritten 17/12 to the cut scope). |
| CREATED | `docs/frontend/ai/admin-spam/admin-spam.md` | This file. |
| MODIFIED | `docs/ai/work-log.md` | Log entries and the progress row. |

## 4. DATA AND PROTOCOL

### Database changes

No schema change. Rows written through existing tables:

- `spam_reports`: `status` → `DISMISSED` or `RESOLVED`, `resolved_at = GREATEST(CURRENT_TIMESTAMP, reported_at)`, `resolved_by_user_id` = the admin.
- `admin_audit_log`: `SPAM_DISMISSED` (target user + `target_report_id`), `USER_LOCKED` + one `SPAM_RESOLVED` per resolved report (target user + `target_report_id`), each with outcome `SUCCESS` and its own `operation_id`. No `CONTROL_*` rows.

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `ADMIN_KICK` | AdminApp -> ChatServer (new connection per call) | `{"type":"ADMIN_KICK","reqId":1,"payload":{"userId":102,"adminToken":"…"}}` + `\n` | `{"ok":true,"payload":{}}` = ACK; `ok:false` with `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `UNAVAILABLE` or `VALIDATION` → warning line with that code |

## 5. HOW TO RUN / TEST

### Prerequisites

- PostgreSQL with `script/create_db.sql` loaded and `db.*` set in `config.properties` (the tests create and drop their own schema).
- For a real kick: ChatServer with an `ADMIN_KICK` handler (Minh's PR #29) and the same `admin.token` in AdminApp's and ChatServer's `config.properties`.

### How to run

```
./mvnw -q -o -B -pl src/admin -am verify -Dchat.config=<repo>/config.properties
./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `SpamDaoTest.pageFiltersByVietnamDatesAndReportedUsernameOrEmail`, `sortsByTimeAndByUsernameInTheDatabase`, `pagesFiftyAtATime` | Reports at 00:00 on 01/09 and 23:59 on 30/09 are in, 23:59 on 31/08 and 00:00 on 01/10 are out; " MINH " finds 2; "TRANLAN.WORK" (email only) finds sp_lan; the reporter name is not searched; 4 sort orders; 52 rows → pages of 50 + 2, "Hiển thị 51–52 / 52" | PASS |
| 2 | `SpamDaoTest.dismissClosesOnlyThatReportOnce` | Only that report is DISMISSED, `SPAM_DISMISSED` row with `target_report_id`, second dismiss refused with "Báo cáo đã được xử lý. Tải lại danh sách." | PASS |
| 3 | `SpamDaoTest.lockResolvesEveryPendingReportAboutThatUserInOneTransaction` + `AdminDaoTest` (13) | User LOCKED; its 2 PENDING reports RESOLVED, its DISMISSED one unchanged, another user's report still PENDING; 1 `USER_LOCKED` + 2 `SPAM_RESOLVED` | PASS |
| 4 | `KickClientTest` (3) | Request line has `type`, `userId`, `adminToken`; ACK returns; `FORBIDDEN` answer throws "FORBIDDEN"; closed port throws | PASS |
| 5 | `AdminScreensTest.spamScreenDismissesAndLocksFromAReport` | "3 báo cáo" for `s14_`; "Bỏ qua" → "Đã bỏ qua"; "Khóa tài khoản" → both rows "Đã xử lý · đã khóa" and the warning "(không kết nối được ChatServer)" | PASS |
| 6 | `AdminScreensTest.usersScreenLockWarnsWhenTheKickFails` | S11 "Khóa" with no ChatServer: same warning after reload, button turns into "Mở khóa", user LOCKED | PASS |
| 7 | `./mvnw -q -o -B clean verify -Dchat.config=<repo>/config.properties` (17/12) | Exit 0: common 23, server 42, user 150, admin 61 tests, 0 failures / errors / skipped | PASS |
| 8 | Real kick: start ChatServer from #29 (`admin.token` set on both sides), log in `demo_an` in UserApp, give `demo_an` a PENDING report (UserApp D02 from #33, or an `INSERT INTO spam_reports`), lock it from S14 | UserApp of `demo_an` gets FORCE_LOGOUT and goes back to login; S14 shows no warning | NOT RUN (`ADMIN_KICK` is only on #29's branch) |

## 6. TECHNICAL NOTES

- The kick runs after `setLocked` has committed, inside the same `Async` background call, so the lock never waits on or rolls back because of ChatServer. ChatServer already rechecks the account status on every command, so a failed kick only leaves an idle session open until its next command.
- `KickClient` sends the type as the string `"ADMIN_KICK"` because `MessageType` on `main` has no such constant yet (#29 adds it).
- `kickAfterLock` maps `ConnectException`/`UnknownHostException` to "không kết nối được ChatServer", `SocketTimeoutException` to "ChatServer không trả lời", an error answer to its code.
- S14 and S11 lock dialogs block in `showAndWait`; the screen tests fire the button with `Platform.runLater` and press OK in the dialog. The main test stage is never shown, so the tests run `applyCss()`/`layout()` before looking for buttons inside table cells.
- `spam_reports_pending_pair_uidx` allows one PENDING report per (reporter, reported) pair; test fixtures give each report its own reporter.

### Changes from the original plan

- The 12/12 plan (CONTROL_* audit chain with `operation_id`, "Thử lại", kick note read back from the audit log, kick after soft delete, `ADMIN_ONLINE_USERS`) was replaced before approval by the cut scope of tracking.md; see plan.md §1.
- `KickClientTest` has a third case (error answer → code) besides ACK and no server, and `AdminScreensTest` has an S11 case, so step 4 is tested instead of checked by hand.

## 7. KNOWN ISSUES / LIMITATIONS

- Real `ADMIN_KICK` against ChatServer not run (test 8): the handler is only on Minh's #29.
- A failed kick is not recorded anywhere and has no retry; reopening S14 does not show it again (cut on 12/12).
- No S14 status filter; S11 has no Online badge or "Kết nối" filter (`ADMIN_ONLINE_USERS` cut).
- The warning line on S14 is cleared by the next "Bỏ qua" or lock, not by filtering.
