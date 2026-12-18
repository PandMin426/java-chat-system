# FEATURE — reset-ai-spam-ui (T9)

| Field | Value |
|---|---|
| Feature name | `reset-ai-spam-ui` |
| Created | 17/12/2026 |
| Last updated | 17/12/2026 |
| Owner(s) | Trang |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

T9 connects three UserApp screens to the M7 commands. S03 Quên mật khẩu sends `RESET_PASSWORD`, the AI panel of S04 sends `LLM_SUGGEST` and `LLM_REWRITE`, and D02 Báo cáo spam sends `REPORT_SPAM`. It is the client side of self-evaluation rows user 3, 10 and 11.8.

---

## 2. PURPOSE / USE CASE

- **Actor:** Guest (S03), logged-in user (S04, D02).
- **Trigger:** "Gửi mật khẩu mới" on S03; "Tạo gợi ý" / "Sửa câu" in the AI panel; "Báo cáo spam…" in the "⋯" menu of a 1-1 chat.
- **Goal:** a new password by mail and the D9 banner after login (UC-04); reply ideas or a rewritten draft placed in the composer, never sent automatically (UC-21); a PENDING report, optionally with a block (UC-14).

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `resetPassword`, `ResetRequest`, `ResetResult` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | `maskEmail` for the S01 note |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | `suggest`, `rewrite`, `reportSpam` and their records; uses `ChatDto.RewriteStyle` and `SpamDto.Reason` from `common` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | `RESET_PASSWORD`; every mock reset sets `MockAuth.RESET_PASSWORD` (`matkhaumoi1`) |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockChat.java` | `LLM_SUGGEST` (sample replies), `LLM_REWRITE` (one simple change per style), `REPORT_SPAM` (peer must have written, one pending per person, optional block) |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | `block(id)` shared by `BLOCK_USER` and the mock `REPORT_SPAM` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `openDialog(Parent, String)` for a dialog set up through its controller |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ForgotPasswordController.java` | S03 check, busy state, errors, back to S01 with a note |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ForgotPasswordView.fxml` | Empty email field, wired button and link, V1 `sentNote` removed |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | AI panel (show/hide, tabs, suggest, rewrite, lock, stale answers), D02 opening, "Báo cáo spam…" state |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ChatView.fxml` | AI panel ids, rewrite pane with three styles, status line, zap buttons wired |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ReportSpamController.java` | D02 reasons from `SpamDto.Reason`, send, success and error states |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ReportSpamDialog.fxml` | Dynamic subtitle and reasons, block box, error line, success box |
| CREATED | `src/user/src/test/java/com/chatapp/user/ResetAiSpamScreenTest.java` | 10 screen tests on the mock |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | D02 now starts with no reason ticked |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - client only. The server (M7) writes `users.password_hash`, `users.must_change_password`, `spam_reports` and `user_blocks`.

### Socket messages

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `RESET_PASSWORD` | Client -> Server (before login) | `{email}` | `{message}`; `VALIDATION email` and `UNAVAILABLE` show the server text under the field |
| `LLM_SUGGEST` | Client -> Server | `{conversationId}` | `{suggestions}` → cards; `UNAVAILABLE` shows the server text in the panel |
| `LLM_REWRITE` | Client -> Server | `{conversationId, draft, style: SPELLING/POLITE/SHORTER}` | `{text}` → "Bản gốc" / "Bản đã sửa" + "Dùng bản này" |
| `REPORT_SPAM` | Client -> Server | `{conversationId, reasons: [Reason…], blockUser}` | `{report}` (only success is used); `CONFLICT` / `VALIDATION` show the server text in D02 |

Full examples are in [protocol.md](../../../backend/protocol.md).

---

## 5. HOW TO RUN / TEST

### Prerequisites
- JDK 21+. For the real run: PostgreSQL with `script/schema.sql`, and a `config.properties` with Gmail SMTP and an LLM key (`llm.base-url=https://api.groq.com/openai/v1`, `llm.model=openai/gpt-oss-120b`).

### How to run
```powershell
.\mvnw.cmd -B "-Dchat.config=$testConfig" clean verify
java "-Dchat.config=$config" -jar src/server/target/server-1.0.0-SNAPSHOT.jar
.\mvnw.cmd -q install -DskipTests           # puts the new common (SpamDto, RewriteStyle) in ~/.m2
.\mvnw.cmd -pl src/user javafx:run         # same config lookup as auth-ui; chat.mock=true needs no server
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `ResetAiSpamScreenTest` S03 tests (3) | Bad format caught on the client; unknown email → "Email không hợp lệ"; success → S01 note "Đã gửi mật khẩu mới tới an***@gmail.com…" and the account logs in with the new password and `mustChangePassword`; mail failure → server text, buttons back | PASS |
| 2 | `ResetAiSpamScreenTest` AI tests (4) | Three cards, a click fills the composer and nothing is sent; rewrite off for a blank draft, result replaces the draft; `UNAVAILABLE` → red server text and buttons unlocked; panel closes and reopens | PASS |
| 3 | `ResetAiSpamScreenTest` D02 tests (3) | Menu item off for a chat where the peer never wrote; report + block → "Đã gửi báo cáo và chặn người này." and the composer locks; second report → "Bạn đã báo cáo người này, báo cáo đang chờ xử lý." | PASS |
| 4 | Mutation check: menu item never disabled, suggestion card does nothing | Tests 3 and 2 fail | PASS |
| 5 | `mvnw clean verify` with `-Dchat.config` on `chat_t9_test` (17/12/2026 19:47) | common 23, user 160, admin 51, server 48; no failures, errors or skips | PASS |
| 6 | Packaged `server.jar` (Gmail + Groq `openai/gpt-oss-120b`) driven through `AuthApi` / `ChatApi` over `TcpServerConnection` | 3 Vietnamese suggestions (3.8 s), three rewrites (≈1 s each), report + block ok, second report `CONFLICT`, unknown email `VALIDATION email`, real reset mail sent; DB: `must_change_password = t`, report `PENDING` "Gửi tin nhắn hàng loạt; Khác", one block row | PASS |
| 7 | Screenshots of S03, S04, D02 rendered from the mock | Layout fits; no reason pre-ticked; panel buttons locked with no chat open | PASS |

---

## 6. TECHNICAL NOTES

- **Nothing goes to the AI without a click.** Suggestions are asked only on "Tạo gợi ý"; each tab says what is sent (the last 10 messages, or the draft).
- **Stale AI answers.** `aiRequest` goes up on every request and on every chat change; an answer whose ticket is old is dropped, so switching chats never shows the previous chat's suggestions and never leaves the panel locked.
- **Lock rules.** The panel buttons are off while a request waits, with no chat open, or while I block the person; "Sửa câu" is also off while the draft is blank or over 2000 characters (`ChatRules.textError`).
- **Server wording.** S03, the AI panel and D02 show the server's own message for the codes the protocol words for that command (`VALIDATION email` / `UNAVAILABLE`; `UNAVAILABLE`; `CONFLICT` / `VALIDATION`); everything else goes through `ErrorText`, including `RATE_LIMITED`.
- **One reason list.** D02 builds its check boxes from `SpamDto.Reason`, the enum the server validates, so labels and names cannot drift.
- **S03 cannot be left while the mail is on its way**, so a late answer never replaces another screen (same idea as S01's busy state).
- Networking: only `TcpServerConnection` (`java.net.Socket`).

### Changes from the original plan
- `NavigationTest.spamReportNeedsReason` changed (iteration 1 in plan.md). `SampleData.AI_SUGGESTIONS`, `user.css` and `ScreenshotTool` were not changed: the mock reuses the sample replies, and the existing styles were enough.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `llama-3.3-70b-versatile` is no longer offered to the Groq key (HTTP 404); the working model is `openai/gpt-oss-120b`. The model is a `config.properties` setting, so `code/config.properties` on Trang's machine must use it too.
- No special handling of `RATE_LIMITED`, no suggestion history, D02 only from the 1-1 chat (tracking.md T9 "Không làm"). The AI panel is not offered in group chats (E2EE, UC-21).
- The screenshots in `docs/frontend/screens/user/` are still the V1 images.
- T8 (find bar, delete, clear history) will edit the same `ChatController` / `ChatView.fxml`; T9's code is in its own methods and FXML block.
