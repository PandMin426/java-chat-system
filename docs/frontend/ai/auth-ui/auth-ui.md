# FEATURE — auth-ui

| Field | Value |
|---|---|
| Feature name | `auth-ui` |
| Created | 29/11/2026 |
| Last updated | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Round 1 of the account screens in UserApp: S01 Đăng nhập and S02 Đăng ký now send real commands through `AuthApi`, the main window's logout button ends the session, and the app returns to S01 with a reason when the server kicks the session or the connection drops. Until Minh's `auth-server` exists, the commands are answered by `MockAuth` on the mock connection.

---

## 2. PURPOSE / USE CASE

- **Actor:** Khách (guest) and User.
- **Trigger:** clicking "Đăng nhập", "Đăng ký" or "Đăng xuất"; server push `FORCE_LOGOUT`; the connection closing.
- **Goal:** UC-01 create an account, UC-02 log in and reach the main window, UC-03 log out; see a clear Vietnamese message for every rejected case.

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

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection` (mock for now). Field names are this feature's assumption until `docs/backend/protocol.md` round 1 exists.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `LOGIN` | Client -> Server | `{username, password}` | `{userId, username, fullName, email, mustChangePassword}`; errors `UNAUTHENTICATED` (wrong or unknown, same for both), `LOCKED` |
| `REGISTER` | Client -> Server | `{username, fullName, email, password, birthDate?, gender?, address?}` | empty; error `CONFLICT` with message `username` or `email` |
| `LOGOUT` | Client -> Server | none | empty |
| `FORCE_LOGOUT` | Server -> Client (push) | none | client returns to S01 |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).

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

---

## 6. TECHNICAL NOTES

- Results come back on the mock thread; every UI change is inside `Platform.runLater`.
- Login order on the mock: password is checked before the lock, so a locked account with a wrong password still gets "Tên đăng nhập hoặc mật khẩu không đúng" and the lock is not revealed.
- Logout does not wait for the server (UC-03 still works when the server is gone); the `LOGOUT` failure is ignored.
- `AppSession.close()` clears the user first, so closing the app does not trigger the "Mất kết nối" navigation.
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 1: `AuthApiTest` moved from `api/` to package `com.chatapp.user` to reuse the shared JavaFX start-up (`FxTestSupport`), because starting JavaFX twice broke the old tests.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Runs only on the mock until `TcpServerConnection` and Minh's `auth-server` exist; payload names and the `CONFLICT` field rule must be checked against `protocol.md` round 1.
- After "Mất kết nối" the mock connection stays closed; logging in again needs an app restart. Reconnecting belongs to the real TCP connection.
- `mustChangePassword` is received but not shown yet (banner D9 is round 2, 30/11).
- Rail avatar still shows the V1 initials "AN" for every user (out of scope).
- `ScreenshotTool` would now capture S02 as an empty form.
