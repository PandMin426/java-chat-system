# PLAN — use-case-sync

| Field | Value |
|---|---|
| Feature name | `use-case-sync` |
| Created | 30/11/2026 |
| Owner(s) | Trang |
| Status | `DONE` |
| Plan approved by user | YES (30/11/2026) |

---

## 1. SUMMARY

Brings `docs/ai/requirements-analysis/use-case-specification.md` (v0.2, 08/11/2026) in line with the agreed analysis doc (Claude Doc *Đồ án Java – Hệ thống Chat: Phân tích nghiệp vụ & Sequence Diagram*, D1–D43, SD1–SD12). Only the lines that contradict the agreed doc are changed; points where the use case or the roadmap (26/11/2026) are newer than the agreed doc are listed separately for the user to choose. Docs-only: no Java code, no schema change.

---

## 2. INPUT / OUTPUT

### Input
- Agreed analysis doc: https://claude.ai/artifact/ESt4Y7zExV4imnJix5weSL (read in full, rev 177: sections 2–9).
- `docs/ai/requirements-analysis/use-case-specification.md` (v0.2, read in full).
- `docs/project_roadmap.md` (26/11/2026: architecture, Q1–Q9, integration contract, timeline).
- `docs/database/design-baseline.md` §9.4 and `docs/ai/db-fe-conflict-fix/diff.md` (A3, A4, B1, C5) as supporting evidence.
- Minh's protocol draft `origin/feature/create-protocol:docs/backend/protocol.md` (PR #10), reference only.
- Decisions given by the user in the request (not asked again):
  1. AdminApp talks to the database over JDBC (D1). Locking/deleting a user = AdminApp writes the DB, then sends `ADMIN_KICK {userId, adminToken}` to ChatServer and waits for an ACK (D12, SD12). Only `ADMIN_KICK` goes over the socket.
  2. Reply shape follows the protocol: the reply reuses the request `type`, `{type, reqId, ok, payload | error}`; not `{type:"RESPONSE", data}` from section 4 of the agreed doc.
  3. Forgot password follows D9 + SD3: email only; no account or locked account → "Email không hợp lệ"; DB is written only after the mail is sent; `must_change_password` is set and the user is reminded to change it after login.
  4. 1-1 chat has no "Đã gửi / Đã nhận" label; only an unread count (SD6, D24).

### Output / Expected result
- `use-case-specification.md` v0.3 dated 30/11/2026, where every row of table A in section 5 is applied, and every row of table B is applied as the user chooses.
- `docs/ai/use-case-sync/use-case-sync.md` describing what was actually changed.
- `docs/ai/work-log.md`: session entries, 4 `DECISION` entries, tracker row `use-case-sync`.
- One commit on branch `docs/use-case-sync` (from `main`), authored by the user, pushed; no PR.

---

## 3. SCOPE

### In scope
- Rows of `use-case-specification.md` listed in table A (and table B per the user's choice), keeping the file's wording style, numbering and structure.
- Version/date line at the top of the file.

### Out of scope
- The agreed Claude Doc itself, `project_roadmap.md`, `protocol.md` (Minh's draft), `design-baseline.md`, FE code. Conflicts found there are logged as `NOTE` only (section 8).
- Rewording lines that already match the agreed doc (table C), even if the wording differs slightly.
- Opening a PR (the user asked for push only).

---

## 4. ASSUMPTIONS AND OPEN QUESTIONS

| # | Type | Description | Status |
|---|---|---|---|
| 1 | ASSUMPTION | The comparison table is written in Vietnamese because it quotes the Vietnamese use-case file; the rest of this plan is English as the template requires (same as `db-fe-conflict-fix`). | UNCONFIRMED |
| 2 | ASSUMPTION | The request says "DECISION cho 3 quyết định ở trên" but lists 4 decisions; one `DECISION` entry is logged per listed decision (4 entries). | UNCONFIRMED |
| 3 | ASSUMPTION | Commit message follows Rule 4: `feat(use-case-sync): align use-case spec with the agreed analysis doc`, with no `Co-Authored-By` line (user's instruction). | UNCONFIRMED |
| 4 | QUESTION | Table B rows B1–B6: which option for each? User answered "ok sửa file đi" (30/11/2026), read as the recommended (bold) option of every row: B1 (a), B2 (b), B3 (a), B4 (b), B5 (a), B6 (a). | RESOLVED |
| 5 | ASSUMPTION | After the spec edit, the user also asked to update the review comment on PR #10 to match and keep it short and to the point. That comment lives on GitHub, not in the repo, so it is outside the file list of section 7 and does not change any repo file. | CONFIRMED |

---

## 5. COMPARISON TABLES

### A. Lệch với tài liệu chốt → sửa theo tài liệu chốt

| # | Mục / UC trong use-case | Nội dung hiện tại | Tài liệu chốt nói gì | Đề xuất sửa |
|---|---|---|---|---|
| A1 | Đầu file, dòng "Phiên bản" | `0.2 — đã chốt K1, K3, K4, K5 (08/11/2026); M7, M12, M15, M17, M18 chờ trả lời` | — | `0.3 — 30/11/2026: đồng bộ với tài liệu phân tích đã chốt (D1–D43, SD1–SD12)`; phần "chờ trả lời" theo lựa chọn B6. Thêm dòng "Ngày cập nhật: 30/11/2026" dưới "Ngày lập". |
| A2 | 1.1 K3 (cột Đề xuất) | "Mọi client đi qua server (socket thuần) → khóa tài khoản có thể ngắt kết nối user ngay lập tức" | D1: UserApp ↔ ChatServer ↔ DB; AdminApp ↔ DB qua JDBC. D12, SD12: AdminApp ghi DB rồi gửi `ADMIN_KICK`. Mục 4: admin.jar đọc `db.*` + `server.host/port` | Giữ "3 jar + 1 config.properties dùng chung" và câu về API key/SMTP chỉ ở server. Thay câu "Mọi client đi qua server…" bằng: "`user.jar` chỉ nói chuyện với server (socket thuần); `admin.jar` nối thẳng CSDL bằng JDBC và chỉ gửi `ADMIN_KICK {userId, adminToken}` tới server khi khóa/xóa user để ngắt kết nối ngay (cập nhật 30/11/2026, D1, D12)." |
| A3 | 1.2 M2 (Đề xuất) | "Nếu là admin duy nhất của nhóm → thành viên lâu năm nhất thành admin" | D33: admin hệ thống xóa user là admin cuối của nhóm cũng phải qua bước chọn người nhận quyền; không còn ai đủ điều kiện thì đóng nhóm (`closed_at`) | "Nếu là admin cuối của nhóm → quản trị viên chọn người nhận quyền admin; không còn ai đủ điều kiện thì đóng nhóm (D33)." |
| A4 | 1.2 M3 | "Admin nhập mật khẩu ban đầu (hoặc bấm "Tạo ngẫu nhiên" và gửi email)" | D6 + mục 4: SMTP chỉ có trong cấu hình server; admin.jar không có `smtp.*` | "Admin nhập mật khẩu ban đầu (hoặc bấm "Tạo ngẫu nhiên"). Không gửi email vì AdminApp không có cấu hình SMTP (D6)." |
| A5 | 1.2 M4 | "Admin gõ mật khẩu mới; tùy chọn "Gửi mật khẩu mới qua email người dùng"" | D10: admin gõ mật khẩu mới, không gửi email | "Admin gõ mật khẩu mới (hoặc "Tạo ngẫu nhiên"); không gửi email (D10)." |
| A6 | 1.2 M6 | Trạng thái "Chờ xử lý / Đã khóa / Bỏ qua" | D38: khóa → RESOLVED cho mọi báo cáo về user đó; "Bỏ qua" → DISMISSED (UC-41 đã dùng "Đã xử lý / Đã bỏ qua") | "Chờ xử lý / Đã xử lý / Đã bỏ qua (D38)." |
| A7 | 1.2 M21 | "Yêu cầu nhập tên đăng nhập + email khớp. Mật khẩu ngẫu nhiên 10 ký tự; khuyến nghị đổi sau khi đăng nhập." | D9, SD3: chỉ nhập email; không có tài khoản hoặc đang khóa → "Email không hợp lệ"; gửi mail thành công mới ghi DB; `must_change_password = true` | "Chỉ nhập **email** (D9). Không có tài khoản hoặc tài khoản đang bị khóa → "Email không hợp lệ". Mật khẩu ngẫu nhiên 10 ký tự; gửi email thành công mới ghi CSDL; bật `must_change_password`, nhắc đổi sau khi đăng nhập (SD3)." |
| A8 | 1.2 M22 | "Server ngắt kết nối ngay, client hiện thông báo "Tài khoản đã bị khóa"." | D12, SD12: AdminApp ghi DB → `ADMIN_KICK` → server gửi `FORCE_LOGOUT` | "AdminApp ghi CSDL rồi gửi `ADMIN_KICK` tới server; server ngắt kết nối ngay, client hiện "Tài khoản đã bị khóa" (D12)." |
| A9 | 2. Tác nhân "Dịch vụ email (SMTP)" | "gửi mật khẩu mới (U3, A1d)" | D10: A1d không gửi email | "(U3)". |
| A10 | 5. BR-06 | "… B không tìm thấy A; B không gửi được lời mời cho A. Chỉ A bỏ chặn được." | SD4: kiểm tra block 2 chiều khi gửi lời mời; SD5: `FRIEND_REQUEST_SEND` và `SEND_MESSAGE` 1-1 giữa A và B (cả hai chiều) bị từ chối | "… B không tìm thấy A; A và B không gửi được lời mời kết bạn cho nhau. Chỉ A bỏ chặn được." |
| A11 | 5. BR-10 | "Thành viên: chat, đổi tên nhóm, thêm thành viên. Admin nhóm: thêm quyền gán/thu hồi admin, xóa thành viên." | D32, SD10: mọi thành viên thêm người; chỉ admin đổi tên, gán admin, xóa thành viên | "Thành viên: chat, thêm thành viên. Admin nhóm: thêm quyền đổi tên nhóm, gán/thu hồi admin, xóa thành viên (D32)." |
| A12 | 3.1 bảng UC, dòng UC-23 | Tác nhân chính "Thành viên nhóm" | D32 (UC-23 trong mục 6 đã ghi "Admin nhóm (D32)") | "Admin nhóm". |
| A13 | UC-02 bước 5 | "Mở cửa sổ chính, tab Trò chuyện." | D9: nhắc đổi mật khẩu sau khi đăng nhập; SD3 bật `must_change_password` | "Mở cửa sổ chính, tab Trò chuyện. Nếu `must_change_password` đang bật (sau UC-04) → hiện thanh nhắc đổi mật khẩu (UC-06) (D9)." |
| A14 | UC-04 bước 2–5, ngoại lệ, HĐK | Nhập tên đăng nhập + email; 3a "vẫn hiện thông báo chung…"; HĐK chỉ nói mật khẩu cũ hết hiệu lực | SD3 (toàn bộ luồng) | Bước 2: "Khách nhập email đã đăng ký, bấm "Gửi mật khẩu mới"." Bước 3: "Hệ thống tìm tài khoản theo email (chưa xóa) (D9)." Bước 4: "Hệ thống sinh mật khẩu ngẫu nhiên 10 ký tự và gửi email chứa mật khẩu mới; gửi thành công mới lưu bản băm và bật `must_change_password` (SD3)." Bước 5 giữ. 3a: "Không có tài khoản với email này hoặc tài khoản đang bị khóa → "Email không hợp lệ"." 4a giữ, thêm "(chưa ghi CSDL nên mật khẩu cũ vẫn dùng được)". HĐK thêm: "Lần đăng nhập sau được nhắc đổi mật khẩu (UC-02)." |
| A15 | UC-12 "Phía người bị chặn" | "Không nhận thông báo; khi gửi tin 1-1 → "Không thể gửi tin nhắn tới người này"." | SD5: B chỉ nhận `FRIEND_LIST_CHANGED`, chỉ thấy mất bạn, không biết bị chặn; không tìm thấy A; lời mời và tin 1-1 bị từ chối | "Không nhận thông báo bị chặn; chỉ thấy người chặn biến mất khỏi danh sách bạn (SD5). Không tìm thấy người chặn (UC-08); gửi lời mời hoặc tin 1-1 → bị từ chối, tin 1-1 hiện "Không thể gửi tin nhắn tới người này"." |
| A16 | UC-15 bước 3, 4, 5 | B3 "Client gửi `PRIVATE_MSG`…"; B5 "…Người gửi thấy nhãn "Đã gửi" vs "Đã nhận"." | SD6: `SEND_MESSAGE`, push `MESSAGE_NEW`; D24: chỉ lưu `last_read_message_id` → số tin chưa đọc | B3: "Client gửi `SEND_MESSAGE` qua socket; server lưu tin." B4: thêm "(push `MESSAGE_NEW`)". B5: bỏ câu nhãn, thay "Khi đăng nhập, người nhận thấy số tin chưa đọc của từng cuộc trò chuyện (D24)." |
| A17 | UC-22 Ngoại lệ | "Tên nhóm rỗng → dùng tên ghép các thành viên." | SD9: người tạo "đặt tên nhóm", `GROUP_CREATE {name, memberIds}`; bước 4 của chính UC-22 chỉ bật nút khi "có tên"; baseline §9.4 "nonblank name"; SD9 alt "Ít hơn 2 thành viên hợp lệ" | Thay bằng "Tên nhóm rỗng → nút "Tạo nhóm" bị vô hiệu (bước 4)." Thêm: "Lúc server kiểm tra, còn ít hơn 2 thành viên hợp lệ (bị khóa, bị xóa, có quan hệ chặn) → "Nhóm cần ít nhất 3 người, tính cả bạn" (SD9)." |
| A18 | UC-23, UC-24, UC-26 | "dòng hệ thống "*A* đã đổi tên nhóm thành *X*"" / "dòng hệ thống "*A* đã thêm *B*"" / "dòng hệ thống "*A* đã xóa *B*"" | SD10: "Sự kiện nhóm không lưu thành tin hệ thống"; server đẩy `GROUP_UPDATED` (người bị xóa nhận `GROUP_REMOVED_YOU`) | Thay mỗi chỗ "dòng hệ thống …" bằng "mọi thành viên online thấy thay đổi ngay (`GROUP_UPDATED`)". Thêm 1 câu ở UC-23: "Sự kiện nhóm không lưu thành tin hệ thống (SD10)." |
| A19 | UC-23 Ngoại lệ (chưa có) | — | SD10: server kiểm tra quyền, không phải admin → "Chỉ admin nhóm được thực hiện" | Thêm "**Ngoại lệ:** Thành viên thường không thấy nút sửa; server vẫn kiểm tra quyền và từ chối "Chỉ admin nhóm được thực hiện" (SD10)." |
| A20 | UC-24 Ngoại lệ (chưa có) | Chỉ loại người đã trong nhóm | D20, SD10: không có quan hệ chặn với người thêm | Thêm "**Ngoại lệ:** Người có quan hệ chặn với người thêm → không cho thêm (D20)." |
| A21 | UC-27 | "server đẩy `GROUP_MSG` tới mọi thành viên online" | SD9, SD11: client mã hóa, gửi `SEND_MESSAGE` (bản mã), server đẩy `MESSAGE_NEW` | "client mã hóa rồi gửi `SEND_MESSAGE`, server đẩy `MESSAGE_NEW` (bản mã) tới mọi thành viên online (SD9)". |
| A22 | 6.5 Quản trị (đầu mục) | Không nói AdminApp nối thế nào | D1, D12, SD12 | Thêm 1 câu dưới tiêu đề 6.5: "AdminApp đọc/ghi CSDL trực tiếp bằng JDBC (D1). Chỉ khi khóa hoặc xóa user, AdminApp mới gửi `ADMIN_KICK {userId, adminToken}` tới server để ngắt kết nối (D12, SD12)." |
| A23 | UC-30 | "Giống UC-02 nhưng chỉ chấp nhận tài khoản vai trò ADMIN…" | Mục 5 UC23: "Khuôn SD2, không qua server"; D7 | "AdminApp kiểm tra tài khoản trực tiếp trong CSDL bằng JDBC, không qua server (D1, D7); chỉ chấp nhận vai trò ADMIN; …" (phần còn lại giữ). |
| A24 | UC-34 | "… xóa mềm; nếu online thì bị ngắt kết nối." | D11, D12, D33 | "… xóa mềm (D11). Nếu user là admin cuối của nhóm nào → chọn người nhận quyền hoặc đóng nhóm trước (D33). Sau khi ghi CSDL, AdminApp gửi `ADMIN_KICK` để ngắt kết nối nếu user đang online (như UC-35)." |
| A25 | UC-35 | "… người dùng bị ngắt kết nối nếu đang online (M22). "Mở khóa" → trạng thái *Hoạt động*." | SD12: ghi DB → `ADMIN_KICK {userId, adminToken}` → chờ ACK; không có ACK thì hiện lỗi, cho thử lại; server không chạy thì vẫn ghi DB, user bị chặn ở lần đăng nhập sau; mở khóa chỉ UPDATE, không gọi server | "… AdminApp ghi trạng thái *Bị khóa* vào CSDL rồi gửi `ADMIN_KICK {userId, adminToken}` tới server và chờ ACK; user đang online bị đăng xuất ngay (M22). Không nhận được ACK → tài khoản vẫn đã khóa, AdminApp hiện lỗi và cho thử lại; user bị chặn ở lần đăng nhập sau (D12, SD12). "Mở khóa" → trạng thái *Hoạt động*, chỉ ghi CSDL, không cần gọi server." |

### B. Use case / roadmap mới hơn tài liệu chốt, hoặc tài liệu chốt chưa nói → Trang chọn

| # | Mục / UC | Use case hiện tại | Tài liệu chốt | Nguồn mới hơn | Lựa chọn (đề xuất in đậm) |
|---|---|---|---|---|---|
| B1 | UC-12 (bỏ chặn, tab "Đã chặn"), M12, BR-06 "Chỉ A bỏ chặn được" | Có bỏ chặn và tab Đã chặn | Mục 8 xếp "danh sách đã block và nút bỏ block" vào **Làm thêm**; danh sách command mục 4 không có `UNBLOCK_USER` | Roadmap 26/11: `UNBLOCK_USER`, `GET_BLOCKED` thuộc đợt 1; "Bỏ chặn **không** phải làm thêm: đã có trong UC-12"; demo K2 có bỏ chặn | **(a) Giữ nguyên use case** · (b) chuyển bỏ chặn sang "làm thêm" theo tài liệu chốt |
| B2 | M20 "Rời nhóm / giải tán nhóm → Không làm" | Không làm | D33: cho rời nhóm, admin cuối phải chuyển quyền, không còn ai thì đóng nhóm; mục 4 có `GROUP_LEAVE`, `GROUP_CLOSED` (mục 8 lại xếp rời nhóm vào làm thêm) | Roadmap 26/11: `GROUP_LEAVE` đợt 2, hộp thoại D06 Chuyển quyền admin, demo K7 "A (admin cuối) rời nhóm → chuyển quyền" | (a) Sửa M20 theo D33 + thêm 1 ý vào UC-25 · **(b) Sửa M20 theo D33 + thêm UC-29 "Rời nhóm" (số UC-29 đang trống) vào bảng 3.1, ma trận mục 4, mục 6.4, màn hình S05/D06** · (c) giữ nguyên |
| B3 | UC-31 cột "online" + M1 bộ lọc "Kết nối (Online / Offline)" | Có cột và bộ lọc Online | D21: online chỉ nằm trong bộ nhớ server; D42: "thêm Online **nếu lấy từ server**" | Quyết định của Trang: chỉ `ADMIN_KICK` đi qua socket → AdminApp (JDBC) không biết ai đang online | **(a) Bỏ cột và bộ lọc Online khỏi UC-31 và M1; ghi chú FE S11 cần sửa theo (không sửa FE trong việc này)** · (b) giữ, ghi "cần thêm 1 lệnh socket" (trái quyết định "chỉ ADMIN_KICK") |
| B4 | UC-36 Đặt lại mật khẩu (admin) | Không nói `must_change_password` | Không nói | Roadmap Q7 (26/11, hạn 02/12): đề xuất **Có** bật `must_change_password` | (a) Thêm "bật `must_change_password` (roadmap Q7)" · **(b) Để nguyên tới khi chốt Q7** |
| B5 | UC-06 Đổi mật khẩu, HĐK (chưa có) | Không nói cờ nhắc đổi | Không nói | Roadmap 30/11: "đổi xong thì bỏ cờ bắt buộc đổi mật khẩu" | **(a) Thêm HĐK "Tắt `must_change_password`, không nhắc nữa"** (đi cùng A13) · (b) để nguyên |
| B6 | Đầu file + mục 8 "Còn chờ trả lời: M7, M12, M15, M18, M17" | 5 câu còn mở | Đã có phương án nhóm: D22 (M7), D18 (M12), D25 (M15), D32 (M18); D29 chưa chọn nhà cung cấp LLM. Mục 9: nếu thầy không trả lời thì dùng phương án đề xuất | M18 đã cập nhật 20/11 theo D32; roadmap Q4 (M17) vẫn mở | **(a) Gạch M7, M12, M15, M18 → "Nhóm đã chốt theo D22 / D18 / D25 / D32 (30/11/2026)"; giữ M17 (roadmap Q4)** · (b) giữ nguyên |

Các dòng ghi "cập nhật 20/11/2026" (K4, M8, M16, M18, UC-20, UC-21, UC-28, mục 8 câu 3) đã đối chiếu: khớp D26, D29, D32, D35, D36, D39, D40 → giữ nguyên.

### C. Đã đối chiếu, khớp (không sửa)

K1, K2, K4, K5, K6; M1 (trừ B3), M5, M7 (D22), M8 (D39, D40), M9 (D41), M10, M11, M13 (D19), M14 (D37), M15 (D25), M16 (D26), M17 (D29; "3 gợi ý" so với "1 đến 3" ở SD8 là chi tiết UI, giữ), M18 (D32), M19 (D20, D31), M23 (D8); BR-01…05, 07…09, 11…15; UC-01 (SD1), UC-02 2c (D13), UC-03, UC-05, UC-07…11 (D16, D17), UC-13, UC-14 (D37, SD12), UC-16…21 (D25–D29), UC-25, UC-28 (D34–D36), UC-36 (D10), UC-37…46 (D22, D38–D42); mục 3.3, 4, 7.

---

## 6. APPROACH

### Step 1: Get approval
- **Action:** Present tables A and B; wait for the user's approval and choices for B1–B6.
- **Verify:** User reply recorded in section 4 row 4; `PLAN_APPROVED` logged.

### Step 2: Edit `use-case-specification.md`
- **Action:** Apply every row of table A and the chosen options of table B with `Edit`, one targeted replacement per row; bump the version line (A1).
- **Verify:** `git diff --stat` shows only this file among the spec files; `git diff` hunks map one-to-one to A/B rows (checked row by row).

### Step 3: Grep for leftovers
- **Action:** Search the edited file for the stale terms.
- **Verify:** 0 matches for `PRIVATE_MSG`, `GROUP_MSG`, `"Đã gửi" vs`, `tên ghép`, `tên đăng nhập + email`, `lâu năm nhất`, `Mọi client đi qua server`, `dòng hệ thống`; `ADMIN_KICK` appears in K3, M22, 6.5, UC-34, UC-35; `SEND_MESSAGE` in UC-15 and UC-27.

### Step 4: Feature doc, work-log, commit, push
- **Action:** Create `use-case-sync.md` from the feature template; append work-log entries and set the tracker row; commit as the user (`JuliaTrang`) without `Co-Authored-By`; `git push -u origin docs/use-case-sync`; no PR.
- **Verify:** `git log -1 --format='%an %ae%n%B'` shows the user and no co-author line; `git status` clean; `git ls-remote origin docs/use-case-sync` returns the commit hash.

### Alternatives considered
- Rewrite the whole spec from the agreed doc: rejected, the request is to fix only the mismatches and keep the file's style.
- Silently follow the roadmap where it is newer: rejected, the request says to list those points for the user (table B).

---

## 7. FILES TO CREATE / MODIFY

This list is the boundary of the change (Rule 11).

| Action | File path | Description |
|---|---|---|
| CREATE | `docs/ai/use-case-sync/plan.md` | This plan |
| MODIFY | `docs/ai/requirements-analysis/use-case-specification.md` | Rows in tables A and B (as chosen), version 0.3 |
| CREATE | `docs/ai/use-case-sync/use-case-sync.md` | Feature description document (Rule 2) |
| MODIFY | `docs/ai/work-log.md` | Log entries and progress tracker (Rule 3) |
| MODIFY | `docs/project_roadmap.md` | Iteration 1: forgot password by email only (02/12), Q7 marked decided. Iteration 2: reply shape, `ADMIN_ONLINE_USERS`, cut-down table wording |
| MODIFY | Claude Doc (agreed analysis, outside the repo) | Iteration 2: items 1–7 and 9 of the conflict list |

---

## 8. DEPENDENCIES

### Libraries / frameworks
- None (Markdown only).

### Depends on other features
- None. Later FE/BE features (`admin-*`, `group-*`, `auth-*`) read this spec.

### Technical constraint check (Rule 8)
- [x] This feature uses only `java.net.Socket` / `java.net.ServerSocket` for networking (no code; the spec keeps plain TCP + JSON lines).
- [x] No WebSocket library or API is used.

### Conflicts noticed outside the boundary (logged as NOTE, not changed)
- `project_roadmap.md` 02/12 line "Quên mật khẩu: kiểm tra tên đăng nhập + email khớp" contradicts D9/SD3 and decision 3.
- Minh's `protocol.md` draft: moves AdminApp S10–S17 to socket commands (contradicts D1 and decision 1); `RESET_PASSWORD` takes username + email with one generic reply (contradicts D9/SD3); `BLOCK_USER` pushes `FRIEND_LIST_CHANGED` only to the blocker (SD5 also pushes it to the blocked user).
- Agreed doc section 4: reply shape `{type:"RESPONSE", data}` (superseded by decision 2); command list lacks `UNBLOCK_USER`, `GET_BLOCKED`, `GET_GROUP_MEMBERS` that the roadmap has.
- FE S11 has an Online/Offline filter (diff.md D42) that has no data source if B3 = (a).

---

## 9. RISKS

| Risk | Severity | Planned mitigation |
|---|---|---|
| An edit changes wording that was already correct | MEDIUM | One `Edit` per table row with the exact old text; diff reviewed hunk by hunk in step 2 |
| A newer decision (roadmap/use case) gets overwritten | MEDIUM | Such points are only in table B and change only per the user's choice |
| `work-log.md` conflicts with `feature/*` branches that also append to it | LOW | Append-only; roadmap contract rule 6 says keep both sides on merge |

---

## 10. SUCCESS CRITERIA AND VERIFICATION

| # | Criterion (observable behavior) | How to verify | Result |
|---|---|---|---|
| 1 | Every row of table A and each chosen option of table B is in the file | Read each changed hunk in `git diff` against the table | PASS |
| 2 | No stale term left | Grep list in step 3 returns 0 matches; required terms present | PASS |
| 3 | Nothing outside the file list changed | `git diff --stat main` lists only the 4 files of section 7 | PASS |
| 4 | Commit authored by the user, no co-author, pushed, no PR | `git log -1`, `git ls-remote`, `gh pr list --head docs/use-case-sync` empty | NOT RUN |

---

## 11. ITERATION LOG

## [ITERATION 1 - 30/11]
**Reason for change:** Final check requested by the user. The user answered three points: forgot password takes email only, so the roadmap must say so too; the S11 Online/Offline filter stays (no document requires removing it; B3 (a) was my inference from D21 + "only ADMIN_KICK over the socket", taken from a blanket "ok"); Q7 is decided: an admin password reset forces the user to change it.
**Old approach:** B3 = (a) drop the Online column/filter; B4 = (b) leave UC-36 until Q7 is decided; roadmap out of scope.
**New approach:** Revert M1 and UC-31 to their v0.2 text (Online kept). UC-36 sets `must_change_password` (Q7). Roadmap: 02/12 forgot-password line → email only (D9); Q7 row and the 02/12 "chốt Q7" line marked decided. Where AdminApp gets online status from is left as an open question for the user.
**Impact:** Adds `docs/project_roadmap.md` to section 7. Criteria in section 10 unchanged; grep list adds `tên đăng nhập + email` on the roadmap.

## [ITERATION 2 - 30/11]
**Reason for change:** The user set the baseline to `docs/project_roadmap.md` + the agreed Claude Doc and approved all 9 proposals for the conflicts between them ("ok chốt hết").
**Old approach:** Claude Doc treated as read-only; only the use-case spec and roadmap edited.
**New approach:** Roadmap: reply shape in the integration contract (1); new admin command `ADMIN_ONLINE_USERS {adminToken}` → `{userIds}` for the S11 Online column (2); "UC-12" in the cut-down table replaced by the use-case name (8). Claude Doc: section 4 reply shape (1), `ADMIN_ONLINE_USERS` in D42/section 4 (2), config keys as in the roadmap (3), SD2 login result (4), unblock and leave group removed from section 8 (5), `UNBLOCK_USER`, `GET_BLOCKED`, `GET_GROUP_MEMBERS` added (6), Gson → Jackson (7), admin login in the audit event list (9). Then re-check the use-case spec and the PR #10 comment against both files.
**Impact:** File list adds the Claude Doc (outside the repo). Use-case K3, M1, 6.5 mention `ADMIN_ONLINE_USERS`.

<!-- ADD NEW ITERATIONS DIRECTLY ABOVE THIS LINE -->

---

## 12. FINAL RESULT (fill in only when the feature is DONE)

| Field | Value |
|---|---|
| Completion date | 30/11/2026 |
| Commit message to use | `feat(use-case-sync): align use-case spec with the agreed analysis doc` |
| Notes | All 25 rows of table A applied; table B with the recommended options (B2 adds UC-29 "Rời nhóm"). Roadmap, protocol draft and FE S11 conflicts left as notes. Criterion 4 is checked after the commit and logged in work-log.md. |

---
*Feature description: [use-case-sync.md](./use-case-sync.md)*
