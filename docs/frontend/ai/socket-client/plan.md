# PLAN — socket-client

| Field | Value |
|---|---|
| Feature name | `socket-client` |
| Created | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` |
| Plan approved by user | YES (29/11/2026); iteration 1 YES (12/12/2026); iteration 2 YES (12/12/2026) |

---

## 1. SUMMARY

Gives UserApp a single connection object that every screen uses to talk to `server.jar`: send a command and get the result later, and listen for pushes the server sends on its own. This round builds the client side that does not depend on the wire format: the shared config reader `AppConfig`, the `ServerConnection` interface, a `MockServerConnection` that answers from in-memory handlers (so `auth-ui`, `friend-ui`, `chat-1-1-ui` can be built before the server exists), and `AppSession`. The real `TcpServerConnection` is deferred until Minh publishes the protocol envelope (`common/protocol`), as decided by the user on 29/11/2026.

---

## 2. INPUT / OUTPUT

### Input
- `config.properties` found by `AppConfig` in this order: (1) path in `-Dchat.config=<file>`; (2) `config.properties` next to the running jar; (3) `config.properties` in the current working directory. Keys used now: `chat.host`, `chat.port`, `chat.mock`.
- A screen calling `connection.send("LOGIN", payload, ResultType.class)`.
- A screen registering `connection.onPush("MESSAGE_NEW", listener)`.

### Output / Expected result
- `AppConfig.load()` returns the properties of the first file found (or an empty config when none exists, so every getter falls back to its default).
- With `chat.mock=true`, `UserApp` starts with an `AppSession` holding a `MockServerConnection`; `send` completes its `CompletableFuture` off the FX thread with the handler's result, or fails with `ServerException(code, message)`.
- Pushes simulated by `MockServerConnection.push(type, payload)` reach every listener registered for that type.
- `close()` notifies the listeners registered with `onClosed`, so `auth-ui` can show "mất kết nối" later.

---

## 3. SCOPE

### In scope
- `common/config/AppConfig` (lookup order above, typed getters with defaults).
- `javafx-controls` marked `<optional>true</optional>` in `src/common/pom.xml` so `server.jar` will not pull JavaFX (roadmap, 26/11 task for Trang).
- `junit-jupiter` (test scope) in `src/common/pom.xml` for the `AppConfig` test.
- `user/net/ServerConnection` interface, `user/net/ServerException`, `user/net/MockServerConnection`.
- `user/AppSession` holding the active connection; `UserApp` opens it on start and closes it on stop.
- Unit tests for `AppConfig` and `MockServerConnection`.

### Out of scope
- `TcpServerConnection` (socket, reader thread, `reqId` → future map, JSON lines): waits for Minh's `Request`/`Response`/`Push`/`JsonCodec`/`ErrorCode`. Will be added as an iteration of this plan.
- Any command handler content (LOGIN, GET_FRIENDS…): each UI feature registers its own mock handlers.
- Logged-in user, `deviceId` in `AppSession`: added by `auth-ui` / `e2ee-client` when needed.
- `config.example.properties` and the `.gitignore` entry: roadmap assigns them to Minh (26/11).
- Changing any controller or screen.

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | QUESTION | How to handle the protocol envelope owned by Minh (`common/protocol`)? User answer 29/11: wait for Minh; build only the parts that do not need it. | RESOLVED |
| 2 | ASSUMPTION | The command type is passed as a `String` (`"LOGIN"`) until Minh's `MessageType` enum exists; switching to the enum later is a signature change in `ServerConnection` and its callers only. | CONFIRMED |
| 3 | ASSUMPTION | When no `config.properties` is found, `AppConfig` is empty and getters return defaults (`chat.host=localhost`, `chat.port=9999`, `chat.mock=false`) instead of failing, so UserApp still opens in the IDE. | CONFIRMED |
| 4 | ASSUMPTION | Until `TcpServerConnection` exists, `chat.mock=false` makes `AppSession` throw `IllegalStateException("Real server connection not available yet; set chat.mock=true")` at startup; the message is shown in the console. | CONFIRMED |
| 5 | ASSUMPTION | Results and errors follow the roadmap contract: a response carries either a result or `error = {code, message}`; `ServerException` keeps `code` as a `String` until `ErrorCode` exists. | CONFIRMED |

---

## 5. APPROACH

### Step 1: JavaFX optional + test dependency in `common`
- **Action:** in `src/common/pom.xml` add `<optional>true</optional>` to `javafx-controls` and add `junit-jupiter` (scope from parent `dependencyManagement`).
- **Verify:** `mvnw -q -o verify` builds all modules; `user` and `admin` still compile because they declare JavaFX themselves.

### Step 2: `AppConfig`
- **Action:** `AppConfig.load()` checks `-Dchat.config`, then the directory of the running jar (from `AppConfig.class.getProtectionDomain().getCodeSource()`), then the working directory; reads the first file found as UTF-8 `Properties`. Getters: `get(key, default)`, `getInt(key, default)`, `getBoolean(key, default)`, `source()` (path used, or `null`).
- **Verify:** `AppConfigTest`: (a) `-Dchat.config` pointing to a temp file wins; (b) no file → `source()` is `null` and getters return defaults; (c) a non-numeric `chat.port` throws `IllegalArgumentException` naming the key.

### Step 3: `ServerConnection` + `ServerException`
- **Action:** interface with `<T> CompletableFuture<T> send(String type, Object payload, Class<T> resultType)`, `void onPush(String type, Consumer<Object> listener)`, `void onClosed(Consumer<Throwable> listener)`, `void close()`. Javadoc states that futures complete off the FX thread and callers update the UI with `Platform.runLater`. `ServerException extends RuntimeException` with `code()`.
- **Verify:** compiles; used by Step 4 tests.

### Step 4: `MockServerConnection`
- **Action:** `handle(String type, Function<Object, Object> handler)` registers a canned answer; `send` runs the handler on a single daemon thread, completes with `resultType.cast(result)`, fails with the thrown `ServerException`, or fails with `ServerException("UNAVAILABLE", "Mock has no handler for <type>")`; `push(type, payload)` delivers to listeners on that thread; `close()` calls `onClosed` listeners with `null`.
- **Verify:** `MockServerConnectionTest`: handled type returns the result; unknown type fails with code `UNAVAILABLE`; handler throwing `ServerException("VALIDATION", …)` fails the future with that code; push reaches 2 listeners of the type and not a listener of another type; `close()` calls `onClosed`; result is not delivered on the calling thread.

### Step 5: `AppSession` + `UserApp` wiring
- **Action:** `AppSession.open(AppConfig)` creates `MockServerConnection` when `chat.mock=true`, otherwise throws as in assumption 4; `AppSession.connection()` returns it; `AppSession.close()` closes it. `UserApp.start` calls `AppSession.open(AppConfig.load())` before showing the login screen; `UserApp.stop` calls `AppSession.close()`.
- **Verify:** run `UserApp` with `-Dchat.config=<file with chat.mock=true>` → login screen opens as in V1; `mvnw -q -o verify` green including existing `FxmlLoadTest` and `NavigationTest`.

### Alternatives considered
- Write Minh's envelope classes now (option b): rejected by user, files belong to Minh.
- Wait and build nothing (pure option c): rejected because `AppConfig`, the interface and the mock are needed by the next 3 overdue features and do not depend on the wire format.
- Typed per-command methods on the connection (`login(...)`): rejected, the roadmap puts that in thin `api/` classes; the connection stays generic.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/common/pom.xml` | `javafx-controls` optional; add `junit-jupiter` test dependency |
| CREATE | `src/common/src/main/java/com/chatapp/common/config/AppConfig.java` | Finds and reads `config.properties` |
| CREATE | `src/common/src/test/java/com/chatapp/common/config/AppConfigTest.java` | Lookup order, defaults, bad number |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/ServerConnection.java` | Connection interface used by `api/` |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/ServerException.java` | Error with server `code` |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | In-memory server for UI work |
| CREATE | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | Mock behaviour tests |
| CREATE | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Holds the active connection |
| MODIFY | `src/user/src/main/java/com/chatapp/user/UserApp.java` | Open session on start, close on stop |
| CREATE | `docs/frontend/ai/socket-client/socket-client.md` | Feature description document (Rule 2) |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java` | Iteration 1: real connection over `java.net.Socket` |
| CREATE | `src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java` | Iteration 1: tests against a local `ServerSocket` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/ServerException.java` | Iteration 1: carry `error.field` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Iteration 1: open TCP when `chat.mock=false`, reopen after the server closes |
| CREATE | `src/user/src/test/java/com/chatapp/user/AppSessionTest.java` | Iteration 1: reopen after close |
| MODIFY | `docs/frontend/ai/socket-client/plan.md` | Iteration 1 section and criteria 6–10 |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/TcpServerConnection.java` | Iteration 2: a failing `onClosed` listener no longer stops `shutdown` |
| MODIFY | `src/user/src/test/java/com/chatapp/user/net/TcpServerConnectionTest.java` | Iteration 2: regression test for a failing listener |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- JDK 21 only (`java.util.Properties`, `java.util.concurrent`) for the code in this round.
- `junit-jupiter 5.11.4` (already managed by the parent POM) for tests.

### Depends on other features
- `socket-server` / protocol round 1 (Minh): needed only for the deferred `TcpServerConnection`; not needed for this round.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (this round opens no socket; the deferred TCP class will use `java.net.Socket`).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Minh's envelope uses a different shape (for example result type not known per call) | MEDIUM | Interface is small; adjusting `send` touches only `api/` classes, which do not exist yet |
| JavaFX `optional` in `common` breaks a module that relied on it transitively | LOW | `user` and `admin` declare JavaFX directly; full `verify` run in Step 1 |
| Futures complete off the FX thread and a later screen updates UI directly | MEDIUM | Javadoc on `ServerConnection`; mock deliberately completes on its own thread so the mistake shows up during UI work |
| `src/common/pom.xml` is a shared [C] file | LOW | Change goes through the PR reviewed by Minh |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | All modules build and every existing test still passes | `./mvnw -q -o verify` exits 0 | PASS |
| 2 | `AppConfig` honours `-Dchat.config`, falls back to defaults, rejects a bad number | `AppConfigTest` passes | PASS |
| 3 | Mock returns handler results, fails unknown types with `UNAVAILABLE`, passes through `ServerException` codes, delivers pushes by type, notifies on close, never completes on the caller thread | `MockServerConnectionTest` passes | PASS |
| 4 | `javafx-controls` is not inherited by a consumer of `common` | `./mvnw -q -o dependency:tree -pl src/common` shows `javafx-controls` marked `(optional)` | PASS |
| 5 | UserApp starts with the mock and shows the login screen | Run `UserApp` with `-Dchat.config` pointing to a file containing `chat.mock=true`; login screen appears | PASS |
| 6 | (Iteration 1) A command goes out as one JSON line `{type, reqId, payload}`, `reqId` rises from 1 on each connection, a `null` payload is sent as `{}` | `TcpServerConnectionTest` reads the frames on a local `ServerSocket` | PASS |
| 7 | (Iteration 1) Answers are matched by `reqId` even out of order; `ok:true` maps `payload` to the result record and ignores unknown fields; `ok:false` fails with `ServerException(code, message, field)` | `TcpServerConnectionTest` | PASS |
| 8 | (Iteration 1) A frame without `reqId` reaches the listeners of its `type`, as the record registered for that type (raw `JsonNode` otherwise) | `TcpServerConnectionTest` | PASS |
| 9 | (Iteration 1) Server EOF or refused connect fails every pending future with a non-`ServerException` and calls `onClosed` with the cause; `close()` calls it with `null` | `TcpServerConnectionTest` | PASS |
| 10 | (Iteration 1) With `chat.mock=false`, `AppSession.connection()` returns one connection until the server closes it, then a new one | `AppSessionTest`; manual run against Minh's server (`feature/auth-server`) with `TestClient`-style LOGIN/LOGOUT/LOGIN | PASS |
| 11 | (Iteration 2) When the first `onClosed` listener throws, the next listener still runs exactly once, every pending future fails with a connection error, and a second `close()` reports nothing more | `TcpServerConnectionTest.failingClosedListenerDoesNotLeavePendingRequests` (fails on the old `shutdown`) | PASS |

---

## 10. ITERATION LOG

## [ITERATION 1 - 12/12]
**Reason for change:** Minh's protocol envelope is on `main` (PR #14 merged 12/12: `Request`, `Response`, `Push`, `ErrorInfo`, `JsonCodec`), so the deferred `TcpServerConnection` (out of scope in section 3, task T5) can be built. Reading PR #15, #16, #24, #25 also showed three server rules the client must follow: the request `payload` is always an object, errors carry `error.field`, and the server closes the socket after `LOGOUT`, a successful `CHANGE_PASSWORD` and `FORCE_LOGOUT`.
**Old approach:** `chat.mock=false` throws at startup (assumption 4); one connection for the whole app; `ServerException` has only `code` and `message`.
**New approach:**
1. `TcpServerConnection implements ServerConnection` over `java.net.Socket` (Rule 8). It connects lazily on the first `send` from a single writer thread (5 s connect timeout), so the FX thread never blocks. The writer gives each request the next `reqId` (from 1) and writes `JsonCodec.encode({type, reqId, payload})` + LF; `null` payload becomes `{}`. A daemon reader thread reads LF-terminated frames: a frame with `reqId` completes its pending future (`Void` → `null`, other types read with a Jackson mapper that ignores unknown fields, as `protocol.md` asks of clients); `ok:false` fails it with `ServerException(code, message, field)`; a frame without `reqId` is a push and goes to its listeners, converted to the record registered for its type in the constructor map (the raw `JsonNode` when none is registered). EOF, an I/O error or a malformed frame ends the connection: pending futures fail with `IOException`, `onClosed` listeners get the cause; `close()` gives them `null`.
2. `ServerException` gains `field()` (`null` when the server names no field); the 2-argument constructor stays for the mock.
3. `AppSession.open` keeps the config. With `chat.mock=true` it still creates the mock; otherwise `connection()` creates a `TcpServerConnection` from `chat.host` / `chat.port` on demand and forgets it when it closes, so the next call (for example the next `LOGIN`) opens a new socket. The push-type map is empty on this branch; `friend-ui` and `chat-1-1-ui` add `FRIEND_STATUS` and `MESSAGE_NEW` when they are merged on top.
**Impact:** files in section 6 marked "Iteration 1"; no new dependency (Jackson comes from `common` since PR #14); criteria 6–10 added to section 9; assumption 4 no longer holds. Out of scope still: changing `api/` classes, controllers and mocks for the real DTOs and `error.field` (task T2, branches `auth-ui` … `auth-ui-2`).

## [ITERATION 2 - 12/12]
**Reason for change:** Minh's review of PR #17 (12/12) reproduced with a local socket test: if an `onClosed` listener throws, `shutdown` stops before failing the pending futures, so a request waiting for an answer never completes. `close()` cannot clean up afterwards because `closed` is already set.
**Old approach:** `shutdown` calls every `onClosed` listener with `forEach`, then fails the pending futures and clears them.
**New approach:** Keep the order (listeners first, so `AppSession` forgets the old connection before callers see their request fail). Each listener runs in its own `try`; a `RuntimeException` is logged with `System.Logger` (the user module has no logging library) and the next listener still runs. Failing and clearing the pending futures moves into `finally`.
**Impact:** only `TcpServerConnection.shutdown` and one new test in `TcpServerConnectionTest`; no new dependency; criterion 11 added to section 9. Push listeners that throw still end the connection through `read`; Minh's review did not cover them, so they stay unchanged.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 29/11/2026; iteration 1 and 2 on 12/12/2026 |
| Commit message to use | `feat(socket-client): add AppConfig, ServerConnection and mock server for UserApp`; iteration 1: `feat(socket-client): add TcpServerConnection and reconnect after server close`; iteration 2: `fix(socket-client): keep closing when an onClosed listener fails` |
| Notes | Done: AppConfig, JavaFX optional in common, ServerConnection, ServerException, MockServerConnection, AppSession, UserApp wiring, 11 new tests. Not done: TcpServerConnection (waits for Minh's protocol envelope). Iteration 1 (12/12): TcpServerConnection, ServerException.field, AppSession opens TCP when chat.mock=false and reopens after the server closes; 11 new tests (8 TcpServerConnectionTest, 3 AppSessionTest), 81/81 build-wide; 7/7 manual checks against Minh's server from feature/profile-server on a disposable PostgreSQL 17 database. `offPush` is not on this branch's interface (added by friend-ui), so TcpServerConnection must implement it when merged into friend-ui. Not done: api/ classes, controllers and mocks for the real DTOs and error.field (T2). Iteration 2 (12/12, PR #17 review): a throwing onClosed listener is logged and skipped, pending futures fail in finally; 1 new test, 86/86 build-wide offline. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [socket-client.md](./socket-client.md)*
