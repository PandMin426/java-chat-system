# PLAN — friend-ui

| Field | Value |
|---|---|
| Feature name | `friend-ui` |
| Created | 29/11/2026 |
| Owner(s) | Trang (TM2) |
| Status | `DONE` (iteration 3, PR #19 review, 14/12) |
| Plan approved by user | YES (30/11/2026); iteration 2 YES (12/12/2026); iteration 3 YES (14/12/2026) |

---

## 1. SUMMARY

Makes the friend screens work for real (roadmap 28/11): S06 Bạn bè with its 4 tabs (Tất cả, Đang online, Lời mời, Đã chặn), S07 Tìm người dùng, and D05 block confirmation, plus the unfriend confirmation that S06 already opens. Screens talk only to a thin `FriendApi`, which runs on the mock until Minh's `friend-server` exists. Serves UC-07 to UC-13.

---

## 2. INPUT / OUTPUT

### Input
- S06: open the screen; type in the filter box; click Chấp nhận / Từ chối on a request; menu Hủy kết bạn / Chặn… on a friend; Bỏ chặn on a blocked user.
- S07: type a keyword and press Enter (or click away); click Kết bạn / Đã gửi lời mời · Hủy / Chấp nhận / Từ chối.
- D05 and the unfriend dialog: click the red confirm button, or Hủy.
- Server pushes: `FRIEND_STATUS` (a friend went online/offline), `FRIEND_REQUEST_NEW` (someone sent me a request), `FRIEND_LIST_CHANGED` (someone accepted my request, unfriended me, etc.).

### Output / Expected result
- S06 Tất cả: every friend with initials avatar, full name, username, green/grey dot; online friends first (UC-07). Empty → "Chưa có bạn bè" + "Tìm người dùng" button.
- S06 Đang online: only online friends (UC-13). Empty → "Chưa có bạn nào đang online".
- S06 Lời mời: incoming requests with the time sent (`dd/MM/yyyy HH:mm`, BR-15). Chấp nhận → the person moves to Tất cả; Từ chối → the row disappears (UC-10). Empty → "Không có lời mời nào".
- S06 Đã chặn: blocked users; Bỏ chặn → the row disappears and the person does NOT come back as a friend (UC-12).
- Tab titles and the header line show the real counts ("7 bạn · 4 đang online · 3 lời mời đang chờ").
- Filter box: filters all 4 tabs at once by full name or username, ignoring upper/lower case and Vietnamese accents ("nguyen" finds "Nguyễn") (UC-07, UC-10).
- Hủy kết bạn → confirm dialog → the friend leaves Tất cả / Đang online (UC-11).
- Chặn… → D05 (text already written, BR-06) → confirm → the person leaves the friend list and requests and appears in Đã chặn (UC-12).
- S07: fewer than 2 characters → "Nhập ít nhất 2 ký tự"; results show the right button per relation: Kết bạn / Đã gửi lời mời · Hủy / Chấp nhận + Từ chối / "Bạn bè" badge, plus Nhắn tin and Tạo nhóm (UC-08, UC-09). No result → "Không tìm thấy người dùng phù hợp". Count label shows "N kết quả".
- Push `FRIEND_STATUS` → the dot and the Đang online tab update without reopening the screen; `FRIEND_REQUEST_NEW` / `FRIEND_LIST_CHANGED` → S06 reloads its lists.
- Any failed command → a short Vietnamese message in a red line on the screen (from `ErrorText`), the lists stay as they were.

---

## 3. SCOPE

### In scope
- `user/api/FriendApi`: `friends`, `requests`, `blocked`, `search`, `sendRequest`, `cancelRequest`, `respond`, `unfriend`, `block`, `unblock`, with their records (stand-ins for Minh's `FriendDto`).
- `user/api/FriendRules`: accent-free filter match and the "at least 2 characters" search check (pure Java, unit-tested).
- `user/net/MockFriends`: mock handlers for every friend command, built from the people already in `SampleData`, installed by `AppSession` in mock mode.
- `ServerConnection.offPush(type, listener)` (+ mock): so S06 can stop listening when the user leaves the screen; otherwise every visit to S06 would add another listener.
- `FriendsController`, `SearchUsersController` wired to `FriendApi`; `ConfirmController` runs an action on confirm; `Navigator.openConfirm` and `ChatViews.confirmBlock/confirmUnfriend` get an overload that takes that action.
- `FriendsView.fxml`, `SearchUsersView.fxml`: `fx:id`s, empty search box, error line; `ConfirmDialog.fxml`: confirm button calls `onConfirm`.
- Tests: `FriendRulesTest`, `FriendApiTest` (against the mock), a few new UI checks in `NavigationTest`, `offPush` check in `MockServerConnectionTest`.

### Out of scope
- Nhắn tin button → still just opens ChatView with sample data; `OPEN_CONVERSATION` and the real chat come in `chat-1-1-ui`.
- Block / unfriend from inside the chat window (`ChatController`): keeps today's dialog without action until `chat-1-1-ui` (the locked input "Bạn đã chặn người này" belongs there).
- Online friends strip in S04 (`ChatController`, `SampleData.ONLINE_FRIENDS`) → `chat-1-1-ui`.
- Tạo nhóm button and "tick several online friends → Tạo nhóm" (UC-13) → group feature (05/12); the button keeps opening D01 as today.
- "N bạn chung" text in S07: not in any use case, dropped.
- Real TCP connection, any server code, `protocol.md`, `common/protocol` (Minh's files).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Minh's `FriendDto` does not exist yet, so `FriendApi` defines its own records: `Friend(userId, username, fullName, online)`, `FriendRequest(userId, username, fullName, sentAt)`, `BlockedUser(userId, username, fullName)`, `SearchResult(userId, username, fullName, relation)` with `Relation { NONE, SENT, INCOMING, FRIEND }`. Payloads: `UserRef(userId)`, `Respond(userId, accept)`, `Search(query)`, push `FriendStatus(userId, online)`. When `FriendDto` arrives only `FriendApi` and `MockFriends` change. | CONFIRMED |
| 2 | ASSUMPTION | Requests are identified by the other person's `userId`, not by `request_id`, so S06 and S07 can accept/reject the same way (only one PENDING request can exist per pair). | CONFIRMED |
| 3 | QUESTION | Cancelling a request I sent (UC-09 "có thể hủy", status `CANCELLED` in `friend_requests`) has no command in protocol round 1. Plan: use the temporary name `FRIEND_REQUEST_CANCEL {userId}` in `FriendApi` and tell Minh it is missing from round 1. Alternative: Minh folds it into `FRIEND_REMOVE`. | CONFIRMED |
| 4 | ASSUMPTION | Error codes: blocked relation = `BLOCKED`, request already exists / already friends = `CONFLICT`, person gone = `NOT_FOUND`. S07 shows "Không thể gửi lời mời tới người này" for `BLOCKED`; others use `ErrorText`. | CONFIRMED |
| 5 | ASSUMPTION | The mock serves one fixed data set (the friends of `an_nguyen` from `SampleData`) whoever is logged in, and keeps changes only while the app runs. It also has one user who blocked me (`hung_nguyen`, Nguyễn Văn Hùng) and excludes the locked `cuong_le`, so the exclusion rules of UC-08 can be tested. | CONFIRMED |
| 6 | ASSUMPTION | S06 filtering is done on the client over the lists already loaded (no command). S07 searching is done by the server (`SEARCH_USERS`); the mock matches username case-insensitively and full name case-insensitively but with accents, as the S07 hint says ("Họ tên cần gõ đúng dấu"). | CONFIRMED |
| 7 | ASSUMPTION | After any action (accept, reject, unfriend, block, unblock) or a list push, S06 simply reloads its 3 lists from the server instead of patching rows by hand. Only `FRIEND_STATUS` updates rows in place, because it can arrive often. | CONFIRMED |
| 8 | ASSUMPTION | The confirm dialog closes as soon as the user confirms; the command runs in the background and an error, if any, appears on S06. | CONFIRMED |
| 9 | ASSUMPTION | Branch `feature/friend-ui` is created from `feature/auth-ui` (not yet merged), like `auth-ui` was stacked on `socket-client`. | CONFIRMED |

---

## 5. APPROACH

### Step 1: Rules, API, mock, `offPush`
- **Action:** `FriendRules.matches(filter, fullName, username)` (strip accents with `java.text.Normalizer`, also `đ → d`, lower-case, `contains`) and `FriendRules.searchError(query)` (trimmed length < 2 → "Nhập ít nhất 2 ký tự", else `null`). `FriendApi` calls `AppSession.connection().send(...)` with types `GET_FRIENDS`, `GET_FRIEND_REQUESTS`, `GET_BLOCKED`, `SEARCH_USERS`, `FRIEND_REQUEST_SEND`, `FRIEND_REQUEST_CANCEL`, `FRIEND_REQUEST_RESPOND`, `FRIEND_REMOVE`, `BLOCK_USER`, `UNBLOCK_USER`; list results are arrays (`Friend[].class`) turned into `List`. `MockFriends.install(mock)` keeps friends / incoming / sent / blocked / directory in memory and applies BR-06 on block (remove friendship and requests both ways). `ServerConnection.offPush` + `MockServerConnection.offPush`.
- **Verify:** `FriendRulesTest` ("nguyen" matches "Nguyễn Khang", "DO HA" matches "Đỗ Hà", "kevin" matches username `kevin_tran`, "x" fails the search check, " ab " passes) and `FriendApiTest` (friends sorted online first; accept moves the person to friends; reject removes the request; send then cancel; search "nguyễn" excludes self, `cuong_le`, `hung_nguyen` and gives the right relation; block removes friend + request and adds to blocked; unblock does not make them friends again; `FRIEND_REQUEST_SEND` to a blocked user → `BLOCKED`) pass; `MockServerConnectionTest`: a listener removed with `offPush` gets no more pushes.

### Step 2: Confirm dialog with an action
- **Action:** `ConfirmController.setOnConfirm(Runnable)`; new `onConfirm()` runs it (if set) then closes; `ConfirmDialog.fxml` confirm button → `#onConfirm`. `Navigator.openConfirm(title, message, note, confirmText, onConfirm)` overload; the old 4-argument method calls it with `null`, so D03, group dialogs and `ChatController` behave exactly as now. `ChatViews.confirmBlock(name, onConfirm)` / `confirmUnfriend(name, onConfirm)` overloads.
- **Verify:** `FxmlLoadTest` still loads every view; existing `NavigationTest` dialog tests still pass.

### Step 3: S06 Bạn bè
- **Action:** `initialize()` loads the 3 lists (`CompletableFuture.allOf`) and fills the 4 boxes in `Platform.runLater`; rows built with the existing `row(...)` / `friendRow(...)` look. Filter `TextField` re-renders from the loaded lists on every key. Tab titles and header line from the counts. Buttons call `FriendApi` then reload. Listens to `FRIEND_STATUS` (update the stored list, re-render), `FRIEND_REQUEST_NEW` and `FRIEND_LIST_CHANGED` (reload); removes those listeners with `offPush` when the view leaves the window (`sceneProperty` becomes `null`). Empty states as in section 2. Remove the hard-coded counts from `FriendsView.fxml`.
- **Verify:** new `NavigationTest` checks on the mock: S06 shows 7 / 4 / 3 / 1 rows; filter "nguyen" leaves only Nguyễn Khang in Tất cả; Chấp nhận on Lâm Phong → 8 friends, 2 requests; Chặn… + confirm on Trần Thị Bích → she is in Đã chặn and not in Tất cả; `mock.push("FRIEND_STATUS", …offline…)` → Đang online drops to 3. `spamReportNeedsReason` waits for the S06 rows before checking the menu (otherwise the check would pass on an empty list).

### Step 4: S07 Tìm người dùng
- **Action:** search box starts empty (sample text "nguyễn" becomes a prompt); Enter / focus lost runs `FriendRules.searchError` then `FriendApi.search`; results rendered with today's row look; buttons call `sendRequest` / `cancelRequest` / `respond` and redraw that row from the new relation; count label shows "N kết quả"; empty and error messages as in section 2.
- **Verify:** new `NavigationTest` checks: "n" shows the 2-character message; "nguyễn" shows 4 results with buttons Kết bạn / Đã gửi lời mời · Hủy / Chấp nhận / Bạn bè; Kết bạn on Nguyễn Thị Hoa changes to Đã gửi lời mời · Hủy; "zzz" shows "Không tìm thấy người dùng phù hợp".

### Step 5: Whole build + manual run on the mock
- **Action:** `./mvnw -q -o verify`; run UserApp with `chat.mock=true`, log in as `an_nguyen`.
- **Verify:** build exits 0; manually: (a) S06 counts and dots; (b) filter "do ha" finds Đỗ Hà; (c) accept / reject a request; (d) unfriend with confirm; (e) block from the menu, see D05, person moves to Đã chặn, Bỏ chặn removes them; (f) S07 search "nguyễn", send and cancel a request; (g) leave S06 and come back several times, then a push still updates the screen only once (no duplicated rows).

### Alternatives considered
- Patch rows by hand after every action instead of reloading: rejected, more code and easy to get wrong for block (which touches 3 tabs); reload is one call per list.
- Keep listeners forever and point them at "the current FriendsController" through a static field: rejected, it hides the problem; `offPush` is a small, clear addition to my own `ServerConnection`.
- Filter S06 on the server: rejected, UC-07 wants instant filtering and the lists are already on screen.
- Copy the mock data into `MockFriends` instead of reusing `SampleData`: rejected, the roadmap says the mock serves `SampleData`, and it would leave the sample lists unused.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| CREATE | `src/user/src/main/java/com/chatapp/user/api/FriendApi.java` | Friend commands + records |
| CREATE | `src/user/src/main/java/com/chatapp/user/api/FriendRules.java` | Accent-free filter match, search length check |
| CREATE | `src/user/src/main/java/com/chatapp/user/net/MockFriends.java` | Mock friend commands from `SampleData` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/ServerConnection.java` | Add `offPush` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/net/MockServerConnection.java` | Implement `offPush` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/AppSession.java` | Install `MockFriends` |
| MODIFY | `src/user/src/main/java/com/chatapp/user/Navigator.java` | `openConfirm(..., onConfirm)` overload |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ConfirmController.java` | Run the action on confirm |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/ChatViews.java` | `confirmBlock` / `confirmUnfriend` overloads with action; `initials(fullName)` (iteration 1) |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/FriendsController.java` | Real S06 |
| MODIFY | `src/user/src/main/java/com/chatapp/user/controller/SearchUsersController.java` | Real S07 |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/FriendsView.fxml` | `fx:id`s, no hard-coded counts, error line |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/SearchUsersView.fxml` | Empty box, `fx:id`s, count/message line |
| MODIFY | `src/user/src/main/resources/com/chatapp/user/view/ConfirmDialog.fxml` | Confirm button → `#onConfirm` |
| CREATE | `src/user/src/test/java/com/chatapp/user/api/FriendRulesTest.java` | Rule tests |
| CREATE | `src/user/src/test/java/com/chatapp/user/FriendApiTest.java` | API + mock tests (same package as `FxTestSupport`, like `AuthApiTest`) |
| CREATE | `src/user/src/test/java/com/chatapp/user/FriendScreensTest.java` | S06/S07/D05 screen checks on fresh mock data (iteration 1) |
| MODIFY | `src/user/src/test/java/com/chatapp/user/NavigationTest.java` | Spam test waits for the S06 rows |
| MODIFY | `src/user/src/test/java/com/chatapp/user/FxmlLoadTest.java` | Opens a mock session; `FxTestSupport.openMockSession()` and `waitFor()` (iteration 1) |
| MODIFY | `src/user/src/test/java/com/chatapp/user/ScreenshotTool.java` | Opens a mock session (iteration 1) |
| MODIFY | `src/user/src/test/java/com/chatapp/user/net/MockServerConnectionTest.java` | `offPush` test |
| CREATE | `docs/frontend/ai/friend-ui/friend-ui.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- JavaFX 21.0.6, Ikonli (already used), JDK 21 (`java.text.Normalizer`), JUnit 5.11.4. No new library.

### Depends on other features
- `socket-client` — `ServerConnection`, `MockServerConnection`, `ServerException`.
- `auth-ui` — `AppSession`, `ErrorText`, login on the mock.
- `friend-server` (Minh) — the real commands and pushes; NOT needed to finish this feature on the mock. When it lands: rename records/fields in `FriendApi` to match `FriendDto`, then re-run Step 5 with the real server.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (it opens no socket itself; it goes through `ServerConnection`).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| Minh's command/field names differ (especially the cancel command, question 3) | MEDIUM | Only `FriendApi` and `MockFriends` change; tell Minh about the missing cancel command now |
| Push listeners pile up each time S06 is opened | MEDIUM | `offPush` when the view leaves the window; manual check (g) |
| UI touched from the mock thread → JavaFX exception | MEDIUM | Every callback goes through `Platform.runLater`; UI tests run on the mock |
| Rows now load asynchronously, so existing tests that inspect S06 right after loading see an empty list | MEDIUM | Tests wait until the rows appear (small polling helper in `NavigationTest`); `spamReportNeedsReason` updated so it still proves something |
| Changing `ConfirmDialog` breaks D03 / group dialogs | LOW | Old `openConfirm` signature kept and passes `null`; existing dialog tests re-run |
| `ScreenshotTool` S06/S07 images change (S07 now empty, S06 loads async) | LOW | Screenshots are regenerated later for the user guide; not part of this feature |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Filter and search rules accept/reject the right inputs | `FriendRulesTest` passes | PASS (4/4) |
| 2 | API + mock follow UC-08..12 and BR-06 (accept, reject, send/cancel, search exclusions, block, unblock, blocked send refused) | `FriendApiTest` passes | PASS (8/8) |
| 3 | A listener removed with `offPush` gets no more pushes | `MockServerConnectionTest` passes | PASS (6/6) |
| 4 | S06 and S07 behave as in section 2 on the mock, including the `FRIEND_STATUS` push | `FriendScreensTest` (iteration 1) passes | PASS (8/8; the leak check fails with 4 reloads when `offPush` is disabled, so it really tests it) |
| 5 | Whole project builds, all old tests still pass | `./mvnw -q -o verify` exits 0 | PASS |
| 6 | Real screens behave as expected by hand | Manual run, checks (a)–(g) of Step 5 | PASS: (a)–(f) driven by `FriendScreensTest` on the real screens; (g) by its leak check; layout checked on screenshots from a temporary probe (deleted, not committed) |

---

## 10. ITERATION LOG

## [ITERATION 1 - 30/11]
**Reason for change:** details found while coding.
1. S07 must show something for people I blocked: D18 makes search one-way, so I can still find them, but UC-09 hides the request button.
2. Searching when the box loses focus would re-run the search as soon as a result button is clicked and redraw the row under the mouse.
3. S06 now calls the server as soon as it loads, so `FxmlLoadTest` and `ScreenshotTool` (which load every view) need an open mock session.
4. The S06/S07 checks change the mock data, but `NavigationTest` shares one session for the whole class, so the order of tests would change the counts.
5. The server gives full names only, so avatars need initials computed from the name.

**Old approach:** `Relation {NONE, SENT, INCOMING, FRIEND}`; search on Enter or focus lost; S06/S07 checks inside `NavigationTest`; `SampleData` possibly modified; avatars from `SampleData` initials. S06 expected 3 requests.
**New approach:** `Relation` gets `BLOCKED` (row shows a "Đã chặn" badge, no Kết bạn / Nhắn tin / Tạo nhóm); search on Enter only (prompt says so); new `FriendScreensTest` with a fresh session per test; `FxTestSupport.openMockSession()` and `waitFor()` used by `FxmlLoadTest`, `ScreenshotTool` and `FriendScreensTest`; `ChatViews.initials(fullName)` (first letters of first and last word). `SampleData` unchanged. The mock also turns the S07 sample "Nguyễn Gia Linh đã gửi lời mời" into a 4th request, so S06 shows 7 / 4 / 4 / 1.
**Impact:** section 6 file list updated; criterion 4 is checked by `FriendScreensTest` instead of `NavigationTest`; no new library.

## [ITERATION 2 - 12/12]
**Reason for change:** Minh's `friend-server` (PR #16, also inside `chat-1-1-server`, PR #24) runs, and `socket-client` iteration 1 gives UserApp a real TCP connection, so S06/S07/D05 must work against the real server (check K2). `docs/backend/protocol.md` on `feature/chat-1-1-server` and `FriendDto` differ from the records of this branch:
- lists are pages `{items, page, pageSize, totalItems}` (pageSize 1–50) and the client must load every page of `GET_FRIENDS`, `GET_FRIEND_REQUESTS`, `GET_BLOCKED`;
- `SEARCH_USERS` takes `{q}` (≥ 2 characters) and each result has `relation` (NONE/SENT/INCOMING/FRIEND), `pendingRequestId`, `blockedByMe`, `canStartPrivateChat`; there is no `BLOCKED` relation;
- `GET_FRIEND_REQUESTS` needs `direction` (INCOMING/OUTGOING); an item is `{requestId, sender, recipient, status, requestedAt, resolvedAt}`;
- `FRIEND_REQUEST_SEND` takes `{recipientUserId}` and answers `{request}` (ACCEPTED at once when the other side had already invited me);
- `FRIEND_REQUEST_RESPOND` takes `{requestId, action}` with ACCEPT/REJECT/CANCEL; `FRIEND_REQUEST_CANCEL` does not exist;
- `Friend` has `friendsSince`, `BlockedUser` has `blockedAt`; a request with an unknown field is rejected with `VALIDATION`.
**Old approach:** arrays; `Search(query)`; requests named by the other person's id; `FRIEND_REQUEST_CANCEL`; `Relation.BLOCKED` (iteration 1).
**New approach:**
1. `FriendApi` records follow `FriendDto` (client copies; PR #16 is not merged into `main`, so `FriendDto` is not on this branch and is not copied): `Friend(+friendsSince)`, `PublicUser`, `FriendRequest(requestId, sender, recipient, status, requestedAt, resolvedAt)`, `BlockedUser(+blockedAt)`, `SearchResult(+pendingRequestId, blockedByMe, canStartPrivateChat)`, `Relation {NONE, SENT, INCOMING, FRIEND}`. Page records `FriendPage`, `RequestPage`, `BlockedPage`, `SearchPage` share a small `Paged<T>` interface; one private helper asks for page 1, 2, … (pageSize 50) until `totalItems` items arrived or a page is empty. Request payloads hold only the fields the server knows: `{page, pageSize}`, `{direction, page, pageSize}`, `{q, page, pageSize}`, `{recipientUserId}`, `{requestId, action}`, `{userId}`.
2. API: `friends()`, `requests()` (INCOMING, the only list S06 shows), `blocked()`, `search(q)` load every page; `sendRequest(userId)` returns the saved `FriendRequest`; `cancelRequest(requestId)` and `respond(requestId, accept)` send `FRIEND_REQUEST_RESPOND`.
3. `SearchUsersController`: "Đã chặn" badge and no Nhắn tin / Tạo nhóm when `blockedByMe`; otherwise the relation buttons. After Kết bạn the row becomes SENT with the new `requestId`, or FRIEND when the answer is ACCEPTED; Hủy uses `pendingRequestId`; Chấp nhận / Từ chối use `pendingRequestId`.
4. `FriendsController`: request rows show the sender and `requestedAt` and answer by `requestId`; the FRIEND_STATUS update keeps `friendsSince`.
5. `MockFriends` answers with the same shapes (pages, `pendingRequestId`, `blockedByMe`, `{request}`, CANCEL through RESPOND, errors with a Vietnamese message). `FriendApiTest` and `FriendScreensTest` follow; new cases: paging loads every page, CANCEL through RESPOND, the sent row cancels with the new id.
**Impact:** files: `FriendApi.java`, `MockFriends.java`, `FriendsController.java`, `SearchUsersController.java`, `FriendApiTest.java`, `FriendScreensTest.java`, this plan, `friend-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). Merged down to `chat-1-1-ui` and `auth-ui-2` afterwards.

| # | Criterion (iteration 2) | How to verify | Result |
|---|---|---|---|
| 6 | Mock + API in the new shapes; all pages are loaded; whole build green | `./mvnw -q -o -B verify` exits 0 (`FriendApiTest`, `FriendScreensTest`) | PASS (121 tests) |
| 7 | K2 with two UserApp sessions (`demo_an`, `demo_binh`) on the real server: search finds the other one; send a request and cancel it; send again and the other side accepts; online/offline of the other appears without reload; block hides the friend and the search row shows "Đã chặn"; unblock does not restore the friendship; send/accept again and remove the friend | Real S06/S07/D05 screens driven by a temporary driver for `demo_an`, a second `TcpServerConnection` for `demo_binh` | PASS (16/16 checks) |

## [ITERATION 3 - 14/12]
**Reason for change:** Minh's PR #19 review: two searches sent in the same FX turn (`nguyễn`, then `kevin`) end with 5 rows, the 4 from the first query plus Kevin. `search()` cleared the list when it started and each answer added its rows, so both clears ran before either answer, even with answers in order. A late answer could also overwrite "Nhập ít nhất 2 ký tự." after a 1-character query.
**Old approach:** clear the list when the search starts; every answer adds its rows and sets the count and message.
**New approach:** `SearchUsersController` bumps `searchId` on every Enter, also when the query is invalid; the answer callback, on the FX thread, drops itself when its id is no longer the latest, before the error branch; the latest answer replaces the whole list with `setAll` and sets the count and message. Before this, `feature/auth-ui` (PR #18 review fix, which also brings PRs #15/#16 from `main`) was merged in; the only conflict was the imports of `TcpServerConnectionTest`.
**Impact:** files: `SearchUsersController.java`, `FriendScreensTest.java` (2 tests), this plan, `friend-ui.md`, `docs/ai/work-log.md`. No new dependency; no WebSocket (Rule 8). Merge down to `chat-1-1-ui` and `auth-ui-2` afterwards.

| # | Criterion (iteration 3) | How to verify | Result |
|---|---|---|---|
| 8 | Two searches in one FX turn show only the latest results and count | `FriendScreensTest.twoSearchesInARowShowOnlyTheLatestResults`: `nguyễn` then `kevin` → only Kevin, "1 kết quả" | PASS (fails on the old code: 5 rows) |
| 9 | A late answer does not overwrite the 2-character message | `FriendScreensTest.lateAnswerDoesNotHideTheMinimumLengthMessage`: `nguyễn` then `n` → no rows, "Nhập ít nhất 2 ký tự." | PASS (fails on the old code) |
| 10 | Whole build green after the merge | `./mvnw -o -B verify` exits 0 | PASS (132 tests) |

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 30/11/2026 |
| Commit message to use | `feat(friend-ui): wire friends, user search and block confirmation to FriendApi on the mock server` |
| Notes | Done on the mock: S06 (4 tabs, filter, counts, accept/reject, unfriend, block, unblock, live online status), S07, D05. Not done: Nhắn tin / block inside chat (`chat-1-1-ui`), Tạo nhóm (group feature), real server. Iteration 2 (12/12): protocol shapes; K2 passed on the real server (`feature/chat-1-1-server`); commit `feat(friend-ui): follow the real friend protocol (pages, request ids, blockedByMe)`. Iteration 3 (14/12): PR #19 review, only the latest S07 search is drawn; commit `fix(friend-ui): show only the latest user search`. |

Do NOT write a commit hash here. This file is part of the commit itself, so the hash does not exist yet when the file is written.

---
*Feature description: [friend-ui.md](./friend-ui.md)*
