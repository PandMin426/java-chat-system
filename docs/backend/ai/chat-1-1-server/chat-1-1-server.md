# FEATURE — chat-1-1-server

| Field | Value |
|---|---|
| Feature name | `chat-1-1-server` |
| Created | 08/12/2026 |
| Last updated | 14/12/2026 |
| Owner | Minh |
| Related plan | [M4 implementation and verification](./plan.md) |

## 1. DESCRIPTION

Authenticated UserApp accounts can open a private conversation, send text over TCP and read stored history. Each user has an independent unread count and read marker.

## 2. PURPOSE / USE CASE

A user opens a chat with another eligible account. The recipient gets a live notification while online and can recover missed messages and the unread count after reconnecting. This is the server flow for [checkpoint K3](../../../project_roadmap.md).

## 3. RELATED CLASSES / FILES

| Action | File | Role |
|---|---|---|
| Created | `src/common/src/main/java/com/chatapp/common/protocol/dto/ChatDto.java` | Conversation, message, history and read-state payloads |
| Modified | `src/common/src/main/java/com/chatapp/common/protocol/MessageType.java` | M4 command and push names |
| Created | `src/server/src/main/java/com/chatapp/server/handler/ChatHandler.java` | Session checks, payload validation and response dispatch |
| Created | `src/server/src/main/java/com/chatapp/server/service/ChatService.java` | Eligibility, transactions and cursor handling |
| Created | `src/server/src/main/java/com/chatapp/server/repository/ChatRepository.java` | SQL for private conversations, visibility and read state |
| Modified | `src/server/src/main/java/com/chatapp/server/service/PushService.java` | Delivery to the current eligible recipient session |
| Created | `src/server/src/test/java/com/chatapp/server/ChatFlowTest.java` | Integration tests with real TCP and PostgreSQL |
| Created | `docs/backend/ai/chat-1-1-server/plan.md` and this document | Plan, verification and handoff |
| Modified | `docs/backend/protocol.md` and `docs/ai/work-log.md` | Verified command coverage and progress |

## 4. DATA AND PROTOCOL

M4 uses the existing `conversations`, `conversation_members`, `membership_periods`, `messages` and `message_hidden` tables. Initialize an integration database with [script/schema.sql](../../../../script/schema.sql).

| Wire type | Direction | Request or push payload | Success payload |
|---|---|---|---|
| `OPEN_CONVERSATION` | Client → server | `peerUserId` | `conversation, created` |
| `GET_CONVERSATIONS` | Client → server | Optional `conversationType, conversationId, page, pageSize` | `items, page, pageSize, totalItems` |
| `SEND_MESSAGE` | Client → server | `conversationId, conversationType: PRIVATE, text` | `message` |
| `LOAD_HISTORY` | Client → server | `conversationId`, optional `beforeMessageId` or `afterMessageId`, optional `limit` | `items, nextBeforeMessageId, nextAfterMessageId, unreadCount` |
| `MARK_READ` | Client → server | `conversationId, messageId` | `lastReadMessageId, unreadCount` |
| `MESSAGE_NEW` | Server → recipient | `message` | Push delivered after commit |

See the [socket protocol](../../protocol.md) for wire examples.

## 5. HOW TO RUN / TEST

Use JDK 21 and PostgreSQL. Point `$testConfig` to an integration properties file with `db.url`, `db.user`, `db.password` and a free, nonzero `chat.port`. Use a disposable database because the suite seeds data and temporarily adds a constraint to test rollback.

```powershell
.\mvnw.cmd -B "-Dchat.config=$testConfig" verify
```

| Check | Result |
|---|---|
| Concurrent opens and sends, access control, live push and rollback | PASS |
| Offline recovery, unread counts, visibility, cursors and monotonic read state | PASS |
| Delivery during a blocked history request | PASS. PostgreSQL confirmed that the recipient's `LOAD_HISTORY` was waiting for a lock on `message_hidden`. The recipient received the matching `MESSAGE_NEW` before the lock was released and the original response afterwards. |
| Full Maven reactor against PostgreSQL 17.11 | PASS on 14/12/2026 after integrating main at `87e2f07`. All 86 tests passed, including six `ChatFlowTest` cases, with zero skips. |
| K3 with two UserApps | NOT RUN. The regression above uses two TCP test clients. |

For UI acceptance, launch two UserApps against the TCP server as A and B. Send one message from A and read it on B. Log out B, send a second message from A, then log B back in. Check for the missed message and an unread badge of 1. Open the chat and verify the badge clears.

## 6. TECHNICAL NOTES

- Open and send take user row locks in ascending user-ID order, matching M3 block operations. The pair lock also serializes message commits within each private conversation.
- The server constructs sender identity and timestamp from the session and database. It schedules the push after the transaction and sender response. The recipient can recover the persisted message after reconnecting.
- Unread counts exclude the caller's own messages and use the same hidden and cleared visibility rules as history. An atomic `GREATEST` update keeps read markers monotonic.
- The feature uses plain Java sockets. The existing message enum and push service carry the new wire types.

## 7. KNOWN LIMITATIONS

This release covers private conversations. Group commands and the GUI checkpoint track separate work in the roadmap.
