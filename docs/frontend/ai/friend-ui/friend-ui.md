# FEATURE — friend-ui

| Field | Value |
|---|---|
| Feature name | `friend-ui` |
| Created | 30/11/2026 |
| Last updated | 12/12/2026 (iteration 2, real server) |
| Owner(s) | Trang (TM2) |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

The friend screens of UserApp now work: S06 Bạn bè loads its 4 tabs (Tất cả, Đang online, Lời mời, Đã chặn) from the server, filters them, and lets the user accept/reject requests, unfriend, block (through D05) and unblock. S07 Tìm người dùng searches the server and shows the right button for each person. With `chat.mock=true` the commands are answered by `MockFriends`; with `chat.mock=false` they go to Minh's server (checked on 12/12 against `feature/chat-1-1-server`, check K2). Iteration 2 moved every command to the shapes of `protocol.md`: pages, request ids, `blockedByMe`.

---

## 2. PURPOSE / USE CASE

- **Actor:** User (logged in).
- **Trigger:** opening S06 or S07; typing in the S06 filter; pressing Enter in the S07 search box; the row buttons and menu; server pushes `FRIEND_STATUS`, `FRIEND_REQUEST_NEW`, `FRIEND_LIST_CHANGED`.
- **Goal:** UC-07 see friends (online first), UC-08 find people, UC-09 send / cancel a request, UC-10 accept / reject requests, UC-11 unfriend, UC-12 block / unblock, UC-13 see who is online.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `src/user/src/main/java/com/chatapp/user/api/FriendApi.java` | `friends`, `requests` (INCOMING), `blocked`, `search` (each loads every page of 50), `sendRequest` (returns the saved request), `cancelRequest(requestId)`, `respond(requestId, accept)`, `unfriend`, `block`, `unblock`; records shaped like Minh's `FriendDto` (PR #16, not on `main`): `PublicUser`, `Friend`, `FriendRequest`, `BlockedUser`, `SearchResult`, `Relation`, the page records with `Paged<T>`, the request records, `FriendStatus` |
| CREATED | `src/user/src/main/java/com/chatapp/user/api/FriendRules.java` | `matches(filter, fullName, username)` ignoring case and accents (đ included); `searchError(query)` for fewer than 2 characters |
| CREATED | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | Mock handlers for the 9 friend commands, built from `SampleData`, answering in pages with request ids, `blockedByMe` and `{request}`; CANCEL goes through `FRIEND_REQUEST_RESPOND`; a request to someone who already invited me is accepted at once; applies BR-06 on block; hides me, locked `cuong_le` and `hung_nguyen` (who blocked me) from search |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/ServerConnection.java` | New `offPush(type, listener)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Implements `offPush` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Installs `MockFriends` in mock mode |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `buildConfirm` / `openConfirm` overloads with a `Runnable onConfirm`; old signatures pass `null` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ConfirmController.java` | `setOnConfirm`; `onConfirm()` closes the dialog then runs the action |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | `confirmUnfriend` / `confirmBlock` overloads with an action; `initials(fullName)` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | Real S06: loads 3 lists, online first, filter, counts, empty states, row actions, error line, push listeners removed when the screen leaves the window; request rows show the sender and answer by `requestId` |
| MODIFIED | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | Real S07: search on Enter, 2-character check, count, "no result" message, buttons per relation, "Đã chặn" and no buttons when `blockedByMe`, a row redraws itself from the answer of its action (new `requestId`, or FRIEND when the server accepted at once); only the answer to the latest search is drawn (`searchId`) |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/FriendsView.fxml` | `fx:id`s for summary, filter, tabs; error label; hard-coded counts removed |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/SearchUsersView.fxml` | Empty search box with "nhấn Enter" prompt; `queryField`, `countLabel`, `messageLabel` |
| MODIFIED | `src/user/src/main/resources/com/chatapp/user/view/ConfirmDialog.fxml` | Confirm button calls `#onConfirm` |
| CREATED | `src/user/src/test/java/com/chatapp/user/api/FriendRulesTest.java` | 4 rule tests |
| CREATED | `src/user/src/test/java/com/chatapp/user/FriendApiTest.java` | 11 tests: API and mock against UC-08..12 and BR-06; iteration 2 adds every page loaded, accept at once, `blockedByMe` |
| CREATED | `src/user/src/test/java/com/chatapp/user/FriendScreensTest.java` | 10 tests on the real S06/S07/D05 screens, fresh mock data per test; iteration 3 adds two searches in a row and a late answer after a 1-character query |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | `removedListenerGetsNoMorePushes` |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/FxmlLoadTest.java` | Opens a mock session; `FxTestSupport.openMockSession()` and `waitFor()` |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | `spamReportNeedsReason` waits for the S06 rows before checking the menu |
| MODIFIED | `src/user/src/test/java/com/chatapp/user/ScreenshotTool.java` | Opens a mock session so S06 can load |

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - UserApp never touches the database.

### Socket messages
Sent through `ServerConnection`. Names follow `docs/backend/protocol.md` on Minh's `feature/chat-1-1-server` (PR #24). Lists are pages `{items, page, pageSize, totalItems}`; the client asks for page 1, 2, … with `pageSize` 50 until it has `totalItems` items. Requests carry only the fields the server knows (an unknown field is `VALIDATION`).

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `GET_FRIENDS` | Client -> Server | `{page, pageSize}` | page of `{userId, username, fullName, online, friendsSince}` |
| `GET_FRIEND_REQUESTS` | Client -> Server | `{direction: "INCOMING", page, pageSize}` | page of `{requestId, sender, recipient, status, requestedAt, resolvedAt}`, newest first |
| `GET_BLOCKED` | Client -> Server | `{page, pageSize}` | page of people I blocked: `{userId, username, fullName, blockedAt}` |
| `SEARCH_USERS` | Client -> Server | `{q, page, pageSize}` (`q` ≥ 2 characters) | page of `{userId, username, fullName, relation, pendingRequestId, blockedByMe, canStartPrivateChat}`, relation = `NONE`/`SENT`/`INCOMING`/`FRIEND`; error `VALIDATION` |
| `FRIEND_REQUEST_SEND` | Client -> Server | `{recipientUserId}` | `{request}` (PENDING, or ACCEPTED when the other side had invited me); errors `BLOCKED`, `CONFLICT` (already friends / request exists), `NOT_FOUND` |
| `FRIEND_REQUEST_RESPOND` | Client -> Server | `{requestId, action}`, action `ACCEPT`/`REJECT` (recipient) or `CANCEL` (sender) | `{request}` (not read); errors `NOT_FOUND`, `CONFLICT` |
| `FRIEND_REMOVE` | Client -> Server | `{userId}` | `{}` |
| `BLOCK_USER` | Client -> Server | `{userId}` | `{}`; also ends the friendship and every pending request between the two (BR-06) |
| `UNBLOCK_USER` | Client -> Server | `{userId}` | `{}`; does not make them friends again |
| `FRIEND_STATUS` | Server -> Client (push) | `{userId, online}`, read as `FriendApi.FriendStatus` (`AppSession.PUSH_TYPES`) | S06 updates the dot and the Đang online tab in place |
| `FRIEND_REQUEST_NEW`, `FRIEND_LIST_CHANGED` | Server -> Client (push) | `{request}` / `{peerUserId}` (not read) | S06 reloads its lists |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- `config.properties` with `chat.mock=true` at the repo root (or `-Dchat.config=<file>`).
- Real server: Minh's server from `feature/chat-1-1-server` on a PostgreSQL 17 database loaded with `script/schema.sql` and `script/demo_data.sql`; config with `db.*`, `chat.host`, `chat.port`, `chat.mock=false`; accounts `demo_an` / `DemoAn2026`, `demo_binh` / `DemoBinh2026`.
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
| 8 | (Iteration 2) `./mvnw -q -o -B verify` | exit 0, 121 tests; `FriendApiTest` 11, `FriendScreensTest` 8 | PASS |
| 9 | (Iteration 2, K2) Real server `feature/chat-1-1-server` (`f81e443`), DB `chatdb_k1`, port 19999. A temporary driver (outside the repo) logs `demo_an` in through S01 and drives the real S06/S07/D05; `demo_binh` is a second `TcpServerConnection`. (a) search "demo_b" → Kết bạn; (b) Kết bạn → "Đã gửi lời mời · Hủy" and Bình sees the request; (c) Hủy → Kết bạn, Bình has none; (d) Bình invites An → Lời mời shows it without reload; Chấp nhận → Bình in Tất cả, "Đang online"; (e) Bình logs out → "Offline", logs in → "Đang online", both without reload; (f) Chặn through D05 → gone from Tất cả, in Đã chặn; Bình's invite gets `BLOCKED`; S07 row "Đã chặn" with no buttons; (g) Bỏ chặn → not a friend again; (h) An invites, Bình accepts → S06 shows the friend without reload; Hủy kết bạn through D05 → gone on both sides | 16/16 checks; no error in the server log | PASS |
| 10 | (Iteration 3) `FriendScreensTest`: in one FX turn search `nguyễn` then `kevin`; and `nguyễn` then `n` | Only Kevin and "1 kết quả"; no rows and "Nhập ít nhất 2 ký tự." | PASS (both fail on the old code: 5 rows, message overwritten) |
| 11 | (Iteration 3) `./mvnw -o -B verify` after merging `feature/auth-ui` | exit 0, 132 tests; `FriendScreensTest` 10 | PASS |

---

## 6. TECHNICAL NOTES

- After every action and list push, S06 reloads its 3 lists instead of patching rows; only `FRIEND_STATUS` updates in place. A failed action keeps the lists, shows the reason in the red line, and re-enables the buttons.
- S06 removes its push listeners when its filter field leaves the scene (`MainController.setContent` replaces the center, logout replaces the root). Without this each visit would add 3 listeners.
- The S06 filter runs only on the client, without accents. S07 search runs on the server; the mock matches the username without case and the full name without case but with accents, as the S07 hint says.
- Online first, then by full name with the Vietnamese collator.
- Time sent is shown as `dd/MM/yyyy HH:mm` in the machine's time zone (BR-15).
- The confirm dialog closes first, then the action runs; its result is shown on S06.
- S07 numbers every Enter (`searchId`, FX thread only), also when the query is too short; an answer whose number is not the latest is dropped, error or not, and the latest one replaces the whole list.
- Avatars use the first letters of the first and last word of the full name, so "Lê Cẩm Ly" now shows "LL" (V1 sample said "CL").
- Networking: no socket opened here; everything goes through `ServerConnection`. No WebSocket.

### Changes from the original plan
Iteration 3 (PR #19 review, 14/12): S07 draws only the answer to the latest search, with `setAll`.
Iteration 2 (12/12): `FriendApi` and `MockFriends` follow `protocol.md` (pages loaded in full, `q`, `direction`, `recipientUserId`, `{requestId, action}`, CANCEL through RESPOND, `blockedByMe` instead of `Relation.BLOCKED`, `friendsSince`, `blockedAt`).
Iteration 1 (30/11): added `Relation.BLOCKED` for people I blocked (badge "Đã chặn", no buttons); S07 searches on Enter only; S06/S07 screen checks moved to a new `FriendScreensTest` with fresh data per test; `FxmlLoadTest` and `ScreenshotTool` open a mock session; `ChatViews.initials`; `SampleData` left unchanged.

---

## 7. KNOWN ISSUES / LIMITATIONS

- `FriendApi` records are client copies: PR #16 (`FriendDto`) is not merged into `main` yet. When it is, replace them with `FriendDto` (same shape).
- S06 lists only incoming requests; outgoing ones show in S07 as "Đã gửi lời mời · Hủy".
- The S07 accept/reject buttons (relation INCOMING) were checked on the mock only; on the real server K2 accepted from S06.
- K2 drove `demo_an` through the real screens; `demo_binh` was a second `TcpServerConnection`, not a second UserApp window.
- The mock never sends `FRIEND_STATUS` or `FRIEND_REQUEST_NEW` by itself; they are only exercised by tests.
- Nhắn tin still opens the sample chat; block / unfriend from inside the chat window still only close the dialog (`chat-1-1-ui`). Tạo nhóm still opens the sample D01 (group feature).
- The red badge on the friends rail icon is still the V1 sample "3" in `MainView.fxml`, not the real request count (not in this feature's file list).
- `ScreenshotTool` takes S06 right after loading, so the rows may not be in the picture yet; S07 is now an empty search.
