# PLAN — reset-ai-spam-ui

| Field | Value |
|---|---|
| Feature name | `reset-ai-spam-ui` |
| Created | 17/12/2026 |
| Owner(s) | Trang (T9) |
| Status | `DONE` |
| Plan approved by user | YES (17/12/2026) |

The scope comes from the T9 row of `docs/tracking.md` (Làm / Không làm, Excel user rows 3, 10 and 11.8). It is the UserApp side of M7 (`reset-ai-spam-server`), on the same branch `feature/reset-ai-spam`. Trang asked to start T9 on 17/12/2026 after moving the LLM key to Groq (`llama-3.3-70b-versatile`).

---

## 1. SUMMARY

T9 connects three V1 sample screens to the M7 commands: S03 sends `RESET_PASSWORD`, the AI panel of S04 sends `LLM_SUGGEST` and `LLM_REWRITE`, and D02 sends `REPORT_SPAM`. It serves UC-04, UC-21 and UC-14 (Excel user 3, 11.8 and 10).

---

## 2. INPUT / OUTPUT

### Input
- S03: the email typed by the guest, "Gửi mật khẩu mới".
- S04 AI panel: "Gợi ý trả lời" / "Sửa câu" tabs; "Tạo gợi ý"; a click on one suggestion; one of three styles (Sửa chính tả = `SPELLING`, Lịch sự hơn = `POLITE`, Ngắn gọn hơn = `SHORTER`) + "Sửa câu"; "Dùng bản này". The zap buttons in the header and the composer and the panel's "×" show or hide the panel.
- D02: one or more reasons (the five `SpamDto.Reason` values), "Chặn luôn người này", "Gửi báo cáo".

### Output / Expected result
- S03: a bad email format is caught on the client ("Email không đúng định dạng."). `VALIDATION email` shows the server text ("Email không hợp lệ") under the field; `UNAVAILABLE` shows "Không gửi được email, thử lại sau". While waiting, the button and the back link are disabled. On success the app goes back to S01 with a note "Đã gửi mật khẩu mới tới an***@gmail.com…"; after login the D9 banner (already in `MainController`) asks for a new password.
- S04 suggest: `LLM_SUGGEST {conversationId}` → 1–3 cards; a click puts the text in the composer (not sent).
- S04 rewrite: disabled while the draft is blank or over 2000 characters; `LLM_REWRITE {conversationId, draft, style}` → card with the original draft and the new text; "Dùng bản này" replaces the composer text.
- Both AI actions: buttons locked and "Đang hỏi trợ lý AI…" while waiting; an answer for a chat that is no longer open is dropped; `UNAVAILABLE` shows the server text ("Trợ lý AI chưa phản hồi, thử lại sau."); a line in each tab says what is sent to the AI service. The panel is disabled when no chat is open or I blocked the person.
- D02: header names the person; "Gửi báo cáo" off until a reason is ticked (D37); `REPORT_SPAM {conversationId, reasons, blockUser}`; on success the dialog shows "Đã gửi báo cáo" with only "Đóng"; with "Chặn luôn" S04 reloads the friend list and locks the composer. `CONFLICT` shows "Bạn đã báo cáo người này, báo cáo đang chờ xử lý.". The "Báo cáo spam…" menu item is disabled when `canReportSpam` is false (UC-14).

---

## 3. SCOPE

### In scope
- `AuthApi.resetPassword`, `ChatApi.rewrite` / `suggest` / `reportSpam` and the matching handlers in `MockAuth` / `MockChat`, so the mock mode and the screen tests work.
- S03, the S04 AI panel (incl. show/hide), D02 and the "Báo cáo spam…" menu state.
- Screen tests on the mock for the three flows; a manual run against the real `server.jar` (Gmail + Groq).

### Out of scope
- Special handling of `RATE_LIMITED` (the shared `ErrorText` text is used), keeping a history of suggestions, D02 anywhere other than the 1-1 chat menu (tracking.md T9 "Không làm").
- The AI panel in group chats (groups are end-to-end encrypted, UC-21), the find bar and the header search toggle (T8).
- Any server change (M7 is done).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | After a successful reset S03 goes back to S01 with a note instead of keeping the V1 note on S03 (tracking.md T9: "xong về S01"). The `sentNote` box in `ForgotPasswordView.fxml` is removed. | CONFIRMED |
| 2 | ASSUMPTION | "Chặn luôn người này" starts unticked (protocol default `blockUser: false`); V1 had it ticked only for the screenshot. The sample first reason is unticked too. | UNCONFIRMED |
| 3 | ASSUMPTION | Suggestions are asked for only when the user clicks "Tạo gợi ý", never when a chat opens, so no message goes to the AI service without an action. | UNCONFIRMED |
| 4 | ASSUMPTION | D02 builds its check boxes from `SpamDto.Reason` in `common` (labels + names), so the client and the server use one list. | CONFIRMED |

---

## 5. APPROACH

### Step 1: API + mock
- **Action:** add `AuthApi.resetPassword(email)` (`ResetRequest`, `ResetResult`), `ChatApi.suggest`, `ChatApi.rewrite`, `ChatApi.reportSpam` with request/answer records; `AuthRules.maskEmail`. Register `RESET_PASSWORD` in `MockAuth` (known email → ok, else `VALIDATION email`), `LLM_SUGGEST` / `LLM_REWRITE` / `REPORT_SPAM` in `MockChat` (canned texts; spam: peer must have written, one PENDING per person, optional block through `MockFriends`).
- **Verify:** `mvnw -pl src/user test` compiles; new screen tests below call these through the mock.

### Step 2: S03
- **Action:** `ForgotPasswordController.onSend` with client email check, busy state, error by `error.field` / code, success → `Navigator.showLogin(null, note)`.
- **Verify:** screen test: wrong format, unknown email, success lands on S01 with the note.

### Step 3: S04 AI panel
- **Action:** in `ChatView.fxml` give the panel, tabs, style buttons, status label and buttons `fx:id`s; in `ChatController` add suggest/rewrite handlers, busy lock, stale-answer check, show/hide, disable rules; remove the `SampleData.AI_SUGGESTIONS` sample.
- **Verify:** screen test: suggestions fill the composer without sending; rewrite disabled for a blank draft, "Dùng bản này" replaces the draft; an `UNAVAILABLE` answer shows its text; the panel hides and shows.

### Step 4: D02 + menu
- **Action:** `ReportSpamController.setup(conversation, onDone)`, check boxes from `SpamDto.Reason`, success/failure states; `Navigator.openDialog(Parent, title)`; `ChatController` disables the menu item by `canReportSpam` and reloads after a block.
- **Verify:** screen test: menu disabled for a chat where the peer never wrote; report + block locks the composer; a second report shows the CONFLICT text.

### Step 5: Real server
- **Action:** run `server.jar` (PostgreSQL `chatdb`, Gmail SMTP, Groq) and `user.jar`, go through S03, suggest, rewrite, D02.
- **Verify:** mail arrives and login shows D9; real suggestions / rewrite from Groq; a `spam_reports` PENDING row exists.

### Alternatives considered
- Keeping the "sent" note on S03 (UC-04 step 5): rejected, tracking.md decided to go back to S01 where the note and the D9 banner already exist.
- Closing D02 and showing "Đã gửi báo cáo" in the S04 error line: rejected, that line is styled as an error; the dialog's own success state is clearer.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/AuthApi.java` | `resetPassword`, `ResetRequest`, `ResetResult` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/AuthRules.java` | `maskEmail` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | `suggest`, `rewrite`, `reportSpam` + records |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockAuth.java` | `RESET_PASSWORD` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockChat.java` | `LLM_SUGGEST`, `LLM_REWRITE`, `REPORT_SPAM` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | Block helper for `REPORT_SPAM` if not already reachable |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `openDialog(Parent, String)` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ForgotPasswordController.java` | S03 logic |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ForgotPasswordView.fxml` | Empty field, wired button, no `sentNote` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | AI panel, D02 opening, menu state |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ChatView.fxml` | AI panel ids, styles, status, toggles |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ReportSpamController.java` | D02 logic |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ReportSpamDialog.fxml` | Dynamic header/reasons, success box |
| MODIFY | `src/user/src/main/java/com/chatapp/user/sample/SampleData.java` | Remove `AI_SUGGESTIONS` once unused |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/user.css` | Only if the new cards need a style |
| CREATE | `src/user/src/test/java/com/chatapp/user/ResetAiSpamScreenTest.java` | Mock screen tests for S03, AI panel, D02 |
| MODIFY | `src/user/src/test/java/com/chatapp/user/ScreenshotTool.java` | Only if D02/S03 no longer load without setup |
| MODIFY | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | D02 starts with no reason ticked (iteration 1) |
| CREATE | `docs/frontend/ai/reset-ai-spam-ui/reset-ai-spam-ui.md` | Feature description (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and tracker row (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- None new (JavaFX 21, Jackson through `common`, JUnit 5).

### Depends on other features
- `reset-ai-spam-server` (M7) — the four commands and `SpamDto.Reason`.
- `chat-1-1-ui` — `ChatController`, `canReportSpam`, `afterFriendChange`.
- `auth-ui` — `Navigator.showLogin` note and the D9 banner.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (through `TcpServerConnection`).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| T8 will also edit `ChatController` / `ChatView.fxml` (find bar, delete) | MEDIUM | Keep T9 changes in their own methods and FXML block; T8 is Trang's too |
| An AI answer arrives after the user switched chats | MEDIUM | Check `isOpen(id)` before showing |
| The reset answer arrives after the user left S03 | LOW | Back link disabled while waiting |
| Groq free tier rate limits during the demo | LOW | Server answers `UNAVAILABLE`; the panel shows the text and can be retried |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | S03 rejects a bad format and an unknown email, and goes to S01 with the note on success | `ResetAiSpamScreenTest` | PASS |
| 2 | Suggestions fill the composer without sending | `ResetAiSpamScreenTest` | PASS |
| 3 | Rewrite is disabled for a blank draft; "Dùng bản này" replaces the draft | `ResetAiSpamScreenTest` | PASS |
| 4 | An `UNAVAILABLE` AI answer shows its text and unlocks the buttons | `ResetAiSpamScreenTest` | PASS |
| 5 | D02 menu item disabled without a message from the peer; report + block locks the composer; a second report shows the CONFLICT text | `ResetAiSpamScreenTest` | PASS |
| 6 | Existing tests still pass | `mvnw clean verify` (with `-Dchat.config`) | PASS (common 23, user 160, admin 51, server 48) |
| 7 | Real server: mail + D9, Groq suggestions and rewrite, PENDING report row | `server.jar` driven through `AuthApi` / `ChatApi` over `TcpServerConnection` (not by clicking the window) | PASS (with `llm.model=openai/gpt-oss-120b`, see iteration 1) |

---

## 10. ITERATION LOG

## [ITERATION 1 - 17/12]
**Reason for change:** (a) `NavigationTest.spamReportNeedsReason` relied on the V1 sample reason being pre-ticked; (b) the real Groq run answered HTTP 404 because `llama-3.3-70b-versatile` is no longer offered to the key; (c) the planned "manual run of `user.jar`" cannot be clicked from the AI session.
**Old approach:** (a) leave `NavigationTest` alone; (b) Groq with `llama-3.3-70b-versatile`; (c) click through the real window.
**New approach:** (a) the test now checks "off with no reason, on after ticking one"; (b) `llm.model=openai/gpt-oss-120b` in the local, git-ignored `config.properties` (key and URL unchanged, no code change); (c) a throwaway program in the session's scratch folder calls `AuthApi` / `ChatApi` over `TcpServerConnection` against the packaged `server.jar`, plus mock screenshots of S03, S04, D02 for the layout.
**Impact:** `NavigationTest.java` added to section 6. `SampleData.java`, `user.css` and `ScreenshotTool.java` were not changed. Criterion 7 is verified through the API classes; clicking the real window stays a manual step for Trang.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 17/12/2026 |
| Commit message to use | `feat(reset-ai-spam-ui): connect S03, the S04 AI panel and D02 to M7` |
| Notes | All criteria PASS. Real run on `chat_t9_test`: Groq `openai/gpt-oss-120b` suggestions in 3.8 s, rewrites ≈1 s, Gmail reset mail sent, PENDING report + block written. Not done (tracking.md): `RATE_LIMITED` handling, suggestion history, D02 outside the 1-1 chat. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [reset-ai-spam-ui.md](./reset-ai-spam-ui.md)*
