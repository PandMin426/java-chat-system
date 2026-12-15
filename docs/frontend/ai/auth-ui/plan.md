# PLAN — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` (iteration 7, PR #21 review, 14/12; iteration 6, PR #18 review, 14/12; iteration 5, S09 on the real server, 12/12; round 2 done 30/11, round 3 S03 on 02/12, iteration 4 done 12/12) |
| Plan approved by user | Round 1: YES (29/11/2026) · Round 2: YES (30/11/2026) · Iterations 4–6: YES (12/12/2026) · Iteration 7: YES (14/12/2026) |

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

## [ITERATION 2 - 30/11]
**Reason for change:** Round 2 of `auth-ui` (roadmap 30/11): S09 Hồ sơ and the password reminder banner D9, which round 1 left out of scope. The user asked for S09 first, then the banner. Sources: roadmap 30/11, UC-05, UC-06, UC-02 step 5 (D9), the agreed analysis doc (SD2: LOGIN returns the profile with `mustChangePassword`; D9; Q7: admin reset also sets the flag) and Minh's draft `protocol.md` (PR #10) for `LOGIN`, `UPDATE_PROFILE`, `CHANGE_PASSWORD`.
**Old approach:** `LoginResult` was flat (`userId, username, fullName, email, mustChangePassword`); S09 showed V1 sample values; the banner stayed hidden.
**New approach:** below (2a–2h). Built on the mock like round 1.
**Impact:** new branch, files and criteria below; round 1 behaviour (S01, S02, logout, `FORCE_LOGOUT`) unchanged.

### 2a. Branch and commits
- Branch `feature/auth-ui-2`, created from `feature/chat-1-1-ui` (local, not pushed yet). `feature/auth-ui` sits under `friend-ui` and `chat-1-1-ui`, which already changed `AppSession`, `MainController` and `AuthApiTest`; building on top avoids conflicts. PR order later: auth-ui → friend-ui → chat-1-1-ui → auth-ui-2.
- Two commits, in the order the user asked: (1) S09, (2) banner D9. Both `feat(auth-ui): …`.

### 2b. Input / output
- **S09 Thông tin cá nhân (UC-05):** opens filled with the logged-in user (username read-only, full name, email, birth date, gender, address) and a header with initials, full name, `username · tham gia dd/MM/yyyy`. "Lưu thay đổi" → client checks (full name not empty, BR-02 email) → `UPDATE_PROFILE` → "Đã lưu thay đổi." and the header updates. Email taken (`CONFLICT`) → "Email đã được dùng cho tài khoản khác." under the email field. "Hoàn tác" puts back the saved values and clears errors.
- **S09 Đổi mật khẩu (UC-06):** current, new, confirm → client checks (current not empty, BR-03, new ≠ current, confirm matches) → `CHANGE_PASSWORD` → "Đã đổi mật khẩu." and the three fields are cleared. Wrong current password → "Mật khẩu hiện tại không đúng." under that field.
- **Banner D9:** after login, if `mustChangePassword` is true, the yellow bar on top of the main window shows "Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới." with a link "Đổi mật khẩu" that opens S09 on the Đổi mật khẩu tab. It has no close button and disappears right after a successful password change. Not shown when the flag is false.

### 2c. Scope
- **In scope:** `AuthApi` profile records and `updateProfile` / `changePassword`; `MockAuth` keeps profile fields, the logged-in account, `UPDATE_PROFILE` and `CHANGE_PASSWORD`, plus demo account `reset_demo` with the flag on; `AppSession` keeps a `Profile`; `ProfileController` + `ProfileView.fxml`; `MainController` + `MainView.fxml` banner; `Navigator.showPasswordChange()` and `Navigator.refreshPasswordReminder()`; `AuthRules.samePasswordError`; tests.
- **Out of scope:** rail avatar initials (still "AN"; NOTE from round 1); S03 Quên mật khẩu (round 3, 02/12); building `user.jar` (roadmap 30/11 item, belongs to `release-client`); the real TCP connection; any server code; logging other sessions out after a password change (draft protocol lists it under "Cần xác nhận").

### 2d. Assumptions and open questions
| # | Type | Description | Status |
|---|---|---|---|
| 7 | ASSUMPTION | `LOGIN` and `UPDATE_PROFILE` answer `{profile: {userId, username, fullName, email, address, birthDate, gender, createdAt, mustChangePassword}}` as in the draft protocol. `LoginResult` becomes `ProfileResult(Profile profile)`, used by both commands; `AppSession.currentUser()` returns the `Profile`. There is no `GET_PROFILE`, so S09 reads the profile kept since login. User 30/11: follow the current draft protocol. | CONFIRMED |
| 8 | ASSUMPTION | `UPDATE_PROFILE` sends all 5 editable fields every time (allowed by the draft: a sent `null` clears `address`, `birthDate`, `gender`). An empty address or no gender is sent as `null`. User approved the plan 30/11. | CONFIRMED |
| 9 | ASSUMPTION | The draft lists only `VALIDATION` for `CHANGE_PASSWORD`. User 30/11: wrong current password = `VALIDATION` with `error.field = currentPassword`; new password rejected = `VALIDATION` with `error.field = newPassword` (PR #10 point 3, posted to Minh as a new PR comment). `ServerException` has no field yet, so the mock carries the field name in the message, as `CONFLICT` on register does; both move to `error.field` when `TcpServerConnection` is written. | CONFIRMED |
| 10 | ASSUMPTION | After `CHANGE_PASSWORD` succeeds, the client sets `mustChangePassword = false` in its own copy of the profile (the server clears the flag and answers `{}`). User approved the plan 30/11. | CONFIRMED |
| 11 | ASSUMPTION | Banner text changes from "mật khẩu do hệ thống gửi qua email" to "Mật khẩu của bạn vừa được đặt lại. Hãy đổi mật khẩu mới." because Q7 makes an admin reset set the flag too, not only the email reset. User 30/11: use this shared text. | CONFIRMED |
| 12 | ASSUMPTION | Mock data: `an_nguyen` gets the V1 S09 values (address "227 Nguyễn Văn Cừ, Quận 5, TP.HCM", 12/05/2004, Nam, joined 12/09/2026, flag off); new account `reset_demo` / `matkhau123` ("Tài khoản thử đặt lại") has the flag on. The mock remembers who logged in to answer the two new commands. User approved the plan 30/11. | CONFIRMED |
| 13 | QUESTION | "S09 hiển thị hồ sơ": the plan builds the whole S09 (show, edit and change password), as in the roadmap for 30/11. Should it only show the profile this round? User 30/11: build the whole S09. | RESOLVED |

### 2e. Approach
**Step R2-1: API and mock**
- **Action:** `AuthApi`: records `Profile`, `ProfileResult`, `UpdateProfileRequest`, `ChangePasswordRequest`; `login` returns `ProfileResult`; new `updateProfile`, `changePassword`. `MockAuth`: profile fields on `Account`, `UPDATE_PROFILE` (email unique except self → `CONFLICT "email"`), `CHANGE_PASSWORD` (wrong current → `VALIDATION "currentPassword"`; same as current → `VALIDATION "newPassword"`; clears the flag), `reset_demo`. `AuthRules.samePasswordError(current, next)`.
- **Verify:** `AuthApiTest` new cases pass: login returns the full profile; update returns the new profile; email of another account → `CONFLICT`; wrong current password → `VALIDATION currentPassword`; change then log in with the new password; `reset_demo` logs in with the flag on and without it after the change. `AuthRulesTest` covers `samePasswordError`.

**Step R2-2: S09 (commit 1)**
- **Action:** `AppSession` keeps `Profile`; `LoginController` stores `result.profile()`. `ProfileView.fxml`: `fx:id`s, sample values removed, error labels under full name, email, current/new/confirm password, one note line per tab. `ProfileController`: fill from `AppSession.currentUser()` (nothing filled when no user, so `FxmlLoadTest` and `ScreenshotTool` still load it), save, undo, change password, buttons disabled while waiting, every UI change in `Platform.runLater`; `selectPasswordTab()` for the banner.
- **Verify:** new `ProfileScreenTest` passes: fields and header show `an_nguyen`; save changes the name and the header and shows "Đã lưu thay đổi."; email `cuong.le@gmail.com` shows the error under email; Hoàn tác restores; empty full name and bad email show their errors; wrong current password, weak new password, same password and confirm mismatch show their errors; success clears the fields and shows "Đã đổi mật khẩu.". `./mvnw -q -o verify` exit 0.

**Step R2-3: Banner D9 (commit 2)**
- **Action:** `MainController.initialize` shows `passwordReminder` when `currentUser().mustChangePassword()`; banner text from assumption 11; link → `Navigator.showPasswordChange()` (S09 on the Đổi mật khẩu tab, profile rail button selected). After a successful change, `ProfileController` calls `Navigator.refreshPasswordReminder()`, which hides the bar.
- **Verify:** `ProfileScreenTest` banner cases pass: hidden for `an_nguyen`; shown for `reset_demo`; the link opens S09 on the password tab; after the change the bar is gone and stays gone when switching tabs in the rail. `./mvnw -q -o verify` exit 0.

**Step R2-4: Look at the screens**
- **Action:** temporary probe (not committed) saves screenshots: S09 filled, S09 with field errors, S09 password tab after success, main window with the banner.
- **Verify:** layout matches 2b; probe deleted.

### 2f. Files
| Action | File path | Description |
|---|---|---|
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `Profile`, `ProfileResult`, `UpdateProfileRequest`, `ChangePasswordRequest`; `updateProfile`, `changePassword` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | `samePasswordError` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | Profile fields, logged-in account, 2 new commands, `reset_demo` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Current user is a `Profile` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showPasswordChange()`, `refreshPasswordReminder()` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/LoginController.java` | Store `result.profile()` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ProfileController.java` | Real S09 |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | Banner show/hide, open S09 on the password tab |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ProfileView.fxml` | Ids, error and note labels, sample values removed |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/MainView.fxml` | Banner text and link handler |
| MODIFY | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | `ProfileResult`; new API cases |
| MODIFY | `src/user/src/test/java/com/chatapp/user/api/AuthRulesTest.java` | `samePasswordError` case |
| CREATE | `src/user/src/test/java/com/chatapp/user/ProfileScreenTest.java` | S09 and banner on the real screens |
| MODIFY | `docs/frontend/ai/auth-ui/plan.md` | This iteration |
| MODIFY | `docs/frontend/ai/auth-ui/auth-ui.md` | Round 2 sections |
| MODIFY | `docs/ai/work-log.md` | Log entries and tracker |

### 2g. Risks
| Risk | Severity | Planned mitigation |
|---|---|---|
| Changing `LoginResult` breaks code from `friend-ui` / `chat-1-1-ui` | LOW | Only `AppSession`, `LoginController`, `MockAuth`, `AuthApiTest` use it (checked with `git grep`); full `verify` run |
| Error codes for `CHANGE_PASSWORD` differ from assumption 9 | MEDIUM | One method in `ProfileController`; raise on PR #10 |
| The official protocol drops the `profile` wrapper | LOW | Only `AuthApi`, `MockAuth`, `LoginController` change |
| Screens open S09 with no logged-in user (tests, screenshot tool) | LOW | Controller fills nothing when `currentUser()` is `null` |

### 2h. Success criteria (round 2)
| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| R2-1 | API + mock behave as in Step R2-1 | `AuthApiTest`, `AuthRulesTest` pass | PASS (15/15, 6/6) |
| R2-2 | S09 shows, saves, undoes and changes the password as in 2b | `ProfileScreenTest` S09 cases pass | PASS (9/9) |
| R2-3 | Banner shows only with the flag, opens the password tab, disappears after the change | `ProfileScreenTest` banner cases pass | PASS (3/3; mutation check: without the refresh call the 'goes away' test fails) |
| R2-4 | Whole project builds, all old tests pass | `./mvnw -q -o verify` exits 0 | PASS (`clean verify` after S09 and after the banner) |
| R2-5 | Screens look as in 2b | Probe screenshots | PASS (S09: 7 screenshots; banner: on S04, link to the password tab, gone after the change) |

## [ITERATION 3 - 30/11]
**Reason for change:** while coding Step R2-3, `Navigator.showPasswordChange()` turned out unnecessary: the banner link lives in `MainView.fxml`, so its handler is already in `MainController`.
**Old approach:** link → `Navigator.showPasswordChange()`.
**New approach:** link → `MainController.onChangePassword()`, which loads S09, calls `ProfileController.selectPasswordTab()` and selects the profile rail button (same pattern as `showChat`). `Navigator` only gets `refreshPasswordReminder()`.
**Impact:** one method less in `Navigator`; behaviour and criteria in 2h unchanged.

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

## [ITERATION 5 - 12/12]
**Reason for change:** S09 must work against the real server (check K1, S09 part). `protocol.md` on `feature/profile-server` (PR #25) settles the open points of iteration 2: errors name their input in `error.field` and carry a Vietnamese sentence in `error.message`; `UPDATE_PROFILE` can fail with `VALIDATION` on `fullName`, `email`, `birthDate` or `gender` and with `CONFLICT` on `email`; `CHANGE_PASSWORD` fails with `VALIDATION` on `currentPassword` or `newPassword`; after a successful `CHANGE_PASSWORD` the server ends the session, answers `{}` and closes the socket, and UserApp must go back to S01.
**Old approach:** `ProfileController` and `MockAuth` carried the field name in `error.message`; after a password change S09 stayed open with "Đã đổi mật khẩu.", the local `mustChangePassword` was cleared and the D9 banner refreshed (assumption 10). With the real server this would be followed by "Mất kết nối máy chủ" when the socket closes.
**New approach:**
1. `ProfileController.onSave`: errors go by `ServerException.field()`. `CONFLICT` on `email` → "Email đã được dùng cho tài khoản khác." under email; `VALIDATION` on `fullName` / `email` / `birthDate` / `gender` → the server's message under that field. `ProfileView.fxml` gets `birthDateError` and `genderError` labels (hidden like the others). Any other error → `infoError` with `ErrorText.of`.
2. `ProfileController.showPasswordError` reads `field()` (`currentPassword` / `newPassword`), same texts as before.
3. Password change succeeds → `AppSession.clearUser()` in the completion callback itself, before the FX hop, so the socket close that follows finds no user and `endSession` shows nothing; then `Navigator.showLogin(username, "Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.")`. The mock does not close its connection; the screen flow is the same. The S09 "Đã đổi mật khẩu." note (`passwordNotice`), the local flag update and `Navigator.refreshPasswordReminder()` lose their only use and are removed (Rule 11). `MainController.refreshPasswordReminder()` stays: it still hides the banner on the next login when the flag is off. Assumption 10 no longer applies.
4. `MockAuth`: `UPDATE_PROFILE` / `CHANGE_PASSWORD` errors use `ServerException(code, Vietnamese message, field)` like the server.
5. Tests: `AuthApiTest` asserts `field()`; `ProfileScreenTest` checks the return to S01 with the notice and username, a `VALIDATION` error with `field: birthDate` from a stubbed handler, and that a new login with the cleared flag shows no banner.
6. PRs #15/#25 are still open, so `AuthApi` keeps its records (`Profile`, `ProfileResult`, ... already match `AuthDto`).
**Impact:** files: `ProfileController.java`, `ProfileView.fxml`, `Navigator.java`, `MockAuth.java`, `AuthApiTest.java`, `ProfileScreenTest.java`, this plan, `auth-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8).

| # | Criterion (iteration 5) | How to verify | Result |
|---|---|---|---|
| 7 | Mock + screens: errors by `field`, password change returns to S01 with the notice and no user; whole build green | `./mvnw -q -o -B verify` exits 0 (`AuthApiTest`, `ProfileScreenTest`) | PASS (164 tests) |
| 8 | K1 S09 on the real server: S09 shows the logged-in profile; save works; an email of another account and an email the server rejects show under the email field; wrong current password under its field; password change → S01 with "Đã đổi mật khẩu. Hãy đăng nhập lại bằng mật khẩu mới.", no "Mất kết nối"; the old password fails and the new one logs in | Real screens driven by a temporary driver with `chat.mock=false` against `feature/profile-server` | PASS (10/10 checks; K1 S01/S02 12/12 again on this branch) |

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
**Impact:** files marked "Iteration 6" in section 6; no new dependency; no WebSocket (Rule 8). New criteria 9–12 below (numbered 7–10 on `feature/auth-ui`, renumbered after iteration 5 when merged into `feature/auth-ui-2`).

| # | Criterion (iteration 6) | How to verify | Result |
|---|---|---|---|
| 9 | `LOGIN` answered, then `FORCE_LOGOUT` (or EOF) before the FX thread runs the callback: after FX catches up the user is `null`, S01 shows "Tài khoản của bạn vừa đăng nhập ở máy khác." (or "Mất kết nối máy chủ. Hãy đăng nhập lại."); a normal login afterwards opens ChatView | `SessionRaceTest` (FX thread held with a latch, local `ServerSocket` as server) | PASS (14/12; both cases fail on the old code) |
| 10 | Logout with a slow `LOGOUT` answer: the next `LOGIN` goes out on a new socket; the late answer and close of the old socket do not end the new session | `SessionRaceTest` | PASS (14/12; fails on the old code: the second `LOGIN` never reached a new socket) |
| 11 | Existing behaviour and the whole build stay green | `./mvnw -o verify` exits 0 | PASS (14/12, 105 tests, 0 failures) |
| 12 | Server down: `LOGIN` on S01 shows "Không kết nối được máy chủ. Thử lại.", keeps the username and shows no "Mất kết nối" screen | `SessionRaceTest` | PASS (14/12) |

## [ITERATION 7 - 14/12]
**Reason for change:** Minh's review of PR #21 (12/12, CHANGES_REQUESTED):
1. (must fix, reproduced with JavaFX + mock) `ProfileController.onSave()` always sets the user from the `UPDATE_PROFILE` answer; if the user logs out before FX runs it, `currentUser` comes back;
2. (read in code) a birth date after today is sent as is, and `MockAuth` saves it; the server already refuses it on `REGISTER` (M2) and will on `UPDATE_PROFILE` (#25).
Merging `feature/chat-1-1-ui` (with iteration 6 from `feature/auth-ui`) also removed `setCurrentUser`/`clearUser`, which this branch still used.
**Scope (tracking.md 1.5, Excel user 2 and 4):** only S09 save and password change. S02 keeps its current birth date handling (Excel user 1, PR #18); the mock refuses it on `REGISTER` like the server, nothing else changes there.
**Old approach:** `AppSession.setCurrentUser(result.profile())` in the save callback; `AppSession.clearUser()` after a password change; no birth date check.
**New approach:**
1. `AppSession.ticket()` returns the session's ticket (iteration 6); `updateUser(ticket, profile)` sets the user only if the ticket is still current and someone is logged in. `onSave` takes the ticket before `UPDATE_PROFILE`; a stale answer is dropped and the form is not filled. Logout, kick and a new login (even into the same account) all change the ticket.
2. After a password change, `AppSession.logout()` ends the session before the socket closes (replaces `clearUser()`).
3. `AuthRules.birthDateError`: `null` and today allowed, tomorrow refused, today in `Asia/Ho_Chi_Minh` like the server. S09 shows it under the birth date field and sends nothing. `MockAuth` answers `VALIDATION` with `field = birthDate` ("Ngày sinh không hợp lệ.", the server's text) before saving, on `UPDATE_PROFILE` and `REGISTER`.
4. Merge: `AppSession` and `AuthApiTest` take iteration 6 with `Profile` as the user; the docs keep iterations 5 and 6 (iteration 6's criteria renumbered 9–12); `MainController` gets back its `AppSession` import for the D9 bar.
**Impact:** files: `AppSession.java`, `ProfileController.java`, `AuthRules.java`, `MockAuth.java`, `MainController.java`, `ProfileScreenTest.java` (3 tests, ticket login helper), `AuthApiTest.java` (1 test), this plan, `auth-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8).

| # | Criterion (iteration 7) | How to verify | Result |
|---|---|---|---|
| 13 | A save answered after logout leaves no user; after logging in as another account that account is kept | `ProfileScreenTest.aSaveAnsweredAfterLogoutDoesNotBringTheUserBack`, `…AfterAnotherLoginKeepsTheNewUser` (FX thread held) | PASS (both fail on the old code) |
| 14 | A birth date after today is refused under its field and nothing changes; the mock answers `VALIDATION` / `birthDate`; today is accepted | `ProfileScreenTest.aBirthDateAfterTodayIsRefusedAndNothingIsSent`, `AuthApiTest.updateProfileRefusesABirthDateAfterTodayAndKeepsTheProfile` | PASS |
| 15 | Whole build green after the merge | `./mvnw -q -o verify` exits 0 | PASS (189 tests) |

## [ITERATION 8 - 14/12]
**Reason for change:** Minh's second review of PR #18 (14/12). (1) Reproduced with JavaFX and a local `ServerSocket`: while the first `LOGIN` waits, S01 only disables the login button, so "Tạo tài khoản → Quay lại đăng nhập" and a second login send two `LOGIN` on the same socket; the server answers the second with `FORBIDDEN` (`requireGuest`), the first ticket is stale and S01 shows "Tài khoản quản trị chỉ dùng AdminApp.". (2) `SessionRaceTest` sometimes failed at the last check of `sessionEndsBeforeTheMainWindow`: `logIn().close()` sends EOF before `assertNotNull`, so the reader may clear the user first. Iteration 7 lives on `feature/auth-ui-2`; this number follows it so the logs merge.
**Old approach:** `onLogin()` disables only `loginButton`; the test closes the new socket and then checks `currentUser`.
**New approach:** `LoginController.setBusy` disables the login button and both links ("Quên mật khẩu?", "Tạo tài khoản", new `fx:id`s in `LoginView.fxml`) while `LOGIN` waits and enables them when the answer has been handled, so S01 cannot be left mid-login. The test checks `currentUser` inside `try (Peer fresh = logIn())`, before the socket closes.
**Impact:** `LoginController.java`, `LoginView.fxml`, `SessionRaceTest.java` (new case and `Peer.fail`), `auth-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). New criteria 16–17 below.

| # | Criterion (iteration 8) | How to verify | Result |
|---|---|---|---|
| 16 | While `LOGIN` has no answer, the login button, "Quên mật khẩu?" and "Tạo tài khoản" are disabled; after a failed `LOGIN` all three are enabled again | `SessionRaceTest.s01CannotBeLeftWhileLoginWaits` | PASS (14/12; fails on the old code: `[true, false, false]`) |
| 17 | `SessionRaceTest` is stable and the whole build stays green after merging `main` | 5 runs of `SessionRaceTest`, then `./mvnw verify` on a disposable PostgreSQL | PASS (14/12, 5/5 runs; 142 tests, 0 failures or skips) |

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | Round 1: 29/11/2026 · Round 2: 30/11/2026 |
| Commit message to use | Round 1: `feat(auth-ui): wire login, register and logout screens to AuthApi on the mock server` · Round 2: `feat(auth-ui): wire profile screen S09 to UPDATE_PROFILE and CHANGE_PASSWORD on the mock server`, then `feat(auth-ui): show the D9 password reminder banner and open S09 on the password tab` |
| Notes | Round 1 done on the mock: S01, S02, logout, FORCE_LOGOUT and lost connection. Round 2 done on the mock: S09 (profile, password change) and banner D9. Not done: S03 (round 3, 02/12), real server, `CHANGE_PASSWORD` error fields to confirm with Minh (PR #10). Iteration 4 (12/12, merged from `feature/auth-ui`): LOGIN `{profile}`, `error.field` for `CONFLICT`, `FORBIDDEN` text; K1 passed on the real server. Iteration 5 (12/12): S09 on the real server (`error.field`, password change returns to S01); K1 S09 passed; commit `feat(auth-ui): run S09 on the real server and return to S01 after a password change`. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [auth-ui.md](./auth-ui.md)*
