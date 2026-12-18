# PLAN — reset-ai-spam-server

| Field | Value |
|---|---|
| Feature name | `reset-ai-spam-server` |
| Created | 16/12/2026 |
| Owner(s) | Trang (M7, moved from Minh on 12/12/2026) |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (16/12/2026) |

The scope comes from the M7 row of `docs/tracking.md` (Làm / Không làm, Excel user rows 3, 10, 11.8 and admin row 1.5 through T19). Trang asked to complete M7 on 16/12/2026 after creating the Gmail App Password and the LLM API key.

---

## 1. SUMMARY

M7 adds the four server commands behind password reset by email, the chat assistant and spam reports: `RESET_PASSWORD`, `LLM_REWRITE`, `LLM_SUGGEST` and `REPORT_SPAM`. They serve UC-03 (S03), the S04 assistant panel and D02, and T19 reuses `RESET_PASSWORD` for the admin "random password by email" button.

---

## 2. INPUT / OUTPUT

### Input
- `RESET_PASSWORD {email}` on an unauthenticated connection.
- `LLM_REWRITE {conversationId, draft, style}` and `LLM_SUGGEST {conversationId}` from a logged-in UserApp.
- `REPORT_SPAM {conversationId, reasons?, blockUser?}` from a logged-in UserApp.

### Output / Expected result
- Reset: a 10-character random password is mailed through SMTP; only after SMTP accepts it, `users.password_hash` changes and `must_change_password = true`.
- Rewrite: one rewritten message. Suggest: up to three replies built from the ten newest messages the caller can see.
- Report: one `spam_reports` row with status `PENDING`; with `blockUser: true` the same transaction runs `BLOCK_USER` and sends `FRIEND_LIST_CHANGED` after commit.

---

## 3. SCOPE

### In scope
- The four commands exactly as described in `docs/backend/protocol.md`.
- `smtp.*` and `llm.*` keys from the shared `config.properties`.
- One flow test class with fake SMTP and a fake LLM (M14).

### Out of scope
- `RATE_LIMITED` for reset and LLM, mail queue or retry, several LLM providers (cut on 12/12 in tracking.md).
- UserApp screens (T9) and the AdminApp button (T19).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Q4: one OpenAI-compatible endpoint (`POST {llm.base-url}/chat/completions`). Gemini, Groq and OpenAI all accept it, so changing provider only changes `config.properties`. | CONFIRMED |
| 2 | ASSUMPTION | Q5: Gmail SMTP with STARTTLS on port 587 and an App Password. | CONFIRMED |
| 3 | ASSUMPTION | Reset only applies to ACTIVE, non-deleted `USER` accounts; every other case returns the same `VALIDATION` "Email không hợp lệ". | CONFIRMED (protocol) |
| 4 | ASSUMPTION | `REPORT_SPAM` without an incoming PRIVATE message returns `VALIDATION` on `conversationId`; the protocol lists VALIDATION, NOT_FOUND and CONFLICT only. | CONFIRMED |
| 5 | ASSUMPTION | Reasons are stored with the D37 Vietnamese labels in enum order, joined by `"; "` (Q6). | CONFIRMED |

---

## 5. APPROACH

### Step 1: Shared protocol types
- **Action:** add the four `MessageType` values, `AuthDto.ResetResult`, `ChatDto.RewriteStyle/Rewrite/Suggestions` and `SpamDto`.
- **Verify:** all modules compile; UserApp tests still pass.

### Step 2: Password reset
- **Action:** `AuthService.resetPassword` looks up the account, mails through `PasswordMailer` (`SmtpPasswordMailer`, Angus Mail), then locks the row and writes the hash and flag in one transaction.
- **Verify:** flow test checks the mailed password logs in with `mustChangePassword`, the old password fails, and a failed mail keeps the old hash.

### Step 3: LLM assistant
- **Action:** `LlmService` builds the prompt (three rewrite styles or reply suggestions from `ChatService.recent`), `OpenAiLlmClient` calls the endpoint with a 15 s timeout outside any DB transaction, `AssistHandler` maps failures to `UNAVAILABLE`.
- **Verify:** flow test checks the draft and style reach the fake LLM, the ten visible messages arrive oldest first, and bad input or a foreign conversation is rejected.

### Step 4: Spam report
- **Action:** `SpamService.report` locks the user pair, checks evidence, inserts with `ON CONFLICT ... WHERE status = 'PENDING' DO NOTHING`, and calls `FriendService.block` in the same transaction when asked.
- **Verify:** flow test covers evidence, duplicate and invalid reasons, one PENDING per direction, and block + push.

### Alternatives considered
- Spring `JavaMailSender` via `spring-boot-starter-mail`: needs `spring.mail.*` keys, while the shared config already uses `smtp.*`; plain Jakarta Mail is shorter.
- Gemini's native `generateContent` API: ties the code to one provider; the OpenAI-compatible endpoint keeps Groq as a drop-in fallback.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | Four M7 command names |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/dto/AuthDto.java` | `ResetResult` |
| MODIFY | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | `RewriteStyle`, `Rewrite`, `Suggestions` |
| CREATE | `src/common/src/main/java/com/chatapp/common/protocol/dto/SpamDto.java` | Reasons with labels, report records |
| MODIFY | `src/server/pom.xml` | `org.eclipse.angus:angus-mail` |
| MODIFY | `src/server/src/main/java/com/chatapp/server/ServerApp.java` | Enable `SmtpProperties`, `LlmProperties` |
| CREATE | `src/server/src/main/java/com/chatapp/server/config/SmtpProperties.java` | `smtp.*` binding |
| CREATE | `src/server/src/main/java/com/chatapp/server/config/LlmProperties.java` | `llm.*` binding |
| MODIFY | `src/server/src/main/java/com/chatapp/server/handler/AuthHandler.java` | Route `RESET_PASSWORD` |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/AuthService.java` | `resetPassword`, random password |
| MODIFY | `src/server/src/main/java/com/chatapp/server/repository/UserRepository.java` | `findByEmail`, `resetPassword` |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/PasswordMailer.java` | Mail interface |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/SmtpPasswordMailer.java` | SMTP implementation |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/LlmClient.java` | LLM interface |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/OpenAiLlmClient.java` | HTTP/JSON implementation |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/LlmService.java` | Prompts and parsing |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/AssistHandler.java` | Route LLM commands |
| MODIFY | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | `requirePrivate`, `recent` |
| CREATE | `src/server/src/main/java/com/chatapp/server/repository/SpamRepository.java` | Evidence, insert, read report |
| CREATE | `src/server/src/main/java/com/chatapp/server/service/SpamService.java` | Report transaction |
| CREATE | `src/server/src/main/java/com/chatapp/server/handler/SpamHandler.java` | Route `REPORT_SPAM` |
| CREATE | `src/server/src/test/java/com/chatapp/server/ResetAiSpamFlowTest.java` | TCP + PostgreSQL flow test |
| CREATE | `docs/backend/ai/reset-ai-spam-server/reset-ai-spam-server.md` | Feature document |
| MODIFY | `docs/backend/protocol.md` | Mark the four commands done |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress row |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- `org.eclipse.angus:angus-mail` (version from the Spring Boot 3.4.1 BOM) — SMTP client.
- `java.net.http.HttpClient` (JDK 21) — LLM calls; no extra library.

### Depends on other features
- auth-server (M1), friend-server (`BLOCK_USER`), chat-1-1-server and chat-history-server (visibility rules for the suggestion context).

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking between client and server.
- [x] No WebSocket library or API is used. Outbound SMTP and HTTPS calls go from the server to external services only.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| SMTP accepts the mail but the DB write fails | MEDIUM | Return `INTERNAL`; the mailed password never becomes valid (protocol rule). |
| LLM is slow or the free tier is refused | MEDIUM | 15 s timeout, `UNAVAILABLE`, no DB lock held during the call; provider is a config change. |
| Secrets leak into git or the zip | HIGH | Keys only in the ignored `config.properties`; C11 strips them from the release copy. |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Reset mails a working 10-character password, sets `mustChangePassword`, and the old password stops working | `ResetAiSpamFlowTest.resetMailsANewPasswordAndRequiresAChangeOnNextLogin` | PASS |
| 2 | Bad, unknown or locked email → `VALIDATION email`; mail failure → `UNAVAILABLE` with the hash unchanged; logged-in socket → `FORBIDDEN` | `resetRejectsUnknownOrLockedEmailsAndKeepsThePasswordWhenMailFails` | PASS |
| 3 | Rewrite sends draft + style, strips quotes, rejects blank/too long draft, bad style, foreign conversation, LLM failure | `rewriteSendsTheDraftWithTheChosenStyleAndRejectsBadInput` | PASS |
| 4 | Suggest sends the ten newest visible messages oldest first and returns at most three cleaned lines | `suggestUsesTheTenNewestVisibleMessagesOldestFirst` | PASS |
| 5 | Report needs an incoming message (even after clear), rejects bad reasons, one PENDING per direction | `reportNeedsAnIncomingMessageAndAllowsOnePendingReportPerDirection` | PASS |
| 6 | Report with block removes the friendship, pushes `FRIEND_LIST_CHANGED` to both, and blocks further messages | `reportWithBlockRemovesTheFriendshipAndPushesTheListChange` | PASS |
| 7 | Whole build and every existing test still pass | `mvnw clean verify` with `-Dchat.config` on a disposable database | PASS |
| 8 | Real Gmail SMTP delivers the reset mail | Packaged server + TCP `RESET_PASSWORD` to a `+alias` of the SMTP account | PASS |
| 9 | Real LLM answers `LLM_REWRITE` and `LLM_SUGGEST` | Packaged server + TCP | NOT RUN - Google returns 403 "free tier is not available for this project" for the configured key; needs a new key, no code change |

---

## 10. ITERATION LOG

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT

| Field | Value |
|---|---|
| Completion date | 16/12/2026 |
| Commit message to use | `feat(reset-ai-spam-server): add password reset mail, LLM assistant and spam reports` |
| Notes | Server only; T9 (UserApp) and T19 (AdminApp) consume these commands. |

---
*Feature description: [reset-ai-spam-server.md](./reset-ai-spam-server.md)*
