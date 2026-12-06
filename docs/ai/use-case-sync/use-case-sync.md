# FEATURE — use-case-sync

| Field | Value |
|---|---|
| Feature name | `use-case-sync` |
| Created | 30/11/2026 |
| Last updated | 30/11/2026 |
| Owner(s) | Trang |
| Related plan | [plan.md](./plan.md) |

---

## 1. DESCRIPTION

Updates `docs/ai/requirements-analysis/use-case-specification.md` from v0.2 to v0.3 so it says the same thing as the agreed analysis doc (D1–D43, SD1–SD12). It fixes only the lines that contradicted that doc. Where the roadmap of 26/11/2026 was newer, or the doc said nothing, the user picked the option.

---

## 2. PURPOSE / USE CASE

- **Actor:** Team members (Minh for the server, Trang for UserApp/AdminApp) and the V2 report.
- **Trigger:** Repo use cases had drifted from the agreed doc: K3 still sent AdminApp through the server, forgot-password used username + email, 1-1 chat had sent/received labels, members could rename groups.
- **Goal:** One use-case spec that matches the agreed doc and the decisions taken on 30/11/2026, so code and the report follow the same rules.

---

## 3. RELATED CLASSES / FILES

| Action | File path | Role |
|---|---|---|
| CREATED | `docs/ai/use-case-sync/plan.md` | Plan with the comparison tables A (fixed), B (user's choice), C (checked, unchanged) |
| MODIFIED | `docs/ai/requirements-analysis/use-case-specification.md` | v0.3: header; K3; M2, M3, M4, M6, M20, M21, M22; SMTP actor; UC list (UC-23 actor, new UC-29); diagram; trace note; BR-06, BR-10; UC-02, UC-04, UC-06, UC-12, UC-15, UC-22, UC-23, UC-24, UC-26, UC-27, new UC-29; 6.5 intro; UC-30, UC-34, UC-35, UC-36; screens S05, D06; section 8 |
| MODIFIED | `docs/project_roadmap.md` | 02/12 forgot password by email only; Q7 decided (iteration 1). Reply shape, `ADMIN_ONLINE_USERS`, cut-down table wording (iteration 2) |
| MODIFIED | Claude Doc (agreed analysis, outside the repo) | Iteration 2, rev 177 → 187 (section 7) |
| CREATED | `docs/ai/use-case-sync/use-case-sync.md` | This document |
| MODIFIED | `docs/ai/work-log.md` | Session entries, 4 `DECISION` entries, tracker row `use-case-sync` |

What changed in the spec, by topic:

| Topic | Change | Source |
|---|---|---|
| AdminApp connection | K3, 6.5 intro, UC-30: AdminApp uses JDBC. M22, UC-34, UC-35: lock/delete writes the DB, then `ADMIN_KICK {userId, adminToken}` and wait for ACK; no ACK → error + retry; unlock is DB only | D1, D12, SD12 |
| Admin passwords | M3, M4, SMTP actor: no email from AdminApp. UC-36: admin reset sets `must_change_password`; UC-02 reminds after UC-04 or UC-36 | D6, D10, roadmap Q7 (decided 30/11) |
| Last group admin | M2, UC-34: choose a successor or close the group | D33 |
| Forgot password | M21, UC-04: email only; "Email không hợp lệ" for no/locked account; DB written after the mail is sent; `must_change_password`. UC-02 shows the reminder, UC-06 clears it | D9, SD3, user choice B5 |
| Block | BR-06: no friend requests either way. UC-12: blocked user only sees the friend disappear | SD4, SD5 |
| 1-1 chat | UC-15: `SEND_MESSAGE`, push `MESSAGE_NEW`, unread count instead of sent/received label | SD6, D24 |
| Group permissions | BR-10, UC-23 actor: only admins rename. UC-23 adds the server-side check | D32, SD10 |
| Group events | UC-23, UC-24, UC-26: no "system line"; `GROUP_UPDATED` / `GROUP_REMOVED_YOU` | SD10 |
| Group creation | UC-22: empty name disables "Tạo nhóm"; server error when fewer than 2 valid members | SD9 |
| Group add member | UC-24: no adding someone in a block relation | D20 |
| Group chat | UC-27: `SEND_MESSAGE` (ciphertext), `MESSAGE_NEW` | SD9, SD11 |
| Leave group | M20 + new UC-29 (D06 transfer dialog, close group if no successor); UC list, diagram, trace note, S05, D06 | D33, roadmap 26/11, user choice B2 |
| Open questions | M7, M12, M15, M18 marked decided (D22, D18, D25, D32); M17 still open | user choice B6 |

Kept unchanged by user choice: unblock and "Đã chặn" tab (B1, roadmap 26/11); Online column and filter in M1/UC-31 (iteration 1, the first version dropped them and was reverted).

`docs/project_roadmap.md` (iteration 1): 02/12 forgot password = email only (D9); Q7 row and the 02/12 "chốt Q7" line marked decided.

---

## 4. DATA AND PROTOCOL

### Database changes
N/A - documentation only; `script/` is untouched. The spec now names existing columns (`must_change_password`, `closed_at` via D33).

### Socket messages
N/A - no code. The spec now names these existing commands from the agreed doc / roadmap instead of old names:

| Message / command | Direction | Payload format | Response |
|---|---|---|---|
| `SEND_MESSAGE` (was `PRIVATE_MSG`, `GROUP_MSG`) | UserApp -> Server | per `protocol.md` | reply with the same `type`, `{type, reqId, ok, payload \| error}` |
| `MESSAGE_NEW`, `GROUP_UPDATED`, `GROUP_REMOVED_YOU`, `GROUP_CLOSED` | Server -> UserApp (push) | per `protocol.md` | none (push) |
| `ADMIN_KICK {userId, adminToken}` | AdminApp -> Server | the only AdminApp socket command | ACK |

---

## 5. HOW TO RUN / TEST

### Prerequisites
- Git Bash in the repo root, branch `docs/use-case-sync`.

### How to run
```bash
git diff --stat main
git diff --word-diff=plain -U0 docs/ai/requirements-analysis/use-case-specification.md
```

### How to test

| # | Test steps | Expected result | Result |
|---|---|---|---|
| 1 | Read every hunk of the word diff against tables A and B of `plan.md` | Each hunk maps to one row; no other line changed | PASS |
| 2 | `grep -c` in the spec for `PRIVATE_MSG`, `GROUP_MSG`, `"Đã gửi" vs`, `tên ghép`, `tên đăng nhập + email`, `tên đăng nhập và email`, `lâu năm nhất`, `Mọi client đi qua server`, `dòng hệ thống`, `Đã khóa / Bỏ qua`, `U3, A1d`, `Giống UC-02` | 0 each; `ADMIN_KICK` on K3, M22, 6.5, UC-34, UC-35; roadmap has 0 `tên đăng nhập + email` | PASS |
| 3 | `git diff --stat main` | Only the 5 files of plan section 7 | PASS |
| 4 | `git log -1`, `git ls-remote origin docs/use-case-sync`, `gh pr list --head docs/use-case-sync` | Author JuliaTrang, no co-author line, branch on origin, no PR | Checked after commit, result in `work-log.md` |

---

## 6. TECHNICAL NOTES

- One targeted edit per row; wording style, numbering and table layout of the spec kept. New UC number 29 was free between UC-28 and UC-30.
- Dated notes "(cập nhật 30/11/2026)" were added where a decision changed (K3, M1, M20), the same way the file already marked 20/11/2026 updates.
- Networking: the spec keeps plain TCP + JSON lines (`java.net.Socket`); no WebSocket.

### Changes from the original plan
Iteration 1 (30/11): B3 reverted (Online kept), B4 applied (Q7 decided), roadmap 02/12 and Q7 lines fixed.
Iteration 2 (30/11): baseline set to roadmap + Claude Doc; the 9 conflicts between them fixed as approved (details in section 7); use-case K3, M1, 6.5, UC-31 name `ADMIN_ONLINE_USERS`.

---

## 7. KNOWN ISSUES / LIMITATIONS

- Not changed here, still contradicting the baseline: Minh's `protocol.md` draft (AdminApp over socket, `RESET_PASSWORD` with username + email, `BLOCK_USER` push only to the blocker, no `ADMIN_ONLINE_USERS`; listed in the PR #10 comment).
- Iteration 2 (30/11): baseline = roadmap + Claude Doc. Claude Doc rev 177 → 187: section 4 reply shape, config keys (`chat.*`, `admin.token`, `llm.api-key`…), `UNBLOCK_USER`, `GET_BLOCKED`, `GET_GROUP_MEMBERS`, `ADMIN_ONLINE_USERS`; D6, D42; SD2 login result; SD6 note; SD8 key name; Gson → Jackson (D2, section 9); admin login in the audit list (7.1); unblock and leave group removed from section 8. Roadmap: reply shape and admin socket commands in the integration contract, `ADMIN_ONLINE_USERS` in the architecture, S11, KickClient and 03/12 tasks; cut-down table names the use case instead of "UC-12".
- Resolved in iteration 2: the S11/UC-31 Online column gets its data from the new `ADMIN_ONLINE_USERS {adminToken}` command (roadmap integration contract, Claude Doc D42 and section 4). `protocol.md` still has to add it.
- Feature branches (`auth-ui`, `friend-ui`, `chat-1-1-ui`, `socket-client`, `create-protocol`) carry the older roadmap 3e2258b, whose 02/12 row still says username + email; they pick up the fix when rebased on `main`.
- `docs/ai/requirements-analysis/requirements-analysis.md` line 49 still names `PRIVATE_MSG`, `GROUP_MSG` (history of that feature; left unchanged).
