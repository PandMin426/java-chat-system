# FEATURE — socket-client

| Field | Value |
|---|---|
| Feature name | `socket-client` |
| Created | 29/11/2026 |
| Last updated | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Client-side groundwork that lets UserApp talk to `server.jar`: a shared `config.properties` reader (`AppConfig`), one `ServerConnection` interface for sending commands and receiving pushes, a `MockServerConnection` that answers from in-memory handlers, and `AppSession` that opens the connection when UserApp starts. The real TCP connection is not part of this round; it waits for Minh's protocol envelope.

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
| CREATED | `src/user/src/main/java/com/chatapp/user/net/ServerException.java` | Error answer with the server's `code` |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Fake server: `handle(type, handler)`, `push(type, payload)`, one background thread |
| CREATED | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | 5 tests of the mock behaviour |
| CREATED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Holds the active connection; mock only for now |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/UserApp.java` | `start` opens `AppSession` from `AppConfig.load()`; new `stop` closes it |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never connects to the database; no schema change.

### Socket messages
N/A - no network communication yet. `MockServerConnection` runs in-process; the command names a screen sends (for example `LOGIN`) are plain strings until Minh's `MessageType` exists.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| Any command registered with `MockServerConnection.handle` | Client -> mock (in-process) | Any Java object | Handler result cast to the requested type, or `ServerException(code, message)`; unregistered type fails with `UNAVAILABLE` |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21, Maven wrapper dependencies already downloaded (`~/.m2`).
- A `config.properties` containing `chat.mock=true`, either at the repo root (working directory) or passed with `-Dchat.config=<file>`.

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
| 5 | Launch UserApp with `chat.mock=true`, then without any config file | With mock: app keeps running 12 s with no exception (window open). Without config: start fails with `IllegalStateException: Real server connection not available yet; set chat.mock=true in config.properties` | PASS |

---

## 6. TECHNICAL NOTES

- `ServerConnection` futures and listeners run off the FX thread; UI code must use `Platform.runLater`. The mock uses its own daemon thread `mock-server` on purpose so this mistake shows up during UI work.
- Failures come back wrapped by `CompletableFuture`: `get()` throws `ExecutionException` with the `ServerException` as cause; `exceptionally`/`handle` receive a `CompletionException` around it.
- `AppConfig` with no file gives an empty config (defaults); an explicit `-Dchat.config` path that does not exist fails fast instead of silently falling back.
- When running from classes (IDE, tests), the "next to the jar" lookup is skipped because there is no jar.
- Networking: no socket is opened in this round; no WebSocket library is used. The deferred `TcpServerConnection` will use `java.net.Socket`.

### Changes from the original plan
None - implemented as planned. The missing explicit-file check in `AppConfig` is a detail inside the planned file.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `TcpServerConnection` not implemented: `chat.mock=false` (the default) stops UserApp at startup until Minh's protocol envelope exists. Developers need a `config.properties` with `chat.mock=true`.
- `config.example.properties` and the `.gitignore` entry for `config.properties` do not exist yet (Minh's 26/11 task); a local `config.properties` at the repo root could be committed by mistake until then.
- Command type and error code are `String`; they switch to Minh's `MessageType` / `ErrorCode` when those exist.
