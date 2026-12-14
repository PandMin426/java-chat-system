# M4 plan — Private chat server

| Field | Value |
|---|---|
| Feature name | `chat-1-1-server` |
| Created | 08/12/2026 |
| Owner | Minh |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (08/12/2026) |

## 1. SUMMARY

Implement the backend for two UserApp accounts to exchange private messages over TCP. PostgreSQL stores each message before the server acknowledges it, so a recipient can recover missed messages and see the correct unread count after reconnecting. This supports checkpoint K3 in the [project roadmap](../../../project_roadmap.md).

## 2. INPUT / OUTPUT

Use authenticated JSON requests and the existing response envelope. The [socket protocol](../../protocol.md) defines the field names, paging and errors.

| Request or event | Expected result for private chat |
|---|---|
| `OPEN_CONVERSATION(peerUserId)` | Return the existing or newly created conversation and the `created` flag. |
| `SEND_MESSAGE` with private conversation ID and text | Return the stored message with server-assigned ID, sender and timestamp. |
| `MESSAGE_NEW` | The online recipient gets the same stored message in `payload.message`. |
| `GET_CONVERSATIONS` | Return the caller's paged sidebar with peer, preview, unread count and relationship fields. Honor type and ID filters. |
| `LOAD_HISTORY` | Return visible messages, both continuation cursors and the caller's unread count. |
| `MARK_READ(conversationId, messageId)` | Return the caller's updated `lastReadMessageId` and `unreadCount`. |

## 3. SCOPE

M4 covers private conversations, durable text delivery, offline catch-up and per-user read state. M6 owns search, hide and clear commands. M4 reads existing visibility data so those operations remain effective. Group processing and encryption belong to later milestones. Trang owns UserApp integration.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| Decision | Basis |
|---|---|
| Eligible users can open a chat without being friends. A block prevents creating a new chat and sending in either direction. Existing history stays readable. | OPEN_CONVERSATION and SEND_MESSAGE in the protocol. |
| Start on `feature/chat-1-1-server` from M3 commit `03434e8`. Reconcile upstream M1–M3 review changes before final regression testing. | M4 uses authenticated sessions and M3 relationship checks. |
| Backend verification can proceed with two TCP test clients. K3 through the UI requires Trang's TCP client and private-chat screen. | The roadmap requires two UserApps for the checkpoint. |

## 5. APPROACH

| Step | Action | Verify |
|---|---|---|
| 1. Open a conversation | Authenticate the caller, lock the two user rows in M3's stable ID order and find the canonical private pair. If new, validate both accounts and the block state, then insert the conversation, two members and two open membership periods in one transaction. | Open A→B and B→A concurrently. Both get the same ID, exactly one reports creation and the database contains two memberships. Test self, ADMIN, blocked accounts and reopening after a block. |
| 2. Store and deliver text | Check membership, account eligibility, both block directions and 1–2000 characters including a non-whitespace character. Use the server session and sender membership period. Serialize writes per conversation so a catch-up cursor cannot skip an earlier uncommitted message. Commit, return the stored message, then use the existing `afterResponse` and `PushService` pattern for delivery. | Two online clients see matching IDs and text. Test simultaneous sends in opposite directions, boundary lengths and denied writes. A failed transaction produces no push. Disconnecting B leaves A's accepted message recoverable. |
| 3. Load the sidebar and history | Apply the caller's visibility rules from [query Q01](../../../../script/queries.sql). Compute preview and unread before paging. Sort the sidebar by last visible message time (creation time for an empty chat), then conversation ID descending. Return peer presence according to friendship and derive spam eligibility from received messages. | Seed empty, hidden and cleared cases. Check counts exclude the caller's own messages, preview matches the last visible message and a nonfriend's presence is null. For history, test latest and before in descending ID order, after in ascending order, exclusive visible cursors, default/max 50, empty pages and invalid cursor combinations. |
| 4. Mark messages read | Validate that the message is visible in the specified conversation. Atomically advance only the caller's membership read marker and return their remaining unread count. | Send two messages to B. Mark the first, then the second, then repeat the older request. B sees counts 1, 0, 0. A's marker stays unchanged. Reject hidden and foreign-conversation IDs. |
| 5. Run K3 | First run the flow against PostgreSQL through two TCP test clients. Repeat with two UserApps once Trang's client can use the socket commands. | A sends while B is online, B logs out, A sends again, B signs back in and sees the missed message and unread badge. Opening and reading clears B's badge. |

**Alternative considered.** An offline delivery queue would duplicate the persisted history. Reconnect uses `LOAD_HISTORY`. A lost send response leaves the send unconfirmed. The protocol uses `reqId` for correlation on the current socket only.

## 6. FILES TO CREATE / MODIFY

Paths below use `src/server/src/main/java/com/chatapp/server/` as the server Java package root.

| Action | File | Purpose |
|---|---|---|
| Modify | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java`, `service/PushService.java` under the server root | Register the M4 wire names and reuse recipient validation for a single chat push. |
| Create | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Private request, response and push payloads. |
| Create | `handler/ChatHandler.java`, `service/ChatService.java`, `repository/ChatRepository.java` under the server root | Command routing, transactions and visibility queries. |
| Create | `src/server/src/test/java/com/chatapp/server/ChatFlowTest.java` | PostgreSQL and TCP integration coverage. |
| Create / maintain | `docs/backend/ai/chat-1-1-server/plan.md`, `docs/ai/work-log.md` | Record the plan, approval and verification progress. |
| After implementation | `docs/backend/ai/chat-1-1-server/chat-1-1-server.md`, `docs/backend/protocol.md` | Document how to run the feature and identify verified private-command coverage. |

## 7. DEPENDENCIES

Reuse the existing TCP dispatcher, session registry, push delivery, Spring JDBC transactions and the [PostgreSQL schema](../../../../script/schema.sql). Test with an isolated database, two eligible USER accounts and a third account for access checks.

## 8. RISKS

| Failure mode | Mitigation |
|---|---|
| Simultaneous opens create duplicates, or a send races with a block | Reuse M3's ordered pair locks, keep eligibility checks and writes in one transaction and exercise concurrent requests. |
| Opposite-direction pushes deadlock, or an offline peer causes a successful send to appear failed | Deliver after commit and outside the sender's session lock. Verify concurrent sends complete and offline messages survive reconnect. |
| Sidebar, history and the badge disagree | Use the same per-user visibility and read rules. Test with accounts that see different subsets of the same conversation. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| Criterion | How to verify | Result |
|---|---|---|
| Creation, access checks and delivery pass over real TCP | Run steps 1–2 in `ChatFlowTest` and compare persisted rows with both clients' responses. | PASS |
| Visibility, pagination, recovery and read state agree | Run steps 3–4, including reconnect with an exclusive after cursor, two users and a foreign-conversation cursor. | PASS |
| Full backend regression passes | Point PowerShell variable `$testConfig` to a config for a disposable PostgreSQL database and a free TCP port. From the repository root run `.\mvnw.cmd -B "-Dchat.config=$testConfig" verify`. Check Surefire reports include `ChatFlowTest` with zero failures, errors or skips. | PASS |
| K3 passes with two UserApps | Run step 5 from the IDE with Trang's TCP integration and record the observed message and badge before and after reading. | NOT RUN |

## 10. ITERATION LOG

Initial plan submitted for Minh's approval on 08/12/2026.

### Iteration 1 — 08/12/2026

Added the shared message enum and push service to the file list so M4 uses the existing command routing and recipient checks. Kept the M4 feature branch based on M3. Verified the independent M1 review patch in a separate checkout.

### Iteration 2 — 14/12/2026

Integrate main at `87e2f07` for PR #24 and retain both work logs. To check the session locking changes from M2 and M3, split request writing from response reading in the test helper `src/server/src/test/java/com/chatapp/server/TestClient.java`. In `ChatFlowTest`, hold a history query open in PostgreSQL, confirm that it is waiting, and require the recipient to receive the matching `MESSAGE_NEW` before releasing the query. Verify the original response afterwards and rerun the full reactor.

## 11. FINAL RESULT

M4 backend was implemented on 08/12/2026. On 14/12/2026 all 86 Maven tests passed after integrating main, including six TCP/PostgreSQL chat cases. The recipient received the push while its history request was still blocked. Status remains IN_PROGRESS pending the two-UserApp K3 check. See [feature verification](./chat-1-1-server.md).
