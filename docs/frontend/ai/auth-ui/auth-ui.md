# FEATURE — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Last updated | 12/12/2026 (iterations 4–5, real server) |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Round 1 of the account screens in UserApp: S01 Đăng nhập and S02 Đăng ký now send real commands through `AuthApi`, the main window's logout button ends the session, and the app returns to S01 with a reason when the server kicks the session or the connection drops. With `chat.mock=true` the commands are answered by `MockAuth`; with `chat.mock=false` they go to Minh's server over `TcpServerConnection` (checked on 12/12 against `feature/profile-server`).

Round 2 (30/11, [ITERATION 2](./plan.md)): S09 Hồ sơ shows the logged-in user's profile, saves changes (`UPDATE_PROFILE`) and changes the password (`CHANGE_PASSWORD`). `LOGIN` now returns the whole profile in `{profile}`, as in Minh's draft protocol (PR #10). When the account must change its password (D9), a yellow bar on top of the main window says "Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới."; its link opens S09 on the Đổi mật khẩu tab and the bar goes away after the change.

Iteration 5 (12/12): S09 runs against the real server. Field errors follow `error.field`, and a successful password change ends the session: the user is sent back to S01 to log in with the new password.

---

## 2. PURPOSE / USE CASE

- **Actor:** Khách (guest) and User.
- **Trigger:** clicking "Đăng nhập", "Đăng ký" or "Đăng xuất"; server push `FORCE_LOGOUT`; the connection closing; in S09, "Lưu thay đổi", "Hoàn tác" and "Đổi mật khẩu"; logging in with `mustChangePassword = true` and the banner link "Đổi mật khẩu".
- **Goal:** UC-01 create an account, UC-02 log in and reach the main window, UC-03 log out, UC-05 update the profile, UC-06 change the password; see a clear Vietnamese message for every rejected case.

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
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | Records `Profile`, `ProfileResult` (replaces `LoginResult`), `UpdateProfileRequest`, `ChangePasswordRequest`; `updateProfile`, `changePassword` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | `samePasswordError` (new password must differ) |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Accounts keep the whole profile; remembers who logged in; `UPDATE_PROFILE`, `CHANGE_PASSWORD`; new account `reset_demo` with `mustChangePassword = true` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Current user is a `Profile` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Stores `result.profile()` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/ProfileController.java` | Real S09: fill from the session, save, undo, change password, field errors, save note; `selectPasswordTab()`. Iteration 5: save errors by `error.field` (`fullName`, `email`, `birthDate`, `gender`), password errors by `field`; a successful change clears the user and opens S01 with "Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới." |
| MODIFIED (round 2) | `src/user/src/main/resources/com/chatapp/user/view/ProfileView.fxml` | `fx:id`s, sample values removed, error labels, note "Đã lưu thay đổi."; iteration 5: `birthDateError`, `genderError`, the "Đã đổi mật khẩu." note removed |
| MODIFIED (round 2) | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | `ProfileResult`; 5 new cases (15 tests) |
| MODIFIED (round 2) | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | `samePasswordError` (6 tests) |
| CREATED (round 2) | `src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java` | 12 tests on the real S09 and the D9 banner; iteration 5: return to S01 after a change, `VALIDATION` `birthDate` under its field, no banner after logging in with the new password |
| MODIFIED (round 2) | `src/user/src/main/resources/com/chatapp/user/view/MainView.fxml` | Banner text for both resets (email and admin, Q7); link calls `#onChangePassword` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `initialize` → `refreshPasswordReminder()` (shown only while `mustChangePassword`); `onChangePassword` opens S09 on the password tab |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `refreshPasswordReminder()` added in round 2, removed in iteration 5 (its only caller left) |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection`. Names follow `docs/backend/protocol.md` on Minh's `feature/profile-server` (PR #25).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `LOGIN` | Client -> Server | `{username, password}` | `{profile: {userId, username, fullName, email, address, birthDate, gender, createdAt, mustChangePassword}}`; kept as `Profile` in `AppSession`; errors `UNAUTHENTICATED` (wrong or unknown, same for both), `LOCKED`, `FORBIDDEN` (ADMIN account) |
| `REGISTER` | Client -> Server | `{username, fullName, email, password, birthDate?, gender?, address?}` | `{profile}` (not read); error `CONFLICT` with `field` `username` or `email` |
| `LOGOUT` | Client -> Server | `{}` | `{}`; the server then closes the socket and the next command opens a new one |
| `FORCE_LOGOUT` | Server -> Client (push) | `{reason}` (not read) | client returns to S01; the server then closes the socket |
| `UPDATE_PROFILE` | Client -> Server | `{fullName, email, address, birthDate, gender}` (all sent; `null` clears the last three) | `{profile}`; errors `VALIDATION` with `field` `fullName`, `email`, `birthDate` or `gender` (server message shown under that field), `CONFLICT` with `field: "email"` |
| `CHANGE_PASSWORD` | Client -> Server | `{currentPassword, newPassword}` | `{}`; the server clears `mustChangePassword`, ends the session and closes the socket; errors `VALIDATION` with `field` `currentPassword` (wrong) or `newPassword` (rejected), the session stays |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Mock accounts, password `matkhau123`: `an_nguyen` (full profile), `cuong_le` (locked), `reset_demo` (must change its password).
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
| 4 | Round 1 screens driven on the mock (temporary probe that types into the fields and fires the buttons, deleted after the run): (a) `an_nguyen` logs in; (b) `AN_NGUYEN` logs in; (c) wrong password and `cuong_le` show the two messages; (d) register `binh_tran`, S01 shows the note and username, login works; (e) taken username / email show under their field; (f) logout returns to S01; invalid S02 input shows all 5 errors and keeps the data | All steps as expected | PASS |
| 5 | Round 2: `AuthRulesTest`, `AuthApiTest` | 6/6, 15/15 (full profile on login, update, own email kept / other email refused, wrong field named, new password works, flag cleared) | PASS |
| 6 | Round 2: `ProfileScreenTest` | 12/12: S09 shows `an_nguyen`; save updates header and session; taken email under its field; invalid fields not sent; Hoàn tác; password checks; wrong current password; success clears fields and login works with the new one; `reset_demo` flag cleared; banner hidden for `an_nguyen`; shown for `reset_demo` and its link opens the password tab; gone after the change, also after switching screens and rebuilding the main window | PASS |
| 9 | Round 2: mutation check - comment out `Navigator.refreshPasswordReminder()` in `ProfileController`, run `ProfileScreenTest` | The banner 'goes away' test fails; code restored | PASS |
| 10 | Round 2: temporary probe (deleted, not committed) saved banner screenshots: on S04 after login as `reset_demo`, after the link (S09 password tab), after the change (bar gone) | Layout as in plan 2b | PASS |
| 7 | Round 2: `./mvnw -q -o clean verify` | exit 0; every user, common and admin test passes | PASS |
| 8 | Round 2: temporary probe (deleted, not committed) saved S09 screenshots: filled, field errors, email taken, saved, password errors, wrong current password, password changed | Layout as in plan 2b | PASS |
| 11 | (Iteration 4) `./mvnw -q -o -B verify` | exit 0, 96 tests | PASS |
| 12 | (Iteration 4, K1) Real server `feature/profile-server` (`ff8a19c`), DB `chatdb_k1`, port 19999. A temporary driver (kept outside the repo) loads the real S01/S02/main FXML, types into the fields and fires the buttons; the "second UserApp" is a second `TcpServerConnection` logging in to the same account. (a) register a new account → S01 with note and username; (b) same username in other case → error under username only; (c) same email in other case → error under email only; (d) login → main window; (e) 2nd login → app 1 on S01 with "Tài khoản của bạn vừa đăng nhập ở máy khác.", no "Mất kết nối"; (f) login again; (g) logout → S01 with no note; (h) login again; (i) wrong password message; (j) `demo_admin` → "Tài khoản quản trị chỉ dùng AdminApp." | 12/12 checks as expected; no error in the server log | PASS |
| 13 | (Iteration 5) `./mvnw -q -o -B verify` on `feature/auth-ui-2` | exit 0, 164 tests (`AuthApiTest`, `ProfileScreenTest`) | PASS |
| 14 | (Iteration 5, K1 S09) Same server and DB; the temporary driver registers a new account, logs in on S01 and opens S09: (a) fields show the profile; (b) save a new full name → "Đã lưu thay đổi.", header and session updated; (c) `demo_an@example.test` → "Email đã được dùng cho tài khoản khác." under email; (d) an email with a no-break space → server "Email không đúng định dạng." under email; (e) wrong current password under its field, still logged in; (f) password change → S01 with "Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới." and the username, no "Mất kết nối" after 2 s; (g) old password rejected; (h) new password logs in with the saved name. The K1 S01/S02 driver (row 12) was run again on this branch | 10/10 and 12/12 checks as expected; no error in the server log | PASS |
| 15 | (Iteration 6) `SessionRaceTest`: `LOGIN` answered, then `FORCE_LOGOUT` or EOF while the FX thread is held | User `null`, S01 with "đăng nhập ở máy khác" / "Mất kết nối", a later login opens ChatView | PASS (fails on the old code) |
| 16 | (Iteration 6) `SessionRaceTest`: logout, the server holds the `LOGOUT` answer, log in again, then the old socket answers and closes | Second `LOGIN` on a new socket; still logged in, no notice | PASS (fails on the old code) |
| 17 | (Iteration 6) `SessionRaceTest`: log in with the server down | "Không kết nối được máy chủ. Thử lại.", username kept, no "Mất kết nối" screen | PASS |
| 18 | (Iteration 6) `./mvnw -o -B verify` | exit 0, 105 tests | PASS |
| 19 | (Iteration 7) `ProfileScreenTest.aSaveAnsweredAfterLogoutDoesNotBringTheUserBack`: FX thread held, Lưu answered, logout, then FX runs the answer | User stays `null` | PASS (fails on the old code: `an_nguyen` back) |
| 20 | (Iteration 7) `ProfileScreenTest.aSaveAnsweredAfterAnotherLoginKeepsTheNewUser`: same, but `reset_demo` logs in before FX runs the answer | User stays `reset_demo` | PASS (fails on the old code: overwritten by `an_nguyen`) |
| 21 | (Iteration 7) Birth date after today: `ProfileScreenTest.aBirthDateAfterTodayIsRefusedAndNothingIsSent`, `AuthApiTest.updateProfileRefusesABirthDateAfterTodayAndKeepsTheProfile` | S09: "Ngày sinh không được sau hôm nay." under the field, nothing saved; mock: `VALIDATION` / `birthDate`, profile unchanged, today accepted | PASS |
| 22 | (Iteration 7) `./mvnw -q -o verify` after merging `feature/chat-1-1-ui` (`46ebdea`) | exit 0, 189 tests; `ProfileScreenTest` 15, `AuthApiTest` 16, `SessionRaceTest` 4 | PASS |
| 23 | (Iteration 8) `SessionRaceTest`: the server holds the `LOGIN` answer, then fails it | Login button, "Quên mật khẩu?" and "Tạo tài khoản" disabled while waiting, enabled again with the wrong-password message | PASS (fails on the old code) |

---

## 6. TECHNICAL NOTES

- Results come back on the mock thread; every UI change is inside `Platform.runLater`.
- Login order on the mock: password is checked before the lock, so a locked account with a wrong password still gets "Tên đăng nhập hoặc mật khẩu không đúng" and the lock is not revealed.
- Logout does not wait for the server (UC-03 still works when the server is gone); the `LOGOUT` failure is ignored.
- `AppSession.close()` clears the user first, so closing the app does not trigger the "Mất kết nối" navigation.
- Session = the connection the login went out on plus a ticket (`loginId`). Every login, logout and session end bumps the ticket, so a late `LOGIN` answer cannot reopen a session that `FORCE_LOGOUT`, EOF or logout already ended. Events from any other connection are ignored.
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.
- S09 reads the profile kept in `AppSession` since login (there is no `GET_PROFILE`); after a save the answer replaces it. With no logged-in user (tests, `ScreenshotTool`) S09 stays empty.
- S09 save takes the session ticket (`AppSession.ticket()`) before `UPDATE_PROFILE`; the answer goes through `AppSession.updateUser(ticket, profile)`, which drops it after a logout, kick or another login (also into the same account), and then the form is not filled.
- After a password change the server answers `{}` and closes the socket. `ProfileController` ends the session with `AppSession.logout()` inside the completion callback, before the FX hop, so the close that follows is not the session's and no "Mất kết nối" is shown; then it opens S01 with the username and the notice. The banner is gone on the next login because the server cleared the flag.
- The banner has no close button (D9). Its text covers both ways the flag is set: "Quên mật khẩu" by email and an admin reset (Q7), because the server only sends the flag, not the reason.
- S09 avatar initials follow `ChatViews.initials` (first letters of the first and last word): "Nguyễn Văn An" shows "NA".
- The TabPane keeps its old height when a message label appears inside a tab, which squeezed the fields; `ProfileController` calls `tabs.requestLayout()` whenever it shows or hides a message.
- Errors use `ServerException.field()`; the mock throws `ServerException(code, Vietnamese message, field)` like the server.
- The client email check uses ASCII `\s`, the server Unicode `\s`, so an email with a no-break space passes the client and comes back as `VALIDATION` `email`; that path was used to check the server error under the email field.

### Changes from the original plan
Iteration 8 (PR #18 second review, 14/12): S01 disables both links while `LOGIN` waits; `SessionRaceTest` checks the user before closing the new socket.
Iteration 7 (PR #21 review, 14/12): S09 saves with the session ticket of iteration 6 (`AppSession.ticket()` / `updateUser`), so a late answer after logout or another login is dropped; a password change ends the session with `AppSession.logout()`; birth date after today refused in S09 (`AuthRules.birthDateError`, Việt Nam time) and in the mock (`UPDATE_PROFILE`, `REGISTER`).

Iteration 6 (PR #18 review, 14/12): login ticket bound to the session's connection; logout drops the TCP connection at once; `setCurrentUser`/`clearUser` removed (`feature/auth-ui-2` must switch `ProfileController` when this is merged into it).
Iteration 5 (12/12): S09 follows `error.field`; a password change returns to S01 (assumption 10 retired, `passwordNotice` and `Navigator.refreshPasswordReminder()` removed); two error labels added.
Iteration 4 (12/12): `LOGIN` is read as `{profile}` (`ProfileResult`), `CONFLICT` uses `error.field`, `FORBIDDEN` has its own text, and the session listeners are attached to every new TCP connection. Iterations 2–3 (S09, D9, S03) are on `feature/auth-ui-2`.
Iteration 1: `AuthApiTest` moved from `api/` to package `com.chatapp.user` to reuse the shared JavaFX start-up (`FxTestSupport`), because starting JavaFX twice broke the old tests.
Iteration 2 (round 2): S09 and banner D9 added; the `requestLayout` call above is a detail inside the planned `ProfileController`.
Iteration 3: the banner link is handled in `MainController.onChangePassword()` instead of a planned `Navigator.showPasswordChange()`.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `AuthApi` records are client stand-ins: PRs #15/#25 (`AuthDto`) are not merged into `main` yet. When they are, replace them with `AuthDto` (same shape).
- After "Mất kết nối" the mock connection stays closed; logging in again needs an app restart. The real TCP connection opens a new socket on the next command.
- K1 used a second `TcpServerConnection` as the "second UserApp", not a second UserApp window.
- On the mock every account sees the same friend and chat data, so `reset_demo` shows the sample conversations of `an_nguyen`.
- Rail avatar still shows the V1 initials "AN" for every user (out of scope).
- `ScreenshotTool` would now capture S02 as an empty form.
