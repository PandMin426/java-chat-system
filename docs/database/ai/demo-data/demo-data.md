# demo-data (M11)

Demo data for the video, the screenshots in the report and the grader: `script/demo_data.sql`, and `script/create_db.sql` (= `schema.sql` + `demo_data.sql`, the one file handed in, Q9).

## How to load

Only into an EMPTY database. The script stops with an error if `users` already has rows.

```
createdb -U postgres chatdb
psql -U postgres -d chatdb -v ON_ERROR_STOP=1 -f script/create_db.sql
```

Dev databases: `schema.sql` then `demo_data.sql` gives the same result. To reload, `dropdb -U postgres chatdb` and start again (stop ChatServer first). After editing `schema.sql` or `demo_data.sql`, rebuild `create_db.sql` as its header (up to the first blank line) + `schema.sql` + `demo_data.sql`.

All dates are fixed (latest messages 10–17/12/2026), so the screens look the same on every machine.

## Accounts

Password = `Demo` + name with a capital letter + `2026` (`demo_an` / `DemoAn2026`).

| Username | Name | Note |
|---|---|---|
| `demo_admin` | Quản trị Demo | system ADMIN, AdminApp only |
| `demo_an` | Nguyễn Văn An | main account for the video |
| `demo_binh` | Trần Gia Bình | |
| `demo_chi` | Lê Mai Chi | |
| `demo_dung` | Phạm Tiến Dũng | |
| `demo_giang` | Võ Hương Giang | |
| `demo_hai` | Đặng Minh Hải | LOCKED (2 RESOLVED spam reports), login refused with `LOCKED` |
| `demo_khanh` | Bùi Ngọc Khánh | |
| `demo_linh` | Hoàng Diệu Linh | |
| `demo_nam` | Đỗ Hoàng Nam | made by the admin (`INTERNAL`, not counted in S15) |
| `demo_phuong` | Mai Thu Phương | |
| `demo_quan` | Lý Minh Quân | soft-deleted, login refused |
| `demo_son` | Trịnh Hải Sơn | |
| `demo_tam` | Ngô Thanh Tâm | sends spam; 2 PENDING reports |

## What each screen can show

| Excel row | Screen | Data |
|---|---|---|
| Admin 1.x, 2 | S11, S12 | 14 users with profile fields, one locked, one deleted; 235 logins over 03/2025–12/2026, 5 of them on 17/12 |
| Admin 3.1–3.4 | S13 | "Nhóm đồ án Java" (admin `demo_an`, 4 members), "CLB Guitar cuối tuần" (admins `demo_giang`, `demo_linh`, 5 members) |
| Admin 4.1–4.3 | S14 | 3 PENDING (on `demo_tam` ×2, `demo_nam`), 1 DISMISSED, 2 RESOLVED |
| Admin 5–6 | S15 | 6 self registrations in 2025 and 6 in 2026, different months |
| Admin 7 | S16 | every user except `demo_tam` has friends of friends |
| Admin 8–9 | S17 | logins in every month from 03/2025, messages in 2025 and 2026 |
| User 6–8 | S06, S07 | `demo_an`: 4 friends shown (the deleted one is hidden), 2 invitations in, 1 out |
| User 10 | S04 | `demo_tam` spammed `demo_an`, who has not reported yet: report live on video |
| User 11.1–11.3 | S04 | `demo_an` has 3 unread from `demo_dung` and 2 from `demo_tam` |
| User 11.6–11.7 | S08 | "báo cáo" matches 4 messages in 3 of `demo_an`'s chats |
| User 12.x | S05 | the two groups above; group messages are made in the app |

## Limits

- No group messages, devices or key epochs: group messages are ciphertext only the app can make. ChatServer (M9, PR #30) opens a key epoch for each group when a member logs in and registers a device, so log in with the members before opening S05.
- No blocks and no hidden or cleared messages; do these live.
- Rows mirror what the server writes (`ChatRepository.createPair`, `GroupService.create` on #29/#30). Recheck the group rows if #29/#30 change how groups are stored before they merge.

## Verification (17/12/2026, PostgreSQL 17 local)

| # | Check | Result |
|---|---|---|
| 1 | `schema.sql` + `demo_data.sql` on an empty DB, `ON_ERROR_STOP=1` | PASS |
| 2 | Running `demo_data.sql` again | PASS: refused with the "needs an empty database" error |
| 3 | `create_db.sql` alone on another empty DB | PASS: same row count in all 11 tables checked |
| 4 | 14 documented passwords vs. stored hashes (jBCrypt 0.4 `checkpw`) | PASS 14/14 |
| 5 | Registrations by year/month, distinct active users per month | PASS: 2025 and 2026 both have data |
| 6 | ChatServer (`main`) on the loaded DB, raw socket client | PASS: `demo_an` LOGIN ok, 4 chats with the unread counts above, `canReportSpam` true for `demo_tam`, 4 friends, 2 + 1 invitations, search 4 hits; `demo_hai` → `LOCKED`, `demo_quan` → `UNAUTHENTICATED` |
