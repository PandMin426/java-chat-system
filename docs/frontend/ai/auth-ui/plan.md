# PLAN — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (29/11/2026) |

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

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 29/11/2026 |
| Commit message to use | `feat(auth-ui): wire login, register and logout screens to AuthApi on the mock server` |
| Notes | Round 1 done on the mock: S01, S02, logout, FORCE_LOGOUT and lost connection. Not done: S09/D9 (round 2), S03 (round 3), real server. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [auth-ui.md](./auth-ui.md)*
