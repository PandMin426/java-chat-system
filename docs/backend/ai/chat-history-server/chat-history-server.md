# FEATURE — chat-history-server (M6)

| Field | Value |
|---|---|
| Feature name | `chat-history-server` |
| Created | 08/12/2026 |
| Last updated | 14/12/2026 |
| Server implementation | Minh |
| M6 and T8 integration | Trang, per [tracking](../../../tracking.md) |
| Related plan | [M6 plan and acceptance checks](./plan.md) |

## 1. DESCRIPTION

M6 lets users hide private messages, clear their view of a private conversation, search visible history and load messages around a search result. The server uses the caller's stored visibility rules for both the new commands and M4 history.

## 2. PURPOSE / USE CASE

Private-chat users can select messages to hide, clear history on their side, and search from a chat or across chats. Selecting a result loads the visible messages around it. These operations cover the history and search part of K4. [Roadmap](../../../project_roadmap.md)

## 3. RELATED CLASSES / FILES

| File | Role |
|---|---|
| `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | M6 command names |
| `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Clear, search and jump response records |
| `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Routes and validates M6 requests |
| `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Membership, write ordering, search pages and anchor windows |
| `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | Atomic hiding, clear cutoff, visible search and message lookup |
| `src/server/src/test/java/com/chatapp/server/ChatHistoryFlowTest.java` | TCP and PostgreSQL integration checks |
| `docs/backend/protocol.md`, `docs/ai/work-log.md` and this feature directory | Protocol coverage, work log and plan |

## 4. DATA AND PROTOCOL

The server uses the existing `message_hidden` rows for individual messages and `conversation_members.cleared_through_message_id` for history clearing. [Schema](../../../../script/schema.sql)

| Command | Behavior |
|---|---|
| `HIDE_MESSAGES` | A valid batch writes hide rows for the caller. A repeated hide leaves the same rows in place. Any ID outside the conversation fails the batch. |
| `CLEAR_HISTORY` | Returns the caller's server timestamp and the largest stored message ID at the cutoff. An empty conversation returns a null cutoff. |
| `SEARCH_MESSAGES` | Returns visible matches and their peers in descending ID order. `totalMatches` counts results across all pages and an exclusive `nextBeforeMessageId` continues the same search. |
| `LOAD_AROUND` | Returns the anchor exactly once in ascending ID order. For an even limit, the extra slot goes to a newer message. Either side can have fewer messages near a history boundary. |

See the [socket protocol](../../protocol.md) for request and response examples.

## 5. HOW TO RUN / TEST

Use JDK 21 and PostgreSQL 17 with a disposable database initialized from `script/schema.sql`. Set `$testConfig` to a properties file containing `db.url`, `db.user`, `db.password` and a free nonzero `chat.port`.

```powershell
.\mvnw.cmd -B "-Dchat.config=$testConfig" verify
```

After integrating main at `7cffe39` on 14/12/2026, Maven `clean verify` passed all 99 tests on PostgreSQL 17.11 with zero failures, errors or skips. This includes all six `ChatHistoryFlowTest` cases and all six `ChatFlowTest` cases. See section 9 of the [plan](./plan.md) for individual checks.

For the UserApp check, connect two UserApps to the TCP server. Hide one or more messages on A, find a visible message, jump to it and load in both directions. Clear A's history and verify B still sees the old messages. Send another message and verify that both can see it.

## 6. TECHNICAL NOTES

- Clear and send share a user row lock. The latest committed message at that point sets the cutoff, including messages the caller previously hid.
- Search uses PostgreSQL's Unicode case conversion with `pg_c_utf8` and a literal substring match. Vietnamese letters match across case, while percent and underscore retain their literal meaning.
- Search and jump read a consistent PostgreSQL snapshot. Both use the same per-user visibility predicate as M4. Existing history cursors continue from the first and last message IDs in the jump window.
- The feature uses plain Java sockets.

## 7. KNOWN LIMITATIONS

The K4 history and search scenario still needs verification on two UserApps connected to the TCP server after T8 integration. LLM acceptance is part of M7.
