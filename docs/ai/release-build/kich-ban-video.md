# Kịch bản video demo — Java Chat System

Video đi theo đúng thứ tự các dòng trong sheet "Tu danh gia" của file tự đánh giá: **phân hệ quản trị 1.1 → 9**, rồi **phân hệ người dùng 1 → 12.7**, tổng cộng 55 dòng có điểm. Mỗi khối có tiêu đề ghi số dòng Excel để thầy dò. Khi quay, nên hiện chú thích (text overlay) "Admin 1.1", "User 11.1"… ở góc màn hình đúng lúc làm dòng đó.

## 0. Chuẩn bị trước khi quay

**Máy và cửa sổ.** Có thể dùng 1 máy với nhiều cửa sổ, hoặc nhiều máy trong cùng mạng (sửa `chat.host` ở máy B, C).

| Ký hiệu | Chạy gì | Tài khoản |
|---|---|---|
| Máy A | PostgreSQL, `server.jar`, AdminApp, UserApp | `demo_admin`; UserApp: tài khoản mới ở User 1, sau đó `demo_an` |
| Máy B | UserApp | `demo_binh` |
| Máy C | UserApp | `demo_nam` (Admin 4.3), sau đó `demo_chi` |

**Dữ liệu.** Tạo database mới từ `script/create_db.sql` ngay trước khi quay (HDSD mục 2.2). Kịch bản dựa trên đúng số liệu của dữ liệu demo M11: nếu đã thao tác thử trên database thì nạp lại.

**Cấu hình máy A** (`config.properties` cạnh jar): điền `db.*`, `admin.token`, `smtp.*` (Gmail + App Password) và `llm.*`. Mở sẵn hộp thư Gmail dùng cho demo trên trình duyệt. Hộp thư demo là `hoangtrang555htm@gmail.com` (cũng là `smtp.user`); Gmail nhận cả mail gửi tới `hoangtrang555htm+chuoi@gmail.com`, nên dùng 2 địa chỉ:
- `hoangtrang555htm+khanh@gmail.com` cho Admin 1.5,
- `hoangtrang555htm+user@gmail.com` cho User 1 và User 3.

Mật khẩu demo = `Demo` + tên viết hoa chữ đầu + `2026` (`demo_an` / `DemoAn2026`, `demo_admin` / `DemoAdmin2026`).

**Lưu ý nhóm chat.** Sau mỗi lần tạo nhóm, thêm hoặc xóa thành viên, nhóm ở trạng thái chờ khóa. Thành viên đang online ở máy A (`demo_an`) **phải mở nhóm (S05)** để ứng dụng cấp khóa. Nếu khung soạn còn khóa thì nhấn **Tải lại**. Bước này đã ghi trong từng khối 12.x, không được bỏ.

## Cảnh mở đầu: khởi động hệ thống (≈ 30 giây)

1. Máy A: mở thư mục release, chỉ vào `server.jar`, `admin.jar`, `user.jar`, `config.properties`.
2. Chạy `java -jar server.jar`, quay dòng `Chat TCP server listening on port 9999`.
3. Chạy `java -jar admin.jar` (S10) và `java -jar user.jar` ở máy A, B, C (S01).

---

## Phân hệ quản trị (AdminApp, máy A)

Đăng nhập S10 bằng `demo_admin`.

### Admin 1.1 — Xem danh sách người dùng, lọc, sắp xếp
- S11: gõ `demo_l` vào ô **Họ tên hoặc tên đăng nhập** → còn `demo_linh`. Xóa ô lọc, gõ `Trần` → còn `demo_binh` (lọc theo họ tên).
- Hộp trạng thái chọn **Bị khóa** → chỉ còn `demo_hai`. Chọn lại **Tài khoản: tất cả**.
- Bấm tiêu đề cột **Họ tên** (tăng/giảm), rồi **Ngày tạo**.
- Cần thấy: danh sách đổi đúng theo lọc và sắp xếp, `demo_quan` (đã xóa) không hiện.

### Admin 1.2 — Thêm / cập nhật / xóa
- **Thêm người dùng**: `demo_xoa`, họ tên "Tài khoản xóa thử", email `demo_xoa@example.test`, **Tạo ngẫu nhiên** mật khẩu → lưu. Dòng mới xuất hiện.
- **Sửa** `demo_khanh`: đổi email thành `hoangtrang555htm+khanh@gmail.com` → lưu (email này dùng ở 1.5).
- **Xóa** `demo_xoa` → xác nhận. Dòng biến mất.

### Admin 1.3 — Khóa / mở khóa tài khoản
- **Khóa** `demo_khanh` → trạng thái "Bị khóa". **Mở khóa** lại → "Hoạt động". (Việc đá phiên đang mở có ở Admin 4.3.)

### Admin 1.4 — Cập nhật mật khẩu
- **Đặt lại mật khẩu** `demo_khanh` (S11c): gõ `Khanh2026moi` → **Đặt lại mật khẩu** → thông báo thành công.

### Admin 1.5 — Khởi tạo lại mật khẩu ngẫu nhiên, gửi email
- Lại **Đặt lại mật khẩu** `demo_khanh` → nhấn **Gửi mật khẩu ngẫu nhiên qua email** (chờ vài giây).
- Chuyển sang Gmail: mở mail mới gửi tới `hoangtrang555htm+khanh@gmail.com`, quay mật khẩu trong mail.

### Admin 1.6 — Xem lịch sử đăng nhập
- Chọn `demo_an` → tab **Lịch sử đăng nhập** ở khung chi tiết: các lần đăng nhập, mới nhất trước.

### Admin 1.7 — Danh sách bạn bè
- Vẫn `demo_an` → tab bạn bè: `demo_binh`, `demo_chi`, `demo_dung`, `demo_giang`.

### Admin 2 — Danh sách đăng nhập theo thứ tự thời gian
- Mục **Nhật ký đăng nhập** (S12): danh sách mới nhất trước. Đặt **Từ**–**Đến** = 17/12/2026 → 5 lần đăng nhập ngày đó. Gõ `demo_an` để lọc.

### Admin 3.1 — Nhóm chat: sắp xếp theo tên / thời gian tạo
- Mục **Nhóm chat** (S13): bấm tiêu đề **Tên nhóm**, rồi **Ngày tạo**.

### Admin 3.2 — Lọc theo tên
- Gõ `Java` → còn "Nhóm đồ án Java".

### Admin 3.3 — Thành viên một nhóm
- Chọn "Nhóm đồ án Java" → 4 thành viên: `demo_an`, `demo_binh`, `demo_chi`, `demo_dung`.

### Admin 3.4 — Admin một nhóm
- Cùng nhóm: admin là `demo_an`. Xóa ô lọc, chọn "CLB Guitar cuối tuần" → 2 admin `demo_giang`, `demo_linh`.

### Admin 4.1 — Báo cáo spam: sắp xếp theo thời gian / tên đăng nhập
- Mục **Báo cáo spam** (S14): bấm tiêu đề **Thời gian**, rồi **Người bị báo cáo**. Dữ liệu có 3 báo cáo chờ xử lý (2 về `demo_tam`, 1 về `demo_nam`), 1 đã bỏ qua, 2 đã xử lý.

### Admin 4.2 — Lọc theo thời gian / tên đăng nhập / email
- Đặt **Từ**–**Đến** quanh tháng 12/2026. Gõ `demo_tam` vào ô **Tên đăng nhập hoặc email người bị báo cáo** → 2 báo cáo về Tâm.
- Xóa ô, gõ `nam@example` (một phần email của `demo_nam`, quay rõ dòng email dưới họ tên) → chỉ còn báo cáo về Nam (2 nếu **Từ** trước 29/11, 1 nếu từ 01/12).
- Gõ lại `demo_tam`, nhấn **Bỏ qua** một báo cáo về Tâm. Trạng thái đổi.
- Lọc theo email cần PR #38 đã merge vào bản quay.

### Admin 4.3 — Khóa tài khoản người dùng (đá phiên đang mở)
- Máy C: đăng nhập UserApp bằng `demo_nam` (`DemoNam2026`), để màn hình chat hiện rõ.
- Máy A, S14: xóa ô lọc, ở báo cáo về `demo_nam` nhấn **Khóa tài khoản** → xác nhận.
- Cần thấy: máy C bị đẩy về S01 ngay. Thử đăng nhập lại `demo_nam` → bị từ chối vì tài khoản bị khóa.
- Máy C: đăng nhập `demo_chi` (`DemoChi2026`) để chuẩn bị phần người dùng.

### Admin 5.1 — Người đăng ký mới: sắp xếp theo tên / thời gian tạo / email
- Mục **Đăng ký mới** (S15): **Từ** 01/01/2025 **Đến** hôm nay → **Xem**. Bấm tiêu đề **Họ tên**, **Email**, **Thời gian tạo**.

### Admin 5.2 — Lọc theo tên / email
- Gõ một phần họ tên, rồi một phần email, vào **Lọc theo tên hoặc email**.

### Admin 6 — Biểu đồ đăng ký mới theo năm
- **Biểu đồ theo năm**: chọn 2025 rồi 2026 (mỗi năm 6 người, khác tháng). Rê chuột vào một cột để hiện số liệu.

### Admin 7.1 — Người dùng và số bạn bè: sắp xếp theo tên / thời gian tạo
- Mục **Số lượng bạn bè** (S16): bấm tiêu đề **Họ tên**, rồi **Ngày tạo**. Chỉ vào 2 cột **Bạn trực tiếp** và **Bạn của bạn (cấp 2)**.

### Admin 7.2 — Lọc theo tên
- Gõ `demo_an` → dòng An: 4 bạn trực tiếp.

### Admin 7.3 — Lọc theo số lượng bạn trực tiếp
- Xóa ô tên. **Số bạn trực tiếp** chọn `>` và nhập `2` → chỉ còn người có hơn 2 bạn. Đổi sang `=` và `1`.

### Admin 8.1 — Người dùng hoạt động: sắp xếp theo tên / thời gian tạo
- Mục **Người dùng hoạt động** (S17): **Từ** 01/01/2025 **Đến** hôm nay → **Xem**. Chỉ vào 3 cột **Mở ứng dụng**, **Tin riêng (người)**, **Tin nhóm (nhóm)**. Bấm tiêu đề **Họ tên**, **Ngày tạo**.

### Admin 8.2 — Lọc theo tên
- Gõ `demo_an`.

### Admin 8.3 — Lọc theo số lượng hoạt động
- Xóa ô tên. **Lượt mở ứng dụng** chọn `>` và nhập `20`.

### Admin 9 — Biểu đồ người hoạt động theo năm
- **Biểu đồ theo năm**: chọn 2025 rồi 2026, rê chuột vào cột.

---

## Phân hệ người dùng (UserApp)

### User 1 — Đăng ký tài khoản
- Máy A, S01 → **Tạo tài khoản** (S02). Thử bỏ trống họ tên và gõ mật khẩu `abc` để hiện lỗi. Điền đúng: tên đăng nhập `demo_video`, họ tên "Người Dùng Video", email `hoangtrang555htm+user@gmail.com`, mật khẩu `Video2026a` → **Đăng ký**.
- Cần thấy: về S01, tên đăng nhập điền sẵn. Đăng nhập bằng `demo_video`.

### User 2 — Cập nhật thông tin tài khoản
- **Hồ sơ** (S09): sửa ngày sinh, giới tính, địa chỉ → **Lưu thay đổi** → "Đã lưu thay đổi.". Chuyển màn hình rồi quay lại Hồ sơ: dữ liệu vẫn còn.

### User 3 — Khởi tạo lại mật khẩu qua email
- **Đăng xuất**. S01 → **Quên mật khẩu?** (S03) → nhập `hoangtrang555htm+user@gmail.com` → **Gửi mật khẩu mới**.
- Gmail: mở mail, quay mật khẩu mới. Đăng nhập `demo_video` bằng mật khẩu cũ → bị từ chối. Đăng nhập bằng mật khẩu trong mail → vào được, thanh trên cùng nhắc **Đổi mật khẩu**.

### User 4 — Cập nhật mật khẩu
- Nhấn **Đổi mật khẩu** trên thanh nhắc (hoặc Hồ sơ → **Đổi mật khẩu**): mật khẩu hiện tại = mật khẩu trong mail, mật khẩu mới `Video2026b` → thành công, thanh nhắc biến mất.

### User 5 — Đăng nhập
- **Đăng xuất**. Đăng nhập `demo_video` / `Video2026b` → vào được (thấy đổi mật khẩu đã có hiệu lực). Đăng xuất.
- Thử `demo_hai` / `DemoHai2026` → bị từ chối (tài khoản bị khóa). Thử `demo_an` với mật khẩu sai → bị từ chối.
- Đăng nhập máy A bằng **`demo_an`**, máy B bằng **`demo_binh`** (`DemoBinh2026`). Từ đây máy A luôn là An.

### User 6.1 — Danh sách bạn bè, lọc theo tên
- Máy A, **Bạn bè** tab **Tất cả**: 4 bạn (`demo_binh`, `demo_chi`, `demo_dung`, `demo_giang`). Gõ `Chi` → còn Lê Mai Chi.

### User 6.2 — Tìm theo tên và gửi lời mời kết bạn
- **Tìm người dùng** (S07): gõ `Phương` → `demo_phuong` → **Kết bạn** → trạng thái đổi thành đã gửi lời mời.

### User 6.3 — Hủy kết bạn
- **Bạn bè**: ở `demo_giang` mở menu → **Hủy kết bạn** → xác nhận. Giang biến khỏi danh sách.

### User 6.4 — Chặn tài khoản và hủy kết bạn
- Máy B (`demo_binh`), **Bạn bè**: ở `demo_khanh` mở menu → **Chặn…** → xác nhận.
- Cần thấy: Khánh biến khỏi tab **Tất cả** và hiện ở tab **Đã chặn** (có nút **Bỏ chặn**).

### User 7.1 — Danh sách lời mời kết bạn, lọc theo tên
- Máy A, tab **Lời mời**: 2 lời mời từ `demo_son` và `demo_tam`. Gõ `Sơn` → còn 1.

### User 7.2 — Đồng ý / từ chối kết bạn
- **Chấp nhận** `demo_son` → Sơn chuyển sang tab **Tất cả**. Xóa ô lọc, **Từ chối** `demo_tam`.

### User 8.1 — Bạn bè đang online, lọc theo tên
- Máy A, tab **Đang online**: `demo_binh` (máy B) và `demo_chi` (máy C) đang online. Dải **Bạn bè đang online** ở màn hình chat cũng hiện 2 người. Gõ `Bình` → còn 1.

### User 8.2 — Từ bạn online: chat, tạo nhóm, chặn
- Ở `demo_binh` (tab Đang online): nhấn **Nhắn tin** → mở cuộc trò chuyện với Bình.
- Quay lại tab Đang online, nhấn **Tạo nhóm** → D01 mở với Bình đã chọn sẵn → **Hủy** (tạo nhóm thật ở 12.1).
- Mở menu → **Chặn…** → hộp xác nhận hiện ra → **Hủy** (chặn thật đã làm ở 6.4).

### User 9 — Tìm người theo tên đăng nhập hoặc tên, rồi chat, tạo nhóm
- **Tìm người dùng**: gõ `demo_linh` (tên đăng nhập), rồi gõ `Diệu Linh` (họ tên) → cùng kết quả. Nhấn **Nhắn tin** → mở chat với Linh, gửi "Chào Linh". Quay lại S07, nhấn **Tạo nhóm** ở Linh → D01 có Linh → **Hủy**.

### User 10 — Báo cáo spam
- Máy A: mở chat với `demo_tam` (2 tin quảng cáo chưa đọc). Menu `⋯` → **Báo cáo spam…** (D02) → chọn lý do → **Gửi báo cáo** (không tick "Chặn luôn").
- Máy A, AdminApp S14: báo cáo mới của `demo_an` về `demo_tam` xuất hiện.

### User 11.1 — Người online thấy tin theo thời gian thực
- Đặt máy A và máy B cạnh nhau. Máy A, chat với Bình: gửi "Chào Bình, test realtime".
- Cần thấy: tin hiện ngay ở máy B, không cần làm mới. Máy B trả lời "Bình nhận được rồi" → hiện ngay ở máy A.

### User 11.2 — Người offline thấy tin khi online
- Máy C: **Đăng xuất** `demo_chi` và đóng UserApp. Máy A, chat với Chi: gửi "Chi ơi, tin gửi lúc bạn offline".
- Máy C: mở lại UserApp, đăng nhập `demo_chi` → cuộc trò chuyện với An có tin chưa đọc, mở ra thấy tin vừa gửi.

### User 11.3 — Xem lịch sử chat
- Máy A: mở chat với `demo_dung` (3 tin chưa đọc), cuộn lên xem các tin cũ hơn. Mở chat với Bình, cuộn lên, nhấn **Về tin mới nhất**.

### User 11.4 — Xóa toàn bộ lịch sử chat
- Máy A, chat với `demo_tam`: menu `⋯` → **Xóa toàn bộ lịch sử…** (D03) → xác nhận → khung chat trống.

### User 11.5 — Xóa một hoặc vài dòng
- Máy A, chat với Bình: menu `⋯` → **Chọn tin nhắn để xóa** → tick 2 tin vừa gửi ở 11.1 → **Xóa**.
- Cần thấy: 2 tin biến mất ở máy A, máy B vẫn còn.

### User 11.6 — Tìm chuỗi trong lịch sử chat với 1 người
- Máy A, chat với Chi: `Ctrl+F` → gõ `báo cáo` → 2 kết quả, dùng **Kết quả trước** / **Kết quả sau** để nhảy.

### User 11.7 — Tìm chuỗi trong lịch sử chat với nhiều người
- Ô **Tìm tin nhắn trong mọi cuộc trò chuyện** (S08): gõ `báo cáo`, Enter → 4 kết quả trong 3 cuộc trò chuyện (Bình, Chi, Dũng). Chọn kết quả của Dũng → **Mở cuộc trò chuyện** → mở đúng tại tin đó.

### User 11.8 — Gọi LLM để chỉnh và gợi ý chat
- Máy A, chat với Bình (Bình vừa nhắn ở 11.1): mở **Trợ lý AI** → **Gợi ý trả lời** → chờ vài giây → bấm một gợi ý → câu được điền vào ô soạn (chưa gửi).
- Gõ câu có lỗi chính tả, ví dụ "mai minh di hok nhom luc may h" → **Sửa câu**, chọn kiểu sửa → **Dùng bản này** → ô soạn được thay → **Gửi**.

### User 12.1 — Tạo nhóm
- Máy A: **Nhóm mới** (D01): tên "Nhóm video", thêm **chỉ** `demo_binh` (nhóm chỉ cần 1 người khác) → **Tạo nhóm**.
- Máy A mở nhóm vừa tạo (S05): ứng dụng cấp khóa, khung soạn mở (nhãn `E2EE`). Nếu còn khóa, nhấn **Tải lại**. Máy B: nhóm "Nhóm video" xuất hiện trong danh sách.

### User 12.2 — Đổi tên nhóm
- Máy A: **Thông tin nhóm** → **Đổi tên nhóm** → "Nhóm video demo". Máy B thấy tên mới.

### User 12.3 — Thêm thành viên
- Máy A: **Thông tin nhóm** → **Thêm thành viên** (D04) → `demo_chi` → **Thêm**.
- Máy A mở lại nhóm (S05) để cấp khóa mới (nhấn **Tải lại** nếu cần). Máy C: nhóm xuất hiện ở danh sách của Chi, mở được.

### User 12.4 — Gán quyền admin
- Máy A: **Thông tin nhóm**, menu ở `demo_binh` → **Đặt làm admin nhóm**. Danh sách thành viên ghi Bình là admin. Máy B mở **Thông tin nhóm**: Bình có các nút của admin (đổi tên, thêm thành viên).

### User 12.5 — Xóa thành viên
- Máy A: menu ở `demo_chi` → **Xóa khỏi nhóm…** → xác nhận. Chi biến khỏi danh sách thành viên.
- Máy A mở lại nhóm để cấp khóa mới (**Tải lại** nếu cần).

### User 12.6 — Chat nhóm
- Máy A gửi "Chào cả nhóm" → hiện ngay ở máy B. Máy B trả lời "Bình đây" → hiện ngay ở máy A. Máy C (Chi đã bị xóa) không nhận được tin mới.

### User 12.7 — Mã hóa nhóm chat
- Chỉ vào nhãn `E2EE` trong S05.
- Máy A, mở `psql` (hoặc pgAdmin) và chạy:

  ```sql
  SELECT m.message_id, u.username, m.text_content,
         m.payload_version, m.key_epoch_id,
         encode(substring(m.ciphertext FROM 1 FOR 24), 'hex') AS ciphertext_dau
  FROM messages m
  JOIN users u ON u.user_id = m.sender_user_id
  JOIN conversations c ON c.conversation_id = m.conversation_id
  WHERE c.group_name = 'Nhóm video demo'
  ORDER BY m.message_id;
  ```

- Cần thấy: `text_content` trống (NULL), `ciphertext` là chuỗi byte, không có chữ "Chào cả nhóm". Tin trước và sau khi thêm/xóa Chi có `key_epoch_id` khác nhau (khóa được thay sau mỗi lần đổi thành viên).

---

## Kết thúc

Đóng UserApp và AdminApp, nhấn `Ctrl+C` ở cửa sổ server. Chèn link GitHub và tên thành viên ở khung cuối.
