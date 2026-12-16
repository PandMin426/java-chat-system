# FEATURE — reset-ai-spam-server (M7)

| Field | Value |
|---|---|
| Feature name | `reset-ai-spam-server` |
| Created | 16/12/2026 |
| Last updated | 16/12/2026 |
| Owner(s) | Trang |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

M7 adds four ChatServer commands: `RESET_PASSWORD` mails a random password, `LLM_REWRITE` and `LLM_SUGGEST` call one LLM endpoint, and `REPORT_SPAM` files a spam report with an optional block. They are the server side of self-evaluation rows user 3, 10 and 11.8, and of admin row 1.5 through T19.

---

## 2. PURPOSE / USE CASE

- **Actor:** User (S03, the S04 assistant panel, D02); Admin through T19, which sends the same `RESET_PASSWORD`.
- **Trigger:** "Gửi mật khẩu mới" on S03, "Sửa câu" / "Gợi ý" in a private chat, "Báo cáo spam" in a private chat.
- **Goal:** a new password in the mailbox, a rewritten draft or three reply ideas, a PENDING report that admins see in S14.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | `RESET_PASSWORD`, `LLM_REWRITE`, `LLM_SUGGEST`, `REPORT_SPAM` |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/dto/AuthDto.java` | `ResetResult` |
| MODIFIED | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | `RewriteStyle`, `Rewrite`, `Suggestions` |
| CREATED | `src/common/src/main/java/com/chatapp/common/protocol/dto/SpamDto.java` | `Reason` with the D37 labels, `Status`, `Report`, `ReportResult` |
| MODIFIED | `src/server/pom.xml` | `org.eclipse.angus:angus-mail` |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/ServerApp.java` | Enables the two new property records |
| CREATED | `src/server/src/main/java/com/chatapp/server/config/SmtpProperties.java` | Binds `smtp.host/port/user/password` |
| CREATED | `src/server/src/main/java/com/chatapp/server/config/LlmProperties.java` | Binds `llm.base-url/api-key/model/timeout-ms` |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/handler/AuthHandler.java` | Routes `RESET_PASSWORD` on a guest connection |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/AuthService.java` | `resetPassword`: look up, mail, then lock and write |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/repository/UserRepository.java` | `findByEmail`, `resetPassword` |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/PasswordMailer.java` | Mail interface (faked in tests) |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/SmtpPasswordMailer.java` | STARTTLS SMTP with Jakarta Mail |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/LlmClient.java` | LLM interface (faked in tests) |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/OpenAiLlmClient.java` | `POST {llm.base-url}/chat/completions` with `HttpClient` |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/LlmService.java` | Prompts, context building, output cleanup |
| CREATED | `src/server/src/main/java/com/chatapp/server/handler/AssistHandler.java` | Validates and routes the LLM commands |
| MODIFIED | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | `requirePrivate`, `recent` |
| CREATED | `src/server/src/main/java/com/chatapp/server/repository/SpamRepository.java` | Evidence query, PENDING insert, report read |
| CREATED | `src/server/src/main/java/com/chatapp/server/service/SpamService.java` | Report + optional block in one transaction |
| CREATED | `src/server/src/main/java/com/chatapp/server/handler/SpamHandler.java` | Validates and routes `REPORT_SPAM`, pushes after commit |
| CREATED | `src/server/src/test/java/com/chatapp/server/ResetAiSpamFlowTest.java` | TCP + PostgreSQL flow test with fake SMTP and LLM |
| MODIFIED | `docs/backend/protocol.md` | Coverage table marks the four commands done |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - no schema change. The feature writes `users.password_hash`, `users.must_change_password` and `spam_reports` as defined in `script/schema.sql`, and reuses `user_blocks` / `friendships` through `BLOCK_USER`.

### Configuration
`config.properties` (ignored by git) needs `smtp.user`, `smtp.password` (Gmail App Password), `llm.base-url`, `llm.api-key` and `llm.model`. `smtp.host`, `smtp.port` and `llm.timeout-ms` default to `smtp.gmail.com`, `587` and `15000`. Without them the server still starts and the commands answer `UNAVAILABLE`.

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `RESET_PASSWORD` | Client -> Server (not logged in) | `{email}` | `{message}`; `VALIDATION email` "Email không hợp lệ"; `UNAVAILABLE` when SMTP refuses; `INTERNAL` if the DB write fails after the mail; `FORBIDDEN` on a logged-in socket |
| `LLM_REWRITE` | Client -> Server | `{conversationId, draft, style: SPELLING/POLITE/SHORTER}` | `{text}`; `VALIDATION`, `NOT_FOUND`, `UNAVAILABLE` |
| `LLM_SUGGEST` | Client -> Server | `{conversationId}` | `{suggestions: [1..3 strings]}`; `NOT_FOUND`, `UNAVAILABLE` |
| `REPORT_SPAM` | Client -> Server | `{conversationId, reasons?: [ADVERTISING, FRAUD, HARASSMENT, BULK_MESSAGES, OTHER], blockUser?}` | `{report}`; `VALIDATION`, `NOT_FOUND`, `CONFLICT`; `FRIEND_LIST_CHANGED` pushes after commit when the block changed lists |

Full examples are in [protocol.md](../../protocol.md).

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21+, PostgreSQL 17 and a disposable database loaded with `script/schema.sql`.
- A copy of `config.properties` pointing `db.url` at that database with a free `chat.port`.

### How to run
```powershell
createdb -h localhost -U postgres chat_m7_test
psql -h localhost -U postgres -d chat_m7_test -v ON_ERROR_STOP=1 -f script/schema.sql
.\mvnw.cmd -B "-Dchat.config=$testConfig" clean verify
java "-Dchat.config=$testConfig" -jar src/server/target/server-1.0.0-SNAPSHOT.jar
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `ResetAiSpamFlowTest.resetMailsANewPasswordAndRequiresAChangeOnNextLogin` | Mailed 10-character password logs in with `mustChangePassword: true`, old one fails, `CHANGE_PASSWORD` clears the flag | PASS |
| 2 | `resetRejectsUnknownOrLockedEmailsAndKeepsThePasswordWhenMailFails` | Bad/unknown/locked email → `VALIDATION email`, no mail; SMTP failure → `UNAVAILABLE`, hash and flag unchanged; logged-in socket → `FORBIDDEN` | PASS |
| 3 | `rewriteSendsTheDraftWithTheChosenStyleAndRejectsBadInput` | Draft and style reach the LLM, quotes stripped; blank or 2001-character draft, unknown style, foreign conversation and LLM failure are rejected | PASS |
| 4 | `suggestUsesTheTenNewestVisibleMessagesOldestFirst` | Hidden message excluded, ten newest lines sent oldest first as "Tôi: …" / "<peer>: …", numbering and quotes removed, at most three suggestions | PASS |
| 5 | `reportNeedsAnIncomingMessageAndAllowsOnePendingReportPerDirection` | No incoming message → `VALIDATION`; still allowed after `CLEAR_HISTORY`; duplicate/unknown reason rejected; labels joined in enum order; second report → `CONFLICT`; reverse direction allowed | PASS |
| 6 | `reportWithBlockRemovesTheFriendshipAndPushesTheListChange` | Block row added, friendship removed, `FRIEND_LIST_CHANGED` to both, peer's next message → `BLOCKED` | PASS |
| 7 | `mvnw clean verify` with `-Dchat.config` on `chat_m7_test` (16/12/2026 23:12) | common 23, user 150, admin 51, server 48 tests; no failures, errors or skips | PASS |
| 8 | Packaged server + TCP: `REGISTER` an account whose email is the SMTP account's own `+alias`, then `RESET_PASSWORD` | SMTP accepted the mail and the row got `must_change_password = true` | PASS |
| 9 | Packaged server + TCP: `LLM_REWRITE` (three styles) and `LLM_SUGGEST` with the configured Gemini key | Server answered `UNAVAILABLE` in under 1 s and logged `LLM returned HTTP 403`; Google replies "The Gemini API free tier is not available for this project" for every model on that key | NOT RUN - needs a key whose project has free-tier access (or a Groq key); no code change |

---

## 6. TECHNICAL NOTES

- **Reset order.** The mail is sent first without any DB lock. Only after SMTP accepts it does a short transaction lock the user row, re-check status and email, and write the BCrypt hash with `must_change_password = true`, under the same per-user credential lock as `CHANGE_PASSWORD`. A refused mail changes nothing.
- **Random password.** 10 characters from `SecureRandom`, letters and digits without 0/O/1/l/I, always at least one letter and one digit, so it passes the normal password rule if the user retypes it.
- **LLM call outside transactions.** `LlmService` checks membership and reads the context in its own read-only transaction, then calls the LLM, so a 15-second wait never holds a row lock. Each client already runs on its own virtual thread.
- **Provider-neutral.** `OpenAiLlmClient` speaks the OpenAI chat-completions format, which Gemini (`https://generativelanguage.googleapis.com/v1beta/openai`), Groq (`https://api.groq.com/openai/v1`) and OpenAI accept. Changing provider is a `config.properties` change.
- **Spam transaction.** `SpamService` locks the two users in ascending ID order (same order as `BLOCK_USER` and `SEND_MESSAGE`), checks for at least one PRIVATE message from the peer (hidden or cleared still counts), inserts with `ON CONFLICT (reporter_id, reported_user_id) WHERE status = 'PENDING' DO NOTHING`, then calls `FriendService.block` in the same transaction.
- **Secrets.** Keys are read only from `config.properties`, which `.gitignore` excludes. Logs record the HTTP status or SMTP failure, never the key or password.
- Networking: client and server still use only `java.net.Socket` / `java.net.ServerSocket`; SMTP and HTTPS are outbound calls from the server.

### Changes from the original plan
None - implemented as planned.

---

## 7. KNOWN ISSUES / LIMITATIONS

- The configured Gemini key belongs to a Google project without free-tier access, so the real LLM check (row 9) is pending a new key.
- No `RATE_LIMITED`, mail queue or retry (cut on 12/12/2026 in tracking.md).
- A reset does not log out a session that is already open with the old password; that session ends normally on logout or password change.
- UserApp screens (T9) and the AdminApp button (T19) are separate jobs.
