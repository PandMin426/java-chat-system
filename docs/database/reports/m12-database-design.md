# Thiết kế cơ sở dữ liệu

Hệ thống dùng PostgreSQL 17 với 15 bảng. Bảng `conversation_members` liên kết tài khoản (`users`) với hội thoại (`conversations`), giúp mỗi người lưu riêng mốc đã đọc và mốc xóa lịch sử trong từng cuộc trò chuyện.

## Sơ đồ quan hệ

![Sơ đồ 15 bảng, khóa chính và 33 khóa ngoại của hệ thống chat](./m12-erd.png)

*Hình. Sơ đồ quan hệ của hệ thống chat. Mỗi mũi tên biểu diễn một khóa ngoại, kể cả khi khóa gồm nhiều cột. Các đường cùng nối hai bảng được phân biệt theo vai trò hoặc theo mã khóa ngoại trong lược đồ SQL.*

## Chức năng của 15 bảng

Các cột cùng xuất hiện trong một ô **Khóa chính** tạo thành một khóa ghép. Chẳng hạn, trong `friendships`, mỗi cặp người dùng chỉ có một bản ghi dù một người có thể kết bạn với nhiều người khác.

| Bảng | Khóa chính | Chức năng và liên kết chính |
|---|---|---|
| `users` | `user_id` | Lưu hồ sơ, mật khẩu đã băm, vai trò hệ thống, trạng thái khóa và thời điểm xóa mềm. |
| `login_history` | `login_id` | Ghi mỗi lần đăng nhập thành công, kèm mã tài khoản và tên tại thời điểm đăng nhập. |
| `friend_requests` | `request_id` | Ghi người gửi, người nhận, trạng thái và thời điểm xử lý lời mời kết bạn. |
| `friendships` | `user_low_id`, `user_high_id` | Lưu một cặp tài khoản đã kết bạn theo thứ tự mã tăng dần. |
| `user_blocks` | `blocker_id`, `blocked_id` | Lưu quan hệ chặn có hướng từ người chặn đến người bị chặn. |
| `conversations` | `conversation_id` | Xác định người tạo và loại hội thoại. Chat riêng lưu cặp tài khoản, chat nhóm lưu tên nhóm. |
| `conversation_members` | `conversation_id`, `user_id` | Lưu mốc đã đọc và mốc xóa lịch sử của từng người trong hội thoại, kể cả sau khi quản trị viên xóa người đó khỏi nhóm. |
| `membership_periods` | `period_id` | Ghi từng lần tham gia của một thành viên, gồm vai trò, thời điểm bắt đầu và kết thúc lần tham gia. |
| `messages` | `message_id` | Gắn tin với hội thoại, người gửi và lần tham gia của họ. Tin nhóm còn tham chiếu phiên khóa và quyền gửi của thiết bị. |
| `message_hidden` | `message_id`, `user_id` | Ghi tin mà một người đã ẩn. Tin và người ẩn phải thuộc cùng hội thoại. |
| `e2ee_devices` | `device_id` | Lưu khóa công khai của thiết bị, chủ sở hữu, thời điểm cấp quyền và thu hồi. |
| `group_key_epochs` | `key_epoch_id` | Ghi khoảng thời gian và trạng thái sử dụng của từng phiên khóa trong nhóm. |
| `group_key_grants` | `key_epoch_id`, `device_id` | Lưu khóa nhóm đã mã hóa cho từng thiết bị, gắn với đúng chủ thiết bị và lần tham gia. |
| `spam_reports` | `report_id` | Ghi người báo cáo, người bị báo cáo, lý do, trạng thái và người xử lý khi có kết quả. |
| `admin_audit_log` | `audit_id` | Ghi người thực hiện thao tác quản trị, thời điểm, kết quả và tài khoản hoặc báo cáo liên quan. |

## Ràng buộc toàn vẹn chính

### Tài khoản và quan hệ xã hội

Tên đăng nhập và email phải duy nhất, không phân biệt chữ hoa và chữ thường. Khi xóa mềm tài khoản, hệ thống giữ các liên kết với tin nhắn và nhật ký bằng cách ghi thời điểm xóa.

Với hai tài khoản 12 và 27, `friendships` chỉ chấp nhận cặp (12, 27) và khóa chính ngăn lưu trùng. Mỗi cặp chỉ có thể có một lời mời đang chờ, tính cả hai hướng. Riêng với thao tác chặn, thứ tự hai mã xác định ai chặn ai.

### Hội thoại và trạng thái cá nhân

Mỗi cặp tài khoản chỉ có một hội thoại riêng (`PRIVATE`). Hai mã được lưu theo thứ tự tăng dần, nên cả hai người đều mở lại cùng hội thoại. Người tạo phải thuộc cặp này. Hội thoại nhóm (`GROUP`) phải có tên và để trống hai cột dành cho cặp tài khoản riêng.

Hai quan hệ “Đã đọc” và “Đã xóa đến” trên sơ đồ gắn từng mốc tin nhắn với đúng hội thoại. Nếu tin 58 thuộc hội thoại A thì không thể dùng tin này làm mốc trong hội thoại B. F26 và F27 yêu cầu tin bị ẩn và người ẩn thuộc cùng hội thoại. Ứng dụng áp dụng các mốc và danh sách tin ẩn khi trả lịch sử riêng cho từng người.

### Lần tham gia và quyền đọc tin nhóm

Mỗi thành viên có tối đa một lần tham gia chưa kết thúc trong mỗi hội thoại. Khi thành viên được thêm lại vào nhóm, hệ thống giữ bản ghi `conversation_members` và tạo một dòng `membership_periods` mới. Trạng thái cá nhân được giữ qua các lần tham gia.

Ví dụ, quản trị viên xóa An khỏi nhóm lúc 9 giờ. Lúc 11 giờ, An được thêm lại vào nhóm. Khi thay đổi thành viên, ứng dụng mở phiên khóa mới. Thiết bị của An không được cấp khóa cho khoảng vắng mặt nên không thể đọc tin gửi lúc 10 giờ. Nếu dùng lại đúng thiết bị còn hiệu lực, An vẫn có thể đọc những tin đã được cấp quyền trước 9 giờ. Máy chủ kiểm tra thời gian và quyền truy cập khi trả lịch sử.

### Dữ liệu tin nhắn và khóa mã hóa

Ràng buộc `messages_payload_shape_check` quy định hai cách lưu tin. Tin riêng có nội dung văn bản và để trống các trường mã hóa. Tin nhóm bắt buộc có bản mã, phiên bản định dạng, mã phiên khóa và mã thiết bị gửi. Cột `text_content` của tin nhóm phải là `NULL`.

Mỗi tài khoản có tối đa một thiết bị chưa bị thu hồi. Mỗi nhóm có tối đa một phiên khóa chưa kết thúc. F17–F19 gắn khóa đã bọc với phiên khóa, lần tham gia và chủ thiết bị. F21–F23 buộc tin nhóm tham chiếu đúng phiên khóa, thiết bị và lần tham gia của người gửi.

Thiết bị thành viên tạo khóa nhóm và mã hóa khóa đó cho từng thiết bị nhận. Máy chủ kiểm tra danh sách người nhận, lưu đủ các bản cấp khóa và kích hoạt phiên khóa trong một giao dịch. PostgreSQL kiểm tra các liên kết. Máy chủ kiểm tra quyền gửi và thiết bị nhận xác thực bản mã.

### Báo cáo spam và nhật ký quản trị

Một người không thể tự báo cáo chính mình. Với mỗi cặp có hướng gồm người báo cáo và người bị báo cáo, chỉ được có một báo cáo đang chờ xử lý. Khi chuyển sang đã xử lý hoặc bỏ qua, bản ghi phải có người xử lý và thời điểm xử lý không sớm hơn lúc báo cáo. Trong nhật ký quản trị, F31 xác định người thực hiện. F32 và F33 cho biết tài khoản và báo cáo liên quan nếu có.
