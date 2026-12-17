# PLAN — demo-data

| Field | Value |
|---|---|
| Feature name | `demo-data` (M11) |
| Created | 17/12/2026 |
| Owner(s) | Trang (moved from Minh on 12/12) |
| Status | `DONE` |
| Plan approved by user | YES (17/12/2026) |

---

## 1. SUMMARY

`script/demo_data.sql` grows from the M2 minimum (1 admin + 3 users) to a data set that lets every Excel row in tracking §1.5 be shown on a fresh database: users spread over two years, logins over many months, a friend graph with friends of friends, private chats with history, spam reports and two groups. `script/create_db.sql` is the one file handed in (Q9): `schema.sql` followed by `demo_data.sql`.

---

## 2. INPUT / OUTPUT

### Input
- An empty PostgreSQL 17 database (for example `chatdb`) after `script/schema.sql`, or an empty database for `script/create_db.sql`.

### Output / Expected result
- 14 accounts: `demo_admin` + 13 users. The 4 existing logins keep their passwords; new users follow the same pattern (`demo_dung` / `DemoDung2026`). One user is `LOCKED` (`demo_hai`), one is soft-deleted (`demo_quan`), one was made by the admin (`INTERNAL`).
- `created_at` spread over 2025 and 2026 (S15 chart, Excel admin 5–6); `login_history` spread over the months each user existed (S12, S17 chart, admin 2, 8–9).
- Friendships where `demo_an`'s friends have their own friends (S16, admin 7); 2 PENDING requests to `demo_an` and 1 from `demo_an` (user 7.1–7.2).
- 10 PRIVATE conversations with 36 text messages (user 11.1–11.7): history to scroll and search, the word "báo cáo" in several chats (11.7), unread messages for `demo_an` (11.2), spam messages from `demo_tam` that `demo_an` can still report live (user 10).
- Spam reports: 3 PENDING, 1 DISMISSED, 2 RESOLVED (the reason `demo_hai` is locked), each backed by an earlier incoming message (S14, admin 4).
- 2 GROUP conversations with members only, one with two group admins (S13, admin 3). No group messages, keys or devices.
- Matching `admin_audit_log` rows for the lock, the soft delete and the handled reports.

---

## 3. SCOPE

### In scope
- Rewrite `script/demo_data.sql` with explicit IDs, sequence alignment at the end (same idiom as `seed.sql`), a guard that refuses a non-empty `users` table, and a fixture check block.
- Create `script/create_db.sql` = header + `schema.sql` + `demo_data.sql` (both bodies unchanged).
- Update the README/roadmap line that says how to load demo data, only where it is now wrong.

### Out of scope
- Group messages, `e2ee_devices`, `group_key_epochs`, `group_key_grants` (ciphertext must come from the app; tracking M11 "Không làm"). Groups to chat in on video are made in the app.
- Large or random data, a generator script (tracking M11 "Không làm").
- Changing `schema.sql`, `seed.sql`, `queries.sql` or any Java code.
- `CREATE DATABASE` inside the script (the grader makes an empty database first, as in roadmap step 2).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | Group rows follow what `GroupService.create` (PR #29/#30) writes: `conversations` GROUP + `conversation_members` + `membership_periods` GROUP, creator `ADMIN`, at least 3 members. No epoch is seeded: `GroupKeyService.register` opens a PENDING epoch for every open group when a member registers a device at first login, so seeded groups get keys the same way as app-made ones. | CONFIRMED |
| 2 | ASSUMPTION | PRIVATE rows follow `ChatRepository.createPair`/`insertMessage`: 2 members, 2 PRIVATE periods, `text_content` only; `last_read_message_id` set so only the chosen messages are unread. | CONFIRMED |
| 3 | ASSUMPTION | A spam report needs an earlier PRIVATE message from the reported user to the reporter (`can_report` in `ChatRepository`, check in `seed.sql`). | CONFIRMED |
| 4 | QUESTION | `demo_data.sql` today can run again on a database that already has users (`ON CONFLICT DO NOTHING`). The full set references its own IDs, so the plan makes it refuse a non-empty `users` table: to reload, drop and recreate `chatdb`, then run `schema.sql` + `demo_data.sql` (or just `create_db.sql`). OK? Answer 17/12: yes, empty database only. | RESOLVED |
| 5 | QUESTION | Data dates are fixed (latest messages 10–17/12/2026), not relative to `now()`, so screenshots and the video match the report. OK? Answer 17/12: yes, fixed dates. | RESOLVED |

---

## 5. APPROACH

### Step 1: Users, logins, friends
- **Action:** 14 users with profile fields, BCrypt hashes made with the project's jBCrypt 0.4 (`Passwords.hash`), `created_at` over 2025–2026; `login_history` built with `generate_series` per month from `created_at` to 17/12/2026 (stopping at lock/delete), a fixed rule picks the days; friendships and friend requests.
- **Verify:** load on a fresh test DB; S15/S17 queries in `queries.sql` (Q-report section) return rows in both years; every user's BCrypt hash checks against its documented password.

### Step 2: Private chats, reports, groups, audit
- **Action:** 10 PRIVATE conversations and their messages, read pointers, 6 spam reports, 2 groups, audit rows; then setval for every identity used and a `DO` block that fails if a group has < 3 members or no ADMIN, a report has no earlier incoming message, or a login falls outside the user's lifetime.
- **Verify:** the whole script runs in one transaction without error; the check block passes.

### Step 3: `create_db.sql` and a real run
- **Action:** concatenate into `create_db.sql`; start ChatServer (`main`) on the test DB and log in over the socket as `demo_an`.
- **Verify:** `create_db.sql` loads into a second empty DB with the same row counts; LOGIN succeeds for `demo_an`, fails for `demo_hai` (locked) and `demo_quan` (deleted); conversation and friend lists for `demo_an` match the seed.

### Alternatives considered
- Keep `ON CONFLICT DO NOTHING` and look rows up by username: works on dirty DBs but every message/period insert becomes a sub-select, much harder to read and check; dev DBs are cheap to recreate.
- Seed group messages with fake ciphertext: the app could not decrypt them and S05 would show errors on video.

---

## 6. FILES TO CREATE / MODIFY

| Action | File path | Description |
|---|---|---|
| MODIFY | `script/demo_data.sql` | Full demo set described in section 2 |
| CREATE | `script/create_db.sql` | `schema.sql` + `demo_data.sql` in one file to hand in |
| MODIFY | `README.md`, `docs/project_roadmap.md` | Only the lines on loading demo data, if they are now wrong |
| CREATE | `docs/database/ai/demo-data/demo-data.md` | Accounts, what each Excel row can show, how to reload |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress row |

---

## 7. DEPENDENCIES

### Libraries / frameworks
- PostgreSQL 17 (`psql`), jBCrypt 0.4 already in the build (hashes only).

### Depends on other features
- M2–M6 (`main`): table shapes used by login, friends and private chat.
- M8/M9 (PR #29/#30): group row shape and key epoch start at login (assumption 1).

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (no networking code at all).
- [x] No WebSocket library or API is used.

---

## 8. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| #29/#30 change how groups are stored before merge | MEDIUM | Rows copy `GroupService.create`; recheck after they merge |
| Seeded group without an epoch breaks S05 before a member logs in | LOW | Members always log in before opening S05; note it in `demo-data.md` |
| A report query or chart filters by something the seed does not set | LOW | Run the `queries.sql` report queries on the loaded DB |

---

## 9. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | `schema.sql` + `demo_data.sql` load into an empty DB without error | `psql -v ON_ERROR_STOP=1` on a fresh `chat_m11_test` | PASS |
| 2 | Running `demo_data.sql` again is refused with a clear message | second run on the same DB | PASS |
| 3 | `create_db.sql` alone gives the same row counts | load into a second empty DB, compare `count(*)` per table | PASS |
| 4 | Every documented password matches its hash | jBCrypt 0.4 `checkpw` (what `Passwords.verify` calls) over the 14 pairs | PASS |
| 5 | Registrations and active users show in 2025 and 2026, per month | report queries grouped by month | PASS |
| 6 | Real login: `demo_an` OK with chats, friends, requests; `demo_hai` and `demo_quan` refused | ChatServer from `main` on the test DB, socket client | PASS |

---

## 10. ITERATION LOG

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 11. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 17/12/2026 |
| Commit message to use | `feat(demo-data): seed full demo data and add create_db.sql` |
| Notes | 14 users, 235 logins, 15 friendships, 3 PENDING invitations, 10 PRIVATE + 2 GROUP conversations, 36 messages, 6 spam reports, 10 audit rows. Added during coding (same approach): one login just before each sender's first message of a day, and a check that no message precedes its sender's first login. Not done: group messages/keys, blocks, hidden or cleared messages. Results and accounts in demo-data.md. |

---
*Feature description: [demo-data.md](./demo-data.md)*
