# FEATURE — chat-1-1-ui

| Field | Value |
|---|---|
| Feature name | `chat-1-1-ui` |
| Created | 30/11/2026 |
| Last updated | 30/11/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

S04 Trò chuyện 1-1 of UserApp now works on data from the server: the conversation list with unread counts, the online friends strip, opening a chat from the list / S06 / S07 / the strip, the last 50 messages with "scroll up for 50 older", sending with Enter, marking read, receiving `MESSAGE_NEW`, and blocking / unblocking / unfriending from inside the chat. Until Minh's `chat-1-1-server` and the official protocol exist, the commands are answered by `MockChat` on the mock connection.

---

## 2. PURPOSE / USE CASE

- **Actor:** User (logged in).
- **Trigger:** opening S04 from the rail or after login; clicking a conversation row, an avatar in the online strip, or "Nhắn tin" in S06 / S07; Enter or Gửi in the composer; scrolling to the top of the messages; the "⋯" menu (Hủy kết bạn, Chặn người này…); "Bỏ chặn" under a locked composer; "Thử lại" under a failed message; server pushes `MESSAGE_NEW` and `FRIEND_STATUS`.
- **Goal:** UC-15 send and receive 1-1 messages, UC-16 read the history, UC-12 block / unblock inside the chat, UC-13 see online friends; BR-06, BR-07, BR-15.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/ChatApi.java` | `conversations`, `open`, `history`, `send`, `markRead`; records `PublicUser`, `Conversation`, `ChatMessage`, `PageRequest`, `ConversationPage`, `OpenRequest`, `Opened`, `HistoryRequest`, `History`, `SendRequest`, `Sent`, `MarkRead`, `ReadState`, `MessageNew` named after Minh's draft protocol (PR #10) |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/ChatRules.java` | `textError` (blank → "", over 2000 → warning), `local`, `dayLabel`, `listTime`, `time` |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockChat.java` | Mock handlers for the 5 chat commands from the V1 sample conversations (+ Nguyễn Văn Hùng, who blocked me); mock-only `MOCK_RECEIVE {peerUserId, text}` stores a message from the other person and pushes `MESSAGE_NEW` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | State moved to fields; `install` returns the instance; `user`, `idOf`, `findable`, `blockedByMe`, `blockedMe` for `MockChat`. Friend behaviour unchanged |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockChat` with the `MockFriends` state |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `showChat(peerUserId)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/MainController.java` | `showChat(peerUserId)`: loads ChatView, calls `ChatController.openPeer` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatController.java` | Real S04: list, strip, header, history + scroll-up, day separators, composer (Enter / Shift+Enter, 2000 check), send / failed + Thử lại / blocked message, mark read, `MESSAGE_NEW` and `FRIEND_STATUS` listeners removed when the view leaves the window, block / unblock / unfriend; select mode uses the real messages |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ChatView.fxml` | `fx:id`s for strip label, header, menu, scroll pane, composer, Gửi; red error line; "Bạn đã chặn người này. Bỏ chặn" bar; `defaultButton` removed; sample header text removed |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | "Nhắn tin" → `Navigator.showChat(userId)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | "Nhắn tin" → `Navigator.showChat(userId)` |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/ChatRulesTest.java` | 4 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/ChatApiTest.java` | 8 tests: API and mock against UC-15, UC-16, BR-06, BR-07 |
| CREATED | `src/user/src/test/java/com/chatapp/user/ChatScreenTest.java` | 16 tests on the real S04 (and S06/S07 "Nhắn tin"), fresh mock data per test |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | `enterMain()` waits for the newest chat before using the chat menu |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/AuthApiTest.java` | Placeholder screen `ProfileView` instead of `ChatView` (S04 now needs an open session) |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection` (mock for now). Names and fields follow Minh's draft `docs/backend/protocol.md` on `feature/create-protocol` (PR #10, not merged, 14 review points open); they will be checked again against the official version.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GET_CONVERSATIONS` | Client -> Server | `{page: 1, pageSize: 50}` | `{items: [Conversation], page, pageSize, totalItems}`, newest first; PRIVATE rows `{conversationId, peer {userId, username, fullName}, lastMessageId, lastMessageAt, privatePreviewText, unreadCount, canSend, blockedByMe, canReportSpam}`, GROUP rows `{groupName, memberCount, ...}` |
| `OPEN_CONVERSATION` | Client -> Server | `{peerUserId}` | `{conversation, created}`; error `BLOCKED` for a new pair with a block, `NOT_FOUND` |
| `LOAD_HISTORY` | Client -> Server | `{conversationId, beforeMessageId?, limit: 50}` | `{items: [ChatMessage] newest first, nextBeforeMessageId, unreadCount}` |
| `SEND_MESSAGE` | Client -> Server | `{conversationId, conversationType: "PRIVATE", text}` (1–2000 characters after strip) | `{message: {messageId, conversationId, conversationType, sender, sentAt, text}}`; errors `BLOCKED` (either side, BR-06), `VALIDATION` |
| `MARK_READ` | Client -> Server | `{conversationId, messageId}` | `{lastReadMessageId, unreadCount}` |
| `MESSAGE_NEW` | Server -> Client (push) | `{message}` | Appended once (by `messageId`) if its chat is open and marked read; otherwise the list reloads |
| `FRIEND_STATUS` | Server -> Client (push) | `{userId, online}` | Strip, header and list dots update |
| `MOCK_RECEIVE` | Client -> mock only | `{peerUserId, text}` | Not a real command: lets tests play the other person |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Log in as `an_nguyen` / `matkhau123` (the mock chat data is the same for every account).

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
| 8 | Two real UserApps chat in real time (K1–K3) | Needs Minh's server and `TcpServerConnection` | NOT RUN |

---

## 6. TECHNICAL NOTES

- The list reloads (`GET_CONVERSATIONS`) after open, send, mark read, any `MESSAGE_NEW` and block / unblock / unfriend, instead of patching rows.
- Online dots, the "Người lạ" tag and the header status come from `GET_FRIENDS` (the conversation row has no friend / online field); only friends get a dot.
- Only my own block (`blockedByMe`) locks the composer. If the other person blocked me, the composer stays open and the server's `BLOCKED` answer shows "Không thể gửi tin nhắn tới người này", keeping the text (UC-12).
- A send that fails for another reason stays at the bottom with "Gửi lỗi — Thử lại"; nothing is resent automatically.
- Older messages load when the scroll value goes from above 0 to 0; after adding them the scroll value is recomputed from the content height so the message on top stays in view.
- Messages and rows reuse `ChatViews.messageLine` / `conversationCell` by converting to the V1 `SampleData.Message` / `SampleData.Conversation` records, so `ChatViews` is unchanged.
- Enter is handled by a key filter on the composer; Gửi is no longer the default button, so Enter in the find box cannot send.
- Times: `dd/MM/yyyy` day separators ("Hôm nay", "Hôm qua"), `HH:mm` under bubbles, short times in the list, all in the machine's time zone (BR-15).
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 1 (30/11): `AuthApiTest` uses `ProfileView` as its placeholder because S04 now needs an open session; the scroll position after loading older messages is checked on probe screenshots, because unshown test windows have no ScrollPane size. The mock gives Trần Thị Bích the 6 V1 messages + 54 older ones.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Runs only on the mock until `TcpServerConnection`, Minh's `chat-1-1-server` and the official protocol exist. Points 3, 4, 5, 6, 9, 10 and 11 of the PR #10 review (updated 30/11 against the agreed analysis & sequence-diagram doc) touch this screen: null fields, `afterMessageId`, retry rule, response shape (`RESPONSE` + `data` in the agreed doc vs same `type` + `payload` in the draft), friend / online fields, deleted users, `canSend`.
- "Đã gửi / Đã nhận" (UC-15 step 5) is not shown: the agreed design (SD6, D24) only has unread counts; UC-15 step 5 in the repo is outdated.
- With the real connection, push payloads will arrive as decoded JSON, not as `MessageNew` objects; the casts in `ChatController` must follow how `TcpServerConnection` decodes pushes (same as S06).
- Only the first 50 conversations and the friend list from `GET_FRIENDS` are used; no paging.
- Group rows open the sample S05; `GroupChatView` still shows its own sample conversation list.
- Find in chat, delete selected, clear history, AI panel and spam report are still V1 samples (round 2). The sample find bar ("giao diện · 2/3 kết quả") is still visible on S04.
- The mock never sends `MESSAGE_NEW` by itself; realtime receiving is only exercised by tests through `MOCK_RECEIVE`.
- The red "3" on the friends rail icon is still the V1 sample (NOTE, not in scope).
- `ScreenshotTool` captures S04 right after loading, so the chat may not be in the picture yet.
