# PLAN — socket-server

| Field | Value |
|---|---|
| Feature name | `socket-server` |
| Created | 02/12/2026 |
| Owner(s) | Minh |
| Status | `DONE` |
| Plan approved by user | YES (02/12/2026) |

---

## 1. SUMMARY

Tracking M1 establishes the Java TCP server and shared JSON protocol that M2 and the UserApp TCP client will use. The first milestone is a Spring Boot process that checks PostgreSQL and exchanges a correlated response with a real socket client.

## 2. INPUT / OUTPUT

### Input

- A local `config.properties` with `db.url`, `db.user`, `db.password`, and `chat.port`.
- UTF-8 JSON objects terminated by LF. Requests carry `type`, a positive increasing `reqId` per connection, and an object `payload`, as defined in the [merged protocol](../../protocol.md#đóng-khung-và-phân-luồng).

### Output / Expected result

- The server checks PostgreSQL with `SELECT 1` before listening. A failed database check or port bind produces a startup failure with a diagnostic that omits credentials.
- Responses repeat the request `type` and `reqId`. Recoverable invalid frames and unsupported commands receive `VALIDATION`. A frame with no recoverable request identity or an EOF mid-frame ends the connection.
- Each response or push is written and flushed as a single frame. Closing one connection releases its resources and leaves other connections usable.

## 3. SCOPE

### In scope

- Add the Maven server module, headless Spring Boot startup, JDBC configuration, and PostgreSQL smoke check.
- Create shared `Request`, `Response`, `Push`, `ErrorInfo`, `ErrorCode`, and `JsonCodec` classes.
- Add a socket accept loop, session reader and writer, and a dispatcher that M2 can register handlers with.
- Commit configuration examples and ignore the local secrets file. Cover codec, socket, and startup behavior with tests.

### Out of scope

- Account handlers, login-session ownership, and the reusable auth test client belong to [M2](../auth-server/plan.md).
- UserApp TCP adapter, AdminApp DAO, schema changes, SMTP, LLM, and distribution on a clean machine belong to their respective features.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | PR #10 is merged. Its protocol is the source for wire shape, framing, and error handling. | CONFIRMED |
| 2 | ASSUMPTION | Use the roadmap's Spring Boot BOM baseline and JdbcTemplate for the M1 database check. Pin the baseline for this feature and verify Maven dependency resolution. | UNCONFIRMED |
| 3 | ASSUMPTION | For M1 the server reads the root config or an explicit `-Dchat.config` path via Spring. Trang owns the existing `AppConfig` on the socket-client branch. Coordinate shared POM and property names before merging. | UNCONFIRMED |

## 5. APPROACH

### Step 1 — Register the server module and configure startup

- **Action** Add `src/server` to the reactor, configure the Spring Boot plugin and JDBC dependencies, and make JavaFX optional in `common`. Map the roadmap's `db.*` keys to Spring's datasource and `chat.port` to the TCP listener. Run `SELECT 1` through `DatabaseConnectionCheck` before opening the socket. Keep actual config out of Git.
- **Verify** The server and upstream modules compile. The server starts against PostgreSQL with a valid config and fails to open the socket with an invalid database config. Both GUI modules still pass their existing test suites.

### Step 2 — Implement the JSON message envelope

- **Action** Use Jackson for compact, one-line serialization and UTF-8 handling. Preserve explicit result nulls, reject duplicate keys and invalid request envelopes, and support the optional `error.field`. Keep the raw request type so a structured error can echo an unsupported command.
- **Verify** `JsonCodecTest` checks positive long IDs, Unicode and escaped newlines, response/error variants, pushes without `reqId`, and invalid JSON/envelopes.

### Step 3 — Accept TCP connections and dispatch requests

- **Action** Tie `ChatServer` to the Spring lifecycle. Give each `ClientSession` a read loop on an executor and synchronize each whole-frame write. Let `Dispatcher` route requests to registered handlers and produce correlated errors. On stop, close the listener, close active sockets, and stop workers.
- **Verify** `SocketServerTest` starts on an ephemeral port and uses two real loopback sockets. Check a registered test handler, an unsupported type that gets `VALIDATION` without losing the connection, an incomplete frame that closes only its own connection, and server shutdown.

### Step 4 — Check the documented integration path

- **Action** Run the full reactor tests. Start the packaged server from the repository root with a dev config and run the TCP smoke check against the configured port. Share the config keys and observed wire response with Trang.
- **Verify** PostgreSQL check passes, a request such as `{"type":"UNSUPPORTED","reqId":1,"payload":{}}` yields `ok:false` with `VALIDATION` and the same request identity, and the server shuts down cleanly.

### Alternatives considered

- Spring Boot's headless JDBC setup keeps datasource and lifecycle management consistent with the roadmap. The TCP smoke check uses the existing unsupported-command behavior, so the wire contract needs no added command.

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `pom.xml` | Register the server module and manage the Spring Boot BOM and plugin version. |
| MODIFY | `src/common/pom.xml` | Add Jackson and JUnit. Mark the existing JavaFX dependency optional for consumers. |
| CREATE | `src/server/pom.xml` | Declare common, JDBC, PostgreSQL, test, and repackage dependencies/configuration. |
| CREATE | `src/server/src/main/resources/application.properties` | Configure headless startup, file import, and datasource property mapping. |
| CREATE | `src/server/src/main/java/com/chatapp/server/ServerApp.java` | Spring entry point and lifecycle wiring. |
| CREATE | `src/server/src/main/java/com/chatapp/server/config/ChatProperties.java` | Bind and validate the listener port. |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/DatabaseConnectionCheck.java` | Execute the startup `SELECT 1` through JdbcTemplate. |
| CREATE | `src/server/src/main/java/com/chatapp/server/net/ChatServer.java` | Check the database, bind the listener, manage workers and shutdown. |
| CREATE | `src/server/src/main/java/com/chatapp/server/net/ClientSession.java` | Own a socket, read frames, serialize writes, and close it. |
| CREATE | `src/server/src/main/java/com/chatapp/server/net/Dispatcher.java` | Route requests and build protocol errors. |
| CREATE | `src/server/src/main/java/com/chatapp/server/net/CommandHandler.java` | Handler contract for dispatch and M2 registration. |
| CREATE | `Request.java`, `Response.java`, `Push.java`, `ErrorInfo.java`, `ErrorCode.java`, `JsonCodec.java` in `src/common/src/main/java/com/chatapp/common/protocol/` | Shared wire types and JSON codec. |
| CREATE | `src/common/src/test/java/com/chatapp/common/protocol/JsonCodecTest.java` | Envelope and serialization regression checks. |
| CREATE | `src/server/src/test/java/com/chatapp/server/SocketServerTest.java` | Loopback transport and lifecycle checks. |
| CREATE | `config.example.properties` | Document shared configuration with example values. |
| MODIFY | `.gitignore` | Ignore the local `config.properties`. |
| CREATE | `docs/backend/ai/socket-server/plan.md`, `docs/backend/ai/socket-server/socket-server.md` | Maintain the plan and the feature description. |
| MODIFY | `docs/ai/work-log.md` | Record actions, verification, and progress. |

## 7. DEPENDENCIES

### Libraries / frameworks

- Java 21 and the repository's Maven Wrapper.
- Spring Boot 3.4.1 as proposed in the roadmap, Spring JDBC, HikariCP, and the PostgreSQL JDBC driver.
- Jackson Databind and JSR-310 modules managed through the Spring Boot BOM. JUnit 5 for tests.

### Depends on other features

- `project-setup` for the Maven reactor and `protocol` for the merged wire contract.
- A reachable PostgreSQL 17 instance for the startup smoke check.

### Technical constraint check (Rule 8)

- [x] Chat networking uses `java.net.Socket` and `java.net.ServerSocket`.
- [x] The server POM and packaged runtime contain no WebSocket or web-server starter.

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Database or TCP port is unavailable | HIGH | Fail startup before serving traffic and report the affected configuration key without its secret value. |
| Response and push bytes interleave | HIGH | Synchronize frame writes per session and verify with loopback sockets. |
| Shared POM and config changes overlap Trang's branch | MEDIUM | Coordinate the optional JavaFX dependency and config keys. Reference Trang's branch during review. |
| A disconnect leaves the listener or a worker running | MEDIUM | Track active sockets, close them during shutdown, and test EOF and process stop. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion | How to verify | Result |
|---|---|---|---|
| 1 | The new module builds and both JavaFX modules keep passing their tests. | Maven `verify` built all modules and passed the UserApp and AdminApp suites. | PASS |
| 2 | Request, response, error, and push framing matches PR #10. | All cases in `JsonCodecTest` and the real-socket `SocketServerTest` passed. | PASS |
| 3 | The packaged server starts only with a valid DB connection and the requested port is usable. | The JAR returned the expected response for the Step 4 TCP frame. With an invalid database name, the JAR exited with status 1 and the TCP port remained available. | PASS |
| 4 | Real configuration stays outside Git and the server uses headless Java TCP. | Git confirmed the ignore rule. Server imports and the packaged dependency list confirmed the headless TCP setup. | PASS |
| 5 | PR #14 review fixes preserve the TCP contract and startup paths. | Maven passed 59 tests, including four socket tests. The JAR worked with the default working-directory config and an explicit path. Server logs contained the test exception stack trace. | PASS |

## 10. ITERATION LOG

## [ITERATION 1 - 08/12]

**Reason for change:** PR #14 review identified unbounded frame buffering, inconsistent config discovery, and incomplete exception logging.

**Old approach:** The original transport buffered entire lines and logged only the exception class.

**New approach:** Cap inbound frames at 1 MiB excluding LF, log the throwable, and document default and explicit config paths.

**Impact:** Adjust ClientSession, Dispatcher, SocketServerTest, protocol.md, README.md, and the feature notes. Verify boundary handling, isolation of connections, and error response behavior.

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 02/12/2026 |
| Commit message to use | `feat(socket-server): add TCP server foundation` |
| Notes | Maven, PostgreSQL 17.11 startup, TCP framing, invalid DB startup, and configuration checks passed locally. |

*Feature description: [socket-server.md](./socket-server.md)*
