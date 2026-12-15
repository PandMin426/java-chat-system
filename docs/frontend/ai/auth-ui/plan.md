# PLAN — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` (iteration 6, PR #18 review, 14/12) |
| Plan approved by user | YES (29/11/2026); iteration 4 YES (12/12/2026); iteration 6 YES (12/12/2026) |

---

## 1. SUMMARY

Round 1 of `auth-ui` (roadmap 27/11): makes S01 Đăng nhập and S02 Đăng ký work for real, opens the main window after login, logs out, and sends the user back to S01 when the server kicks the session (`FORCE_LOGOUT`) or the connection drops. Screens talk only to a thin `AuthApi`, which runs on the mock from `socket-client` until Minh's `auth-server` exists. Serves UC-01, UC-02, UC-03. Profile, password reminder banner (30/11) and forgot password (02/12) are later rounds of this feature.

---

## 2. INPUT / OUTPUT

### Input
- S01: username, password, click "Đăng nhập" (or Enter).
- S02: username, full name, email, password, confirm password; optional birth date, gender, address; click "Đăng ký".
- Main window: click "Đăng xuất".
- Server push `FORCE_LOGOUT`, or the connection closing.

### Output / Expected result
- Correct login → main window, tab Trò chuyện; `AppSession` keeps the logged-in user.
- Wrong username/password → "Tên đăng nhập hoặc mật khẩu không đúng" (UC-02 2a, does not say which part).
- Locked account → "Tài khoản đã bị khóa. Liên hệ quản trị viên" (UC-02 2b).
- S02 invalid input → error under the field (BR-01, BR-02, BR-03, confirm mismatch), typed data kept (UC-01 4a, 4b).
- Username/email taken → error under that field (UC-01 4a).
- Register OK → back to S01 with the username filled in and a success note (UC-01 step 5).
- Server unreachable → "Không kết nối được máy chủ. Thử lại" (UC-01 4c).
- Logout → `LOGOUT` sent, back to S01.
- `FORCE_LOGOUT` → back to S01 with "Tài khoản của bạn vừa đăng nhập ở máy khác"; connection closed → back to S01 with "Mất kết nối máy chủ".

---

## 3. SCOPE

### In scope
- `user/api/AuthApi` with `login`, `register`, `logout` and their payload/result records.
- `user/api/AuthRules`: client-side checks for BR-01/02/03 and confirm password (pure Java, unit-tested).
- `user/net/ErrorText`: server error code → Vietnamese sentence.
- `user/net/MockAuth`: mock handlers for `LOGIN`, `REGISTER`, `LOGOUT` with 2 demo accounts, installed by `AppSession` in mock mode.
- `AppSession`: current user; listens for `FORCE_LOGOUT` and connection close while logged in.
- `LoginController`, `RegisterController`, `MainController.onLogout`, `Navigator.showLogin(username, notice)`.
- `LoginView.fxml`: success note box. `RegisterView.fxml`: V1 sample values become prompts (empty form); add `fullNameError`, `passwordError`, `formError` labels.
- Tests: `AuthRulesTest`, `AuthApiTest` (against the mock), `NavigationTest` adjusted so it still reaches the main window.

### Out of scope
- S09 Hồ sơ, đổi mật khẩu, banner D9 (`passwordReminder`) → round 2 (30/11). `mustChangePassword` is kept in the login result but not shown yet.
- S03 Quên mật khẩu → round 3 (02/12).
- Real TCP connection, reconnect after the connection drops → `socket-client` iteration when Minh's envelope exists.
- Showing the logged-in user's name/initials on the rail avatar, unread counts, conversation list → `chat-1-1-ui`.
- Any server code.

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Minh's `AuthDto` does not exist yet, so `AuthApi` defines its own records (`LoginRequest`, `LoginResult`, `RegisterRequest`). When `AuthDto` arrives only `AuthApi` changes; controllers keep calling `AuthApi`. | CONFIRMED |
| 2 | ASSUMPTION | Error codes follow the roadmap `ErrorCode` list: wrong login = `UNAUTHENTICATED`, locked = `LOCKED`, taken username/email = `CONFLICT`, bad input = `VALIDATION`, server down = `UNAVAILABLE`. Deleted accounts get the same answer as wrong password. | CONFIRMED |
| 3 | ASSUMPTION | For `CONFLICT` on register, the error message names the field (`username` or `email`) so the client can show the error under the right field. To confirm with Minh in `protocol.md`. | CONFIRMED |
| 4 | ASSUMPTION | Mock demo accounts: `an_nguyen` / `matkhau123` (active, Nguyễn Văn An) and `cuong_le` / `matkhau123` (locked). Usernames compared case-insensitively (BR-01). Registered accounts live only while the app runs. | CONFIRMED |
| 5 | ASSUMPTION | Client checks are only for quick feedback; the server re-checks everything (roadmap: permission and rules are enforced on the server). | CONFIRMED |
| 6 | ASSUMPTION | Branch `feature/auth-ui` is created from `feature/socket-client` (not yet merged), as agreed in the overview. | CONFIRMED |

---

## 5. APPROACH

### Step 1: Rules, error text, API, mock
- **Action:** `AuthRules` (`usernameError`, `emailError`, `passwordError`, `confirmError` return a Vietnamese message or `null`); `ErrorText.of(Throwable)` unwraps `CompletionException` and maps the code; `AuthApi` calls `AppSession.connection().send(...)`; `MockAuth.install(mock)` registers `LOGIN`/`REGISTER`/`LOGOUT`.
- **Verify:** `AuthRulesTest` (valid/invalid samples for each rule) and `AuthApiTest` (login OK, upper-case username OK, wrong password → `UNAUTHENTICATED`, locked → `LOCKED`, register then login with the new account, duplicate username/email → `CONFLICT` naming the field) pass.

### Step 2: `AppSession` user + session watching
- **Action:** `currentUser()`, `setCurrentUser`, `clearUser`; in `open`, register `FORCE_LOGOUT` push and `onClosed` listeners that, while a user is logged in, clear it and run `Navigator.showLogin(null, message)` on the FX thread.
- **Verify:** `AuthApiTest`: after `mock.push("FORCE_LOGOUT", null)` the user is cleared (FX call checked by the manual run in Step 4).

### Step 3: Screens
- **Action:** S01: empty fields → message; disable button while waiting; success → `AppSession.setCurrentUser`, `Navigator.showMain("ChatView")`; error → `errorLabel` text from `ErrorText`. S02: run `AuthRules`, show each error under its field, keep input; success → `Navigator.showLogin(username, "Tạo tài khoản thành công. Mời bạn đăng nhập.")`. Main: logout → `AuthApi.logout()` then `clearUser` and back to S01 even if the call fails. UI updates inside `Platform.runLater`.
- **Verify:** `FxmlLoadTest` still loads every view; `NavigationTest` passes after replacing the "click Đăng nhập to enter the main window" shortcut with a direct `Navigator.showMain("ChatView")` helper.

### Step 4: Manual run on the mock
- **Action:** run UserApp with `chat.mock=true`.
- **Verify:** (a) `an_nguyen`/`matkhau123` opens the main window; (b) `AN_NGUYEN` works too; (c) wrong password and `cuong_le` show the two messages; (d) register `binh_tran` then login with it; (e) register `an_nguyen` again shows "Tên đăng nhập đã được dùng." under the username; (f) logout returns to S01.

### Alternatives considered
- Put validation inside the controllers: rejected, it could not be unit-tested without JavaFX.
- Use Minh's `AuthDto` names now and wait: rejected by the user's choice to keep building with the mock.
- Skip the client checks and rely on server errors only: rejected, UC-01 4b wants the error at the field and the mock would have to copy the rules anyway.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| CREATE | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `login`, `register`, `logout` + records |
| CREATE | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | BR-01/02/03 + confirm checks |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/ErrorText.java` | Error code → Vietnamese message |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Mock `LOGIN`/`REGISTER`/`LOGOUT` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Current user, install `MockAuth`, watch `FORCE_LOGOUT` / close |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showLogin(username, notice)` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Real login, errors, prefill |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/RegisterController.java` | Validation, register call, field errors |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `onLogout` calls `AuthApi.logout` |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/LoginView.fxml` | Success note box |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/RegisterView.fxml` | Sample values → prompts; new error labels |
| CREATE | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | Rule tests |
| CREATE | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | API + mock + session tests (moved, iteration 1) |
| MODIFY | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Enter main window without the login click |
| CREATE | `docs/frontend/ai/auth-ui/auth-ui.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Iteration 6: login ticket bound to its connection; logout detaches the TCP connection |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | Iteration 6: `logout` sends on the connection `AppSession.logout()` hands back |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Iteration 6: take a ticket before `LOGIN`, set the user only while it is valid |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | Iteration 6: logout goes through `AuthApi.logout()` only |
| CREATE | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Iteration 6: S01 against a local `ServerSocket` with the FX thread held |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- JavaFX 21.0.6 (already used), JDK 21, JUnit 5.11.4.

### Depends on other features
- `socket-client` — `ServerConnection`, `MockServerConnection`, `ServerException`, `AppSession`, `AppConfig`.
- `auth-server` (Minh) — real `LOGIN`/`REGISTER`/`LOGOUT`/`FORCE_LOGOUT`; not needed to finish this round on the mock.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (it opens no socket itself; it goes through `ServerConnection`).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Minh's payload/field names differ from the records in `AuthApi` | MEDIUM | Only `AuthApi` and `MockAuth` change; controllers use the records' accessors |
| `CONFLICT` field detection differs from assumption 3 | MEDIUM | One method in `RegisterController`; confirm with Minh when `protocol.md` round 1 is written |
| UI updated from the mock thread → JavaFX exception | MEDIUM | Every callback goes through `Platform.runLater`; manual run in Step 4 |
| Changing `NavigationTest` hides a navigation regression | LOW | Only the way into the main window changes; every rail/dialog assertion stays |
| `ScreenshotTool` S02 image now shows an empty form | LOW | Intended for V2; regenerate screenshots later for the user guide |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Rules accept/reject the right inputs | `AuthRulesTest` passes | PASS |
| 2 | API + mock: login, case-insensitive username, wrong password, locked, register, duplicate, logout, `FORCE_LOGOUT` clears the user | `AuthApiTest` passes | PASS |
| 3 | Whole project still builds and all old tests pass | `./mvnw -q -o verify` exits 0 | PASS |
| 4 | Real screens behave as in section 2 on the mock | Manual run, checks (a)–(f) of Step 4 | PASS |

---

## 10. ITERATION LOG

## [ITERATION 1 - 29/11]
**Reason for change:** `AuthApiTest` started JavaFX by itself; when it ran first, the shared `FxTestSupport.startToolkit()` used by `FxmlLoadTest` and `NavigationTest` failed with "Toolkit already initialized".
**Old approach:** `src/user/src/test/java/com/chatapp/user/api/AuthApiTest.java` with its own JavaFX start-up.
**New approach:** `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` in the same package as the package-private `FxTestSupport`, reusing its start-up and `onFx`; `FxTestSupport` itself is unchanged.
**Impact:** test file path in section 6 changed; no production code change; criteria in section 9 unchanged.

## [ITERATION 4 - 12/12]
**Reason for change:** Minh's `auth-server` (PR #15) and `profile-server` (PR #25) now run, and `socket-client` iteration 1 gives UserApp a real `TcpServerConnection`, so round 1 must work against the real server (check K1). Iterations 2 and 3 live on `feature/auth-ui-2` (PR #21); this number follows them so the two branches merge into one log. Reading `docs/backend/protocol.md` on `feature/profile-server` showed four gaps on this branch: `LOGIN` answers `{profile: {...}}`, not a flat user; a `CONFLICT` names its input in `error.field` while `error.message` is a Vietnamese sentence; an ADMIN account logging in to UserApp gets `FORBIDDEN`; the server closes the socket right after the `LOGOUT` answer.
**Old approach:** `AuthApi.login` read the answer straight into `LoginResult`; `RegisterController` took the field name from `ServerException.getMessage()`; `MockAuth` threw `ServerException("CONFLICT", "username")`; `ErrorText` had no `FORBIDDEN` text.
**New approach:**
1. `AuthApi` gains `ProfileResult(LoginResult profile)` (the name `auth-ui-2` already uses); `login` returns it and `LoginController` keeps `result.profile()`. `LoginResult` keeps its 5 fields; the other profile fields of the answer are ignored (clients ignore unknown fields). PRs #15/#25 are not merged into `main`, so `AuthDto` is not on this branch: the client records stay (task rule: do not copy Minh's files).
2. `RegisterController` reads `ServerException.field()` (`username` / `email`). `MockAuth` throws `ServerException(code, Vietnamese message, field)` like the server and answers `LOGIN` with `ProfileResult`.
3. `ErrorText` maps `FORBIDDEN` to "Tài khoản quản trị chỉ dùng AdminApp."
4. Logout already clears the user before `AuthApi.logout()` (round 1), so the socket close that follows finds no user and `endSession` shows nothing; kept as is and checked on the real server.
**Impact:** files: `AuthApi.java`, `LoginController.java`, `RegisterController.java`, `MockAuth.java`, `ErrorText.java`, `AuthApiTest.java`, this plan, `auth-ui.md`, `docs/ai/work-log.md`. New criteria 5–6 in section 9. No new dependency; no WebSocket (Rule 8).

| # | Criterion (iteration 4) | How to verify | Result |
|---|---|---|---|
| 5 | Mock and API: `LOGIN` gives `ProfileResult`, `CONFLICT` carries `field` `username`/`email`, `FORBIDDEN` has its own text; whole build green | `./mvnw -q -o -B verify` exits 0 (`AuthApiTest`) | PASS (96 tests) |
| 6 | K1 on the real server (`feature/profile-server`, DB `chatdb_k1`): register on S02 → log in on S01 → a 2nd UserApp logs in to the same account and app 1 returns to S01 with "đăng nhập ở máy khác" → log out (no "Mất kết nối") → log in again; duplicate username/email shown under its field; `demo_admin` gets the FORBIDDEN text | Real S01/S02/main screens driven by a temporary driver with `chat.mock=false`; the second app is a second `TcpServerConnection` | PASS (12/12 checks) |

## [ITERATION 6 - 12/12]
**Reason for change:** Minh's review of PR #18 (12/12, CHANGES_REQUESTED) reproduced with JavaFX + mock: `LOGIN` succeeds and its callback waits in `Platform.runLater`; `FORCE_LOGOUT` arrives first, `endSession` sees no user and returns; then the callback sets the user and opens ChatView. The user is back in a session the server just revoked. Minh also flagged (not reproduced on TCP) that `onLogout` opens S01 while the old socket is still waiting for the `LOGOUT` answer, so a quick second `LOGIN` can go out on the socket the server is about to close. Iteration 5 lives on `feature/auth-ui-2`; this number follows it so the logs merge.
**Old approach:** `AppSession` keeps only `currentUser`; `endSession` acts only when it is set and does not look at which connection the event came from; `LoginController` calls `setCurrentUser` in its callback; `MainController.onLogout` calls `clearUser()` then `AuthApi.logout()` on the current connection.
**New approach:**
1. `AppSession` keeps, under its lock, the connection of the session (`sessionConnection`: the one the user logged in or is logging in on) and a counter `loginId`. `beginLogin()` bumps the counter, binds the current connection and returns the counter as a ticket. `completeLogin(ticket, user)` sets the user and returns `true` only if no newer login, logout or session end has happened since. `LoginController` calls it on the thread that got the answer (before `Platform.runLater`), so a `FORCE_LOGOUT` or EOF right behind the answer already finds the user; the FX part opens ChatView only if `isCurrent(ticket)` still holds.
2. `FORCE_LOGOUT` and `onClosed` pass their connection to `endSession`. If it is not the session's connection (already logged out, or an older connection), the event is ignored. Otherwise the ticket is invalidated and the user cleared; S01 with the reason is shown only if the user was set. Before that, S01 is still on screen and a `LOGIN` that was waiting fails and shows its own error (changed 14/12, see below).
3. `AppSession.logout()` ends the session the same way (no notice) and returns the session's connection, or `null` when there is none. A TCP connection is also forgotten at once, so the next `connection()` opens a new socket; the mock stays. `AuthApi.logout()` sends `LOGOUT` on that connection (completes at once with `null` when there is none). `MainController.onLogout` keeps "go to S01 right away" and only calls `AuthApi.logout()`.
4. `clearUser()` and `setCurrentUser()` become unused here and are removed (Rule 11). `feature/auth-ui-2` still uses them in `ProfileController`; that is PR #21's review and is fixed when this branch is merged into it.
**Assumption:** a failed `LOGIN` (wrong password) keeps its connection as the session's; if that connection later drops, the ticket is invalidated silently (the user is already on S01).
**Change 14/12 (before commit):** the first draft of step 2 showed S01 with "Mất kết nối" even when no user was set. With the server down, the TCP connect fails, the connection closes and that new S01 replaced the one showing "Không kết nối được máy chủ. Thử lại." and the typed username (the code before iteration 6 did not do this). Fixed by setting the user on the answer thread (step 1) and navigating only when a user was set (step 2); criterion 10 covers it.
**Impact:** files marked "Iteration 6" in section 6; no new dependency; no WebSocket (Rule 8). New criteria 7–10 below.

| # | Criterion (iteration 6) | How to verify | Result |
|---|---|---|---|
| 7 | `LOGIN` answered, then `FORCE_LOGOUT` (or EOF) before the FX thread runs the callback: after FX catches up the user is `null`, S01 shows "Tài khoản của bạn vừa đăng nhập ở máy khác." (or "Mất kết nối máy chủ. Hãy đăng nhập lại."); a normal login afterwards opens ChatView | `SessionRaceTest` (FX thread held with a latch, local `ServerSocket` as server) | PASS (14/12; both cases fail on the old code) |
| 8 | Logout with a slow `LOGOUT` answer: the next `LOGIN` goes out on a new socket; the late answer and close of the old socket do not end the new session | `SessionRaceTest` | PASS (14/12; fails on the old code: the second `LOGIN` never reached a new socket) |
| 9 | Existing behaviour and the whole build stay green | `./mvnw -o verify` exits 0 | PASS (14/12, 105 tests, 0 failures) |
| 10 | Server down: `LOGIN` on S01 shows "Không kết nối được máy chủ. Thử lại.", keeps the username and shows no "Mất kết nối" screen | `SessionRaceTest` | PASS (14/12) |

## [ITERATION 8 - 14/12]
**Reason for change:** Minh's second review of PR #18 (14/12). (1) Reproduced with JavaFX and a local `ServerSocket`: while the first `LOGIN` waits, S01 only disables the login button, so "Tạo tài khoản → Quay lại đăng nhập" and a second login send two `LOGIN` on the same socket; the server answers the second with `FORBIDDEN` (`requireGuest`), the first ticket is stale and S01 shows "Tài khoản quản trị chỉ dùng AdminApp.". (2) `SessionRaceTest` sometimes failed at the last check of `sessionEndsBeforeTheMainWindow`: `logIn().close()` sends EOF before `assertNotNull`, so the reader may clear the user first. Iteration 7 lives on `feature/auth-ui-2`; this number follows it so the logs merge.
**Old approach:** `onLogin()` disables only `loginButton`; the test closes the new socket and then checks `currentUser`.
**New approach:** `LoginController.setBusy` disables the login button and both links ("Quên mật khẩu?", "Tạo tài khoản", new `fx:id`s in `LoginView.fxml`) while `LOGIN` waits and enables them when the answer has been handled, so S01 cannot be left mid-login. The test checks `currentUser` inside `try (Peer fresh = logIn())`, before the socket closes.
**Impact:** `LoginController.java`, `LoginView.fxml`, `SessionRaceTest.java` (new case and `Peer.fail`), `auth-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). New criteria 11–12 below.

| # | Criterion (iteration 8) | How to verify | Result |
|---|---|---|---|
| 11 | While `LOGIN` has no answer, the login button, "Quên mật khẩu?" and "Tạo tài khoản" are disabled; after a failed `LOGIN` all three are enabled again | `SessionRaceTest.s01CannotBeLeftWhileLoginWaits` | PASS (14/12; fails on the old code: `[true, false, false]`) |
| 12 | `SessionRaceTest` is stable and the whole build stays green after merging `main` | 5 runs of `SessionRaceTest`, then `./mvnw verify` on a disposable PostgreSQL | PASS (14/12, 5/5 runs; 142 tests, 0 failures or skips) |

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 29/11/2026 |
| Commit message to use | `feat(auth-ui): wire login, register and logout screens to AuthApi on the mock server` |
| Notes | Round 1 done on the mock: S01, S02, logout, FORCE_LOGOUT and lost connection. Not done: S09/D9 (round 2), S03 (round 3), real server. Iteration 4 (12/12): K1 passed on the real server (`feature/profile-server`); commit `feat(auth-ui): read LOGIN profile and error.field from the real server`. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [auth-ui.md](./auth-ui.md)*
