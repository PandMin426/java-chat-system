# Hướng dẫn sử dụng — Java Chat System

Hướng dẫn cài đặt và dùng bản release gồm 3 file: `server.jar` (máy chủ chat TCP), `admin.jar` (AdminApp, phân hệ quản trị) và `user.jar` (UserApp, phân hệ người dùng). Ảnh minh họa lấy trong `docs/frontend/screens/`. Khi chụp lại ảnh trên dữ liệu demo (T16) chỉ cần ghi đè file cùng tên, hướng dẫn không phải sửa.

## 1. Yêu cầu

| Thành phần | Yêu cầu |
|---|---|
| Hệ điều hành | Windows 10/11 64-bit (jar có sẵn thư viện JavaFX cho Windows) |
| Java | JDK hoặc JRE **21 trở lên**, lệnh `java` chạy được trong Command Prompt (`java -version`) |
| Cơ sở dữ liệu | PostgreSQL 16 hoặc 17 |
| Mạng | Máy chạy UserApp kết nối được tới cổng TCP của máy chạy `server.jar` (mặc định `9999`). Máy chạy AdminApp kết nối được tới PostgreSQL (cổng `5432`) và tới `server.jar` |
| Tùy chọn | Tài khoản Gmail có App Password (gửi mật khẩu mới qua email), API key của dịch vụ LLM tương thích OpenAI (trợ lý AI) |

Không cần cài JavaFX hay thêm tham số `--module-path`.

## 2. Chuẩn bị

### 2.1. Lấy bản release

Thư mục `release/` của bài nộp có sẵn `server.jar`, `admin.jar`, `user.jar` và `config.example.properties`. Nếu build lại từ mã nguồn, chạy ở thư mục gốc repo:

```
script\build_release.bat
```

Script build cả 4 module (bỏ qua test), rồi chép 3 jar và `config.example.properties` vào `release/`.

### 2.2. Tạo cơ sở dữ liệu

`script/create_db.sql` gồm toàn bộ schema và dữ liệu demo. File này chỉ chạy được trên database **rỗng**: nếu bảng `users` đã có dữ liệu, script dừng và báo lỗi.

```
createdb -U postgres chatdb
psql -U postgres -d chatdb -v ON_ERROR_STOP=1 -f script/create_db.sql
```

Muốn nạp lại thì tắt `server.jar` trước, chạy `dropdb -U postgres chatdb` rồi làm lại 2 lệnh trên.

### 2.3. File cấu hình `config.properties`

Chép `config.example.properties` thành `config.properties` và **đặt cạnh các file jar**. Cả 3 jar dùng chung một file. Jar tìm cấu hình theo thứ tự: tham số `-Dchat.config=<đường dẫn>` → file `config.properties` nằm cạnh jar → file trong thư mục đang đứng khi chạy lệnh.

| Khóa | Dùng bởi | Ý nghĩa |
|---|---|---|
| `db.url`, `db.user`, `db.password` | server, admin | Chuỗi JDBC tới PostgreSQL, ví dụ `jdbc:postgresql://localhost:5432/chatdb` |
| `chat.host`, `chat.port` | user, admin | Địa chỉ và cổng của máy chạy `server.jar` |
| `chat.port` | server | Cổng TCP server lắng nghe |
| `chat.mock` | user | Để `false` (chỉ dùng `true` khi chạy giao diện với dữ liệu giả lúc phát triển) |
| `admin.token` | server, admin | Chuỗi bí mật dùng chung để AdminApp yêu cầu server đá phiên của tài khoản vừa bị khóa. **Phải điền**, server và AdminApp phải cùng giá trị |
| `smtp.host`, `smtp.port`, `smtp.user`, `smtp.password` | server | Gửi mật khẩu ngẫu nhiên qua email (Gmail: `smtp.gmail.com`, `587`, App Password) |
| `llm.base-url`, `llm.api-key`, `llm.model`, `llm.timeout-ms` | server | Trợ lý AI ở màn hình chat (API dạng OpenAI `chat/completions`) |

Khi chạy trên nhiều máy, mỗi máy giữ một bản `config.properties` cạnh jar. Máy chỉ chạy UserApp chỉ cần sửa `chat.host` thành địa chỉ IP của máy chạy server.

## 3. Thứ tự khởi động

1. **PostgreSQL** đang chạy và đã nạp `create_db.sql`.
2. **Server:** `java -jar server.jar` (mở Command Prompt tại thư mục release). Thấy dòng `Chat TCP server listening on port 9999` là server đã sẵn sàng. Giữ cửa sổ này mở.
3. **AdminApp:** `java -jar admin.jar` (hoặc nhấp đúp file).
4. **UserApp:** `java -jar user.jar`. Mỗi lần chạy mở một cửa sổ, mỗi cửa sổ là một người dùng. Trên một máy có thể mở nhiều cửa sổ để thử chat.

Tắt theo thứ tự ngược lại: đóng UserApp, AdminApp, rồi nhấn `Ctrl+C` ở cửa sổ server.

### Tài khoản demo

Mật khẩu = `Demo` + tên viết hoa chữ đầu + `2026`, ví dụ `demo_an` / `DemoAn2026`.

| Tài khoản | Dùng cho |
|---|---|
| `demo_admin` / `DemoAdmin2026` | AdminApp |
| `demo_an` | Người dùng chính trong video: 4 bạn, 2 lời mời đến, 1 lời mời đi, tin chưa đọc từ `demo_dung` và `demo_tam` |
| `demo_binh`, `demo_chi`, `demo_dung` | Người chat cùng `demo_an`, thành viên nhóm |
| `demo_tam` | Gửi tin spam cho `demo_an`, đang có 2 báo cáo chờ xử lý |
| `demo_hai` | Đang bị khóa, đăng nhập bị từ chối |
| `demo_quan` | Đã bị xóa, đăng nhập bị từ chối |

## 4. Phân hệ người dùng (UserApp)

### 4.1. Đăng nhập (S01)

![S01 Đăng nhập](../../frontend/screens/user/S01-dang-nhap.png)

Nhập tên đăng nhập và mật khẩu, nhấn **Đăng nhập**. Sai mật khẩu, tài khoản đã xóa hoặc bị khóa đều bị từ chối kèm thông báo. Đăng nhập thành công sẽ mở màn hình **Trò chuyện**.

### 4.2. Đăng ký (S02)

![S02 Đăng ký](../../frontend/screens/user/S02-dang-ky.png)

Ở S01 nhấn **Tạo tài khoản**. Các trường có dấu `*` là bắt buộc. Mật khẩu ít nhất 8 ký tự, có cả chữ và số. Tên đăng nhập hoặc email đã dùng sẽ báo lỗi ngay dưới ô nhập. Đăng ký xong, ứng dụng quay về S01 với tên đăng nhập điền sẵn để đăng nhập.

### 4.3. Quên mật khẩu (S03)

![S03 Quên mật khẩu](../../frontend/screens/user/S03-quen-mat-khau.png)

Ở S01 nhấn **Quên mật khẩu?**, nhập email đã đăng ký rồi nhấn **Gửi mật khẩu mới**. Server tạo mật khẩu ngẫu nhiên và gửi vào email. Lần đăng nhập tiếp theo, ứng dụng bắt đổi mật khẩu. Server phải điền đủ các khóa `smtp.*`.

### 4.4. Trò chuyện 1-1 (S04)

![S04 Trò chuyện](../../frontend/screens/user/S04-tro-chuyen.png)

- Cột trái liệt kê các cuộc trò chuyện (riêng và nhóm) kèm số tin chưa đọc, phía trên là dải **Bạn bè đang online**. Chọn một cuộc trò chuyện để mở, gõ vào ô **Soạn tin nhắn…** rồi nhấn **Gửi**. Người nhận đang online thấy tin ngay. Người offline sẽ thấy tin khi đăng nhập lại.
- Cuộn lên để xem tin cũ. Nếu đang xem tin cũ, nhấn **Về tin mới nhất** để quay về cuối.
- **Tìm trong cuộc trò chuyện** (`Ctrl+F`): nhập chuỗi cần tìm, dùng **Kết quả trước** và **Kết quả sau** để nhảy giữa các tin khớp.
- Menu `⋯` ở đầu khung chat:
  - **Chọn tin nhắn để xóa** (S04b): tick một hoặc vài tin rồi nhấn **Xóa**. Tin chỉ bị ẩn với chính mình.

    ![S04b Chọn tin để xóa](../../frontend/screens/user/S04b-chon-tin-de-xoa.png)

  - **Xóa toàn bộ lịch sử…** (D03): sau khi xác nhận, các tin cũ biến mất ở phía mình, phía bên kia vẫn còn.

    ![D03 Xóa lịch sử](../../frontend/screens/user/D03-xoa-lich-su.png)

  - **Hủy kết bạn**.
  - **Báo cáo spam…** (D02): chọn một hoặc nhiều lý do, có thể tick **Chặn luôn người này**, rồi nhấn **Gửi báo cáo**. Mục này chỉ bật khi người kia đã từng nhắn cho mình.

    ![D02 Báo cáo spam](../../frontend/screens/user/D02-bao-cao-spam.png)

  - **Chặn người này…** (D05): chặn xong hai bên không nhắn riêng được nữa, mất quan hệ bạn bè. Bỏ chặn ở **Bạn bè › Đã chặn**.

    ![D05 Chặn](../../frontend/screens/user/D05-chan.png)

- **Trợ lý AI** (nút ở đầu khung chat):
  - **Gợi ý trả lời**: AI đọc các tin gần nhất và đưa ra vài câu trả lời. Bấm một gợi ý để điền vào ô soạn. Ứng dụng không tự gửi.
  - **Sửa câu**: chọn kiểu sửa cho câu đang soạn, rồi nhấn **Dùng bản này** để thay vào ô soạn.

  Server cần điền các khóa `llm.*`.

### 4.5. Tìm tin nhắn trong mọi cuộc trò chuyện (S08)

![S08 Tìm tin nhắn](../../frontend/screens/user/S08-tim-tin-nhan.png)

Bấm ô **Tìm tin nhắn trong mọi cuộc trò chuyện** ở cột trái, nhập từ khóa rồi nhấn Enter. Kết quả gom từ mọi cuộc trò chuyện 1-1. Chọn một kết quả rồi nhấn **Mở cuộc trò chuyện** (hoặc nhấp đúp) để mở S04 ngay tại tin đó. Tin nhóm được mã hóa nên không tìm được ở đây.

### 4.6. Bạn bè (S06)

![S06 Bạn bè](../../frontend/screens/user/S06-ban-be.png)

Mục **Bạn bè** ở thanh bên có 4 tab: **Tất cả**, **Đang online**, **Lời mời**, **Đã chặn**. Ô **Lọc theo tên đăng nhập hoặc họ tên** dùng cho cả 4 tab.

- Mỗi người bạn có nút **Nhắn tin**, **Tạo nhóm** và menu với **Hủy kết bạn**, **Chặn…**.
- Tab **Lời mời**: nhấn **Chấp nhận** hoặc **Từ chối** với lời mời đến. Lời mời mình đã gửi hiện dưới dạng trạng thái ở kết quả tìm kiếm S07.
- Tab **Đã chặn**: nhấn **Bỏ chặn**.

### 4.7. Tìm người dùng (S07)

![S07 Tìm người dùng](../../frontend/screens/user/S07-tim-nguoi-dung.png)

Mục **Tìm người dùng** ở thanh bên: nhập tên đăng nhập hoặc họ tên. Mỗi kết quả có nút **Nhắn tin**, **Tạo nhóm** và **Kết bạn** (hoặc trạng thái lời mời nếu đã gửi).

### 4.8. Nhóm chat (S05, D01, D04)

![S05 Nhóm chat](../../frontend/screens/user/S05-nhom-chat.png)

- **Tạo nhóm** (D01): nhấn **Nhóm mới** ở cột trái, hoặc nút **Tạo nhóm** ở S06/S07. Nhập tên nhóm, thêm ít nhất 1 người khác, rồi nhấn **Tạo nhóm**. Người tạo là admin của nhóm.

  ![D01 Tạo nhóm](../../frontend/screens/user/D01-tao-nhom.png)

- **Mở nhóm và chat**: chọn nhóm ở cột trái. Tin nhóm được **mã hóa đầu cuối** (nhãn `E2EE`): server và cơ sở dữ liệu chỉ lưu bản mã. Sau mỗi lần tạo nhóm, thêm/xóa thành viên hoặc khi thành viên đăng nhập trên máy mới, nhóm ở trạng thái chờ khóa. **Một thành viên đang online cần mở nhóm (S05)** để ứng dụng tự cấp khóa mới. Sau đó mọi thành viên mới gửi được tin. Nhấn **Tải lại** nếu khung soạn chưa mở. **Tải tin cũ hơn** để xem lịch sử.
- **Thông tin nhóm** (nút ở đầu khung chat):
  - **Đổi tên nhóm** (admin).
  - **Thêm thành viên** (D04): chọn người theo tên đăng nhập hoặc họ tên, nhấn **Thêm**. Thành viên mới đọc được tin từ lúc vào nhóm.

    ![D04 Thêm thành viên](../../frontend/screens/user/D04-them-thanh-vien.png)

  - Menu của từng thành viên (admin): **Đặt làm admin nhóm** hoặc **Gỡ quyền admin**, **Xóa khỏi nhóm…**, **Nhắn tin riêng**.
- Hộp thoại chuyển quyền admin (`D06-chuyen-quyen-admin.png`) không nằm trong phạm vi bài nộp.

### 4.9. Hồ sơ và đổi mật khẩu (S09)

![S09 Hồ sơ](../../frontend/screens/user/S09-ho-so.png)

Mục **Hồ sơ** ở thanh bên: sửa họ tên, email, ngày sinh, giới tính, địa chỉ rồi nhấn **Lưu thay đổi** (**Hoàn tác** để bỏ các thay đổi chưa lưu). Tên đăng nhập không đổi được. Phần **Đổi mật khẩu**: nhập mật khẩu hiện tại, mật khẩu mới (ít nhất 8 ký tự, có chữ và số) và nhập lại, rồi nhấn **Đổi mật khẩu**.

**Đăng xuất** ở cuối thanh bên.

## 5. Phân hệ quản trị (AdminApp)

### 5.1. Đăng nhập quản trị (S10)

![S10 Đăng nhập quản trị](../../frontend/screens/admin/S10-dang-nhap-quan-tri.png)

Chỉ tài khoản có quyền quản trị (`demo_admin`) đăng nhập được. AdminApp đọc thẳng PostgreSQL theo `db.*` trong `config.properties`, dòng cuối màn hình ghi CSDL đang dùng.

### 5.2. Người dùng (S11)

![S11 Người dùng](../../frontend/screens/admin/S11-nguoi-dung.png)

- Lọc theo họ tên hoặc tên đăng nhập và theo trạng thái (**Hoạt động**, **Bị khóa**). Bấm tiêu đề cột **Họ tên** hoặc **Ngày tạo** để sắp xếp. **Trước** và **Sau** để chuyển trang.
- **Thêm người dùng** (S11a) và **Sửa** (S11b): form thông tin. Khi thêm mới phải nhập **Mật khẩu ban đầu** (có nút **Tạo ngẫu nhiên**).

  ![S11a Thêm người dùng](../../frontend/screens/admin/S11a-them-nguoi-dung.png)
  ![S11b Sửa người dùng](../../frontend/screens/admin/S11b-sua-nguoi-dung.png)

- **Đặt lại mật khẩu** (S11c): tự gõ mật khẩu mới (hoặc **Tạo ngẫu nhiên**) rồi nhấn **Đặt lại mật khẩu**. Hoặc nhấn **Gửi mật khẩu ngẫu nhiên qua email**: server tạo mật khẩu, gửi mail cho người dùng và bắt họ đổi mật khẩu ở lần đăng nhập sau. Nút này tắt nếu tài khoản đang bị khóa.

  ![S11c Đặt lại mật khẩu](../../frontend/screens/admin/S11c-dat-lai-mat-khau.png)

- **Khóa** / **Mở khóa**: khóa xong, nếu người đó đang online thì phiên bị đá về màn hình đăng nhập (cần `admin.token`).
- **Xóa**: xóa mềm, tài khoản biến khỏi danh sách và không đăng nhập được nữa.
- Khung chi tiết bên phải có các tab **Thông tin**, **Lịch sử đăng nhập** và danh sách bạn bè của người đang chọn.

### 5.3. Nhật ký đăng nhập (S12)

![S12 Nhật ký đăng nhập](../../frontend/screens/admin/S12-nhat-ky-dang-nhap.png)

Danh sách mọi lần đăng nhập, mới nhất trước. Lọc theo khoảng ngày **Từ**–**Đến** và theo tên đăng nhập hoặc họ tên.

### 5.4. Nhóm chat (S13)

![S13 Nhóm chat](../../frontend/screens/admin/S13-nhom-chat.png)

Lọc theo tên nhóm, bấm tiêu đề cột **Tên nhóm** hoặc **Ngày tạo** để sắp xếp. Chọn một nhóm để xem danh sách thành viên và danh sách admin của nhóm.

### 5.5. Báo cáo spam (S14)

![S14 Báo cáo spam](../../frontend/screens/admin/S14-bao-cao-spam.png)

Lọc theo khoảng thời gian **Từ**–**Đến** và theo tên đăng nhập hoặc email của người bị báo cáo. Bấm tiêu đề cột **Thời gian** hoặc **Người bị báo cáo** để sắp xếp. Ở cột **Xử lý** của báo cáo đang chờ: **Bỏ qua**, hoặc **Khóa tài khoản** người bị báo cáo (đá phiên đang mở như ở S11).

### 5.6. Thống kê (S15–S17)

- **Đăng ký mới** (S15): danh sách người đăng ký trong khoảng **Từ**–**Đến** (nhấn **Xem**), lọc theo tên hoặc email, bấm tiêu đề cột **Họ tên**, **Email** hoặc **Thời gian tạo** để sắp xếp. Phần **Biểu đồ theo năm**: chọn năm để xem số người đăng ký theo từng tháng (rê chuột vào cột để xem số liệu).

  ![S15a Biểu đồ đăng ký](../../frontend/screens/admin/S15a-dang-ky-moi-bieu-do.png)
  ![S15b Danh sách đăng ký](../../frontend/screens/admin/S15b-dang-ky-moi-danh-sach.png)

- **Số lượng bạn bè** (S16): mỗi người dùng kèm số bạn trực tiếp và số bạn của bạn. Lọc theo tên, lọc theo **Số bạn trực tiếp** (`=`, `<`, `>` một số), sắp xếp theo tên hoặc ngày tạo.

  ![S16 Số lượng bạn bè](../../frontend/screens/admin/S16-so-luong-ban-be.png)

- **Người dùng hoạt động** (S17): trong khoảng **Từ**–**Đến**, mỗi người có số lần mở ứng dụng, số người đã nhắn riêng, số nhóm đã nhắn. Lọc theo tên, lọc theo **Lượt mở ứng dụng**, sắp xếp theo tên hoặc ngày tạo. Phần **Biểu đồ theo năm** cho số người hoạt động theo tháng.

  ![S17a Danh sách hoạt động](../../frontend/screens/admin/S17a-hoat-dong-danh-sach.png)
  ![S17b Biểu đồ hoạt động](../../frontend/screens/admin/S17b-hoat-dong-bieu-do.png)

## 6. Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| `java` không chạy được, hoặc báo `UnsupportedClassVersionError` | Cài JDK/JRE 21 trở lên và thêm vào `PATH` |
| UserApp báo không kết nối được server | Kiểm tra `server.jar` đang chạy, `chat.host`/`chat.port` ở máy UserApp khớp với máy server, tường lửa Windows cho phép cổng đó |
| AdminApp không đăng nhập được, báo lỗi CSDL | Kiểm tra `db.url`, `db.user`, `db.password` và PostgreSQL đang chạy |
| Khóa tài khoản ở S11/S14 nhưng người dùng vẫn online | `admin.token` trống hoặc khác nhau giữa máy server và máy AdminApp |
| `create_db.sql` báo cần database rỗng | Xóa database rồi tạo lại (mục 2.2) |
| Nhóm không gửi được tin, khung soạn bị khóa | Nhóm đang chờ khóa: một thành viên online mở nhóm rồi nhấn **Tải lại** (mục 4.8) |
| Quên mật khẩu / gửi mật khẩu qua email báo lỗi | Kiểm tra `smtp.*` ở máy server (Gmail cần App Password) |
| Trợ lý AI báo lỗi | Kiểm tra `llm.base-url`, `llm.api-key`, `llm.model` ở máy server |
