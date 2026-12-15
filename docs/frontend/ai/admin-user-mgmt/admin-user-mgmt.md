# FEATURE — admin-user-mgmt

| Field | Value |
|---|---|
| Feature name | `admin-user-mgmt` |
| Created | 03/12/2026 |
| Last updated | 06/12/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

The first half of AdminApp now works on the real PostgreSQL database through JDBC (roadmap A1–A3): S10 admin login, S11 user management (search, status filter, sort, 50 per page, 3 detail tabs, add / edit / reset password, lock / unlock, soft delete), S12 the system login log and S13 the group list with its members and admins. AdminApp reads and writes the database directly (D1) and needs no ChatServer for these screens. Every write appends one `admin_audit_log` row in the same transaction.

---

## 2. PURPOSE / USE CASE

- **Actor:** Admin.
- **Trigger:** "Đăng nhập" on S10; the S11 search box, Tài khoản filter, header clicks, Trước / Sau, row selection and the buttons Thêm người dùng, Sửa, Đặt lại mật khẩu, Khóa / Mở khóa, Xóa; the S12 date range, search and double-click; the S13 filter, header clicks and row selection.
- **Goal:** UC-30 admin login, UC-31 list users, UC-32 add, UC-33 edit, UC-34 soft delete, UC-35 lock / unlock, UC-36 reset password, UC-37 a user's login history, UC-38 a user's friends, UC-39 system login log, UC-40 groups and their members.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/admin/pom.xml` | `postgresql` (runtime) + `HikariCP`, versions from the Spring Boot BOM |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/db/Db.java` | HikariCP pool from `AppConfig` `db.*`; `read`, `inTransaction`, `query`, `update`, `count`; dates in `Asia/Ho_Chi_Minh` |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/AdminSession.java` | Signed-in admin + the `Db` (tests swap in their own with `useDb`) |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/model/AdminUser.java`, `UserRow.java`, `LoginRow.java`, `GroupRow.java`, `GroupMember.java`, `Page.java` | Records returned by the DAOs; `GroupMember.since` is the join date in S13 and the friendship date in the S11 friends tab |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/AdminAuthDao.java` | `login`: active, non-deleted ADMIN + BCrypt; `LOGIN_SUCCESS` audit, no `login_history` |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/UserDao.java` | `page`, `create`, `update`, `resetPassword`, `setLocked`, `softDelete`, `friendsOf`; validation like `REGISTER`; duplicate username / email mapped by index name to the form field |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/LoginHistoryDao.java` | `page` over a local date range (Q03), `recentFor` (latest 50 of one user) |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/GroupDao.java` | `page` with current member count and closed status, `members` from open `membership_periods` (Q09) |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/dao/AuditDao.java`, `DaoException.java` | Audit row with actor snapshot; refusal with Vietnamese message + form field |
| CREATED | `src/admin/src/main/java/com/chatapp/admin/controller/Async.java` | Runs a DAO call off the FX thread, hands back the result or a short Vietnamese error |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/AdminApp.java` | Closes the pool on stop |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/AdminNavigator.java` | Form / reset dialogs get the selected user and a reload callback; `showUsers(username)` for S12 double-click |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/controller/AdminLoginController.java`, `AdminMainController.java`, `UsersController.java`, `UserFormController.java`, `ResetPasswordController.java`, `LoginLogController.java`, `GroupsController.java` | Real data and actions |
| MODIFIED | `src/admin/src/main/resources/com/chatapp/admin/view/AdminLoginView.fxml`, `UsersView.fxml`, `UserFormDialog.fxml`, `ResetPasswordDialog.fxml`, `LoginLogView.fxml`, `GroupsView.fxml` | `fx:id`s, handlers, error lines, real header / pager labels |
| MODIFIED | `src/admin/src/main/java/com/chatapp/admin/sample/SampleData.java` | S11–S13 sample data removed; S14–S17 data kept |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/TestDb.java` | Throw-away schema `admin_test_<random>` on the database of `-Dchat.config`, loaded with `schema.sql` + `demo_data.sql` + a fixture, dropped afterwards |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/AdminDaoTest.java` | 10 DAO tests |
| CREATED | `src/admin/src/test/java/com/chatapp/admin/AdminScreensTest.java` | 4 UI tests on S10–S13 with the database |
| MODIFIED | `src/admin/src/test/java/com/chatapp/admin/FxTestSupport.java`, `NavigationTest.java`, `FxmlLoadTest.java`, `ScreenshotTool.java` | `waitUntil`, `nodes`; main window opened without login; new records |

---

## 4. DATA AND PROTOCOL

### Database changes
No schema change. AdminApp reads and writes these existing tables:

| Table | Read | Write |
|---|---|---|
| `users` | S10, S11, S12 snapshots | add, edit, reset (`password_hash`, `must_change_password = true`), lock / unlock (`account_status`), soft delete (`deleted_at`) |
| `login_history` | S11 tab, S12 | — |
| `friendships` | S11 tab | — |
| `spam_reports` | — | lock sets the user's PENDING reports to RESOLVED (D38) |
| `conversations`, `membership_periods` | S13, last-admin check before delete | — |
| `admin_audit_log` | — | `LOGIN_SUCCESS`, `USER_CREATED`, `USER_UPDATED`, `PASSWORD_RESET`, `USER_LOCKED`, `USER_UNLOCKED`, `USER_SOFT_DELETED` |

Accounts added in AdminApp get `registration_source = 'INTERNAL'` and `must_change_password = true`.

### Socket messages
N/A - this feature opens no socket. `ADMIN_KICK` after a lock comes with `admin-spam` (T11); `ADMIN_ONLINE_USERS` was cut on 12/12 (tracking §1.5, rule 2).

---

## 5. HOW TO RUN / TEST

### Prerequisites
- PostgreSQL 17 with a database created from `script/schema.sql` + `script/demo_data.sql` (the team uses a local `chatdb`).
- `config.properties` at the repo root (never committed) with `db.url=jdbc:postgresql://localhost:5432/chatdb`, `db.user`, `db.password`.

### How to run
```bash
# All tests; the database tests are skipped without -Dchat.config
./mvnw -q -o verify
# Admin tests against the database (each test class uses its own throw-away schema)
./mvnw -q -o -pl src/admin -am verify -Dchat.config=<absolute path>/config.properties
# Then run AdminApp from the IDE (working directory = repo root) and log in as demo_admin / DemoAdmin2026
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `AdminDaoTest` on local PostgreSQL 17.12 | 13/13: admin login rules + audit; paging, filter, sort; create / update validation and duplicate fields; birth date not after today (create and update, nothing written); reset hash + flag; lock resolves reports, unlock; soft delete and last-admin refusal, also when the other admin is already deleted or both are deleted at once; friends and recent logins; login log date range; group members, admins and closed status | PASS |
| 2 | `AdminScreensTest` on the same database | 4/4: only an admin gets in (3 messages); S11 search + add with duplicate username; S12 date range and count; S13 filter, counts and members tab | PASS |
| 3 | `FxmlLoadTest`, `NavigationTest` | 20/20, 4/4 | PASS |
| 4 | `./mvnw -q -o clean verify` (all modules, no database) | exit 0, 71 tests | PASS |

---

## 6. TECHNICAL NOTES

- Every DAO call runs off the FX thread (`Async`); a failure shows one red line and keeps the old rows. Connection failures show "Không kết nối được CSDL. Kiểm tra db.* trong config.properties.".
- Each write is one `Db.inTransaction` that also appends its audit row, so the audit log never misses a change.
- Duplicate username / email are caught from SQLState `23505` by index name (`users_username_ci_uidx`, `users_email_ci_uidx`), case-insensitive and including deleted accounts.
- Soft delete locks the target user, then the open groups where they are admin (`FOR NO KEY UPDATE`, by id), before checking for another admin who is not deleted. Two admins of one group deleted at the same time are therefore checked one after the other.
- Search in S11 / S12 / S13 is case-insensitive and accent-sensitive (`strpos(lower(...))`, as in Q08).
- Fixture inserts that go through `SELECT … UNION ALL` cast their timestamps (`timestamptz '…'`, `NULL::timestamptz`): a plain string literal in a UNION becomes `text` and PostgreSQL refuses it for a `timestamptz` column.
- Networking: none. No WebSocket library or API is used.

### Changes from the original plan
- Iteration 1 (03/12): `AdminUser`, `DaoException` and `AdminScreensTest` added; `NavigationTest` opens the main window without login.
- Iteration 2 (06/12): tests run on a local PostgreSQL instead of Supabase (user's choice); fixture timestamp casts; `AdminScreensTest` searches the never-shown main stage as well as the open dialogs.
- Iteration 3 (14/12, PR #23 review): the last-admin check ignores deleted admins and locks the groups first; create / update refuse a birth date after today (Vietnam time), shown on the date picker.

---

## 7. KNOWN ISSUES / LIMITATIONS

- No Online column, "Kết nối" filter or online count: `ADMIN_ONLINE_USERS` was cut on 12/12 (tracking §1.5, rule 2).
- Locking does not kick an online user yet (`ADMIN_KICK` comes with T11). A soft delete never kicks: T11 cut that on 12/12 (tracking §1.2). In both cases the server rejects that user's next protected command.
- Deleting the last admin of an open group is refused with the group name; transfer / closure (D33) and M10 were cut on 12/12 (tracking §1.5, rule 2), so the refusal stays.
- The S11 detail tabs and the S12 double-click are checked at DAO level only; no UI test drives them.
