# FEATURE — socket-server

| Field | Value |
|---|---|
| Feature name | `socket-server` |
| Created | 02/12/2026 |
| Last updated | 08/12/2026 |
| Owner(s) | Minh |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

M1 adds a headless Spring Boot Maven module that checks its PostgreSQL connection before it opens the chat TCP port. The server accepts concurrent connections, reads UTF-8 JSON lines, and dispatches each request to its registered handler.

## 2. PURPOSE / USE CASE

- **Actor** UserApp, or a developer running a TCP integration test.
- **Trigger** Start the packaged server with a PostgreSQL configuration, then connect a client.
- **Goal** Exchange correlated request and response frames, with a separate format for asynchronous pushes.

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `pom.xml`, `src/common/pom.xml` | Server module, Spring Boot BOM, Jackson, JUnit, and optional JavaFX dependency on common. |
| CREATED | `src/server/pom.xml` | Headless JDBC dependencies and the Spring Boot executable JAR. |
| CREATED | `src/server/src/main/resources/application.properties` | Imports the local properties file and maps the datasource settings. |
| CREATED | `ServerApp.java`, `config/ChatProperties.java`, `repository/DatabaseConnectionCheck.java` under `src/server/src/main/java/com/chatapp/server/` | Wire startup, validate the port, and execute `SELECT 1` through JdbcTemplate. |
| CREATED | `ChatServer.java`, `ClientSession.java`, `Dispatcher.java`, `CommandHandler.java` under `src/server/src/main/java/com/chatapp/server/net/` | Accept connections, read and write frames, route commands, and close connections on shutdown. |
| CREATED | `Request.java`, `Response.java`, `Push.java`, `ErrorInfo.java`, `ErrorCode.java`, `JsonCodec.java` under `src/common/src/main/java/com/chatapp/common/protocol/` | Shared message records, errors, and UTF-8 JSON codec. |
| CREATED | `src/common/src/test/java/com/chatapp/common/protocol/JsonCodecTest.java`, `src/server/src/test/java/com/chatapp/server/SocketServerTest.java` | Automated codec and TCP transport checks. |
| CREATED | `config.example.properties` | Example database and socket settings. |
| MODIFIED | `.gitignore` | Excludes the repository-root `config.properties`. |
| CREATED | `docs/backend/ai/socket-server/plan.md`, `docs/backend/ai/socket-server/socket-server.md` | Implementation plan and feature description. |
| MODIFIED | `docs/ai/work-log.md` | Records implementation and verification. |

## 4. DATA AND PROTOCOL

### Database changes

N/A. Startup executes the read-only query `SELECT 1` using the configured datasource.

### Socket messages

The wire shapes follow the [merged protocol](../../protocol.md#đóng-khung-và-phân-luồng).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| Request | Client → server | UTF-8 JSON with `type`, positive increasing `reqId`, and object `payload`, terminated by LF. | A response with the same `type` and `reqId`. |
| Response | Server → client | `ok` and either `payload` or `error`. An error can include `field`. | N/A. Completes its request. |
| Push | Server → client | `type` and `payload`, with no `reqId`. | N/A. This frame is asynchronous. |

## 5. HOW TO RUN / TEST

### Prerequisites

- Java 21, Maven Wrapper, and a reachable PostgreSQL server.
- Copy `config.example.properties` to `config.properties` at the repository root and set `db.url`, `db.user`, `db.password`, and `chat.port`.

### How to run

From the repository root in PowerShell, build and launch the server with either the root config or an explicit config path.

```powershell
.\mvnw.cmd -B verify
java -jar src/server/target/server-1.0.0-SNAPSHOT.jar
java "-Dchat.config=$((Resolve-Path .\config.properties).Path)" -jar src/server/target/server-1.0.0-SNAPSHOT.jar
```

The last two commands are alternative launch forms. Once the server logs its listening port, a TCP client can send `{"type":"UNSUPPORTED","reqId":1,"payload":{}}` followed by LF. The response repeats the type and ID and carries `VALIDATION`.

### How to test

| # | Test steps | Expected and observed result | Result |
|---|---|---|---|
| 1 | Run Maven `verify` with PostgreSQL integration configured. | The server JAR builds and the UserApp and AdminApp tests pass. | PASS |
| 2 | Run `JsonCodecTest` and `SocketServerTest`. | UTF-8, JSON envelope shapes, invalid frames, another connection's continued use, and shutdown work over TCP. | PASS |
| 3 | Launch the packaged JAR with valid and invalid PostgreSQL configs. | The valid instance returned a correlated `VALIDATION` frame. The invalid instance exited with status 1 and left the port available. | PASS |
| 4 | Run `git check-ignore config.properties` and inspect the JAR entries. | Git ignores the local config. The JAR uses a headless runtime and plain Java TCP. | PASS |
| 5 | Run Maven after the PR #14 changes and start the JAR from a separate directory. | 59 tests passed. The socket tests accepted the byte limit, closed only the over-limit socket, and returned a generic error on handler failure. Both config modes started successfully. | PASS |

## 6. TECHNICAL NOTES

- The listener uses `java.net.ServerSocket` and assigns a virtual-thread worker to each `java.net.Socket`.
- Each socket synchronizes writes so response and push frames stay intact. A malformed frame with usable correlation fields gets `VALIDATION`. EOF before LF discards the incomplete frame.
- ChatServer accepts up to 1 MiB per inbound UTF-8 request frame, excluding LF. An oversized frame closes that socket. Unexpected handler exceptions include a stack trace in server logs. The client receives a generic `INTERNAL` response.
- The Maven JAR check found zero JavaFX, web-server, or WebSocket runtime dependencies.

### Changes from the original plan

The PR #14 follow-up adds the inbound size limit, server-side exception details, and shared configuration guidance.

## 7. KNOWN ISSUES / LIMITATIONS

- The server reads the configuration from the working directory by default. Launching from a different working directory requires an explicit `-Dchat.config` path.
- UserApp integration uses Trang's TCP adapter. M1 transport verification ran independently over real sockets.
