# PLAN — chat-history-server (M6)

| Field | Value |
|---|---|
| Feature name | `chat-history-server` |
| Created | 08/12/2026 |
| Owner | Minh |
| Status | `IN_PROGRESS` |
| Plan approved by user | YES (08/12/2026) |

## 1. SUMMARY

Extend M4 private chat with per-user message hiding, history clearing, message search and loading around a search result. Apply the same visibility rules to history, search, read markers, sidebar previews and unread counts. These commands cover the history and search portion of checkpoint K4. [Roadmap](../../../project_roadmap.md)

## 2. INPUT / OUTPUT

| Request | Required or optional input | Success payload |
|---|---|---|
| `HIDE_MESSAGES` | `conversationId`, nonempty `messageIds` array with distinct positive IDs | `{}` |
| `CLEAR_HISTORY` | `conversationId` | `clearedAt`, nullable `clearedThroughMessageId` |
| `SEARCH_MESSAGES` | `q`, optional `conversationId`, `beforeMessageId`, `limit` | `items` of `{message, peer}`, `nextBeforeMessageId`, `totalMatches` |
| `LOAD_AROUND` | `conversationId`, `messageId`, optional `limit` | `anchorMessageId`, `items` |

Use the M4 JSON-line envelopes and existing session checks. Invalid input returns `VALIDATION`. Out-of-scope conversation and message IDs return `NOT_FOUND`. Apply the protocol's default page size of 50 and allowed range of 1–50. [Socket protocol](../../protocol.md)

## 3. SCOPE

This milestone implements the four commands for private conversations and verifies their effect on existing M4 reads. Trang owns the UserApp screens that consume the commands. Group history and K4's LLM scenario follow the group and M7 milestones.

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| Type | Decision | Status |
|---|---|---|
| Base | Start from M4 commit `f81e443` on `feature/chat-history-server`. | CONFIRMED |
| Visibility | Existing membership and message visibility decide read access. A block continues to affect sending under M4 while preserving access to previous history. | CONFIRMED BY PROTOCOL |
| Clear cutoff | Use the largest stored message ID, including messages already hidden by the caller. An empty conversation uses a null cutoff. | CONFIRMED BY PROTOCOL |
| Integration | Use two TCP test clients first. Run the UserApp part of K4 once the relevant screens use the real TCP transport. | PLANNED |

## 5. APPROACH

| Step | Action | Verify |
|---|---|---|
| 1. Reuse the M4 entry point | Add M6 types, response records and strict payload parsing to `ChatHandler`. Reuse the authenticated session and private conversation membership checks. | Reject guest requests, invalid IDs, unsupported fields and nonmember access. Verify the existing M4 commands still run. |
| 2. Hide selected messages | Validate every distinct ID against the caller's underlying access to the requested conversation. Include previously hidden or cleared messages in this validation. Insert the caller's `message_hidden` rows in one transaction and reuse the unique key for repeat requests. | Hide multiple messages and repeat the request. Include one foreign ID in a batch and check the entire batch leaves the database unchanged. The other participant's history stays visible. |
| 3. Clear a history snapshot | Take a user row lock shared with M4's ordered pair locks on send. In that transaction record the largest committed message ID and server time on the caller's membership, using a null cutoff for an empty chat. UserApp reloads the state if the response is lost because a second clear can include newer messages. | Test both send/clear orderings, empty chats and independent caller/peer history. Check that previews and unread counts reflect the same cutoff and that a message sent after it is visible. |
| 4. Search visible messages | Reuse the Q01-style visibility predicates for scoped and global private search. Trim `q` and match case-insensitive literal substrings. Validate `beforeMessageId` against the same visible search results. Count all matches before the cursor and page limit are applied. Return descending IDs and a next cursor when more results exist. | Check mixed case, literal percent and underscore, empty keywords, hidden/cleared and foreign messages, stable totals, and exclusive paging. Check the peer field for sent and received messages. |
| 5. Load around an anchor | Validate the anchor with the M4 visibility filter. Of the remaining slots, reserve the smaller half for older messages and the larger half for newer messages. Return available messages in ascending ID order with the anchor included once. | With limit 4, expect one older message, the anchor and two newer messages when available. Check missing neighbors and invalid anchors. Use the first and last IDs to fetch older and newer pages through `LOAD_HISTORY`. |
| 6. Run the K4 history scenario | Add a PostgreSQL-backed `ChatHistoryFlowTest`. Exercise both participants, re-run `ChatFlowTest`, and record the verified protocol coverage. | A hides selected messages, searches and jumps to a visible result, then clears their history. B retains the old messages. Both see a new message. Repeat on real UserApp when integrated. |

**Alternative considered.** Keep clearing as a single per-user cutoff. Writing a separate hide row for every historical message would grow with the size of each cleared history.

## 6. FILES TO CREATE / MODIFY

The server paths below use `src/server/src/main/java/com/chatapp/server/` as their root.

| Action | File | Purpose |
|---|---|---|
| Modify | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java`, `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Wire command names and result shapes. |
| Modify | `handler/ChatHandler.java`, `service/ChatService.java`, `repository/ChatRepository.java` | Validation, membership, transaction ordering and visibility queries. |
| Create | `src/server/src/test/java/com/chatapp/server/ChatHistoryFlowTest.java` | TCP and PostgreSQL acceptance and regression checks. |
| Create / maintain | `docs/backend/ai/chat-history-server/plan.md`, `docs/backend/ai/chat-history-server/chat-history-server.md`, `docs/ai/work-log.md` | Plan, implementation notes and verification. |
| Modify after verification | `docs/backend/protocol.md` | Mark the verified private command coverage. |

## 7. DEPENDENCIES

Reuse M4's `ChatHandler`, `ChatService`, `ChatRepository`, TCP `TestClient` and role/session checks. Use the existing PostgreSQL tables and indexes, including `message_hidden` and the per-user clear cutoff. [Schema](../../../../script/schema.sql) · [SQL Q01](../../../../script/queries.sql)

## 8. RISKS

| Risk | Mitigation |
|---|---|
| A failed hide batch writes a subset | Validate every ID and write the batch in one transaction. |
| A racing send is skipped or included on the wrong side of the clear cutoff | Order clear and send via their shared database row lock and test both orderings. |
| History, search or the sidebar disagree on visibility | Use a shared visibility filter and exercise the same conversation through each read command. |
| Paging jumps over or repeats the anchor | Use exclusive ID cursors and verify both directions after loading around a result. |

## 9. SUCCESS CRITERIA AND VERIFICATION

| Criterion | How to verify | Result |
|---|---|---|
| Hide and clear affect only the caller | Run `ChatHistoryFlowTest` with two participants, mixed-access batches, empty history and a concurrent send. | PASS |
| Search and jump share history visibility | Compare search pages and both history directions after hiding and clearing messages. Test literal wildcard characters and invalid cursors. | PASS |
| Maven regression passes with PostgreSQL | Configure a disposable database initialized from `script/schema.sql` and a free nonzero TCP port. Run `.\mvnw.cmd -B "-Dchat.config=$testConfig" verify`. Confirm both history flow tests ran with zero failures, errors and skips. | PASS |
| UserApp K4 history and search scenario passes | Use two UserApps connected to the TCP server. Hide, find, jump and clear on A, then verify B still sees the old messages and both see a new message. | NOT RUN |

## 10. ITERATION LOG

Initial plan recorded on 08/12/2026.

### Iteration 1 — 08/12/2026

Search uses PostgreSQL 17's `pg_c_utf8` collation for locale-independent Unicode case conversion. This preserves case-insensitive Vietnamese matching when the database default locale is C. The two clear/send race tests hold dependent database rows to force and verify both lock orderings.

## 11. FINAL RESULT

M6 backend implemented on 08/12/2026. Maven verify passed all 86 tests on PostgreSQL 17.11, including six M6 and five M4 flow cases. The two-client K4 history and search scenario passed over TCP. UserApp verification remains pending. See [feature verification](./chat-history-server.md).
