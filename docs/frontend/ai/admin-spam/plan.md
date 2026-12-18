# PLAN — admin-spam

| Field | Value |
|---|---|
| Feature name | `admin-spam` (T11) |
| Created | 12/12/2026 (rewritten 17/12/2026 to the scope in [tracking.md](../../../tracking.md) §1.2) |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (17/12/2026) |

---

## 1. SUMMARY

S14 Báo cáo spam of AdminApp reads and handles `spam_reports` in PostgreSQL: the admin filters reports by date range and by the reported username, sorts them by time or by username, pages through them, dismisses one report ("Bỏ qua") or locks the reported account ("Khóa tài khoản"), which resolves every PENDING report about that user in the same transaction (UC-41 → UC-35, D38). After the lock commits, AdminApp sends one `ADMIN_KICK` to ChatServer through a new `KickClient` over `java.net.Socket`; if that fails the screen shows one warning line. This covers Excel admin rows 4.1–4.3 (0.75).

The 12/12 version of this plan (CONTROL_* audit chain, kick retry, kick note read back from the audit log, kick on soft delete, `ADMIN_ONLINE_USERS`) was cut on 12/12 in tracking.md and is not built.

---

## 2. INPUT / OUTPUT

### Input
- S14: Từ / Đến (Vietnam-local days, default first day of this month → today), reported-username search text, a click on the "Thời gian" or "Người bị báo cáo" header, Trước / Sau page buttons, "Khóa tài khoản" or "Bỏ qua" on a PENDING row.
- `config.properties`: `chat.host`, `chat.port`, `admin.token` (already in `config.example.properties`).

### Output / Expected result
- S14 rows from `spam_reports` joined with `users` (Q07 shape): time, reporter username, reported username + full name, reason as stored ("—" when NULL), and either the two buttons (PENDING) or a badge "Đã xử lý · đã khóa" (RESOLVED) / "Đã bỏ qua" (DISMISSED). 50 per page, "Hiển thị a–b / n", count label "n báo cáo".
- "Bỏ qua": that report becomes `DISMISSED` with `resolved_at` and `resolved_by_user_id`; audit `SPAM_DISMISSED` with `target_report_id`. A report that is no longer PENDING is refused with "Báo cáo đã được xử lý. Tải lại danh sách."
- "Khóa tài khoản" (confirm dialog with optional reason, as on S11): `UserDao.setLocked` locks the user, turns every PENDING report about the user to `RESOLVED`, writes `USER_LOCKED` and one `SPAM_RESOLVED` (with `target_report_id`) per resolved report, all in one transaction. Then `ADMIN_KICK {userId, adminToken}`; on ACK nothing more is shown, otherwise the warning line "Đã khóa <username> nhưng chưa ngắt được phiên đang mở (<lý do>). Người này bị chặn ở lệnh kế tiếp hoặc lần đăng nhập sau."
- S11 "Khóa" uses the same kick + warning line (assumption 3).

---

## 3. SCOPE

### In scope
- `SpamDao.page` (Q07 filters + username text, two sorts, paging) and `SpamDao.dismiss`.
- `UserDao.setLocked` (lock branch) also appends `SPAM_RESOLVED` per resolved report; `AuditDao` gets an overload with `targetReportId`.
- `KickClient`: one short connection per command, one JSON line each way (`JsonCodec`, `Request` from `common/protocol`), 3 s connect / 5 s read limit. T19 will add `RESET_PASSWORD` to the same class.
- S14 wired to the DB; kick after lock on S14 and S11 with the one warning line.
- Remove the admin `sample/SampleData.java` (S14 was its last user).
- Tests: `SpamDaoTest`, `KickClientTest` (ACK, no server), one S14 case in `AdminScreensTest`.

### Out of scope
- `operation_id` reuse and the `CONTROL_REQUESTED/ACKNOWLEDGED/FAILED/UNKNOWN` chain, "Thử lại", reading failed kicks back when the screen reopens (cut 12/12, tracking T11 "Không làm").
- Kick after soft delete on S11; `ADMIN_ONLINE_USERS` (Online badge and "Kết nối" filter on S11).
- Server handler `ADMIN_KICK` (Minh, M8, PR #29) and UserApp `REPORT_SPAM` (M7 + T9, PR #33).
- A status filter on S14 (not in Excel 4.1–4.3).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Branch `feature/admin-spam` is fast-forwarded to `main` (1c15b03, has #23 and #28); the PR targets `main`. | CONFIRMED |
| 2 | ASSUMPTION | `ADMIN_KICK` is not on `main` yet (it is in Minh's #29). `KickClient` sends the type as the string `"ADMIN_KICK"` and is tested against a fake `ServerSocket` that answers like protocol.md. The real check runs against #29's server only if it can be started locally; otherwise it stays NOT RUN. | CONFIRMED |
| 3 | QUESTION | Also kick after "Khóa" on S11? protocol.md lists `ADMIN_KICK` after a lock on S11, it reuses the same 3-line call, and tracking only cuts the kick after soft delete. Answer 17/12: yes. | CONFIRMED |
| 4 | ASSUMPTION | Username search matches the reported username only (Excel 4.2 "tên đăng nhập"), case-insensitive substring like S12. Sort by username uses `lower(username)`, then `reported_at DESC`, then `report_id`. | CONFIRMED |
| 5 | ASSUMPTION | Any kick failure (no server, timeout, error answer such as `FORBIDDEN` or `CONFLICT`) is only shown on screen, not written to the audit log (no CONTROL_* rows). | CONFIRMED |

---

## 5. APPROACH

### Step 1: `SpamDao`, `SpamRow`, audit rows
- **Action:** `model/SpamRow(reportId, reportedAt, reporterUsername, reportedUserId, reportedUsername, reportedFullName, reason, status)`. `SpamDao.page(from, to, query, Sort, page)` with `Sort { TIME_DESC, TIME_ASC, USERNAME_ASC, USERNAME_DESC }`, same date window and count + `LIMIT/OFFSET` shape as `LoginHistoryDao.page`. `SpamDao.dismiss(actor, reportId)`: `UPDATE … SET status = 'DISMISSED', resolved_at = GREATEST(CURRENT_TIMESTAMP, reported_at), resolved_by_user_id = ? WHERE report_id = ? AND status = 'PENDING'`, 0 rows → `DaoException`; audit `SPAM_DISMISSED`. `AuditDao.append` overload with `targetReportId`. `UserDao.setLocked`: the existing resolve `UPDATE` gets `RETURNING report_id`, one `SPAM_RESOLVED` per id.
- **Verify:** `SpamDaoTest` on `TestDb`: date edges (00:00 / 23:59 Vietnam time), username filter, the four sorts, page total; dismiss once OK and twice refused, audit row with `target_report_id`; lock resolves only that user's PENDING reports and writes `USER_LOCKED` + n × `SPAM_RESOLVED`.

### Step 2: `KickClient`
- **Action:** `net/KickClient(host, port, adminToken)` with `kick(long userId)`: open socket (3 s connect, 5 s read), write `JsonCodec.encode(new Request("ADMIN_KICK", 1, {userId, adminToken}))` + `\n`, read one line, `ok: true` → return; `ok: false` → `IOException` carrying the error code; close. `AdminSession.kickClient()` builds it from `AppConfig` on first use; `useKickClient(...)` for tests (same pattern as `useDb`).
- **Verify:** `KickClientTest`: fake `ServerSocket` checks the request line has `type`, `userId`, `adminToken` and answers ACK → no exception; closed port → `IOException`.

### Step 3: S14 screen
- **Action:** `SpamController` follows `LoginLogController` (dates, search listener, request counter, pager, error label) plus DB-side sort like `UsersController` (`setSortPolicy(t -> true)`, header → `SpamDao.Sort`). Row buttons call `dismiss` / lock (confirmation with optional reason) via `Async`, then reload; after a lock the kick runs in the same `Async` call after the commit and its failure text goes to the warning line. `SpamView.fxml`: `fx:id`s for search, count, error, pager; the existing `kickFailedNote` keeps its label and loses the "Thử lại" button. Delete `sample/SampleData.java`.
- **Verify:** `AdminScreensTest`: S14 lists the `TestDb` reports, filtering by a username narrows the rows, "Bỏ qua" turns a row into "Đã bỏ qua", "Khóa tài khoản" turns all that user's rows into "Đã xử lý · đã khóa" and, with no ChatServer, shows the warning line. `FxmlLoadTest` and `NavigationTest` still pass.

### Step 4: S11 lock kick (only if question 3 = yes)
- **Action:** `UsersController.onToggleLock`: when locking, call `kickClient().kick` after `setLocked` returns, inside the same `Async` work; failure → the existing error label with the same warning text.
- **Verify:** `AdminScreensTest`/manual: lock on S11 with no server shows the warning, the user is still locked in the DB.

### Step 5: Whole build and real kick
- **Action:** Run the full build; if #29's server can run locally, start it and lock a logged-in demo user from S14.
- **Verify:** `./mvnw -q -o -B verify -Dchat.config=<local test config>` green; real kick: the UserApp session of that user is logged out (FORCE_LOGOUT) — or recorded as NOT RUN with manual steps in `admin-spam.md`.

### Alternatives considered
- Keep the 12/12 plan (CONTROL_* audit + retry + kick note from the audit log): about 3× the code for the same 0.75 weight; cut in tracking.md on 12/12.
- Sort on the client like the V1 sample: wrong across pages once there are > 50 reports; the DB sort costs one `ORDER BY` per enum value.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/SpamRow.java` | One S14 row |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/dao/SpamDao.java` | Q07 page, dismiss |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/dao/AuditDao.java` | Overload with `targetReportId` |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/dao/UserDao.java` | `setLocked` appends `SPAM_RESOLVED` per resolved report |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/net/KickClient.java` | `ADMIN_KICK` over `java.net.Socket` |
| DELETE | `src/admin/src/main/java/com/chatapp/admin/net/.gitkeep` | Folder now has a class |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/AdminSession.java` | Holds the `KickClient`; tests can replace it |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/SpamController.java` | S14 on the DB + kick after lock |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/SpamView.fxml` | `fx:id`s, pager, error label, warning line without "Thử lại" |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/UsersController.java` | Kick after "Khóa" (question 3) |
| DELETE | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | No user left after S14 |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/SpamDaoTest.java` | DAO tests on `TestDb` |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/KickClientTest.java` | Fake `ServerSocket` tests |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/TestDb.java` | More spam report fixture rows if the current ones do not cover the cases |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | S14 case |
| CREATE | `docs/frontend/ai/admin-spam/admin-spam.md` | Feature description (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- No new library. JDBC + HikariCP (`src/admin`), Jackson through `common` `JsonCodec`.

### Depends on other features
- `admin-user-mgmt` (#23, merged): `Db`, `AuditDao`, `UserDao.setLocked`, `Tables`, `Async`, `TestDb`.
- `socket-server` (#14, merged): `Request`, `JsonCodec` in `common/protocol`.
- Minh's M8 (#29, open): the real `ADMIN_KICK` handler, for the real check only.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking.
- [x] No WebSocket library or API (`javax.websocket`, `spring-boot-starter-websocket`, Tyrus, Java-WebSocket, Socket.IO, ...) is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| #29's handler answers differently from protocol.md | MEDIUM | Follow protocol.md; show the error code in the warning; recheck when #29 merges |
| Kick blocks the FX thread | MEDIUM | Runs inside `Async` with 3 s / 5 s limits |
| `admin.token` empty in `config.properties` | LOW | Server answers `FORBIDDEN`; the warning shows it, the lock itself is already committed |
| `setLocked` change breaks S11 tests | LOW | Existing `AdminDaoTest` lock cases run again in step 1 |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | S14 filters by date range and reported username or email, sorts by time and by username across pages (Excel 4.1, 4.2) | `SpamDaoTest` + `AdminScreensTest` on the throw-away schema | PASS 17/12: SpamDaoTest 3 page/sort cases, S14 screen case; PASS 18/12 with email (iteration 1): SpamDaoTest email-only search, S14 finds `baonham@` and shows the email, `clean verify` 333 tests (common 24, user 185, admin 67, server 57), 0 failures/skipped |
| 2 | "Bỏ qua" closes only that report and writes `SPAM_DISMISSED`; a second dismiss is refused | `SpamDaoTest` | PASS 17/12 |
| 3 | "Khóa tài khoản" locks the user, resolves all that user's PENDING reports, writes `USER_LOCKED` + `SPAM_RESOLVED` in one transaction (Excel 4.3, D38) | `SpamDaoTest` | PASS 17/12 (AdminDaoTest 13/13 still pass) |
| 4 | `KickClient` sends the protocol.md request and reports ACK vs. no server | `KickClientTest` | PASS 17/12, 3/3 (plus an error-answer case) |
| 5 | Lock with no ChatServer still locks and shows the one warning line | `AdminScreensTest` | PASS 17/12 on S14 and S11 (AdminScreensTest 6/6) |
| 6 | Whole build green | `./mvnw -q -o -B verify` with `-Dchat.config` on the local test DB | PASS 17/12: `clean verify` exit 0, 276 tests (common 23, server 42, user 150, admin 61), 0 skipped |
| 7 | Real kick logs out the locked user's UserApp | Server from #29 + UserApp + AdminApp, or NOT RUN with steps in `admin-spam.md` | NOT RUN: `ADMIN_KICK` is only on #29; manual steps in admin-spam.md test 8 |

---

## 10. ITERATION LOG

## [ITERATION 1 - 18/12]
**Reason for change:** T17 video script check: Excel admin 4.2 reads "Lọc theo thời gian/tên đăng nhập/email", but `SpamDao.page` matched only the reported username, so the email part of 4.2 was missing.
**Old approach:** the S14 search box matches `lower(t.username)` only.
**New approach:** the same box matches the reported user's username **or** email (`strpos` on both, one parameter each); `SpamRow` carries `reportedEmail`, shown next to the full name in "Người bị báo cáo" so the match is visible; prompt text "Tên đăng nhập hoặc email người bị báo cáo". `SpamDaoTest` gives `sp_lan` an email without the username and searches it. Reporter fields stay unsearched.
**Impact:** no file added or removed; criterion 1 now covers email (re-verified 18/12).

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 17/12/2026 |
| Commit message to use | `feat(admin-spam): handle spam reports on S14 and kick locked users` |
| Notes | Criteria 1–6 PASS; 7 (real kick) NOT RUN until #29 merges. Admin `SampleData` removed. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [admin-spam.md](./admin-spam.md)*
