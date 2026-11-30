# FEATURE — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Last updated | 30/11/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Round 1 of the account screens in UserApp: S01 Đăng nhập and S02 Đăng ký now send real commands through `AuthApi`, the main window's logout button ends the session, and the app returns to S01 with a reason when the server kicks the session or the connection drops. Until Minh's `auth-server` exists, the commands are answered by `MockAuth` on the mock connection.

Round 2 (30/11, [ITERATION 2](./plan.md)): S09 Hồ sơ shows the logged-in user's profile, saves changes (`UPDATE_PROFILE`) and changes the password (`CHANGE_PASSWORD`). `LOGIN` now returns the whole profile in `{profile}`, as in Minh's draft protocol (PR #10). When the account must change its password (D9), a yellow bar on top of the main window says "Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới."; its link opens S09 on the Đổi mật khẩu tab and the bar goes away after the change.

---

## 2. PURPOSE / USE CASE

- **Actor:** Khách (guest) and User.
- **Trigger:** clicking "Đăng nhập", "Đăng ký" or "Đăng xuất"; server push `FORCE_LOGOUT`; the connection closing; in S09, "Lưu thay đổi", "Hoàn tác" and "Đổi mật khẩu"; logging in with `mustChangePassword = true` and the banner link "Đổi mật khẩu".
- **Goal:** UC-01 create an account, UC-02 log in and reach the main window, UC-03 log out, UC-05 update the profile, UC-06 change the password; see a clear Vietnamese message for every rejected case.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `login`, `register`, `logout`; records `LoginRequest`, `LoginResult`, `RegisterRequest` (stand-ins for Minh's `AuthDto`) |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | Client checks BR-01 (username), full name, BR-02 (email format), BR-03 (password), confirm |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/ErrorText.java` | `server(error)` unwraps the `ServerException`; `of(error)` gives the message for `LOCKED`, `RATE_LIMITED`, `UNAVAILABLE`, other codes, and non-server failures |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Mock `LOGIN`/`REGISTER`/`LOGOUT`; accounts `an_nguyen` (active), `cuong_le` (locked), password `matkhau123` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockAuth`; `currentUser`/`setCurrentUser`/`clearUser`; on `FORCE_LOGOUT` or close while logged in → clear user, `Navigator.showLogin(null, reason)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showLogin(username, notice)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Real login, empty-field check, button disabled while waiting, error messages, `prefill` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/RegisterController.java` | Runs all rules at once, errors under each field, data kept, `CONFLICT` → username or email field, success → S01 with username and note |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `onLogout`: clear user, send `LOGOUT`, back to S01 without waiting |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/LoginView.fxml` | `noticeBox`/`noticeLabel` (style `note acc`), `loginButton` id |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/RegisterView.fxml` | V1 sample values turned into prompts; new `fullNameError`, `passwordError`, `formError`; `registerButton` id |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | 5 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | 10 tests: API on the mock, error text, `FORCE_LOGOUT` and lost connection |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Opens a mock session; enters the main window with `enterMain()`; auth test now checks the empty-field message |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | Records `Profile`, `ProfileResult` (replaces `LoginResult`), `UpdateProfileRequest`, `ChangePasswordRequest`; `updateProfile`, `changePassword` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | `samePasswordError` (new password must differ) |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Accounts keep the whole profile; remembers who logged in; `UPDATE_PROFILE`, `CHANGE_PASSWORD`; new account `reset_demo` with `mustChangePassword = true` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Current user is a `Profile` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Stores `result.profile()` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/ProfileController.java` | Real S09: fill from the session, save, undo, change password, field errors, success notes; `selectPasswordTab()`; refreshes the banner after a change |
| MODIFIED (round 2) | `src/user/src/main/resources/com/chatapp/user/view/ProfileView.fxml` | `fx:id`s, sample values removed, error labels, notes "Đã lưu thay đổi." / "Đã đổi mật khẩu." |
| MODIFIED (round 2) | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | `ProfileResult`; 5 new cases (15 tests) |
| MODIFIED (round 2) | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | `samePasswordError` (6 tests) |
| CREATED (round 2) | `src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java` | 12 tests on the real S09 and the D9 banner |
| MODIFIED (round 2) | `src/user/src/main/resources/com/chatapp/user/view/MainView.fxml` | Banner text for both resets (email and admin, Q7); link calls `#onChangePassword` |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `initialize` → `refreshPasswordReminder()` (shown only while `mustChangePassword`); `onChangePassword` opens S09 on the password tab |
| MODIFIED (round 2) | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `refreshPasswordReminder()` for the main window on screen |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection` (mock for now). Round 1 names were this feature's assumption; round 2 follows Minh's draft `docs/backend/protocol.md` (PR #10, not merged).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `LOGIN` | Client -> Server | `{username, password}` | `{profile: {userId, username, fullName, email, address, birthDate, gender, createdAt, mustChangePassword}}`; errors `UNAUTHENTICATED` (wrong or unknown, same for both), `LOCKED` |
| `REGISTER` | Client -> Server | `{username, fullName, email, password, birthDate?, gender?, address?}` | empty; error `CONFLICT` with message `username` or `email` |
| `LOGOUT` | Client -> Server | none | empty |
| `FORCE_LOGOUT` | Server -> Client (push) | none | client returns to S01 |
| `UPDATE_PROFILE` | Client -> Server | `{fullName, email, address, birthDate, gender}` (all sent; `null` clears the last three) | `{profile}`; error `CONFLICT` with message `email` |
| `CHANGE_PASSWORD` | Client -> Server | `{currentPassword, newPassword}` | empty, server clears `mustChangePassword`; error `VALIDATION` naming `currentPassword` (wrong) or `newPassword` (rejected) |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Mock accounts, password `matkhau123`: `an_nguyen` (full profile), `cuong_le` (locked), `reset_demo` (must change its password).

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

---

## 6. TECHNICAL NOTES

- Results come back on the mock thread; every UI change is inside `Platform.runLater`.
- Login order on the mock: password is checked before the lock, so a locked account with a wrong password still gets "Tên đăng nhập hoặc mật khẩu không đúng" and the lock is not revealed.
- Logout does not wait for the server (UC-03 still works when the server is gone); the `LOGOUT` failure is ignored.
- `AppSession.close()` clears the user first, so closing the app does not trigger the "Mất kết nối" navigation.
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.
- S09 reads the profile kept in `AppSession` since login (there is no `GET_PROFILE`); after a save the answer replaces it. With no logged-in user (tests, `ScreenshotTool`) S09 stays empty.
- After a password change the server answers `{}`; the client sets `mustChangePassword = false` in its own copy and calls `Navigator.refreshPasswordReminder()`.
- The banner has no close button (D9). Its text covers both ways the flag is set: "Quên mật khẩu" by email and an admin reset (Q7), because the server only sends the flag, not the reason.
- S09 avatar initials follow `ChatViews.initials` (first letters of the first and last word): "Nguyễn Văn An" shows "NA".
- The TabPane keeps its old height when a message label appears inside a tab, which squeezed the fields; `ProfileController` calls `tabs.requestLayout()` whenever it shows or hides a message.
- `ServerException` has no field yet, so the mock names the wrong field in the message (`email`, `currentPassword`, `newPassword`), like `CONFLICT` on register. PR #10 point 3 proposes `error.field`.

### Changes from the original plan
Iteration 1: `AuthApiTest` moved from `api/` to package `com.chatapp.user` to reuse the shared JavaFX start-up (`FxTestSupport`), because starting JavaFX twice broke the old tests.
Iteration 2 (round 2): S09 and banner D9 added; the `requestLayout` call above is a detail inside the planned `ProfileController`.
Iteration 3: the banner link is handled in `MainController.onChangePassword()` instead of a planned `Navigator.showPasswordChange()`.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Runs only on the mock until `TcpServerConnection` and Minh's `auth-server` exist; payload names and the `CONFLICT` field rule must be checked against `protocol.md` round 1.
- After "Mất kết nối" the mock connection stays closed; logging in again needs an app restart. Reconnecting belongs to the real TCP connection.
- On the mock every account sees the same friend and chat data, so `reset_demo` shows the sample conversations of `an_nguyen`.
- `CHANGE_PASSWORD` error fields wait for Minh's answer on PR #10 (comment of 30/11); the mock follows the proposal.
- Rail avatar still shows the V1 initials "AN" for every user (out of scope).
- `ScreenshotTool` would now capture S02 as an empty form.
