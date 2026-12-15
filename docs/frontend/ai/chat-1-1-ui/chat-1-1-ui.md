# FEATURE — chat-1-1-ui

| Field | Value |
|---|---|
| Feature name | `chat-1-1-ui` |
| Created | 30/11/2026 |
| Last updated | 12/12/2026 (iteration 2, real server) |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

S04 Trò chuyện 1-1 of UserApp now works on data from the server: the conversation list with unread counts, the online friends strip, opening a chat from the list / S06 / S07 / the strip, the last 50 messages with "scroll up for 50 older", sending with Enter, marking read, receiving `MESSAGE_NEW`, and blocking / unblocking / unfriending from inside the chat. Until Minh's `chat-1-1-server` and the official protocol exist, the commands are answered by `MockChat` on the mock connection.

Iteration 2 (12/12): `ChatApi` follows `protocol.md` on Minh's `feature/chat-1-1-server` and S04 runs against the real server (check K3). A message without answer is shown as unconfirmed (no Thử lại) and the screen reads the missed messages with `LOAD_HISTORY afterMessageId`. GROUP rows are left out until the group feature (the server sends none before M8).

---

## 2. PURPOSE / USE CASE

- **Actor:** User (logged in).
- **Trigger:** opening S04 from the rail or after login; clicking a conversation row, an avatar in the online strip, or "Nhắn tin" in S06 / S07; Enter or Gửi in the composer; scrolling to the top of the messages; the "⋯" menu (Hủy kết bạn, Chặn người này…); "Bỏ chặn" under a locked composer; "Thử lại" under a failed message; server pushes `MESSAGE_NEW` and `FRIEND_STATUS`.
- **Goal:** UC-15 send and receive 1-1 messages, UC-16 read the history, UC-12 block / unblock inside the chat, UC-13 see online friends; BR-06, BR-07, BR-15.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | `conversations` (every page), `open`, `history` (newest / older), `historyAfter` (newer, oldest first), `send` (10 s time limit), `markRead`; records shaped like Minh's `ChatDto` (PR #24, not on `main`): `PublicUser`, `Conversation` (with `peerIsFriend`, `peerOnline`), `ChatMessage`, `PageRequest`, `ConversationPage`, `OpenRequest`, `Opened`, `HistoryRequest` (`beforeMessageId` or `afterMessageId`), `History` (with `nextAfterMessageId`), `SendRequest`, `Sent`, `MarkRead`, `ReadState`, `MessageNew` |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/ChatRules.java` | `textError` (blank → "", over 2000 → warning), `local`, `dayLabel`, `listTime`, `time` |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockChat.java` | Mock handlers for the 5 chat commands from the V1 sample 1-1 conversations (+ Nguyễn Văn Hùng, who blocked me), in the shapes of `protocol.md` (paged list, `peerIsFriend`/`peerOnline`, `afterMessageId` oldest first, both marks refused); no sample groups since iteration 2; mock-only `MOCK_RECEIVE {peerUserId, text}` stores a message from the other person and pushes `MESSAGE_NEW` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | State moved to fields; `install` returns the instance; `user`, `idOf`, `findable`, `blockedByMe`, `blockedMe`, `friend` (iteration 2) for `MockChat`. Friend behaviour unchanged |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockChat` with the `MockFriends` state |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showChat(peerUserId)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `showChat(peerUserId)`: loads ChatView, calls `ChatController.openPeer` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | Real S04: list, strip, header, history + scroll-up, day separators, composer (Enter / Shift+Enter, 2000 check), send / failed + Thử lại / blocked message, mark read, `MESSAGE_NEW` and `FRIEND_STATUS` listeners removed when the view leaves the window, block / unblock / unfriend; select mode uses the real messages; iteration 2: PRIVATE rows only, a send without answer is unconfirmed (no Thử lại) and triggers the `afterMessageId` catch-up; iteration 3: an answer clears the composer only if nothing was typed since sending (`draftVersion`), the newest page keeps the messages that arrived while it was on its way (`addMissing`) |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Iteration 3: a push made inside a handler reaches the listeners before that handler's answer, as on the socket |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ChatView.fxml` | `fx:id`s for strip label, header, menu, scroll pane, composer, Gửi; red error line; "Bạn đã chặn người này. Bỏ chặn" bar; `defaultButton` removed; sample header text removed |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | "Nhắn tin" → `Navigator.showChat(userId)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | "Nhắn tin" → `Navigator.showChat(userId)` |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/ChatRulesTest.java` | 4 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/ChatApiTest.java` | 10 tests: API and mock against UC-15, UC-16, BR-06, BR-07; iteration 2 adds every page loaded and `afterMessageId` |
| CREATED | `src/user/src/test/java/com/chatapp/user/ChatScreenTest.java` | 20 tests on the real S04 (and S06/S07 "Nhắn tin"), fresh mock data per test; iteration 2 adds the unconfirmed send with catch-up; iteration 3 adds the draft typed while sending and a push before the newest page (page with and without it) |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | Iteration 3: a push from a handler arrives before its answer |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/SessionRaceTest.java` | Iteration 3 (after merging `friend-ui`): the slow-logout case skips the requests S04 sends by itself before `LOGOUT` |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | `enterMain()` waits for the newest chat before using the chat menu |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | Placeholder screen `ProfileView` instead of `ChatView` (S04 now needs an open session) |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection`. Names follow `docs/backend/protocol.md` and `ChatDto` on Minh's `feature/chat-1-1-server` (PR #24).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GET_CONVERSATIONS` | Client -> Server | `{page, pageSize: 50}`, page 1, 2, … until `totalItems` | `{items: [Conversation], page, pageSize, totalItems}`, newest first; PRIVATE rows `{conversationId, conversationType, peer {userId, username, fullName}, createdAt, lastMessageId, lastMessageAt, privatePreviewText, unreadCount, peerIsFriend, peerOnline (null unless friend), blockedByMe, canReportSpam}`; GROUP rows (not sent before M8) are left out |
| `OPEN_CONVERSATION` | Client -> Server | `{peerUserId}` | `{conversation, created}`; error `BLOCKED` for a new pair with a block, `NOT_FOUND` |
| `LOAD_HISTORY` | Client -> Server | `{conversationId, beforeMessageId?, afterMessageId?, limit: 50}` (at most one mark) | `{items, nextBeforeMessageId, nextAfterMessageId, unreadCount}`; no mark / `before` → newest first, `after` → oldest first; both marks → `VALIDATION` |
| `SEND_MESSAGE` | Client -> Server | `{conversationId, conversationType: "PRIVATE", text}` (1–2000 characters after strip) | `{message: {messageId, conversationId, conversationType, sender, sentAt, text}}`; errors `BLOCKED` (either side, BR-06), `VALIDATION`, `NOT_FOUND`, `FORBIDDEN` (not saved → Thử lại); no answer in 10 s or a lost connection → unconfirmed, never re-sent by itself |
| `MARK_READ` | Client -> Server | `{conversationId, messageId}` | `{lastReadMessageId, unreadCount}` |
| `MESSAGE_NEW` | Server -> Client (push) | `{message}`, read as `ChatApi.MessageNew` (`AppSession.PUSH_TYPES`) | Appended once (by `messageId`) if its chat is open and marked read; otherwise the list reloads |
| `FRIEND_STATUS` | Server -> Client (push) | `{userId, online}` | Strip, header and list dots update |
| `MOCK_RECEIVE` | Client -> mock only | `{peerUserId, text}` | Not a real command: lets tests play the other person |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Log in as `an_nguyen` / `matkhau123` (the mock chat data is the same for every account).
- Real server: Minh's server from `feature/chat-1-1-server` on a PostgreSQL 17 database loaded with `script/schema.sql` and `script/demo_data.sql`; config with `db.*`, `chat.host`, `chat.port`, `chat.mock=false`; accounts `demo_an`, `demo_binh`, `demo_chi`.

### How to run
```bash
./mvnw -q -o verify
# then run UserApp from the IDE with working directory = repo root, log in; S04 opens on Trần Thị Bích
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `ChatRulesTest` | 4/4 pass | PASS |
| 2 | `ChatApiTest` | 8/8 pass (list order and unread counts, open existing / new, pages 50 + 10, send moves the chat up, blocked both ways, new chat with a blocked person refused, mark read, incoming push) | PASS |
| 3 | `ChatScreenTest` | 16/16 pass (newest chat with 50 messages and hint line, scroll-up to 60, open marks read, Enter / Shift+Enter, blank and 2001 characters, incoming message shown once, incoming for another chat moves it up, Hùng refused only when sending, failed send + Thử lại, Kevin locked then Bỏ chặn, block through D05, unfriend, Nhắn tin from S06 and S07, `FRIEND_STATUS`, one listener after leaving 3 times) | PASS |
| 4 | Mutation check: comment out the 2 `offPush` calls in `ChatController`, run the leak test | Fails "expected 1 but was 4"; code restored | PASS |
| 5 | `FriendApiTest`, `FriendScreensTest` after the `MockFriends` change | 8/8 and 8/8 | PASS |
| 6 | `./mvnw -q -o verify` | exit 0; also `AuthApiTest` 10, `FxmlLoadTest` 21, `NavigationTest` 8, `MockServerConnectionTest` 6, common and admin tests | PASS |
| 7 | Temporary probe (deleted, not committed) saved screenshots: Bích, after scroll-up, Kevin, Hùng after sending, Dũng with a failed message and 2001 characters | Layout as in plan section 2; after scroll-up the message that was on top stays in view | PASS |
| 8 | (Iteration 2, K3) Real server `feature/chat-1-1-server` (`f81e443`), DB `chatdb_k1`, port 19999. A temporary driver (outside the repo) logs `demo_an` in through S01 and drives the real S04; `demo_binh` and `demo_chi` are extra `TcpServerConnection`s. (a) S04 opens the chat with Bình; (b) An's message shows and reaches Bình as `MESSAGE_NEW`; (c) Bình's reply shows without reload; (d) An logs out, Bình writes twice, Chi writes once (so S04 opens Chi first), An logs in: Bình's row has 2 unread; (e) opening it shows both missed messages; (f) `MARK_READ` brings the row to 0; (g) Bình blocks An: An's send shows "Không thể gửi tin nhắn tới người này", the text stays, Bình gets nothing | 10/10 checks, twice; no error in the server log | PASS |
| 9 | (Iteration 2) `./mvnw -q -o -B verify` | exit 0, 152 tests; `ChatApiTest` 10, `ChatScreenTest` 17 | PASS |
| 10 | (Iteration 3) `ChatScreenTest.anAnswerKeepsWhatWasTypedWhileTheMessageWasOnItsWay`: hold the answer to `first`, type `second`, release; then send `second` without typing | `first` shows once and the composer keeps `second`; the second send empties the composer. Fails on the old controller (composer empty) | PASS |
| 11 | (Iteration 3) `ChatScreenTest.aMessagePushedBeforeTheLatestPage…` (2 tests): opening Lê Cẩm Ly, the mock pushes M, then answers the newest page without M / with M | Both: exactly `Tin trong trang`, `Tin đến giữa chừng`. The "without" case fails on the old controller (M gone) | PASS |
| 12 | (Iteration 3) `./mvnw -q -o verify` after merging `feature/friend-ui` (`d987758`) | exit 0, 167 tests; `ChatScreenTest` 20, `MockServerConnectionTest` 7, `SessionRaceTest` 4 | PASS |

---

## 6. TECHNICAL NOTES

- The list reloads (`GET_CONVERSATIONS`) after open, send, mark read, any `MESSAGE_NEW` and block / unblock / unfriend, instead of patching rows.
- Online dots, the "Người lạ" tag and the header status come from `GET_FRIENDS` (the conversation row has no friend / online field); only friends get a dot.
- Only my own block (`blockedByMe`) locks the composer. If the other person blocked me, the composer stays open and the server's `BLOCKED` answer shows "Không thể gửi tin nhắn tới người này", keeping the text (UC-12).
- A send that fails for another reason stays at the bottom with "Gửi lỗi — Thử lại"; nothing is resent automatically.
- Gửi is off while a message is on its way, but typing is not. Every composer change raises `draftVersion`; the answer clears the composer only if the version is still the one taken at sending, so text typed meanwhile (even the same text again) stays. A `BLOCKED` answer keeps the text as before.
- The newest page replaces the shown messages, then adds back by `messageId` those that came in while it was on its way (`MESSAGE_NEW`, my own sent message): the server may read the page, push a new message and only then answer. `show()` empties the list when a chat opens, so only that opening's messages are kept.
- Older messages load when the scroll value goes from above 0 to 0; after adding them the scroll value is recomputed from the content height so the message on top stays in view.
- Messages and rows reuse `ChatViews.messageLine` / `conversationCell` by converting to the V1 `SampleData.Message` / `SampleData.Conversation` records, so `ChatViews` is unchanged.
- Enter is handled by a key filter on the composer; Gửi is no longer the default button, so Enter in the find box cannot send.
- Times: `dd/MM/yyyy` day separators ("Hôm nay", "Hôm qua"), `HH:mm` under bubbles, short times in the list, all in the machine's time zone (BR-15).
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 3 (14/12): Minh's PR #20 review: an answer no longer clears text typed after sending; a message pushed before the newest page is no longer dropped; the mock delivers a handler's push before its answer.
Iteration 2 (12/12): `ChatApi` and `MockChat` follow `protocol.md` (`peerIsFriend`/`peerOnline` instead of `canSend`, no `groupName`/`memberCount`, `afterMessageId` / `nextAfterMessageId`, paged list loaded in full, 10 s send limit); GROUP rows left out of S04 and the mock's sample groups removed; unconfirmed sends without Thử lại plus the `afterMessageId` catch-up.
Iteration 1 (30/11): `AuthApiTest` uses `ProfileView` as its placeholder because S04 now needs an open session; the scroll position after loading older messages is checked on probe screenshots, because unshown test windows have no ScrollPane size. The mock gives Trần Thị Bích the 6 V1 messages + 54 older ones.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `ChatApi` records are client copies: PR #24 (`ChatDto`) is not merged into `main` yet. When it is, replace them with `ChatDto` (same shape).
- A dropped connection ends the session (S01); the S04 built after the next login reads the newest page, so missed messages come from there. The `afterMessageId` catch-up runs while S04 stays open, after a send without answer. Its unconfirmed line stays until the chat is opened again; the user decides whether to send again.
- S04 shows PRIVATE conversations only; group conversations belong to the group feature (M8). `GroupChatView` still shows its own sample list.
- The time-out path was checked on the mock only (the real server always answered).
- K3 drove `demo_an` through the real S04; `demo_binh` and `demo_chi` were extra `TcpServerConnection`s, not more UserApp windows.

- "Đã gửi / Đã nhận" (UC-15 step 5) is not shown: the agreed design (SD6, D24) only has unread counts; UC-15 step 5 in the repo is outdated.
- Find in chat, delete selected, clear history, AI panel and spam report are still V1 samples (round 2). The sample find bar ("giao diện · 2/3 kết quả") is still visible on S04.
- The mock never sends `MESSAGE_NEW` by itself; realtime receiving is only exercised by tests through `MOCK_RECEIVE`.
- The red "3" on the friends rail icon is still the V1 sample (NOTE, not in scope).
- `ScreenshotTool` captures S04 right after loading, so the chat may not be in the picture yet.
