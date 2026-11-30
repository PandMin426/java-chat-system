# FEATURE — friend-ui

| Field | Value |
|---|---|
| Feature name | `friend-ui` |
| Created | 30/11/2026 |
| Last updated | 30/11/2026 |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

The friend screens of UserApp now work: S06 Bạn bè loads its 4 tabs (Tất cả, Đang online, Lời mời, Đã chặn) from the server, filters them, and lets the user accept/reject requests, unfriend, block (through D05) and unblock. S07 Tìm người dùng searches the server and shows the right button for each person. Until Minh's `friend-server` exists, the commands are answered by `MockFriends` on the mock connection.

---

## 2. PURPOSE / USE CASE

- **Actor:** User (logged in).
- **Trigger:** opening S06 or S07; typing in the S06 filter; pressing Enter in the S07 search box; the row buttons and menu; server pushes `FRIEND_STATUS`, `FRIEND_REQUEST_NEW`, `FRIEND_LIST_CHANGED`.
- **Goal:** UC-07 see friends (online first), UC-08 find people, UC-09 send / cancel a request, UC-10 accept / reject requests, UC-11 unfriend, UC-12 block / unblock, UC-13 see who is online.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/FriendApi.java` | `friends`, `requests`, `blocked`, `search`, `sendRequest`, `cancelRequest`, `respond`, `unfriend`, `block`, `unblock`; records `Friend`, `FriendRequest`, `BlockedUser`, `SearchResult`, `Relation`, `UserRef`, `Respond`, `Search`, `FriendStatus` (stand-ins for Minh's `FriendDto`) |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/FriendRules.java` | `matches(filter, fullName, username)` ignoring case and accents (đ included); `searchError(query)` for fewer than 2 characters |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | Mock handlers for the 10 friend commands, built from `SampleData`; applies BR-06 on block; hides me, locked `cuong_le` and `hung_nguyen` (who blocked me) from search |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/ServerConnection.java` | New `offPush(type, listener)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Implements `offPush` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockFriends` in mock mode |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `buildConfirm` / `openConfirm` overloads with a `Runnable onConfirm`; old signatures pass `null` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ConfirmController.java` | `setOnConfirm`; `onConfirm()` closes the dialog then runs the action |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | `confirmUnfriend` / `confirmBlock` overloads with an action; `initials(fullName)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | Real S06: loads 3 lists, online first, filter, counts, empty states, row actions, error line, push listeners removed when the screen leaves the window |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | Real S07: search on Enter, 2-character check, count, "no result" message, buttons per relation, a row redraws itself after its action |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/FriendsView.fxml` | `fx:id`s for summary, filter, tabs; error label; hard-coded counts removed |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/SearchUsersView.fxml` | Empty search box with "nhấn Enter" prompt; `queryField`, `countLabel`, `messageLabel` |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ConfirmDialog.fxml` | Confirm button calls `#onConfirm` |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/FriendRulesTest.java` | 4 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/FriendApiTest.java` | 8 tests: API and mock against UC-08..12 and BR-06 |
| CREATED | `src/user/src/test/java/com/chatapp/user/FriendScreensTest.java` | 8 tests on the real S06/S07/D05 screens, fresh mock data per test |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | `removedListenerGetsNoMorePushes` |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/FxmlLoadTest.java` | Opens a mock session; `FxTestSupport.openMockSession()` and `waitFor()` |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | `spamReportNeedsReason` waits for the S06 rows before checking the menu |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/ScreenshotTool.java` | Opens a mock session so S06 can load |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection` (mock for now). Names and fields are this feature's assumption until `docs/backend/protocol.md` round 1 exists. A request is named by the other person's `userId`.

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GET_FRIENDS` | Client -> Server | none | `[{userId, username, fullName, online}]` |
| `GET_FRIEND_REQUESTS` | Client -> Server | none | incoming only, newest first: `[{userId, username, fullName, sentAt}]` |
| `GET_BLOCKED` | Client -> Server | none | people I blocked: `[{userId, username, fullName}]` |
| `SEARCH_USERS` | Client -> Server | `{query}` (≥ 2 characters) | `[{userId, username, fullName, relation}]`, relation = `NONE`/`SENT`/`INCOMING`/`FRIEND`/`BLOCKED`; error `VALIDATION` |
| `FRIEND_REQUEST_SEND` | Client -> Server | `{userId}` | empty; errors `BLOCKED`, `CONFLICT` (already friends / request exists), `NOT_FOUND` |
| `FRIEND_REQUEST_CANCEL` | Client -> Server | `{userId}` | empty; error `NOT_FOUND`. **Not in round 1 yet; to add with Minh** |
| `FRIEND_REQUEST_RESPOND` | Client -> Server | `{userId, accept}` | empty; error `NOT_FOUND` |
| `FRIEND_REMOVE` | Client -> Server | `{userId}` | empty; error `NOT_FOUND` |
| `BLOCK_USER` | Client -> Server | `{userId}` | empty; also ends the friendship and every pending request between the two (BR-06) |
| `UNBLOCK_USER` | Client -> Server | `{userId}` | empty; does not make them friends again |
| `FRIEND_STATUS` | Server -> Client (push) | `{userId, online}` | S06 updates the dot and the Đang online tab in place |
| `FRIEND_REQUEST_NEW`, `FRIEND_LIST_CHANGED` | Server -> Client (push) | any | S06 reloads its lists |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Log in as `an_nguyen` / `matkhau123` (the mock friend data is the same for every account).

### How to run
```bash
./mvnw -q -o verify
# then run UserApp from the IDE with working directory = repo root, log in, click the friends icon in the rail
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | `FriendRulesTest` | 4/4 pass | PASS |
| 2 | `FriendApiTest` | 8/8 pass (lists, search exclusions and relations, accept/reject, send/cancel, unfriend, block/unblock, blocked send refused) | PASS |
| 3 | `MockServerConnectionTest` | 6/6 pass, including `offPush` | PASS |
| 4 | `FriendScreensTest` | 8/8 pass: S06 counts 7/4/4/1 and online first; filter "nguyen"; accept Lâm Phong; block Trần Thị Bích through D05 then unblock; `FRIEND_STATUS` push; leaving S06 3 times leaves a single listener; S07 buttons per relation and "Kết bạn" → "Đã gửi lời mời · Hủy"; "zzz" and blocked "kevin" | PASS |
| 5 | `./mvnw -q -o verify` | exit 0; `AuthApiTest` 10, `FxmlLoadTest` 21, `NavigationTest` 8, common and admin tests still pass | PASS |
| 6 | Look at the screens: temporary probe (deleted, not committed) saved screenshots of S06 Tất cả, Lời mời, filter with no match, S07 after "nguyễn", D05 | Layout and texts as in plan section 2 | PASS |
| 7 | Mutation check: comment out the 3 `offPush` calls in `FriendsController`, run `FriendScreensTest` | Leak test fails ("expected 1 but was 4"); code restored afterwards | PASS |

---

## 6. TECHNICAL NOTES

- After every action and list push, S06 reloads its 3 lists instead of patching rows; only `FRIEND_STATUS` updates in place. A failed action keeps the lists, shows the reason in the red line, and re-enables the buttons.
- S06 removes its push listeners when its filter field leaves the scene (`MainController.setContent` replaces the center, logout replaces the root). Without this each visit would add 3 listeners.
- The S06 filter runs only on the client, without accents. S07 search runs on the server; the mock matches the username without case and the full name without case but with accents, as the S07 hint says.
- Online first, then by full name with the Vietnamese collator.
- Time sent is shown as `dd/MM/yyyy HH:mm` in the machine's time zone (BR-15).
- The confirm dialog closes first, then the action runs; its result is shown on S06.
- Avatars use the first letters of the first and last word of the full name, so "Lê Cẩm Ly" now shows "LL" (V1 sample said "CL").
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 1 (30/11): added `Relation.BLOCKED` for people I blocked (badge "Đã chặn", no buttons); S07 searches on Enter only; S06/S07 screen checks moved to a new `FriendScreensTest` with fresh data per test; `FxmlLoadTest` and `ScreenshotTool` open a mock session; `ChatViews.initials`; `SampleData` left unchanged.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Runs only on the mock until `TcpServerConnection` and Minh's `friend-server` exist. Command names, field names and error codes must be checked against `protocol.md` round 1; `FRIEND_REQUEST_CANCEL` is missing from round 1.
- With the real connection, push payloads will arrive as decoded JSON, not as `FriendStatus` objects; the cast in `FriendsController` must follow how `TcpServerConnection` decodes pushes.
- The mock never sends `FRIEND_STATUS` or `FRIEND_REQUEST_NEW` by itself; they are only exercised by tests.
- Nhắn tin still opens the sample chat; block / unfriend from inside the chat window still only close the dialog (`chat-1-1-ui`). Tạo nhóm still opens the sample D01 (group feature).
- The red badge on the friends rail icon is still the V1 sample "3" in `MainView.fxml`, not the real request count (not in this feature's file list).
- `ScreenshotTool` takes S06 right after loading, so the rows may not be in the picture yet; S07 is now an empty search.
