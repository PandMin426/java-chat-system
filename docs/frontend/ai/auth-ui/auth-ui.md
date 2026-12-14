# FEATURE — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Last updated | 12/12/2026 (iteration 4, real server) |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Round 1 of the account screens in UserApp: S01 Đăng nhập and S02 Đăng ký now send real commands through `AuthApi`, the main window's logout button ends the session, and the app returns to S01 with a reason when the server kicks the session or the connection drops. With `chat.mock=true` the commands are answered by `MockAuth`; with `chat.mock=false` they go to Minh's server over `TcpServerConnection` (checked on 12/12 against `feature/profile-server`).

---

## 2. PURPOSE / USE CASE

- **Actor:** Khách (guest) and User.
- **Trigger:** clicking "Đăng nhập", "Đăng ký" or "Đăng xuất"; server push `FORCE_LOGOUT`; the connection closing.
- **Goal:** UC-01 create an account, UC-02 log in and reach the main window, UC-03 log out; see a clear Vietnamese message for every rejected case.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `login` (returns `ProfileResult`, the `{profile}` answer), `register`, `logout` (ends the session first, then sends `LOGOUT` on the session's connection); records `LoginRequest`, `LoginResult`, `ProfileResult`, `RegisterRequest` (stand-ins for Minh's `AuthDto`, which is not on `main` yet) |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | Client checks BR-01 (username), full name, BR-02 (email format), BR-03 (password), confirm |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/ErrorText.java` | `server(error)` unwraps the `ServerException`; `of(error)` gives the message for `LOCKED`, `FORBIDDEN` (ADMIN account in UserApp), `RATE_LIMITED`, `UNAVAILABLE`, other codes, and non-server failures |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Mock `LOGIN`/`REGISTER`/`LOGOUT`; accounts `an_nguyen` (active), `cuong_le` (locked), password `matkhau123`; errors carry a Vietnamese message and `field` like the server |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockAuth` on the mock; `currentUser`; login ticket (`beginLogin`, `completeLogin`, `isCurrent`) bound to the session's connection; `logout()` (a TCP connection is dropped at once so the next login opens a new socket); `watch()` puts the `FORCE_LOGOUT` and close listeners on every new connection (the mock and each `TcpServerConnection`); only events from the session's connection end the session, and S01 with the reason is shown when a user was set |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showLogin(username, notice)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Real login, empty-field check, button disabled while waiting, error messages, `prefill`; takes a ticket before `LOGIN`, sets the user on the answer thread and opens ChatView only while the ticket is valid |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/RegisterController.java` | Runs all rules at once, errors under each field, data kept, `CONFLICT` → username or email field from `ServerException.field()`, success → S01 with username and note |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `onLogout`: `AuthApi.logout()` (ends the session, sends `LOGOUT`), back to S01 without waiting |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/LoginView.fxml` | `noticeBox`/`noticeLabel` (style `note acc`), `loginButton` id |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/RegisterView.fxml` | V1 sample values turned into prompts; new `fullNameError`, `passwordError`, `formError`; `registerButton` id |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | 5 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | 10 tests: API on the mock, `CONFLICT` field, error text (incl. `FORBIDDEN`), `FORCE_LOGOUT` and lost connection |
| CREATED | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | 5 tests on a local `ServerSocket` with the FX thread held: `FORCE_LOGOUT`/EOF right after the `LOGIN` answer, quick login after a slow `LOGOUT`, S01 locked while `LOGIN` waits, server down |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Opens a mock session; enters the main window with `enterMain()`; auth test now checks the empty-field message |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection`. Names follow `docs/backend/protocol.md` on Minh's `feature/profile-server` (PR #25).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `LOGIN` | Client -> Server | `{username, password}` | `{profile: {userId, username, fullName, email, address, birthDate, gender, createdAt, mustChangePassword}}`; the client keeps the 5 fields of `LoginResult`; errors `UNAUTHENTICATED` (wrong or unknown, same for both), `LOCKED`, `FORBIDDEN` (ADMIN account) |
| `REGISTER` | Client -> Server | `{username, fullName, email, password, birthDate?, gender?, address?}` | `{profile}` (not read); error `CONFLICT` with `field` `username` or `email` |
| `LOGOUT` | Client -> Server | `{}` | `{}`; the server then closes the socket and the next command opens a new one |
| `FORCE_LOGOUT` | Server -> Client (push) | `{reason}` (not read) | client returns to S01; the server then closes the socket |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Real server: Minh's server from `feature/profile-server` on a PostgreSQL 17 database loaded with `script/schema.sql` and `script/demo_data.sql`; the config file has `db.url`, `db.user`, `db.password`, `chat.host`, `chat.port` and `chat.mock=false`, and UserApp uses the same file through `-Dchat.config`.

### How to run
```bash
./mvnw -q -o verify
# then run UserApp from the IDE with working directory = repo root
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `AuthRulesTest` | 5/5 pass | PASS |
| 2 | `AuthApiTest` | 10/10 pass | PASS |
| 3 | `./mvnw -q -o verify` | exit 0; old `FxmlLoadTest` 21, `NavigationTest` 8 and admin tests still pass | PASS |
| 4 | Screens driven on the mock (temporary probe that types into the fields and fires the buttons, deleted after the run): (a) `an_nguyen` logs in; (b) `AN_NGUYEN` logs in; (c) wrong password and `cuong_le` show the two messages; (d) register `binh_tran`, S01 shows the note and username, login works; (e) taken username / email show under their field; (f) logout returns to S01; invalid S02 input shows all 5 errors and keeps the data | All steps as expected | PASS |
| 5 | (Iteration 4) `./mvnw -q -o -B verify` | exit 0, 96 tests | PASS |
| 6 | (Iteration 4, K1) Real server `feature/profile-server` (`ff8a19c`), DB `chatdb_k1`, port 19999. A temporary driver (kept outside the repo) loads the real S01/S02/main FXML, types into the fields and fires the buttons; the "second UserApp" is a second `TcpServerConnection` logging in to the same account. (a) register a new account → S01 with note and username; (b) same username in other case → error under username only; (c) same email in other case → error under email only; (d) login → main window; (e) 2nd login → app 1 on S01 with "Tài khoản của bạn vừa đăng nhập ở máy khác.", no "Mất kết nối"; (f) login again; (g) logout → S01 with no note; (h) login again; (i) wrong password message; (j) `demo_admin` → "Tài khoản quản trị chỉ dùng AdminApp." | 12/12 checks as expected; no error in the server log | PASS |
| 7 | (Iteration 6) `SessionRaceTest`: `LOGIN` answered, then `FORCE_LOGOUT` or EOF while the FX thread is held | User `null`, S01 with "đăng nhập ở máy khác" / "Mất kết nối", a later login opens ChatView | PASS (fails on the old code) |
| 8 | (Iteration 6) `SessionRaceTest`: logout, the server holds the `LOGOUT` answer, log in again, then the old socket answers and closes | Second `LOGIN` on a new socket; still logged in, no notice | PASS (fails on the old code) |
| 9 | (Iteration 6) `SessionRaceTest`: log in with the server down | "Không kết nối được máy chủ. Thử lại.", username kept, no "Mất kết nối" screen | PASS |
| 10 | (Iteration 6) `./mvnw -o -B verify` | exit 0, 105 tests | PASS |
| 11 | (Iteration 8) `SessionRaceTest`: the server holds the `LOGIN` answer, then fails it | Login button, "Quên mật khẩu?" and "Tạo tài khoản" disabled while waiting, enabled again with the wrong-password message | PASS (fails on the old code) |

---

## 6. TECHNICAL NOTES

- Results come back on the mock thread; every UI change is inside `Platform.runLater`.
- Login order on the mock: password is checked before the lock, so a locked account with a wrong password still gets "Tên đăng nhập hoặc mật khẩu không đúng" and the lock is not revealed.
- Logout does not wait for the server (UC-03 still works when the server is gone); the `LOGOUT` failure is ignored.
- `AppSession.close()` clears the user first, so closing the app does not trigger the "Mất kết nối" navigation.
- Session = the connection the login went out on plus a ticket (`loginId`). Every login, logout and session end bumps the ticket, so a late `LOGIN` answer cannot reopen a session that `FORCE_LOGOUT`, EOF or logout already ended. Events from any other connection are ignored.
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 8 (PR #18 second review, 14/12): S01 disables both links while `LOGIN` waits; `SessionRaceTest` checks the user before closing the new socket.
Iteration 6 (PR #18 review, 14/12): login ticket bound to the session's connection; logout drops the TCP connection at once; `setCurrentUser`/`clearUser` removed (`feature/auth-ui-2` must switch `ProfileController` when this is merged into it).
Iteration 4 (12/12): `LOGIN` is read as `{profile}` (`ProfileResult`), `CONFLICT` uses `error.field`, `FORBIDDEN` has its own text, and the session listeners are attached to every new TCP connection. Iterations 2–3 (S09, D9, S03) are on `feature/auth-ui-2`.
Iteration 1: `AuthApiTest` moved from `api/` to package `com.chatapp.user` to reuse the shared JavaFX start-up (`FxTestSupport`), because starting JavaFX twice broke the old tests.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `AuthApi` records are client stand-ins: PRs #15/#25 (`AuthDto`) are not merged into `main` yet. When they are, replace them with `AuthDto` (same shape).
- After "Mất kết nối" the mock connection stays closed; logging in again needs an app restart. The real TCP connection opens a new socket on the next command.
- K1 used a second `TcpServerConnection` as the "second UserApp", not a second UserApp window.
- `mustChangePassword` is received but not shown yet (banner D9 is round 2, 30/11).
- Rail avatar still shows the V1 initials "AN" for every user (out of scope).
- `ScreenshotTool` would now capture S02 as an empty form.
