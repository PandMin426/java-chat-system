# FEATURE — socket-client

| Field | Value |
|---|---|
| Feature name | `socket-client` |
| Created | 29/11/2026 |
| Last updated | 12/12/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Client-side groundwork that lets UserApp talk to `server.jar`: a shared `config.properties` reader (`AppConfig`), one `ServerConnection` interface for sending commands and receiving pushes, a `MockServerConnection` that answers from in-memory handlers, and `AppSession` that opens the connection when UserApp starts. Iteration 1 (12/12) adds `TcpServerConnection`, the real connection to `server.jar` over `java.net.Socket`, used when `chat.mock=false`.

---

## 2. PURPOSE / USE CASE

- **Actor:** System (UserApp), and the developers of the next UI features (`auth-ui`, `friend-ui`, `chat-1-1-ui`).
- **Trigger:** UserApp starts (`UserApp.start`) and a screen sends a command or listens for a push.
- **Goal:** Screens can be built and tested against the fake server now, then switched to the real server later by changing `chat.mock` only.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/common/pom.xml` | `javafx-controls` marked `<optional>true</optional>`; `junit-jupiter` added for tests |
| CREATED | `src/common/src/main/java/com/chatapp/common/config/AppConfig.java` | Finds `config.properties` (`-Dchat.config`, next to the jar, working directory), typed getters with defaults |
| CREATED | `src/common/src/test/java/com/chatapp/common/config/AppConfigTest.java` | 6 tests: lookup order, trimming, defaults, missing explicit file, bad number |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/ServerConnection.java` | `send`, `onPush`, `onClosed`, `close` |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/ServerException.java` | Error answer with the server's `code`; iteration 1 adds `field()` (`error.field`) |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Fake server: `handle(type, handler)`, `push(type, payload)`, one background thread |
| CREATED | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | 5 tests of the mock behaviour |
| CREATED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Holds the active connection: the mock with `chat.mock=true`, otherwise a `TcpServerConnection` reopened after the server closes the previous one |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java` | Iteration 1: real connection (lazy connect, writer thread, reader thread, `reqId` → future, typed pushes) |
| CREATED | `src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java` | Iteration 1: 8 tests against a local `ServerSocket` |
| CREATED | `src/user/src/test/java/com/chatapp/user/AppSessionTest.java` | Iteration 1: 3 tests (mock flag, reopen after server close, not open) |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/UserApp.java` | `start` opens `AppSession` from `AppConfig.load()`; new `stop` closes it |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never connects to the database; no schema change.

### Socket messages
`TcpServerConnection` follows the framing in `docs/backend/protocol.md`: one JSON object per line, UTF-8, LF. Command names are plain strings (`"LOGIN"`); this feature defines no command of its own. `MockServerConnection` still runs in-process.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| Any command | Client -> server | `{type, reqId, payload}`; `reqId` from 1 per connection, rising; `payload` is the caller's object or `{}` when `null` | `ok:true` → result record (unknown fields ignored, `Void` → `null`); `ok:false` → `ServerException(code, message, field)` |
| Any push | Server -> client | `{type, payload}` (no `reqId`) | Delivered to `onPush` listeners of that type, as the record registered in `AppSession.PUSH_TYPES` or as `JsonNode` |
| Any command registered with `MockServerConnection.handle` | Client -> mock (in-process) | Any Java object | Handler result cast to the requested type, or `ServerException(code, message)`; unregistered type fails with `UNAVAILABLE` |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21, Maven wrapper dependencies already downloaded (`~/.m2`).
- A `config.properties` at the repo root (working directory) or passed with `-Dchat.config=<file>`: `chat.mock=true` for the mock, or `chat.mock=false` with `chat.host` / `chat.port` of a running `server.jar`.

### How to run
```bash
./mvnw -q -o verify
# Launch with the mock (from the IDE: Run UserApp with VM option -Dchat.config=<file with chat.mock=true>)
java --module-path <javafx jars> --add-modules javafx.controls,javafx.fxml -Dchat.config=<file> -cp "src/user/target/classes;src/common/target/classes;<deps>" com.chatapp.user.UserApp
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `./mvnw -q -o verify` | Exit 0; all modules build; existing `FxmlLoadTest`, `NavigationTest`, `ScreenshotTool` still pass | PASS |
| 2 | `AppConfigTest` | 6/6 pass | PASS |
| 3 | `MockServerConnectionTest` | 5/5 pass | PASS |
| 4 | `./mvnw -q -o dependency:tree -pl src/common` | `javafx-controls` and its transitive jars marked `(optional)` | PASS |
| 5 | Launch UserApp with `chat.mock=true` | App keeps running 12 s with no exception (window open) | PASS |
| 6 | `TcpServerConnectionTest` | 9/9 pass: frames and rising `reqId`, `{}` for `null`, out-of-order answers, unknown fields ignored, `error.field`, typed and raw pushes, server close, refused connect, `close()`, a throwing `onClosed` listener | PASS |
| 7 | `AppSessionTest` | 3/3 pass | PASS |
| 8 | Run Minh's `server.jar` (`feature/profile-server`) on a disposable PostgreSQL database loaded with `schema.sql` + `demo_data.sql`; drive `AppSession` from a small client: LOGIN `demo_an`, UPDATE_PROFILE with a bad email, LOGOUT with `null` payload, LOGIN `demo_admin`, LOGIN `demo_an` again | Typed profile; `VALIDATION` with `field=email`; LOGOUT ok and a new connection afterwards; `FORBIDDEN`; second login ok (7/7 checks, 12/12/2026) | PASS |

---

## 6. TECHNICAL NOTES

- `ServerConnection` futures and listeners run off the FX thread; UI code must use `Platform.runLater`. The mock uses its own daemon thread `mock-server` on purpose so this mistake shows up during UI work.
- Failures come back wrapped by `CompletableFuture`: `get()` throws `ExecutionException` with the `ServerException` as cause; `exceptionally`/`handle` receive a `CompletionException` around it.
- `AppConfig` with no file gives an empty config (defaults); an explicit `-Dchat.config` path that does not exist fails fast instead of silently falling back.
- When running from classes (IDE, tests), the "next to the jar" lookup is skipped because there is no jar.
- Networking: `TcpServerConnection` uses `java.net.Socket` only; no WebSocket library is used.
- `TcpServerConnection` connects on the first `send` (5 s timeout) from its writer thread, so the FX thread never blocks. Answers and pushes are delivered on the reader thread. A closed connection stays closed; `AppSession.connection()` then builds a new one, which is how the user logs in again after `LOGOUT`, `CHANGE_PASSWORD` or `FORCE_LOGOUT` (the server closes the socket after each).
- On close, `onClosed` listeners run before pending futures fail, so code reacting to a failed request already gets a fresh connection from `AppSession`. A listener that throws is logged (`System.Logger`, WARNING) and skipped; the other listeners still run and the pending futures still fail (iteration 2).
- A lost connection fails futures with `IOException`, not `ServerException`, so `ErrorText.of` shows the connection message.

### Changes from the original plan
Round 1: none - implemented as planned. The missing explicit-file check in `AppConfig` is a detail inside the planned file. Iteration 1 (12/12, see plan.md): `TcpServerConnection` added; `chat.mock=false` no longer stops UserApp at startup. Iteration 2 (12/12): `shutdown` survives a throwing `onClosed` listener (PR #17 review).

---

## 7. KNOWN ISSUES / LIMITATIONS

- `AppSession.PUSH_TYPES` is empty on this branch: pushes arrive as `JsonNode` until `friend-ui` / `chat-1-1-ui` register their `FRIEND_STATUS` and `MESSAGE_NEW` records.
- `offPush` is not part of `ServerConnection` on this branch (added by `friend-ui`); `TcpServerConnection` needs it when merged there.
- The `api/` classes and mocks on the UI branches still use draft records and read the error field from `getMessage()`; they must switch to the real DTOs and `ServerException.field()` (task T2).
- A push listener that throws still ends the connection (the reader thread treats it like a bad frame); not covered by the PR #17 review, left as is.
- Command type and error code are `String`; they switch to Minh's `MessageType` / `ErrorCode` when those exist.
