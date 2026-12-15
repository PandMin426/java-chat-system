# PLAN — admin-user-mgmt

| Field | Value |
|---|---|
| Feature name | `admin-user-mgmt` |
| Created | 03/12/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (03/12/2026) |

---

## 1. SUMMARY

Makes the first half of AdminApp work on the real PostgreSQL database through JDBC (roadmap 03/12, A1–A3): S10 admin login, S11 user management with its 3 detail tabs and the add / edit / reset-password dialogs, lock / unlock and soft delete, S12 the system login log and S13 the group list with members and admins. AdminApp talks to the database directly (D1); it needs no ChatServer for this feature. Serves UC-30 to UC-40.

---

## 2. INPUT / OUTPUT

### Input
- S10: username + password, click "Đăng nhập" (or Enter).
- S11: search box (full name or username), combobox Tài khoản (tất cả / Hoạt động / Bị khóa), click on the Họ tên / Ngày tạo headers, Trước / Sau, select a row; buttons Thêm người dùng, Sửa, Đặt lại mật khẩu, Khóa / Mở khóa, Xóa.
- S11a/S11b dialog: username (add only), full name, email, birth date, gender, address, initial password (add only) + "Tạo ngẫu nhiên"; Lưu / Hủy.
- S11c dialog: new password + "Tạo ngẫu nhiên"; "Đặt lại mật khẩu" / Hủy.
- S12: date range Từ / Đến, search box, Trước / Sau, double-click a row.
- S13: name filter, click on the Tên nhóm / Ngày tạo headers, Trước / Sau, select a row.
- `config.properties` keys `db.url`, `db.user`, `db.password` (read through `AppConfig`).

### Output / Expected result
- S10: only a non-deleted `system_role = 'ADMIN'` account with the right BCrypt password enters the main window. A normal user → "Tài khoản không có quyền quản trị". Wrong username/password → "Tên đăng nhập hoặc mật khẩu không đúng." Locked admin → "Tài khoản đã bị khóa." No database → "Không kết nối được CSDL. Kiểm tra db.* trong config.properties." Success appends `admin_audit_log` `LOGIN_SUCCESS`, never `login_history` (UC-30, design 9.6).
- S11 table: non-deleted `USER` accounts, 50 per page, filtered and sorted in SQL; header line "N tài khoản · không gồm tài khoản đã xóa"; pager "Hiển thị a–b / N" and "page / pages".
- S11 detail: Thông tin (email, gender, birth date, address, created date), Lịch sử đăng nhập (that user's `login_history`, newest first, UC-37), Bạn bè (full name, username, friendship date, UC-38).
- Add: validated like `REGISTER` (username 3–30 `[A-Za-z0-9_]`, email format, password ≥ 8 with a letter and a digit and ≤ 72 UTF-8 bytes, full name required, gender Nam/Nữ/Khác or empty); duplicate username/email (case-insensitive, deleted accounts included) → error under that field; success → new row, `USER_CREATED` audit (UC-32).
- Edit: same fields except username; duplicate email → error under email; `USER_UPDATED` audit (UC-33).
- Reset password: new BCrypt hash, `must_change_password = true` (Q7), `PASSWORD_RESET` audit, no email (UC-36, D10).
- Lock: confirm with optional reason → `account_status = 'LOCKED'`, pending spam reports about that user → `RESOLVED` (D38), `USER_LOCKED` audit with the reason in `detail`. Unlock → `ACTIVE`, `USER_UNLOCKED` audit (UC-35).
- Delete: confirm by typing the username → `deleted_at` set, `USER_SOFT_DELETED` audit, the row leaves the list (UC-34, D11).
- S12: `login_history` rows in the local date range (Q03), username / full name snapshots, newest first, 50 per page, count label "N lượt đăng nhập"; double-click → S11 with the search box set to that username (UC-39).
- S13: groups with current member count (open periods), status Hoạt động / Đã đóng (`closed_at`), created date, 50 per page; tabs Thành viên / Admin from the open `membership_periods` (Q09), no message content (UC-40).
- Every database call runs off the FX thread; a failure shows a short red line on the screen and keeps the old rows.

---

## 3. SCOPE

### In scope
- `admin/db/Db`: HikariCP pool from `AppConfig` `db.*`; `query`, `inTransaction`.
- `admin/AdminSession`: the signed-in admin (id, username, full name) and the `Db`.
- `admin/model/`: `UserRow`, `LoginRow`, `GroupRow`, `GroupMember` moved out of `sample/SampleData` (with database IDs and the friendship date added), plus `Page<T>`.
- `admin/dao/`: `AdminAuthDao`, `UserDao`, `LoginHistoryDao`, `GroupDao`, `AuditDao`.
- Controllers wired to the DAOs: `AdminLoginController`, `AdminMainController` (logout clears the session), `UsersController`, `UserFormController`, `ResetPasswordController`, `LoginLogController`, `GroupsController`.
- FXML changes only where a control needs an `fx:id`, an `onAction` or an error line (S10, S11, S11a/b, S11c, S12, S13). No new view file.
- Lock and delete confirmations as small built-in JavaFX dialogs (`TextInputDialog`), so the view inventory stays at 11 files.
- `admin/pom.xml`: add `postgresql` (runtime) and `HikariCP`.
- Tests: DAO tests on the Supabase PostgreSQL (throw-away schema) loaded with `script/schema.sql` + `script/demo_data.sql` + a small fixture; update `NavigationTest`, `FxmlLoadTest`, `ScreenshotTool` to the new records and the real login.

### Out of scope
- Online column, "Kết nối" filter and the online count: they need `ADMIN_ONLINE_USERS` through `KickClient` (T11 `admin-spam`, 04/12). The column shows nothing and the filter stays disabled until then.
- `ADMIN_KICK` after lock / delete and the "Thử lại" note (D12): T11. Until then a locked user who is online keeps the open socket; the server already rejects their next protected command (it rechecks the account status).
- Deleting a user who is the last admin of an open group (D33 transfer / closure): roadmap 06/12 (T14, SQL from Minh, M10). This feature refuses that delete with a message naming the group.
- S14–S17 (spam, statistics): T11, T12. `SampleData` keeps what they still use.
- Server code, `protocol.md`, `common/**` (no change needed).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | QUESTION | Base branch. `Db` needs `AppConfig` (only on `feature/socket-client`, no PR yet) and the dialogs need `Passwords` + jBCrypt + the Spring Boot BOM (only in PR #14–#15). **Answer (user, 03/12):** do not merge PR #14–#15 into `main` while Minh still has review comments to look at; create `feature/admin-user-mgmt` from `main` and merge `origin/feature/auth-server` (= #14 + #15) and `origin/feature/socket-client` into it. Done: merge commits `86f5832`, `78abd79`. | RESOLVED |
| 2 | QUESTION | Database for verification. This machine has no PostgreSQL and no Docker. **Answer (user, 03/12):** use Supabase. Tests read the connection from `-Dchat.config=<file>` (same switch as Minh's FlowTests; the user fills in `db.*`, the file is never committed), create a throw-away schema `admin_test_<random>`, load `schema.sql` + `demo_data.sql` + a fixture into it and drop it at the end, so nothing else in that database is touched. Without `-Dchat.config` the database tests are skipped. | RESOLVED |
| 3 | ASSUMPTION | Accounts created in AdminApp get `registration_source = 'INTERNAL'` (not counted as self-registrations in S15) and `must_change_password = true`, for the same reason as Q7: the admin chose the password. | CONFIRMED (plan approved 03/12) |
| 4 | ASSUMPTION | S11 lists only `system_role = 'USER'` and `deleted_at IS NULL`. Admin accounts are not managed in S11. | CONFIRMED (plan approved 03/12) |
| 5 | ASSUMPTION | Locking from S11 also resolves the user's PENDING spam reports in the same transaction (D38 says a lock resolves every report about that account, wherever it is done). | CONFIRMED (plan approved 03/12) |
| 6 | ASSUMPTION | Every audit row gets a fresh `operation_id` and `outcome = 'SUCCESS'`; actor snapshots come from `AdminSession`. `CONTROL_*` rows belong to `KickClient` (T11). | CONFIRMED |
| 7 | ASSUMPTION | Search in S11 and S12 is case-insensitive and accent-sensitive (`strpos(lower(...))`, like Q08); S13 filters on `group_name` the same way. Paging is 50 rows (UC-31). | CONFIRMED (plan approved 03/12) |
| 8 | ASSUMPTION | The S11 detail login tab shows the latest 50 logins of that user (all dates); S12 opens on the current month (1st → today, Vietnam time). | CONFIRMED (plan approved 03/12) |

All rows of type QUESTION MUST have Status `RESOLVED` before coding starts.

---

## 5. APPROACH

### Step 1: Branch, dependencies, `Db`, `AdminSession`, `model/`
- **Action:** branch created per question 1; add `postgresql` + `HikariCP` to `admin/pom.xml` (versions from the Spring Boot BOM in the parent); write `Db` (HikariDataSource, `query(sql, mapper, args)`, `update`, `inTransaction(conn -> …)`), `AdminSession`, move the 4 records to `model/` and point `SampleData`, controllers, tests at them.
- **Verify:** `mvnw -pl src/admin -am verify` compiles and the existing `FxmlLoadTest` / `NavigationTest` still pass before any screen is rewired.

### Step 2: DAOs + DAO tests
- **Action:** `AdminAuthDao.login`, `AuditDao.append`, `UserDao` (`page`, `create`, `update`, `setPassword`, `setLocked`, `softDelete`, `lastAdminGroup`, `friendsOf`), `LoginHistoryDao` (`page` over Q03, `recentFor`), `GroupDao` (`page`, `members` over Q09). Each write is one `inTransaction` that also appends its audit row.
- **Verify:** `AdminDaoTest` on the Supabase throw-away schema: admin login OK / user refused / wrong password; create with duplicate username and email (different case, deleted account) → field errors; update; reset sets hash + flag; lock resolves PENDING reports; unlock; soft delete hides the row; last-admin delete refused; filters, sort and paging counts; login log date range; group member / admin lists. Every write leaves exactly one audit row of the right type.

### Step 3: S10 login and logout
- **Action:** `AdminLoginController` reads the fields, runs `AdminAuthDao.login` in the background, shows the error line or opens S11; `AdminMainController.onLogout` clears `AdminSession`.
- **Verify:** `NavigationTest` logs in as `demo_admin` / `DemoAdmin2026` and reaches S11; `demo_an` is refused with "Tài khoản không có quyền quản trị"; Đăng xuất returns to S10.

### Step 4: S11 and its dialogs
- **Action:** wire search, status filter, header sort, pager, detail tabs, add/edit form, reset dialog, lock/unlock and delete confirmations to `UserDao`; reload the current page after each action.
- **Verify:** UI test: add a user through the form → it appears in the table; duplicate username shows the error under the field; edit changes the detail pane; reset / lock / unlock / delete update the row; DB checks confirm the hash, flag, status and `deleted_at`.

### Step 5: S12 and S13
- **Action:** wire date range, search and pager of S12 to `LoginHistoryDao`, double-click → S11 searched by username; wire filter, sort, pager and the two tabs of S13 to `GroupDao`.
- **Verify:** UI test: S12 shows the fixture logins in range and the count; changing the range changes the rows; S13 shows the fixture group with the right member / admin counts and the closed group as "Đã đóng".

### Step 6: Full check and docs
- **Action:** run the whole build, refresh `ScreenshotTool` inputs, write `admin-user-mgmt.md`, update `work-log.md` and the tracker.
- **Verify:** `mvnw verify` green for all modules (database tests skipped without `-Dchat.config`), then `mvnw verify -Dchat.config=…` with the database tests running; manual run of AdminApp against Supabase described in the feature doc.

### Alternatives considered
- **Spring `JdbcTemplate` in AdminApp:** rejected, the roadmap fixes plain JDBC + HikariCP + `Db.inTransaction` for admin, and Spring would pull a large framework into `admin.jar`.
- **Load all rows and page / sort in the table:** simpler, but header sort would only sort the visible page and UC-31 asks for 50-row pages; SQL `ORDER BY … LIMIT/OFFSET` keeps the two consistent.
- **A DAO interface + fake for UI tests:** rejected (Rule 10); a real database tests the SQL and the screens together.
- **Embedded PostgreSQL in tests:** proposed, the user chose Supabase instead (question 2).

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/admin/pom.xml` | `postgresql`, `HikariCP` |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/db/Db.java` | Connection pool and transaction helper |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/AdminSession.java` | Signed-in admin + `Db` |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/UserRow.java`, `LoginRow.java`, `GroupRow.java`, `GroupMember.java`, `Page.java` | Records returned by the DAOs |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/dao/AdminAuthDao.java`, `UserDao.java`, `LoginHistoryDao.java`, `GroupDao.java`, `AuditDao.java` | SQL for S10–S13 |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/controller/Async.java` | Runs a DAO call off the FX thread and hands the result back with `Platform.runLater` |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | Remove the S11–S13 records and lists; keep S14–S17 data |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/AdminNavigator.java` | `UserRow` import from `model/`; form / reset dialogs get the selected user and a callback to reload |
| MODIFY | `src/admin/src/main/java/com/chatapp/admin/controller/AdminLoginController.java`, `AdminMainController.java`, `UsersController.java`, `UserFormController.java`, `ResetPasswordController.java`, `LoginLogController.java`, `GroupsController.java` | Real data and actions |
| MODIFY | `src/admin/src/main/resources/com/chatapp/admin/view/AdminLoginView.fxml`, `UsersView.fxml`, `UserFormDialog.fxml`, `ResetPasswordDialog.fxml`, `LoginLogView.fxml`, `GroupsView.fxml` | `fx:id`, handlers, error lines, real header / pager labels |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/TestDb.java` | Opens the database from `-Dchat.config`, creates a throw-away schema, loads schema + demo data + fixture, drops it afterwards |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/AdminDaoTest.java` | DAO checks of step 2 |
| CREATE | `src/admin/src/main/java/com/chatapp/admin/model/AdminUser.java`, `dao/DaoException.java` | Iteration 1: audit actor snapshot; refusal with message + field |
| CREATE | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | Iteration 1: S10–S13 UI checks that need the database |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/FxTestSupport.java` | Iteration 1: `waitUntil`, `nodes` |
| MODIFY | `src/admin/src/test/java/com/chatapp/admin/NavigationTest.java`, `FxmlLoadTest.java`, `ScreenshotTool.java` | Real login, new records, S11–S13 checks |
| CREATE | `docs/frontend/ai/admin-user-mgmt/admin-user-mgmt.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- `org.postgresql:postgresql` (version from the Spring Boot 3.4.1 BOM) — JDBC driver.
- `com.zaxxer:HikariCP` (version from the BOM) — connection pool named in the roadmap.
- `org.mindrot:jbcrypt 0.4` through `common/security/Passwords` — same hashing as the server.

### Depends on other features
- `socket-client` (Trang) — `AppConfig` to read `db.*`.
- `socket-server` + `auth-server` (Minh, PR #14–#15) — `Passwords`, jBCrypt and the Spring Boot BOM in the parent POM; `script/demo_data.sql` with `demo_admin`.
- `admin-spam` (T11) will add `KickClient`, the Online column and `ADMIN_KICK` on top of this feature.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (it opens no socket at all; JDBC only).
- [x] No WebSocket library or API (`javax.websocket`, `spring-boot-starter-websocket`, Tyrus, Java-WebSocket, Socket.IO, ...) is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Supabase connection differs from a local PostgreSQL (IPv6-only direct host, transaction pooler breaks prepared statements) | MEDIUM | Use the Session pooler URL (port 5432) or add `prepareThreshold=0`; documented in the feature doc |
| Database tests silently skipped when nobody passes `-Dchat.config` | MEDIUM | The skip message names the switch; the feature doc and the PR state the exact command; results recorded in section 9 only from a real run |
| UI tests now depend on a database and get slow (remote Supabase) | MEDIUM | One schema per test class, created once; `FxmlLoadTest` keeps working without a session (screens load empty) |
| PR #14–#16 change after this branch is made (Minh fixes review comments) | LOW | Only `Passwords`, the BOM and `demo_data.sql` are used; rebase when they merge |
| Unique-violation mapping depends on index names | LOW | Map SQLState `23505` by constraint name `users_username_ci_uidx` / `users_email_ci_uidx`, covered by a test |
| Lock without `ADMIN_KICK` leaves an online user connected until T11 | LOW | Stated in the feature doc; server rechecks status on every protected command |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Only an active ADMIN logs in; each refusal shows its own message; success writes `LOGIN_SUCCESS` and no `login_history` | `AdminDaoTest` + `AdminScreensTest.onlyAnAdminGetsIn` | PASS |
| 2 | S11 lists non-deleted users, 50 per page, with search, status filter and sort by name / created date | `AdminDaoTest` paging cases + UI test | PASS |
| 3 | Add / edit validate like `REGISTER`, map duplicates to the right field, and write `USER_CREATED` / `USER_UPDATED` | `AdminDaoTest` + UI test with a duplicate | PASS |
| 4 | Reset stores a valid BCrypt hash and sets `must_change_password`; `PASSWORD_RESET` audit | `AdminDaoTest` (`Passwords.matches` on the stored hash) | PASS |
| 5 | Lock / unlock change the status, lock resolves PENDING reports; delete sets `deleted_at` and is refused for a last group admin | `AdminDaoTest` | PASS |
| 6 | Detail tabs show that user's logins (newest first) and friends with the friendship date | `AdminDaoTest.detailTabsListFriendsAndRecentLogins` (DAO level only; no UI test drives the tabs) | PASS |
| 7 | S12 shows logins in the date range with the right count; double-click opens S11 on that user | `AdminScreensTest.loginLogFiltersByDateRange` + `AdminDaoTest` (double-click not driven by a test) | PASS |
| 8 | S13 shows groups, member / admin counts and closed status; tabs list the open members / admins | `AdminScreensTest.groupsScreenCountsGroups` + `AdminDaoTest` | PASS |
| 9 | Whole build green, including the existing admin and user tests | `mvnw clean verify` (71 tests) + admin with `-Dchat.config` (38 tests) | PASS |

Allowed Result values: `NOT RUN` / `PASS` / `FAIL`. Update the Result as soon as a check is done.

---

## 10. ITERATION LOG

## [ITERATION 1 - 03/12]
**Reason for change:** details found while coding steps 1–5.
**Old approach:** 4 records moved to `model/`; UI checks inside `NavigationTest`; `FxTestSupport` unchanged.
**New approach:** `model/AdminUser` added (actor snapshot for audit rows); `GroupMember` drops the precomputed initials and gains `since` (joined date in S13, friendship date in the S11 friends tab, UC-38), so no separate friend record is needed; `dao/DaoException` carries the Vietnamese message and the form field. Login now needs the database, so `NavigationTest` opens the main window directly (no session, empty tables) and the database-backed UI checks live in a new `AdminScreensTest`; `FxTestSupport` gets `waitUntil` and `nodes` for it. `.gitkeep` removed from `dao/`, `db/`, `model/`.
**Impact:** files added: `model/AdminUser.java`, `dao/DaoException.java`, `AdminScreensTest.java`; `FxTestSupport.java` modified. Section 9 criteria unchanged.

## [ITERATION 2 - 06/12]
**Reason for change:** first run against a real database (06/12).
**Old approach:** database tests on Supabase (question 2).
**New approach:** the user chose a local PostgreSQL 17 (`chatdb` on `localhost:5432`, loaded with `schema.sql` + `demo_data.sql`); `TestDb` is unchanged and still makes its own throw-away schema. Two test fixes found by that run: the fixture's `INSERT … SELECT … UNION ALL` into `conversations` and the `friendships` insert now cast their timestamps (`timestamptz '…'`, `NULL::timestamptz`), because a plain literal in a UNION resolves to `text`; `AdminScreensTest` now searches the main stage as well as `Window.getWindows()` (the main stage is never shown, so it is not listed there) and its timeout message lists the labels on screen.
**Impact:** `TestDb.java`, `AdminScreensTest.java` modified; no production code changed. Section 9 run: all criteria PASS.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 06/12/2026 |
| Commit message to use | `feat(admin-user-mgmt): manage users, login log and groups in AdminApp over JDBC` |
| Notes | Verified on local PostgreSQL 17.12. The branch also carries `feature/auth-server` and `feature/socket-client` merged in (question 1), so it merges after PR #14–#15 and #17. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [admin-user-mgmt.md](./admin-user-mgmt.md)*
