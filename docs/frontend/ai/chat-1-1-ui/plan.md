# PLAN — chat-1-1-ui

| Field | Value |
|---|---|
| Feature name | `chat-1-1-ui` |
| Created | 30/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` (iteration 2, real server, 12/12) |
| Plan approved by user | YES (30/11/2026); iteration 2 YES (12/12/2026) |

---

## 1. SUMMARY

Makes S04 Trò chuyện 1-1 work for real, round 1 of the roadmap (29/11): the conversation list with unread counts, opening a chat (from the list, S06, S07 or the online strip), the last 50 messages with "scroll up for 50 older", sending a message, marking it read, and receiving `MESSAGE_NEW`. It also finishes what `friend-ui` left for the chat window: block / unfriend from the chat menu, the locked input after blocking, and the "cannot send" message for a blocked person. Screens talk only to a thin `ChatApi`, which runs on the mock until Minh's `chat-1-1-server` and the real TCP connection exist. Serves UC-15, UC-16, UC-12 (inside the chat), UC-13 (online strip), BR-06, BR-07, BR-15.

---

## 2. INPUT / OUTPUT

### Input
- Open S04 from the rail (or after login); click a row of the conversation list; click "Nhắn tin" in S06 / S07; click an avatar in the online strip.
- Type in the composer: Enter = send, Shift+Enter = new line; click Gửi.
- Scroll the message area to the top.
- "⋯" menu: Hủy kết bạn, Chặn người này…; the "Bỏ chặn" link under a locked composer; "Thử lại" under a failed message.
- Server push `MESSAGE_NEW {message}`; `FRIEND_STATUS {userId, online}` (online dots).

### Output / Expected result
- Conversation list (`GET_CONVERSATIONS`): newest first; name, preview, time (today `HH:mm`, yesterday "Hôm qua", older `dd/MM`), red unread badge; tag "Người lạ" for a person who is not my friend, "Đã chặn" for someone I blocked; green/grey dot only for friends (BR-07: strangers can be in the list). Empty → "Chưa có cuộc trò chuyện nào".
- Opening a chat (`OPEN_CONVERSATION {peerUserId}`, then `LOAD_HISTORY`): header shows initials, full name, username and "· Đang online / · Offline" (friends only); the 50 newest messages, oldest at the top, with day separators ("Hôm nay · dd/MM/yyyy", "Hôm qua · dd/MM/yyyy", else `dd/MM/yyyy`) and `HH:mm` under each bubble (BR-15); scrolled to the bottom. From the rail with no chosen person → the newest conversation.
- When older messages exist, a line "Cuộn lên để tải thêm tin cũ hơn" at the top; scrolling to the top loads 50 older ones (`LOAD_HISTORY {beforeMessageId}`) above, without jumping away from the message being read (UC-16).
- After the messages are shown, `MARK_READ {conversationId, messageId of the newest}`; that row's badge goes to 0.
- Send (`SEND_MESSAGE` PRIVATE): Gửi disabled while the text is blank; over 2000 characters → Gửi disabled + red line "Tin nhắn tối đa 2000 ký tự" (UC-15 2a). On success the message appears at the bottom, the composer empties, the conversation jumps to the top of the list.
- `BLOCKED` answer (the other person blocked me) → red line "Không thể gửi tin nhắn tới người này", text kept in the composer (UC-15 3a, UC-12).
- Any other failure (lost connection, ...) → the message stays at the bottom with "Gửi lỗi — Thử lại"; Thử lại sends it again (UC-15 3b).
- I blocked the person (`blockedByMe`) → composer replaced by "Bạn đã chặn người này. Bỏ chặn"; Bỏ chặn → `UNBLOCK_USER`, composer comes back (UC-12).
- Chặn người này… → D05 → `BLOCK_USER` → composer locks as above. Hủy kết bạn → confirm → `FRIEND_REMOVE` → the dot disappears and the row gets "Người lạ"; the menu item is disabled when the person is not my friend; "Chặn" disabled when already blocked.
- `MESSAGE_NEW` for the open chat → bubble appended (ignored if that `messageId` is already shown), marked read; for any chat → the list reloads (that chat jumps up with its unread badge) (UC-15 step 4).
- Online strip: my online friends from `GET_FRIENDS` (at most 5 avatars), label "BẠN BÈ ĐANG ONLINE · N"; `FRIEND_STATUS` updates it and the dots.
- Leaving S04 removes its push listeners (`offPush`), like S06.

---

## 3. SCOPE

### In scope
- `user/api/ChatApi`: `conversations()`, `open(peerUserId)`, `history(conversationId, beforeMessageId)`, `send(conversationId, text)`, `markRead(conversationId, messageId)`, with records named after Minh's draft `protocol.md` (see assumption 1).
- `user/api/ChatRules`: text check (blank / > 2000), day separator label, list time label, message time (pure Java, unit-tested).
- `user/net/MockChat`: mock answers for the 5 chat commands from the `SampleData` conversations, using the same people / ids / block state as `MockFriends`; a mock-only command `MOCK_RECEIVE` that stores a message "from the other person" and pushes `MESSAGE_NEW` (tests use it to play the other user).
- `MockFriends`: keep its state in fields and give `MockChat` read access (people by id, who I blocked, who blocked me, my id). Behaviour unchanged.
- `ChatController` + `ChatView.fxml`: everything in section 2. Select mode ("Chọn tin nhắn để xóa") shows the real messages instead of `SampleData.CHAT`; Xóa lịch sử dialog shows the real name.
- Open a given person's chat: `Navigator.showChat(peerUserId)` / `MainController.showChat(peerUserId)`; S06 and S07 "Nhắn tin" use it.
- Tests: `ChatRulesTest`, `ChatApiTest` (API + mock), `ChatScreenTest` (real S04 on fresh mock data per test); `NavigationTest` chat tests wait for the chat to load.

### Out of scope
- Round 2 (roadmap 01/12, protocol round 2): S04b delete selected (`HIDE_MESSAGES`), D03 clear history (`CLEAR_HISTORY`), find in chat / S08 (`SEARCH_MESSAGES`, `LOAD_AROUND`). Their buttons keep today's V1 behaviour (dialogs close without action; the find bar keeps its sample text).
- AI panel (02/12), report spam D02 (02/12), group chat S05 (05/12): unchanged.
- "Đã gửi" / "Đã nhận" labels (UC-15 step 5): the protocol draft has no delivered state → only the time is shown; raise with Minh.
- Offline delivery on login (U11b) and real-time between two apps: server side; needs Minh's server and `TcpServerConnection`.
- `TcpServerConnection` (real socket): waits for Minh's envelope classes in `common/protocol` (user's choice: wait, do not write Minh's files).
- Red "3" on the friends rail icon (`MainView.fxml`): it counts friend requests, not chat → only a NOTE in the log, unless the user wants it here.
- Aligning `FriendApi` with the protocol draft (see assumption 1): separate small fix later.
- Paging the conversation list beyond the first 50 conversations.

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | QUESTION | Minh pushed a draft `docs/backend/protocol.md` on `origin/feature/create-protocol` (27/11, not merged, no Java classes yet). It defines all 5 chat commands and `MESSAGE_NEW`. Plan: name `ChatApi` records and fields exactly as that draft (`conversationId`, `peer {userId, username, fullName}`, `privatePreviewText`, `unreadCount`, `canSend`, `blockedByMe`, `messageId`, `sender`, `sentAt`, `text`, `nextBeforeMessageId`, lists wrapped in `{items, page, pageSize, totalItems}`), so less changes when the classes arrive. Note: the draft already covers cancelling a friend request (`FRIEND_REQUEST_RESPOND {requestId, action: ACCEPT/REJECT/CANCEL}`), so `FRIEND_REQUEST_CANCEL` is not needed; `FriendApi` differs from the draft but is not changed here. **Answer (30/11):** the draft still has errors (14 review points posted on PR #10), so build everything on the mock now and align with the official protocol later; the draft names are kept for the chat records since they cost nothing. | RESOLVED |
| 2 | QUESTION | `GET_CONVERSATIONS` also returns groups. Plan: the mock returns the 2 sample groups too; a group row shows the lock icon and "N thành viên" as preview (the draft has no text preview for encrypted groups); clicking it opens the sample S05 as today. Alternative: show only 1-1 chats until the group feature. **Answer (30/11):** recommended option. | RESOLVED |
| 3 | QUESTION | Red "3" on the friends rail icon: plan leaves it (NOTE only) because it is about friend requests. Alternative: show the real request count here (`GET_FRIEND_REQUESTS` + `FRIEND_REQUEST_NEW` in `MainController`). **Answer (30/11):** recommended option, NOTE only. | RESOLVED |
| 4 | ASSUMPTION | Blocked by the other person: the draft gives `canSend=false`, but UC-12 says the blocked person is not told in advance. So the composer stays open and the error appears only after Gửi. Only `blockedByMe` locks the composer. | CONFIRMED |
| 5 | ASSUMPTION | Online dots, "Người lạ" tag and the header status come from `GET_FRIENDS` (the conversation item has no online / friend flag); people who are not friends get no dot, as in V1. | CONFIRMED |
| 6 | ASSUMPTION | Mock data = the V1 sample conversations of `an_nguyen` (Trần Thị Bích, Đồ án Java, Lê Cẩm Ly, Phạm Quốc Dũng, Nguyễn Thị Hoa, Kevin Trần, CLB Guitar K22) with times relative to "now", plus a chat with Nguyễn Văn Hùng (who blocked me) to show the "cannot send" case. Trần Thị Bích gets 60 messages (the 8 V1 lines + 52 older filler lines) so paging can be seen. Opening a person with no chat yet creates an empty one (`created: true`). | CONFIRMED |
| 7 | ASSUMPTION | S04 listens to `MESSAGE_NEW` only while on screen; when the user comes back the list is reloaded from the server anyway. No unread badge on the chats rail icon (none in the V1 design). | CONFIRMED |
| 8 | ASSUMPTION | Messages and list rows are drawn with the existing `ChatViews.messageLine` / `conversationCell` by converting the API records to the V1 view records (`SampleData.Message`, `SampleData.Conversation`), so the look stays identical and `ChatViews` needs no change. Those records move out of `sample/` when `SampleData` is removed. | CONFIRMED |
| 9 | ASSUMPTION | Branch `feature/chat-1-1-ui` is created from `feature/friend-ui` (not merged yet), like the earlier stacked branches. | CONFIRMED |

All rows of type QUESTION MUST have Status `RESOLVED` before coding starts.

---

## 5. APPROACH

### Step 1: Rules, API, mock
- **Action:** `ChatRules.textError(text)` (blank → "", > 2000 → "Tin nhắn tối đa 2000 ký tự", else `null`), `dayLabel(sentAt, today)`, `listTime(sentAt, today)`, `time(sentAt)` with `ZoneId.systemDefault()`. `ChatApi` sends `GET_CONVERSATIONS {page:1, pageSize:50}`, `OPEN_CONVERSATION {peerUserId}`, `LOAD_HISTORY {conversationId, beforeMessageId?, limit:50}`, `SEND_MESSAGE {conversationId, conversationType:"PRIVATE", text}`, `MARK_READ {conversationId, messageId}`. `MockFriends` state hoisted to fields, `install` returns the instance. `MockChat.install(mock, friends)` keeps conversations and messages in memory: history newest first, 50 per page; send refuses blank / > 2000 (`VALIDATION`) and blocked pairs either way (`BLOCKED`, BR-06); `canSend` / `blockedByMe` follow the live block state; `MOCK_RECEIVE {peerUserId, text}` stores + pushes `MESSAGE_NEW`. `AppSession` installs it.
- **Verify:** `ChatRulesTest` (blank, 2000 vs 2001 chars, "Hôm nay" / "Hôm qua" / date, list time) and `ChatApiTest` (list sorted newest first with unread counts; open existing and new person; history 50 + 10 with `nextBeforeMessageId` then `null`; send stores and moves the chat to the top; send to Kevin (I blocked) and Hùng (blocked me) → `BLOCKED`; after `UNBLOCK_USER` Kevin → send works; mark read → unread 0; `MOCK_RECEIVE` → `MESSAGE_NEW` push + unread +1) pass.

### Step 2: Open a chosen chat
- **Action:** `MainController.showChat(peerUserId)` loads ChatView with its loader and calls `ChatController.openPeer(peerUserId)`; `Navigator.showChat(peerUserId)` like `showMain`. S06 / S07 "Nhắn tin" → `Navigator.showChat(userId)`.
- **Verify:** `ChatScreenTest`: "Nhắn tin" on Võ Minh in S06 shows his header and an empty chat; on Nguyễn Thị Hoa in S07 shows her existing chat.

### Step 3: S04 list, history, send, read, push
- **Action:** `ChatController.initialize` loads friends + conversations, fills the strip and the list, opens the newest chat (or the requested peer). Opening = `ChatApi.open` → header + menu state + composer state → `history` → messages with day separators → scroll to bottom → `markRead`. Scroll listener at `vvalue == 0` loads older messages and restores the position after layout. Composer key filter (Enter / Shift+Enter), text listener for the Gửi button and the 2000 warning. Send flow as in section 2 (failed bubble with Thử lại). Listeners `MESSAGE_NEW`, `FRIEND_STATUS`, removed with `offPush` when the view leaves the scene. `ChatView.fxml`: `fx:id`s for header, strip label, scroll pane, composer, Gửi, warning line, locked bar; remove `defaultButton` (Enter in other fields must not send).
- **Verify:** `ChatScreenTest`: list shows 8 rows newest first with badges and tags; Bích's chat shows 50 messages + "Cuộn lên…", scroll to top → 60; Lê Cẩm Ly's badge 2 → 0 after opening; typing "Xin chào" + Enter sends it (bubble at bottom, composer empty, Bích first in list); blank → Gửi disabled; 2001 characters → warning + disabled; `MOCK_RECEIVE` from Bích while open → bubble appears once, no badge; from Ly while Bích is open → Ly jumps to top with badge 3; Hùng → "Không thể gửi tin nhắn tới người này"; failed send (test replaces the handler with one throwing `UNAVAILABLE`) → "Gửi lỗi — Thử lại", Thử lại after restoring → sent; leaving S04 three times leaves one `MESSAGE_NEW` listener.

### Step 4: Block / unfriend inside the chat
- **Action:** menu "Chặn người này…" → `ChatViews.confirmBlock(name, action)` → `FriendApi.block` → reopen the conversation (composer locks); "Bỏ chặn" link → `FriendApi.unblock` → reopen; "Hủy kết bạn" → `confirmUnfriend(name, action)` → `FriendApi.unfriend` → reload friends (dot and tag update). Disable menu items that do not apply.
- **Verify:** `ChatScreenTest`: Kevin's chat shows the locked bar; Bỏ chặn → composer back and a message can be sent; block Bích through D05 → locked bar; unfriend Phạm Quốc Dũng → his row gets "Người lạ", "Hủy kết bạn" disabled.

### Step 5: Whole build and a look at the screen
- **Action:** fix `NavigationTest` chat tests to wait for the chat; `./mvnw -q -o verify`; temporary probe that saves screenshots of S04 (Bích, Kevin locked, Hùng error, after scroll-up), viewed then deleted, not committed.
- **Verify:** build exits 0 with all old tests; screenshots match section 2.

### Alternatives considered
- "Tải thêm tin cũ hơn" button instead of scroll-to-top: simpler, but UC-16 and the roadmap say scroll; kept scroll, with the V1 hint line.
- Patch the conversation list by hand on push instead of reloading it: rejected (same reason as S06: one call, nothing to get wrong).
- Let tests push `MESSAGE_NEW` directly without `MOCK_RECEIVE`: the list reload would not see the new message or unread count, so the test would not prove the jump-to-top behaviour.
- Give `MockChat` its own copy of people / ids instead of reading `MockFriends`: ids would not match the "Nhắn tin" button in S06/S07 and blocking in S06 would not affect chat.
- New message/cell builders for API records instead of converting to the V1 records: more code, same look.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| CREATE | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | 5 chat commands + records (stand-ins for Minh's `ChatDto`) |
| CREATE | `src/user/src/main/java/com/chatapp/user/api/ChatRules.java` | Text check, day / list / message time labels |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/MockChat.java` | Mock chat commands + `MOCK_RECEIVE` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | State in fields, `install` returns the instance, read access for `MockChat` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Install `MockChat` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showChat(peerUserId)` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `showChat(peerUserId)` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | Real S04 |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ChatView.fxml` | `fx:id`s, warning line, locked bar, no `defaultButton`, header without sample text |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | "Nhắn tin" → `Navigator.showChat` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | "Nhắn tin" → `Navigator.showChat` |
| CREATE | `src/user/src/test/java/com/chatapp/user/api/ChatRulesTest.java` | Rule tests |
| CREATE | `src/user/src/test/java/com/chatapp/user/ChatApiTest.java` | API + mock tests |
| CREATE | `src/user/src/test/java/com/chatapp/user/ChatScreenTest.java` | S04 screen tests, fresh mock data per test |
| MODIFY | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Chat tests wait for the chat to load |
| MODIFY | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | Placeholder screen `ProfileView` instead of `ChatView` (iteration 1) |
| CREATE | `docs/frontend/ai/chat-1-1-ui/chat-1-1-ui.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- JavaFX 21.0.6, Ikonli (already used), JDK 21 (`java.time`), JUnit 5.11.4. No new library.

### Depends on other features
- `socket-client` — `ServerConnection` (`send`, `onPush`, `offPush`), `MockServerConnection`.
- `auth-ui` — `AppSession`, `ErrorText`, login on the mock.
- `friend-ui` — `FriendApi` (friends, block, unblock, unfriend), `MockFriends`, `ChatViews.confirmBlock/confirmUnfriend` with an action.
- `chat-1-1-server` (Minh) + `common/protocol` classes — the real commands and pushes; NOT needed to finish on the mock. When they land: rename records in `ChatApi` / `MockChat` if needed, then run K1–K3 with two UserApps.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (it opens no socket itself; everything goes through `ServerConnection`).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Minh's final names differ from his draft | MEDIUM | Only `ChatApi` and `MockChat` change; screens use the records through `ChatApi` |
| Keeping the scroll position after loading older messages is fiddly in JavaFX | MEDIUM | Restore `vvalue` from the content height before/after, after a layout pass; covered by a screen test that checks the old top message is still visible |
| A push arrives twice or after the chat changed | MEDIUM | Append only when `conversationId` matches the open chat and the `messageId` is not shown yet (protocol: "FE bỏ trùng theo messageId") |
| Push listeners pile up on each visit | MEDIUM | `offPush` when the view leaves the scene + leak test (as in S06) |
| Old `NavigationTest` chat tests check sample text before the chat has loaded | MEDIUM | Wait for the chat header before opening menus |
| `MockFriends` refactor breaks friend screens | LOW | Behaviour unchanged; `FriendApiTest` and `FriendScreensTest` re-run |
| Real-time and offline delivery cannot be proven without the server | HIGH (for the demo) | Proven on the mock with `MOCK_RECEIVE`; real check at Checkpoint 1 with Minh (K1–K3) |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Text check and time labels are right | `ChatRulesTest` passes | PASS (4/4) |
| 2 | API + mock follow UC-15, UC-16, BR-06 (list, open, paging, send, blocked both ways, mark read, incoming push) | `ChatApiTest` passes | PASS (8/8) |
| 3 | S04 behaves as in section 2 on the mock (list, open from S06/S07, history + scroll-up, send / blank / 2000, read, push, blocked cases, failed send + retry, block / unblock / unfriend from the menu, one listener after leaving) | `ChatScreenTest` passes; leak test fails when `offPush` is disabled | PASS (16/16; with `offPush` commented out the leak test fails "expected 1 but was 4"; scroll position checked in criterion 6, iteration 1) |
| 4 | Friend screens still work after the `MockFriends` change | `FriendApiTest`, `FriendScreensTest` pass | PASS (8/8, 8/8) |
| 5 | Whole project builds, all old tests pass | `./mvnw -q -o verify` exits 0 | PASS |
| 6 | The screen looks right | Temporary probe screenshots (deleted, not committed), including the scroll position after loading older messages | PASS |
| 7 | Two real UserApps chat in real time | K1–K3 with Minh's server | NOT RUN — needs Minh's server + `TcpServerConnection`; outside this feature |

---

## 10. ITERATION LOG

## [ITERATION 1 - 30/11]
**Reason for change:** found while running the whole build and the screen tests.
1. `AuthApiTest` used `ChatView` as a placeholder screen before any session is open. S04 now talks to the server as soon as it loads, so that placeholder fails with "AppSession is not open".
2. The screen tests run in a window that is never shown, where a `ScrollPane` has no size, so "the old top message stays in view after loading older ones" cannot be measured there.

**Old approach:** `AuthApiTest` untouched; criterion 3 included the scroll position check in `ChatScreenTest`.
**New approach:** `AuthApiTest` uses `ProfileView` (no server call) as its placeholder; the test only needs a screen that is not S01. The scroll position after loading older messages is checked on the probe screenshots (criterion 6); `ChatScreenTest` checks that scrolling to the top loads the 10 older messages. Mock detail: Trần Thị Bích has the 6 V1 messages + 54 older ones (60 in total).
**Impact:** section 6 gets `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` (MODIFY, placeholder view); criterion 3 and 6 wording; no new library.

## [ITERATION 2 - 12/12]
**Reason for change:** Minh's `chat-1-1-server` (PR #24) runs, and `socket-client` iteration 1 gives UserApp a real TCP connection, so S04 must work against the real server (check K3). `docs/backend/protocol.md` and `ChatDto` on `feature/chat-1-1-server` differ from this branch:
- a PRIVATE `Conversation` has `peerIsFriend` and `peerOnline` (`null` when not a friend) and no `canSend`, `groupName`, `memberCount`; the server returns no GROUP conversation yet (M8 is not built);
- `History` has `nextAfterMessageId`; `LOAD_HISTORY` takes `afterMessageId` (no mark or `beforeMessageId` → `messageId` descending, `afterMessageId` → ascending; both marks → `VALIDATION`);
- "Khi mất phản hồi": after a lost connection or a time-out the client keeps the message as unconfirmed, never re-sends it by itself, reads the missed messages with `LOAD_HISTORY` first, and shows "Thử lại" only when it knows the message was not saved;
- `GET_CONVERSATIONS` is paged (pageSize ≤ 50); more than 50 conversations need the next pages.
**Old approach:** `Conversation` with `canSend`, `groupName`, `memberCount`; the mock listed two sample groups; `History(items, nextBeforeMessageId, unreadCount)`; only page 1 of conversations; any failed send got "Gửi lỗi — Thử lại"; `SEND_MESSAGE` had no time limit.
**New approach:**
1. `ChatApi`: `Conversation(conversationId, conversationType, peer, createdAt, lastMessageId, lastMessageAt, privatePreviewText, unreadCount, peerIsFriend, peerOnline, blockedByMe, canReportSpam)` as in `ChatDto` (client copy; PR #24 is not merged into `main`, so `ChatDto` is not copied). `History(+nextAfterMessageId)`; `HistoryRequest(conversationId, beforeMessageId, afterMessageId, limit)`; `history(id, before)` stays for "newest" and "older", new `historyAfter(id, after)`. `conversations()` loads every page. `send` fails with a `TimeoutException` after `SEND_TIMEOUT_SECONDS` (10 s) without an answer.
2. `ChatController`: GROUP rows are left out of the 1-1 list (none come from the server yet; the group feature will show them), so the group branches of the list row and the click handler go. A failed send is split: a server answer (`ServerException`, e.g. `VALIDATION`) means not saved → "Gửi lỗi — Thử lại" as before; no answer (time-out, lost connection) → the line "Chưa xác nhận — kiểm tra tin ở trên trước khi gửi lại" with no Thử lại, and the screen reads the missed messages with `LOAD_HISTORY afterMessageId` = newest shown id, following `nextAfterMessageId` until it is `null`, then marks read. If that reading shows the message was saved, the user sees it there.
3. Reconnect: in this app a dropped connection ends the session (`AppSession.endSession` → S01) and the chat screen built after the next login reads the newest page, so missed messages and unread counts come from the server. The `afterMessageId` catch-up of step 2 is the one used while the screen stays open (assumption, raised with the user in the report).
4. `MockChat`: no sample groups; answers in the new shapes (`peerIsFriend`, `peerOnline`, `nextAfterMessageId`, `afterMessageId` ascending, both marks → `VALIDATION`, paged `GET_CONVERSATIONS`); errors with a Vietnamese message.
5. Tests: `ChatApiTest` and `ChatScreenTest` follow; new cases: `afterMessageId` ascending with `nextAfterMessageId`, both marks refused, every conversation page loaded, a send without answer shows the unconfirmed line (no Thử lại) and the catch-up brings the saved message.
**Impact:** files: `ChatApi.java`, `MockChat.java`, `ChatController.java`, `ChatApiTest.java`, `ChatScreenTest.java`, this plan, `chat-1-1-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). Merged down to `auth-ui-2` afterwards.

| # | Criterion (iteration 2) | How to verify | Result |
|---|---|---|---|
| 8 | Mock + API in the new shapes; unconfirmed send without Thử lại and catch-up by `afterMessageId`; whole build green | `./mvnw -q -o -B verify` exits 0 (`ChatApiTest`, `ChatScreenTest`) | PASS (152 tests) |
| 9 | K3 on the real server with `demo_an` (real S04) and `demo_binh` (second connection): messages both ways in real time; `demo_an` offline while `demo_binh` sends, then logs in and sees the messages with the right unread count; opening the chat (`MARK_READ`) brings the badge to 0; after a block, sending gets `BLOCKED` ("Không thể gửi tin nhắn tới người này") | Real screens driven by a temporary driver, `chat.mock=false`, `feature/chat-1-1-server` | PASS (10/10 checks, run twice) |

## [ITERATION 3 - 14/12]
**Reason for change:** Minh's PR #20 review:
1. (must fix, reproduced with JavaFX + mock) the answer to a message clears the composer even if the user typed the next message while it was on its way: `sending` turns Gửi off but not typing, and `send()` clears whenever the text came from the composer;
2. (risk, not reproduced on TCP) `loadLatest()` empties `messages` before adding the page; if the server reads page H, pushes M, then answers H without M, the H callback removes M from the screen although `MARK_READ` may have been sent for it.
**Old approach:** the answer clears the composer whenever the text came from it; the newest page replaces everything shown. On the mock, a push made inside a handler reached the listeners only after that handler's answer, so case 2 could not be tested.
**New approach:**
1. `ChatController`: `draftVersion` goes up on every composer change; `send()` keeps the version it started from and the answer clears the composer only if it is unchanged (still in the same chat, as before). No string compare, so typing the same text again also stays. `BLOCKED` keeps the text as before.
2. `ChatController.loadLatest()`: keeps what is in `messages` when the page arrives (only messages of this opening: `show()` empties it), puts the page in, then adds back by `messageId` what the page lacks (`addMissing`, shared with `catchUp()`).
3. `MockServerConnection.push()`: called from the mock's own thread (inside a handler) it delivers at once, before the handler's answer, the order the server writes to the socket; from elsewhere it is queued as before.
4. Before this, `feature/friend-ui` (`d987758`, PR #19 review fix, with the PR #18 fix and PRs #15/#16) was merged in without conflict. Its `SessionRaceTest.quickLoginAfterLogoutUsesANewSocket` expected `LOGOUT` as the next request after login, but on this branch the main window is S04, which asks for friends and conversations first; the test now skips those (`readSkipping`).
**Impact:** files: `ChatController.java`, `MockServerConnection.java`, `ChatScreenTest.java` (3 tests), `MockServerConnectionTest.java` (1 test), `SessionRaceTest.java`, this plan, `chat-1-1-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). Merge down to `auth-ui-2` afterwards.

| # | Criterion (iteration 3) | How to verify | Result |
|---|---|---|---|
| 10 | Text typed while a message is on its way stays; without typing the composer empties as before | `ChatScreenTest.anAnswerKeepsWhatWasTypedWhileTheMessageWasOnItsWay`: answer to `first` held, `second` typed, answer released → `first` once, composer `second`; sending `second` empties it | PASS (fails on the old code: composer empty) |
| 11 | A message pushed before the newest page shows exactly once, whether the page has it or not | `ChatScreenTest.aMessagePushedBeforeTheLatestPageStaysWhenThePageMissesIt`, `…ShowsOnceWhenThePageHasIt` | PASS (the first fails on the old code: M gone) |
| 12 | Mock order and whole build after the merge | `MockServerConnectionTest.aPushFromAHandlerArrivesBeforeItsAnswer`; `./mvnw -q -o verify` exits 0 | PASS (167 tests) |

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 30/11/2026 |
| Commit message to use | `feat(chat-1-1-ui): wire 1-1 chat screen to ChatApi on the mock server` |
| Notes | Done on the mock: list, strip, open from list / S06 / S07 / strip, history + scroll-up, send (Enter, 2000 check, blocked, failed + Thử lại), mark read, `MESSAGE_NEW`, block / unblock / unfriend in the chat. Not done: real server and K1–K3 (criterion 7), "Đã gửi / Đã nhận", round 2 features, rail badge (NOTE). Iteration 2 (12/12): protocol shapes, unconfirmed sends and `afterMessageId` catch-up; K3 passed on the real server (`feature/chat-1-1-server`); commit `feat(chat-1-1-ui): follow the real chat protocol and never re-send an unconfirmed message`. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [chat-1-1-ui.md](./chat-1-1-ui.md)*
