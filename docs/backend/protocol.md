# Hợp đồng socket Java Chat System

**Phiên bản giao thức 1 · Bản để Minh và Trang tích hợp.** UserApp trao đổi JSON với ChatServer qua TCP bằng `java.net.Socket` và `java.net.ServerSocket`. AdminApp truy cập PostgreSQL qua JDBC và dùng socket cho `ADMIN_KICK`. Tài liệu này xác định dữ liệu trao đổi để frontend làm mock và backend cài handler.

Tên lệnh và push của ba đợt theo [Hợp đồng tích hợp trong roadmap](../project_roadmap.md). Quy tắc nghiệp vụ lấy từ [use cases](../ai/requirements-analysis/use-case-specification.md), [thiết kế PostgreSQL](../database/design-baseline.md) và [truy vấn mẫu](../../script/queries.sql).

## Đóng khung và phân luồng

- Một frame là đúng một JSON object UTF-8 trên một dòng, kết thúc bằng LF (`\n`). Xuống dòng trong nội dung tin được escape trong chuỗi JSON. Bên nhận đọc đến LF trước khi parse. Bên gửi ghi trọn từng frame rồi flush, kể cả khi phản hồi và push cùng chờ gửi.
- ChatServer nhận tối đa 1 MiB (1.048.576 byte UTF-8) cho mỗi frame yêu cầu, không tính LF. Khi vượt giới hạn, server đóng kết nối đó.
- `reqId` là số nguyên dương Java `long`, tăng dần trên từng kết nối. Kết nối mới có dãy riêng. Client đối chiếu phản hồi theo `reqId`. Push có thể đến xen giữa các phản hồi, được nhận diện bằng việc không có `reqId`.
- `type` là tên lệnh chữ hoa. Phản hồi dùng lại `type` và `reqId` của request. `payload` là object khi xuất hiện, kể cả lệnh không cần đầu vào hoặc kết quả rỗng. Phản hồi thành công có `ok: true` và `payload`. Phản hồi lỗi có `ok: false` và `error`. Client bỏ qua trường lạ ở mọi cấp của phản hồi và push.
- Payload sai kiểu, thiếu trường bắt buộc, thừa trường hoặc có khóa JSON trùng trả `VALIDATION` nếu xác định được `type` và `reqId`. Nếu frame bị lỗi đến mức không xác định được request nào, hoặc EOF đến giữa frame, kết thúc kết nối để client xử lý các request đang chờ. Lệnh chưa biết nhưng frame còn hợp lệ trả `VALIDATION` với cùng `type` và `reqId`.
- UserApp dùng `LOGIN` để gắn danh tính với socket. `REGISTER`, `LOGIN` và `RESET_PASSWORD` dùng trước khi xác thực. Các lệnh UserApp còn lại, kể cả `LOGOUT`, lấy danh tính và quyền thiết bị từ phiên. AdminApp có thể gọi `ADMIN_KICK` trên kết nối mới bằng `adminToken` trong từng request. `userId` trong payload, nếu có, là đối tượng thao tác.
- Khi mất kết nối, client kết thúc các request đang chờ, kết nối lại và đăng nhập. Sau đó lấy lại danh sách, lời mời và lịch sử cần thiết. Push chỉ phục vụ phiên online, dữ liệu đã lưu là nguồn để đọc bù. Không tự gửi lại lệnh thay đổi dữ liệu khi chưa biết request cũ đã thực hiện hay chưa. `reqId` dùng để ghép phản hồi trong một kết nối.
- Một UserApp đang hoạt động cho mỗi tài khoản. Đăng nhập thành công ở kết nối mới thu hồi phiên cũ bằng `FORCE_LOGOUT` và đóng socket cũ. Khóa/xóa thu hồi phiên mục tiêu. Server kiểm tra lại trạng thái tài khoản và quyền trước thao tác có bảo vệ, kể cả khi không gửi được thông báo ngắt phiên.

**Ví dụ thứ tự trao đổi**

JSON trong tài liệu được trình bày nhiều dòng để dễ đọc. Khi truyền qua socket, serialize mỗi object thành một dòng rồi thêm LF.

**Client → Server · Yêu cầu xem danh sách đã chặn**

```json
{
  "type": "GET_BLOCKED",
  "reqId": 17,
  "payload": {}
}
```

**Server → Client · Push trạng thái bạn bè**

```json
{
  "type": "FRIEND_STATUS",
  "payload": {
    "userId": 102,
    "online": true
  }
}
```

**Server → Client · Phản hồi danh sách đã chặn**

```json
{
  "type": "GET_BLOCKED",
  "reqId": 17,
  "ok": true,
  "payload": {
    "items": [],
    "page": 1,
    "pageSize": 50,
    "totalItems": 0
  }
}
```

**Client → Server · Yêu cầu đánh dấu đã đọc**

```json
{
  "type": "MARK_READ",
  "reqId": 18,
  "payload": {
    "conversationId": 301,
    "messageId": 999
  }
}
```

**Server → Client · Phản hồi lỗi**

```json
{
  "type": "MARK_READ",
  "reqId": 18,
  "ok": false,
  "error": {
    "code": "NOT_FOUND",
    "message": "Không tìm thấy tin có thể đánh dấu đã đọc."
  }
}
```

## Kiểu dữ liệu và quy ước dùng chung

| Dữ liệu | Kiểu và cách dùng |
|---|---|
| ID, số đếm | JSON integer. ID nghiệp vụ và `reqId` là Java `long` dương. Số đếm là `long` không âm. `deviceUid` là chuỗi UUID. |
| Ngày giờ | Instant ISO-8601 UTC ví dụ `2026-11-27T03:30:00Z`. `birthDate` là ngày `YYYY-MM-DD`. |
| Optional và null | Trường được mô tả là tùy chọn hoặc có dấu `?` có thể bỏ qua. `null` trong request tương đương bỏ qua trường tùy chọn. `UPDATE_PROFILE` áp dụng quy tắc PATCH riêng. Trường bắt buộc phải có giá trị đúng kiểu. Phản hồi giữ các trường theo hợp đồng, kể cả trường có giá trị `null`. |
| Danh sách | `page` và `pageSize` tùy chọn, mặc định 1 và 50. Kích thước 1–50. Kết quả có `items,page,pageSize,totalItems`. Lọc trước khi đếm, trả `items: []` khi trang rỗng. Dùng thêm ID để ổn định khi khóa sắp xếp chính trùng. Với `GET_FRIENDS`, `GET_FRIEND_REQUESTS` và `GET_BLOCKED`, client cần tải thêm từng trang nếu chưa phủ `totalItems`, giữ nguyên bộ lọc và thứ tự sắp xếp. |
| Tin nhắn | `limit` tùy chọn, mặc định 50 và trong khoảng 1–50. Dùng `nextBeforeMessageId` cho tin cũ hơn hoặc `nextAfterMessageId` trong `LOAD_HISTORY` cho tin mới hơn. Mốc cũ hơn lấy từ ID nhỏ nhất của trang, mốc mới hơn lấy từ ID lớn nhất của trang. Mốc là `null` nếu hết tin theo hướng tương ứng. Giữ nguyên hội thoại và bộ lọc khi tải tiếp. |
| Hồ sơ | `PublicUser` gồm `userId,username,fullName`. Với tài khoản đã xóa mềm còn xuất hiện trong dữ liệu lịch sử, server giữ `userId`, trả `username: null` và `fullName: "Người dùng đã bị xóa"` (D11). Hồ sơ bản thân có thêm thông tin như trong mẫu. `address,birthDate,gender` có thể `null`. Ghi giới tính dùng `Nam`, `Nữ`, `Khác` hoặc `null`. Khi đọc có thể gặp nhãn cũ đã lưu. |
| Hội thoại | `conversationId` dùng chung cho PRIVATE và GROUP. `conversationType` xác định dạng JSON. PRIVATE dùng `peerIsFriend` để nhận diện bạn bè hoặc hiển thị nhãn Người lạ. `peerOnline` là `true` hoặc `false` khi là bạn, `null` trong các trường hợp còn lại (D21). Client khóa ô nhập PRIVATE khi `blockedByMe: true`. Server kiểm tra hai hướng chặn khi gửi và trả `BLOCKED` với thông báo chung. GROUP có `groupName,closedAt,myGroupRole,memberCount,epochId,epochStatus,myPeriodId,canSend` và không có nội dung xem trước bằng văn bản. `lastMessageId,lastMessageAt` là `null` nếu chưa có tin hiển thị. `myGroupRole` là `null` nếu không còn vai trò hiện hành. |
| Tin và mã hóa nhóm | PRIVATE có `text`. GROUP có `ciphertext,payloadVersion,epochId,senderDeviceId,senderPeriodId`. `publicKey,wrappedKey,ciphertext` là Base64 chuẩn của dữ liệu byte. Giao thức hiện tại dùng `keyFormatVersion=1`, `envelopeVersion=2` và `payloadVersion=2`. Các chuỗi Base64 mẫu chỉ minh họa định dạng truyền. |
| Trạng thái | Tài khoản `ACTIVE/LOCKED`, xóa mềm bằng `deletedAt`. Vai trò hệ thống `USER/ADMIN`. Vai trò nhóm `MEMBER/ADMIN`. Lời mời `PENDING/ACCEPTED/REJECTED/CANCELLED`. Spam `PENDING/RESOLVED/DISMISSED`. Epoch `PENDING/ACTIVE/CLOSED`. |
| Bảo mật dữ liệu | Mật khẩu và `adminToken` chỉ có trong request tương ứng. Không gửi bản băm, khóa riêng, khóa nhóm dạng rõ, cấu hình DB hoặc bí mật SMTP/AI trong phản hồi/push. Server lấy sender và phạm vi khóa từ phiên hiện tại. |

Mỗi lệnh có ví dụ JSON cho yêu cầu và phản hồi. Ví dụ ở các mục độc lập với nhau. Mật khẩu và token trong mẫu chỉ dùng minh họa.

## Mã lỗi

`error` gồm `code`, `message` và trường tùy chọn `field`. Khi lỗi liên quan tới một ô nhập, `field` là tên trường trong request. Client gắn lỗi vào ô tương ứng hoặc hiển thị lỗi chung nếu `field` vắng hay chưa nhận diện được.

| Code | Trường hợp |
|---|---|
| `VALIDATION` | Frame nhận diện được nhưng dữ liệu sai kiểu, thiếu trường, giá trị sai hoặc lệnh không được hỗ trợ. |
| `UNAUTHENTICATED` | Chưa đăng nhập, sai thông tin đăng nhập, hoặc phiên đã bị thu hồi. |
| `FORBIDDEN` | Người gọi thiếu quyền thực hiện hành động hoặc `adminToken` không hợp lệ. |
| `NOT_FOUND` | Không tồn tại hoặc tài nguyên nằm ngoài phạm vi được xem. |
| `CONFLICT` | Trùng dữ liệu, trạng thái đã đổi hoặc điều kiện ghi không còn đúng. |
| `BLOCKED` | Quy tắc chặn ngăn thao tác. Thông báo không tiết lộ ai đã chặn người gọi. |
| `LOCKED` | Đã xác minh thông tin đăng nhập nhưng tài khoản đang khóa. |
| `RATE_LIMITED` | Vượt hạn mức của lệnh tương ứng. |
| `UNAVAILABLE` | Phụ thuộc như SMTP, AI hay nguồn trạng thái phiên đang lỗi hoặc quá thời gian chờ. |
| `INTERNAL` | Lỗi ngoài dự kiến. Phản hồi chỉ chứa thông báo an toàn cho người dùng. |

`UNAUTHENTICATED`, `FORBIDDEN` có thể áp dụng cho mọi lệnh cần phiên. `INTERNAL` áp dụng chung. Danh sách dưới từng lệnh ghi các lỗi cụ thể thêm vào quy tắc chung.

## Đợt 1 · Tài khoản, bạn bè và chat riêng

### `REGISTER`

**Quyền** — Chưa đăng nhập. username 3–30 ký tự ASCII chữ/số/gạch dưới, email đúng định dạng. username/email duy nhất không phân biệt hoa thường, gồm tài khoản đã xóa mềm. password ≥8 ký tự có chữ và số, tối đa 72 byte UTF-8 (vượt giới hạn trả `VALIDATION` với `field: "password"`). address, birthDate, gender tùy chọn, có thể null. Ngày sinh sau ngày hiện tại theo múi giờ Asia/Ho_Chi_Minh trả VALIDATION với field: "birthDate". Tạo USER SELF_REGISTERED. Người dùng đăng nhập bằng LOGIN sau khi đăng ký.

**Lỗi** — `VALIDATION`, `CONFLICT`. Tên đăng nhập hoặc email trùng trả `CONFLICT` với `field: "username"` hoặc `field: "email"` tương ứng.

**Yêu cầu**

```json
{
  "type": "REGISTER",
  "reqId": 1,
  "payload": {
    "username": "an_nguyen",
    "fullName": "Nguyễn Văn An",
    "email": "an@example.test",
    "password": "MockOnly2026",
    "birthDate": "2004-05-12"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "REGISTER",
  "reqId": 1,
  "ok": true,
  "payload": {
    "profile": {
      "userId": 101,
      "username": "an_nguyen",
      "fullName": "Nguyễn Văn An",
      "email": "an@example.test",
      "address": null,
      "birthDate": "2004-05-12",
      "gender": null,
      "createdAt": "2026-11-26T02:00:00Z",
      "mustChangePassword": false
    }
  }
}
```

### `LOGIN`

**Quyền** — Chưa đăng nhập. So username không phân biệt hoa thường. Kiểm tra mật khẩu trước khi báo LOCKED. Mỗi lần thành công ghi một login_history. Phiên UserApp mới thay phiên cũ. Sau khi trả kết quả, các client đọc lại danh sách hội thoại/lời mời để lấy dữ liệu bỏ lỡ.

UserApp dùng `profile.mustChangePassword` để hiện banner nhắc đổi mật khẩu, rồi gọi `GET_FRIENDS` và `GET_CONVERSATIONS` để tải dữ liệu màn hình chính.

**Lỗi** — `VALIDATION`, `UNAUTHENTICATED`, `LOCKED`, `FORBIDDEN`, `UNAVAILABLE`.

**Push liên quan** — FORCE_LOGOUT, FRIEND_STATUS.

**Yêu cầu**

```json
{
  "type": "LOGIN",
  "reqId": 2,
  "payload": {
    "username": "an_nguyen",
    "password": "MockOnly2026"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "LOGIN",
  "reqId": 2,
  "ok": true,
  "payload": {
    "profile": {
      "userId": 101,
      "username": "an_nguyen",
      "fullName": "Nguyễn Văn An",
      "email": "an@example.test",
      "address": null,
      "birthDate": "2004-05-12",
      "gender": "Nam",
      "createdAt": "2026-11-26T02:00:00Z",
      "mustChangePassword": false
    }
  }
}
```

### `LOGOUT`

**Quyền** — UserApp hoặc AdminApp. Thu hồi đúng phiên đang gọi. Server gửi phản hồi trước khi đóng socket. UserApp rời thì cập nhật trạng thái online nếu phiên đó còn là phiên hiện hành.

**Push liên quan** — FRIEND_STATUS.

**Yêu cầu**

```json
{
  "type": "LOGOUT",
  "reqId": 3,
  "payload": {}
}
```

**Phản hồi thành công**

```json
{
  "type": "LOGOUT",
  "reqId": 3,
  "ok": true,
  "payload": {}
}
```

### `UPDATE_PROFILE`

**Quyền** — UserApp. Gửi ít nhất một trường trong `fullName`, `email`, `address`, `birthDate`, `gender`. Bỏ trường thì giữ nguyên giá trị. `null` xóa giá trị của `address`, `birthDate` hoặc `gender`. `fullName` và `email` phải là chuỗi hợp lệ khi được gửi. Tên đăng nhập bất biến.

**Lỗi** — `VALIDATION`, `CONFLICT`. Như `REGISTER`, ngày sinh sau ngày hiện tại theo múi giờ `Asia/Ho_Chi_Minh` trả `VALIDATION` với `field: "birthDate"`. Khi đó, server giữ nguyên toàn bộ hồ sơ. Email trùng trả `CONFLICT` với `field: "email"`.

**Yêu cầu**

```json
{
  "type": "UPDATE_PROFILE",
  "reqId": 4,
  "payload": {
    "fullName": "Nguyễn Văn An",
    "address": null
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "UPDATE_PROFILE",
  "reqId": 4,
  "ok": true,
  "payload": {
    "profile": {
      "userId": 101,
      "username": "an_nguyen",
      "fullName": "Nguyễn Văn An",
      "email": "an@example.test",
      "address": null,
      "birthDate": "2004-05-12",
      "gender": "Nam",
      "createdAt": "2026-11-26T02:00:00Z",
      "mustChangePassword": false
    }
  }
}
```

### `CHANGE_PASSWORD`

**Quyền** — UserApp. Mật khẩu hiện tại phải đúng. Mật khẩu mới đạt cùng điều kiện `REGISTER` và khác mật khẩu cũ. Server lưu hash mới và hạ `mustChangePassword` trong cùng giao dịch. Sau khi giao dịch thành công, server thu hồi phiên gửi yêu cầu, trả ACK `ok: true` với `payload: {}` rồi đóng socket. UserApp đưa người dùng về màn hình đăng nhập. Phiên tiếp tục hoạt động khi lệnh trả lỗi.

**Lỗi** — Mật khẩu hiện tại sai trả `VALIDATION` với `field: "currentPassword"`. Mật khẩu mới trùng mật khẩu cũ hoặc không đạt quy tắc mật khẩu trả `VALIDATION` với `field: "newPassword"`.

**Yêu cầu**

```json
{
  "type": "CHANGE_PASSWORD",
  "reqId": 5,
  "payload": {
    "currentPassword": "MockOnly2026",
    "newPassword": "MockNew2026"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "CHANGE_PASSWORD",
  "reqId": 5,
  "ok": true,
  "payload": {}
}
```

**Phản hồi khi mật khẩu hiện tại sai**

```json
{
  "type": "CHANGE_PASSWORD",
  "reqId": 5,
  "ok": false,
  "error": {
    "code": "VALIDATION",
    "message": "Mật khẩu hiện tại không đúng.",
    "field": "currentPassword"
  }
}
```

### `GET_FRIENDS`

**Quyền** — UserApp. q và onlineOnly tùy chọn, lọc trước khi đếm và phân trang. q lọc tên/username không phân biệt hoa thường và dấu. Ưu tiên online, sau đó fullName rồi userId. Bạn bị khóa vẫn hiện trong tab Tất cả với `online: false`. Tab Đang online chỉ hiện bạn đang kết nối có tài khoản hoạt động. Bạn đã xóa mềm bị loại khỏi danh sách và `totalItems`.

**Lỗi** — `VALIDATION`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "GET_FRIENDS",
  "reqId": 6,
  "payload": {
    "q": "thao",
    "onlineOnly": true,
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_FRIENDS",
  "reqId": 6,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "online": true,
        "friendsSince": "2026-11-26T02:00:00Z"
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `SEARCH_USERS`

**Quyền** — UserApp. q ≥2 ký tự sau trim, chuỗi con đúng dấu, không phân biệt hoa thường. Chỉ trả tài khoản `USER`. Loại mình, tài khoản khóa/xóa và người đã chặn mình. relation ∈ NONE, SENT, INCOMING, FRIEND. pendingRequestId có giá trị khi SENT/INCOMING. blockedByMe chỉ tiết lộ cạnh do chính người gọi tạo. Sắp userId tăng.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "SEARCH_USERS",
  "reqId": 7,
  "payload": {
    "q": "Thảo",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "SEARCH_USERS",
  "reqId": 7,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "relation": "NONE",
        "pendingRequestId": null,
        "blockedByMe": false,
        "canStartPrivateChat": true
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `FRIEND_REQUEST_SEND`

**Quyền** — UserApp. Người nhận phải là tài khoản `USER` đang hoạt động và chưa bị xóa. Nếu không tìm thấy người nhận đủ điều kiện, trả `NOT_FOUND`. Không tự mời và không gửi nếu hai bên đã là bạn hoặc bị chặn. Trong cùng giao dịch, nếu có PENDING ngược chiều thì chấp nhận luôn và trả lời mời ACCEPTED. Lời mời cùng chiều đã PENDING trả CONFLICT.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `BLOCKED`.

**Push liên quan** — FRIEND_REQUEST_NEW hoặc FRIEND_LIST_CHANGED.

**Yêu cầu**

```json
{
  "type": "FRIEND_REQUEST_SEND",
  "reqId": 8,
  "payload": {
    "recipientUserId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "FRIEND_REQUEST_SEND",
  "reqId": 8,
  "ok": true,
  "payload": {
    "request": {
      "requestId": 201,
      "sender": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "recipient": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "status": "PENDING",
      "requestedAt": "2026-11-26T02:00:00Z",
      "resolvedAt": null
    }
  }
}
```

### `FRIEND_REQUEST_RESPOND`

**Quyền** — UserApp. Người nhận chọn ACCEPT hoặc REJECT. Người gửi chọn CANCEL để hủy lời mời của mình. Chỉ chuyển từ PENDING. Gửi lại cùng kết quả đã ghi trả kết quả đó. Trạng thái không tương thích hoặc ACCEPT lời mời PENDING từ tài khoản đã khóa hay xóa mềm trả CONFLICT. Lời mời ngoài quyền trả NOT_FOUND.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — FRIEND_LIST_CHANGED.

**Yêu cầu**

```json
{
  "type": "FRIEND_REQUEST_RESPOND",
  "reqId": 9,
  "payload": {
    "requestId": 201,
    "action": "ACCEPT"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "FRIEND_REQUEST_RESPOND",
  "reqId": 9,
  "ok": true,
  "payload": {
    "request": {
      "requestId": 201,
      "sender": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "recipient": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "status": "ACCEPTED",
      "requestedAt": "2026-11-26T02:00:00Z",
      "resolvedAt": "2026-11-27T03:30:00Z"
    }
  }
}
```

### `GET_FRIEND_REQUESTS`

**Quyền** — UserApp. direction bắt buộc: INCOMING hoặc OUTGOING. Chỉ PENDING của người gọi có bên còn lại đang hoạt động và chưa xóa mềm. Lọc trước khi đếm và phân trang. Lời mời vẫn lưu và hiện lại nếu bên còn lại được mở khóa khi lời mời vẫn PENDING. q tùy chọn, tìm bên còn lại theo quy tắc GET_FRIENDS. Sắp requestedAt rồi requestId giảm. Bỏ q nếu đọc tổng để hiện badge.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "GET_FRIEND_REQUESTS",
  "reqId": 10,
  "payload": {
    "direction": "INCOMING",
    "q": "an",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_FRIEND_REQUESTS",
  "reqId": 10,
  "ok": true,
  "payload": {
    "items": [
      {
        "requestId": 201,
        "sender": {
          "userId": 101,
          "username": "an_nguyen",
          "fullName": "Nguyễn Văn An"
        },
        "recipient": {
          "userId": 102,
          "username": "thao_tran",
          "fullName": "Trần Thu Thảo"
        },
        "status": "PENDING",
        "requestedAt": "2026-11-26T02:00:00Z",
        "resolvedAt": null
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `FRIEND_REMOVE`

**Quyền** — UserApp. Xóa tình bạn của người gọi. Nếu quan hệ đã vắng thì vẫn thành công. Bảo toàn lịch sử chat.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Push liên quan** — FRIEND_LIST_CHANGED.

**Yêu cầu**

```json
{
  "type": "FRIEND_REMOVE",
  "reqId": 11,
  "payload": {
    "userId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "FRIEND_REMOVE",
  "reqId": 11,
  "ok": true,
  "payload": {}
}
```

### `BLOCK_USER`

**Quyền** — UserApp. Không chặn mình. Tạo cạnh chặn theo hướng người gọi, xóa tình bạn và hủy lời mời PENDING ở cả hai hướng cùng giao dịch. Chat riêng bị chặn hai chiều, nhóm chung giữ nguyên. Lặp cùng cạnh đã có vẫn thành công.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Push liên quan** — `FRIEND_LIST_CHANGED` cho người chặn và cho người bị chặn nếu danh sách bạn hoặc lời mời của họ bị thay đổi. Mỗi bên nhận `peerUserId` của phía còn lại. Payload giống như khi hủy kết bạn và không có lý do chặn.

**Yêu cầu**

```json
{
  "type": "BLOCK_USER",
  "reqId": 12,
  "payload": {
    "userId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "BLOCK_USER",
  "reqId": 12,
  "ok": true,
  "payload": {}
}
```

### `UNBLOCK_USER`

**Quyền** — UserApp. Xóa cạnh do người gọi tạo. Không tự kết bạn lại hoặc mở lại lời mời. Lặp khi cạnh đã vắng vẫn thành công.

**Lỗi** — `VALIDATION`.

**Push liên quan** — FRIEND_LIST_CHANGED chỉ cho người bỏ chặn.

**Yêu cầu**

```json
{
  "type": "UNBLOCK_USER",
  "reqId": 13,
  "payload": {
    "userId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "UNBLOCK_USER",
  "reqId": 13,
  "ok": true,
  "payload": {}
}
```

### `GET_BLOCKED`

**Quyền** — UserApp. Chỉ danh sách người mà chính người gọi đã chặn. q tùy chọn, lọc như GET_FRIENDS. Sắp blockedAt rồi userId giảm. Nếu cạnh chặn tới tài khoản đã xóa mềm vẫn còn, trả `userId` gốc, `username: null` và `fullName: "Người dùng đã bị xóa"`. Người gọi có thể bỏ chặn bằng `userId` đó.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "GET_BLOCKED",
  "reqId": 14,
  "payload": {
    "q": "thao",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_BLOCKED",
  "reqId": 14,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "blockedAt": "2026-11-27T03:30:00Z"
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `GET_CONVERSATIONS`

**Quyền** — UserApp. conversationType? lọc PRIVATE hoặc GROUP. conversationId? tải đúng hội thoại, items có một phần tử hoặc NOT_FOUND nếu ngoài quyền. Sidebar gồm hội thoại riêng, nhóm mở đang tham gia và nhóm đóng có lịch sử còn quyền. Nhóm mở đã rời chỉ đọc theo ID nếu còn quyền. Sắp lastMessageAt giảm, dùng createdAt khi chưa có tin, rồi conversationId giảm. unreadCount tính trước phân trang.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "GET_CONVERSATIONS",
  "reqId": 15,
  "payload": {
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_CONVERSATIONS",
  "reqId": 15,
  "ok": true,
  "payload": {
    "items": [
      {
        "conversationId": 301,
        "conversationType": "PRIVATE",
        "peer": {
          "userId": 102,
          "username": "thao_tran",
          "fullName": "Trần Thu Thảo"
        },
        "createdAt": "2026-11-26T02:00:00Z",
        "lastMessageId": 501,
        "lastMessageAt": "2026-11-27T03:30:00Z",
        "privatePreviewText": "Mình đã xem báo cáo.",
        "unreadCount": 1,
        "peerIsFriend": true,
        "peerOnline": true,
        "blockedByMe": false,
        "canReportSpam": true
      },
      {
        "conversationId": 401,
        "conversationType": "GROUP",
        "groupName": "Đồ án Java",
        "createdAt": "2026-11-26T02:00:00Z",
        "closedAt": null,
        "myGroupRole": "ADMIN",
        "memberCount": 3,
        "lastMessageId": null,
        "lastMessageAt": null,
        "unreadCount": 0,
        "epochId": 701,
        "myPeriodId": 901,
        "epochStatus": "PENDING",
        "canSend": false
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 2
  }
}
```

### `OPEN_CONVERSATION`

**Quyền** — UserApp. Lấy cặp PRIVATE có sẵn hoặc tạo đúng hai thành viên cùng giao dịch. Tạo mới yêu cầu hai tài khoản phù hợp và không bị chặn. Cặp đã có vẫn xem lịch sử nếu bị chặn. Không yêu cầu tình bạn.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `BLOCKED`.

**Yêu cầu**

```json
{
  "type": "OPEN_CONVERSATION",
  "reqId": 16,
  "payload": {
    "peerUserId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "OPEN_CONVERSATION",
  "reqId": 16,
  "ok": true,
  "payload": {
    "conversation": {
      "conversationId": 301,
      "conversationType": "PRIVATE",
      "peer": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "createdAt": "2026-11-26T02:00:00Z",
      "lastMessageId": 501,
      "lastMessageAt": "2026-11-27T03:30:00Z",
      "privatePreviewText": "Mình đã xem báo cáo.",
      "unreadCount": 1,
      "peerIsFriend": false,
      "peerOnline": null,
      "blockedByMe": false,
      "canReportSpam": true
    },
    "created": false
  }
}
```

### `SEND_MESSAGE · PRIVATE`

**Quyền** — UserApp. PRIVATE: text 1–2000 ký tự, có ký tự khác khoảng trắng. Server xác định sender và thời điểm gửi từ phiên và dữ liệu server. Cấm gửi nếu bị chặn hoặc tài khoản đối phương không phù hợp. Ghi tin đã lưu rồi mới phản hồi và phát push. GROUP dùng cùng type tại đợt 3.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `BLOCKED`, `FORBIDDEN`.

**Khi mất phản hồi** — Áp dụng cho cả PRIVATE và GROUP. `ok: true` xác nhận server đã lưu tin. Lỗi nghiệp vụ như `VALIDATION` hoặc `BLOCKED` xác nhận lần gửi bị từ chối trước khi lưu. Khi mất kết nối hoặc hết thời gian chờ, client giữ trạng thái chưa xác nhận và không tự gửi lại. Sau khi kết nối lại, client gọi `LOAD_HISTORY` để đọc bù trước khi xử lý tin đang chờ. Chỉ hiện nút Thử lại khi có căn cứ biết lần gửi trước chưa lưu. Nội dung giống nhau không đủ để nhận diện cùng một lần gửi. `reqId` chỉ dùng để ghép phản hồi trên socket hiện tại.

**Push liên quan** — MESSAGE_NEW.

**Yêu cầu**

```json
{
  "type": "SEND_MESSAGE",
  "reqId": 17,
  "payload": {
    "conversationId": 301,
    "conversationType": "PRIVATE",
    "text": "Mình sẽ gửi bản mới."
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "SEND_MESSAGE",
  "reqId": 17,
  "ok": true,
  "payload": {
    "message": {
      "messageId": 502,
      "conversationId": 301,
      "conversationType": "PRIVATE",
      "sender": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "sentAt": "2026-11-27T03:30:00Z",
      "text": "Mình sẽ gửi bản mới."
    }
  }
}
```

### `MARK_READ`

**Quyền** — UserApp. Tin phải thuộc hội thoại và còn trong phạm vi thấy của phiên đang gọi. Mốc đọc chỉ tăng. S05 chỉ đánh dấu sau khi giải mã và hiển thị, dừng trước tin lỗi hoặc khoảng chưa tải.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "MARK_READ",
  "reqId": 18,
  "payload": {
    "conversationId": 301,
    "messageId": 501
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "MARK_READ",
  "reqId": 18,
  "ok": true,
  "payload": {
    "lastReadMessageId": 501,
    "unreadCount": 0
  }
}
```

### `LOAD_HISTORY`

**Quyền** — UserApp. `limit` từ 1 đến 50, mặc định 50. `beforeMessageId` và `afterMessageId` là hai mốc tùy chọn. Gửi cả hai mốc khác `null` trả `VALIDATION`.

| Mốc trong request | Trang trả về |
|---|---|
| Bỏ cả hai mốc | Các tin mới nhất, theo `messageId` giảm dần. |
| `beforeMessageId` | Các tin liền trước mốc, theo `messageId` giảm dần. |
| `afterMessageId` | Các tin liền sau mốc, theo `messageId` tăng dần. |

Mốc phải thuộc đúng hội thoại và còn nhìn thấy, nếu không trả `NOT_FOUND`. Trang bỏ qua chính tin làm mốc. Cả hai hướng dùng cùng bộ lọc quyền xem của SQL Q01, gồm tin ẩn, lịch sử đã xóa riêng và grant thiết bị với GROUP. Hai mốc trả về cho biết còn tin theo từng hướng tính từ trang hiện tại. Trang rỗng trả `items: []` và cả hai mốc là `null`.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "LOAD_HISTORY",
  "reqId": 19,
  "payload": {
    "conversationId": 301,
    "afterMessageId": 500,
    "limit": 1
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "LOAD_HISTORY",
  "reqId": 19,
  "ok": true,
  "payload": {
    "items": [
      {
        "messageId": 501,
        "conversationId": 301,
        "conversationType": "PRIVATE",
        "sender": {
          "userId": 102,
          "username": "thao_tran",
          "fullName": "Trần Thu Thảo"
        },
        "sentAt": "2026-11-27T03:30:00Z",
        "text": "Mình đã xem báo cáo."
      }
    ],
    "nextBeforeMessageId": 501,
    "nextAfterMessageId": null,
    "unreadCount": 1
  }
}
```

## Đợt 2 · Lịch sử, AI, spam, nhóm và ngắt phiên

### `HIDE_MESSAGES`

**Quyền** — UserApp. Mảng không rỗng, ID không trùng và đủ quyền ở cùng hội thoại. Ẩn riêng cho người gọi. Tin đã ẩn hoặc đã bị xóa khỏi lịch sử riêng vẫn có thể xử lý lặp nếu vốn thuộc phạm vi quyền. Nếu có ID ngoài quyền, không ghi mục nào.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "HIDE_MESSAGES",
  "reqId": 20,
  "payload": {
    "conversationId": 301,
    "messageIds": [
      501
    ]
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "HIDE_MESSAGES",
  "reqId": 20,
  "ok": true,
  "payload": {}
}
```

### `CLEAR_HISTORY`

**Quyền** — UserApp. Ẩn lịch sử riêng đến ID lớn nhất đã lưu trong hội thoại tại thời điểm khóa và thực hiện. null nếu hội thoại chưa có tin. Tin ghi sau mốc vẫn hiện. Mất phản hồi thì không gửi lại tự động vì có thể xóa thêm tin mới.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "CLEAR_HISTORY",
  "reqId": 21,
  "payload": {
    "conversationId": 301
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "CLEAR_HISTORY",
  "reqId": 21,
  "ok": true,
  "payload": {
    "clearedAt": "2026-11-27T03:30:00Z",
    "clearedThroughMessageId": 501
  }
}
```

### `SEARCH_MESSAGES`

**Quyền** — UserApp. q khác rỗng sau trim, tìm chuỗi con trong PRIVATE, không phân biệt hoa thường, % và _ được hiểu theo ký tự thật. conversationId? tìm trong một hội thoại, bỏ qua để tìm tất cả PRIVATE có quyền xem. beforeMessageId? cùng bộ lọc. totalMatches đếm trước khi cắt trang.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "SEARCH_MESSAGES",
  "reqId": 22,
  "payload": {
    "q": "báo cáo",
    "conversationId": 301,
    "limit": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "SEARCH_MESSAGES",
  "reqId": 22,
  "ok": true,
  "payload": {
    "items": [
      {
        "message": {
          "messageId": 501,
          "conversationId": 301,
          "conversationType": "PRIVATE",
          "sender": {
            "userId": 102,
            "username": "thao_tran",
            "fullName": "Trần Thu Thảo"
          },
          "sentAt": "2026-11-27T03:30:00Z",
          "text": "Mình đã xem báo cáo."
        },
        "peer": {
          "userId": 102,
          "username": "thao_tran",
          "fullName": "Trần Thu Thảo"
        }
      }
    ],
    "nextBeforeMessageId": null,
    "totalMatches": 1
  }
}
```

### `LOAD_AROUND`

**Quyền** — UserApp. Mốc phải nhìn thấy và thuộc đúng hội thoại. Trả tối đa `limit` tin gồm mốc, theo ID tăng, phần dư ưu tiên phía tin mới. Thiếu tin ở rìa thì trả ít hơn. Dùng ID tin đầu làm `beforeMessageId` để tải cũ hơn hoặc ID tin cuối làm `afterMessageId` để tải mới hơn qua `LOAD_HISTORY`.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "LOAD_AROUND",
  "reqId": 23,
  "payload": {
    "conversationId": 301,
    "messageId": 501,
    "limit": 25
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "LOAD_AROUND",
  "reqId": 23,
  "ok": true,
  "payload": {
    "anchorMessageId": 501,
    "items": [
      {
        "messageId": 501,
        "conversationId": 301,
        "conversationType": "PRIVATE",
        "sender": {
          "userId": 102,
          "username": "thao_tran",
          "fullName": "Trần Thu Thảo"
        },
        "sentAt": "2026-11-27T03:30:00Z",
        "text": "Mình đã xem báo cáo."
      }
    ]
  }
}
```

### `RESET_PASSWORD`

**Quyền** — Chưa đăng nhập. S03 chỉ gửi `email`. Với tài khoản hợp lệ, server gửi mật khẩu ngẫu nhiên 10 ký tự qua SMTP. Khi SMTP chấp nhận thư, server ghi bản băm mới và đặt `must_change_password = true` trong cùng giao dịch. Chỉ phản hồi thành công sau khi commit. Nếu gửi mail thất bại, giữ nguyên mật khẩu và cờ. Nếu thư đã được chấp nhận nhưng giao dịch thất bại, trả `INTERNAL` và mật khẩu trong thư chưa có hiệu lực.

**Lỗi** — Email sai định dạng, không có tài khoản khả dụng hoặc tài khoản đang khóa đều trả `VALIDATION` với `message: "Email không hợp lệ"` và `field: "email"`. Gửi mail lỗi trả `UNAVAILABLE` với `message: "Không gửi được email, thử lại sau"`. Vượt giới hạn tần suất trả `RATE_LIMITED`.

**Yêu cầu**

```json
{
  "type": "RESET_PASSWORD",
  "reqId": 24,
  "payload": {
    "email": "an@example.test"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "RESET_PASSWORD",
  "reqId": 24,
  "ok": true,
  "payload": {
    "message": "Mật khẩu mới đã được gửi qua email."
  }
}
```

**Phản hồi khi email không hợp lệ**

```json
{
  "type": "RESET_PASSWORD",
  "reqId": 24,
  "ok": false,
  "error": {
    "code": "VALIDATION",
    "message": "Email không hợp lệ",
    "field": "email"
  }
}
```

### `LLM_REWRITE`

**Quyền** — UserApp. Chỉ PRIVATE. draft 1–2000 ký tự và không toàn khoảng trắng. style ∈ SPELLING, POLITE, SHORTER. Có thông báo chia sẻ nội dung trước khi gửi. Hết thời gian 15 giây hoặc dịch vụ lỗi trả UNAVAILABLE.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `RATE_LIMITED`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "LLM_REWRITE",
  "reqId": 25,
  "payload": {
    "conversationId": 301,
    "draft": "Gửi lại file nhé.",
    "style": "POLITE"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "LLM_REWRITE",
  "reqId": 25,
  "ok": true,
  "payload": {
    "text": "Bạn gửi lại tệp giúp mình nhé?"
  }
}
```

### `LLM_SUGGEST`

**Quyền** — UserApp. Chỉ dùng với hội thoại PRIVATE. Client gửi `conversationId`. Server kiểm tra quyền xem rồi lấy tối đa 10 tin mới nhất mà người gọi còn quyền xem theo bộ lọc lịch sử và đưa vào ngữ cảnh theo thứ tự từ cũ tới mới. Trả ba gợi ý để người dùng chọn. Có thông báo chia sẻ và giới hạn 15 giây.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `RATE_LIMITED`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "LLM_SUGGEST",
  "reqId": 26,
  "payload": {
    "conversationId": 301
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "LLM_SUGGEST",
  "reqId": 26,
  "ok": true,
  "payload": {
    "suggestions": [
      "Mình xem lại ngay.",
      "Cảm ơn bạn đã gửi.",
      "Bạn gửi bản mới nhất nhé?"
    ]
  }
}
```

### `REPORT_SPAM`

**Quyền** — UserApp. Chỉ báo cáo peer đã gửi ít nhất một tin PRIVATE tới mình, kể cả khi đã ẩn hoặc xóa lịch sử riêng. Một cặp theo hướng chỉ có một PENDING. reasons? không trùng, gồm ADVERTISING, FRAUD, HARASSMENT, BULK_MESSAGES, OTHER. blockUser? mặc định false. Báo cáo và chặn nếu được chọn thành công cùng nhau.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — Khi `blockUser: true`, áp dụng cùng quy tắc `FRIEND_LIST_CHANGED` như `BLOCK_USER` sau khi giao dịch commit.

**Yêu cầu**

```json
{
  "type": "REPORT_SPAM",
  "reqId": 27,
  "payload": {
    "conversationId": 301,
    "reasons": [
      "BULK_MESSAGES"
    ],
    "blockUser": true
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "REPORT_SPAM",
  "reqId": 27,
  "ok": true,
  "payload": {
    "report": {
      "reportId": 551,
      "reporter": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "reportedUser": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "reason": "Gửi tin nhắn hàng loạt",
      "status": "PENDING",
      "reportedAt": "2026-11-27T03:30:00Z",
      "resolvedAt": null
    }
  }
}
```

### Phạm vi M8/T13 và M9/T14

Mỗi nhóm mới cần người tạo và ít nhất một người khác. Nhóm hai người vẫn có loại `GROUP` và mã hội thoại riêng, kể cả khi hai người đã có hội thoại `PRIVATE`. Sáu lệnh dưới đây quản lý nhóm. Client tải lại danh sách và thành viên khi mở nhóm, sau khi thay đổi hoặc khi mất quyền. Phiên đủ quyền nhận thông báo xoay khóa. Không gửi thông báo riêng cho người bị xóa. Các luồng tự rời nhóm, chuyển quyền trước khi rời, đóng nhóm và truy vấn online cho AdminApp nằm ngoài phạm vi.

Q8 bắt buộc mã hóa đầu cuối. Mỗi thay đổi thành viên hoặc thiết bị tạo một epoch `PENDING` trong cùng giao dịch. Server không tạo khóa nhóm. Khi epoch còn `PENDING`, S05 khóa ô soạn tin. Thiết bị thành viên tạo khóa và gửi bộ grant đầy đủ. Khi epoch đã `ACTIVE`, `canSend` chỉ đúng với thiết bị có grant v2 khớp lần tham gia hiện tại. S05 còn phải mở được grant mới cho phép gửi. `epochId` và `myPeriodId` là mã epoch hiện hành và mã lần tham gia hiện tại, có thể null nếu không còn hiệu lực.

### `GROUP_CREATE`

**Quyền** — UserApp. Tên nhóm sau khi trim dài 1–50 ký tự, cùng quy tắc với `GROUP_RENAME`. `memberUserIds` phải chứa ít nhất một ID, không trùng và không gồm người tạo. Mọi người được mời phải là USER đang ACTIVE và chưa bị xóa. Kiểm tra chặn giữa người tạo và từng người được thêm. Người tạo là admin, tạo một epoch PENDING cùng giao dịch.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `BLOCKED`.

**Yêu cầu**

```json
{
  "type": "GROUP_CREATE",
  "reqId": 28,
  "payload": {
    "groupName": "Đồ án Java",
    "memberUserIds": [
      102,
      103
    ]
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_CREATE",
  "reqId": 28,
  "ok": true,
  "payload": {
    "group": {
      "conversationId": 401,
      "conversationType": "GROUP",
      "groupName": "Đồ án Java",
      "createdAt": "2026-11-26T02:00:00Z",
      "closedAt": null,
      "myGroupRole": "ADMIN",
      "memberCount": 3,
      "lastMessageId": null,
      "lastMessageAt": null,
      "unreadCount": 0,
      "epochId": 701,
      "myPeriodId": 901,
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GET_GROUP_MEMBERS`

**Quyền** — UserApp. Chỉ thành viên hiện tại của nhóm đang mở được xem danh sách. Trạng thái online được lấy tại thời điểm truy vấn.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "GET_GROUP_MEMBERS",
  "reqId": 29,
  "payload": {
    "conversationId": 401
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_GROUP_MEMBERS",
  "reqId": 29,
  "ok": true,
  "payload": {
    "group": {
      "conversationId": 401,
      "conversationType": "GROUP",
      "groupName": "Đồ án Java",
      "createdAt": "2026-11-26T02:00:00Z",
      "closedAt": null,
      "myGroupRole": "ADMIN",
      "memberCount": 3,
      "lastMessageId": null,
      "lastMessageAt": null,
      "unreadCount": 0,
      "epochId": 701,
      "myPeriodId": 901,
      "epochStatus": "PENDING",
      "canSend": false
    },
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "groupRole": "ADMIN",
        "online": true
      },
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "groupRole": "MEMBER",
        "online": true
      },
      {
        "userId": 103,
        "username": "binh_le",
        "fullName": "Lê Văn Bình",
        "groupRole": "MEMBER",
        "online": false
      }
    ]
  }
}
```

### `GROUP_RENAME`

**Quyền** — UserApp. Chỉ admin nhóm đang mở. Tên sau trim dài 1–50 ký tự. Đổi tên không thay đổi epoch.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "GROUP_RENAME",
  "reqId": 30,
  "payload": {
    "conversationId": 401,
    "groupName": "Đồ án Java V2"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_RENAME",
  "reqId": 30,
  "ok": true,
  "payload": {
    "group": {
      "conversationId": 401,
      "conversationType": "GROUP",
      "groupName": "Đồ án Java V2",
      "createdAt": "2026-11-26T02:00:00Z",
      "closedAt": null,
      "myGroupRole": "ADMIN",
      "memberCount": 3,
      "lastMessageId": null,
      "lastMessageAt": null,
      "unreadCount": 0,
      "epochId": 701,
      "myPeriodId": 901,
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GROUP_ADD_MEMBER`

**Quyền** — UserApp. Mọi thành viên hiện tại có quyền thêm. ID không trùng, chưa thuộc nhóm và đủ điều kiện. Kiểm tra chặn theo D20. Thêm cả danh sách cùng giao dịch và xoay khóa một lần. Vào lại nhóm giữ trạng thái ẩn riêng nhưng có lần tham gia mới.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `BLOCKED`.

**Yêu cầu**

```json
{
  "type": "GROUP_ADD_MEMBER",
  "reqId": 31,
  "payload": {
    "conversationId": 401,
    "memberUserIds": [
      104
    ]
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_ADD_MEMBER",
  "reqId": 31,
  "ok": true,
  "payload": {
    "group": {
      "conversationId": 401,
      "conversationType": "GROUP",
      "groupName": "Đồ án Java",
      "createdAt": "2026-11-26T02:00:00Z",
      "closedAt": null,
      "myGroupRole": "ADMIN",
      "memberCount": 4,
      "lastMessageId": null,
      "lastMessageAt": null,
      "unreadCount": 0,
      "epochId": 701,
      "myPeriodId": 901,
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GROUP_SET_ADMIN`

**Quyền** — UserApp. Chỉ admin nhóm đang mở. groupRole ∈ ADMIN, MEMBER. Từ chối hạ admin cuối. Chỉ đổi vai trò thì không đổi khóa.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "GROUP_SET_ADMIN",
  "reqId": 32,
  "payload": {
    "conversationId": 401,
    "userId": 102,
    "groupRole": "ADMIN"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_SET_ADMIN",
  "reqId": 32,
  "ok": true,
  "payload": {
    "member": {
      "userId": 102,
      "username": "thao_tran",
      "fullName": "Trần Thu Thảo",
      "groupRole": "ADMIN",
      "online": true
    }
  }
}
```

### `GROUP_REMOVE_MEMBER`

**Quyền** — UserApp. Chỉ admin nhóm đang mở được xóa thành viên khác. Cấm tự xóa. Kết thúc lần tham gia hiện tại, giữ quyền đọc tin cũ theo Q01 và tạo epoch PENDING mới. Người bị xóa mất quyền xem danh sách thành viên và nhóm biến mất khỏi thanh bên.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "GROUP_REMOVE_MEMBER",
  "reqId": 33,
  "payload": {
    "conversationId": 401,
    "userId": 103
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_REMOVE_MEMBER",
  "reqId": 33,
  "ok": true,
  "payload": {}
}
```

### `ADMIN_KICK`

**Quyền** — AdminApp. `adminToken` phải khớp `admin.token` trong cấu hình ChatServer. AdminApp gửi lệnh sau khi commit giao dịch khóa hoặc xóa mềm tài khoản qua JDBC.

Server lấy phiên mục tiêu hiện hành, kiểm tra tài khoản vẫn đang khóa hoặc đã xóa mềm, rồi chỉ thu hồi phiên đã xác định. `ok: true` với `payload: {}` là ACK. Server trả ACK khi đã thu hồi phiên hoặc tài khoản đang khóa hay đã xóa và không còn phiên cần ngắt. AdminApp có thể thử lại sau khi hết thời gian chờ. Nếu tài khoản đã được mở khóa, server trả `CONFLICT` và giữ phiên hiện hành.

**Lỗi** — `VALIDATION`, `FORBIDDEN` khi token sai, `NOT_FOUND` khi không có tài khoản, `CONFLICT` khi tài khoản vẫn hoạt động, `UNAVAILABLE` khi chưa xác minh được trạng thái tài khoản.

**Push liên quan** — FORCE_LOGOUT nếu có phiên cần ngắt.

**Yêu cầu**

```json
{
  "type": "ADMIN_KICK",
  "reqId": 35,
  "payload": {
    "userId": 102,
    "adminToken": "MockAdminToken"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_KICK",
  "reqId": 35,
  "ok": true,
  "payload": {}
}
```

## Đợt 3 · Thiết bị và mã hóa nhóm

### `UPLOAD_PUBLIC_KEY`

**Quyền** — UserApp. Sau khi đăng nhập, gửi UUID và khóa công khai RSA 2048 dạng X.509 Base64, phiên bản 1. Server gắn thiết bị với phiên sau khi giao dịch thành công. Cùng UUID đang hoạt động và cùng khóa, phiên bản thì dùng lại. Khác khóa hay phiên bản với UUID đang hoạt động trả `CONFLICT`. UUID mới thu hồi đời trước và mở một epoch PENDING cho từng nhóm đang tham gia. Không cấp quyền đọc ngược về trước.

**Lỗi** — `VALIDATION`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "UPLOAD_PUBLIC_KEY",
  "reqId": 36,
  "payload": {
    "deviceUid": "5364f89d-ba57-4196-a748-5be446ee02d3",
    "publicKey": "AQIDBA==",
    "keyFormatVersion": 1
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "UPLOAD_PUBLIC_KEY",
  "reqId": 36,
  "ok": true,
  "payload": {
    "deviceId": 801,
    "deviceUid": "5364f89d-ba57-4196-a748-5be446ee02d3",
    "authorizedAt": "2026-11-26T02:00:00Z",
    "keyFormatVersion": 1
  }
}
```

**Cấp khóa trên UserApp** — Client đối chiếu người nhận với danh sách thành viên, loại dữ liệu trùng hoặc sai định dạng, kiểm tra khóa công khai của chính mình rồi tự động bọc khóa cho từng thiết bị hợp lệ, kể cả thiết bị offline. Không gửi khóa riêng hay khóa nhóm dạng rõ lên server. Việc gắn khóa công khai với tài khoản khác dựa vào danh bạ của server, không có bước đối chiếu mã nhận diện thủ công.

**Định dạng v2** — Header dài 48 byte theo thứ tự big-endian gồm 4 byte ASCII phân miền, số 2 dạng int32 và năm số int64 dương theo thứ tự nhóm, epoch, người dùng, thiết bị, lần tham gia.

- Grant dùng miền `JCSK` với thông tin người nhận. Bọc header và 32 byte khóa AES bằng RSA-2048 OAEP SHA-256, MGF1 SHA-256. Kết quả đúng 256 byte. Thiết bị đối chiếu header sau khi mở khóa. Client kiểm tra giới hạn 1 MiB của cả khung trước khi tải bộ grant lên.
- Tin dùng miền `JCSM` với thông tin người gửi làm AAD cho AES-256-GCM. Trường `ciphertext` chứa nonce ngẫu nhiên 12 byte, bản mã UTF-8 và tag 16 byte. Server chỉ nhận từ 29 đến 6.028 byte sau khi giải mã Base64, không nhận trường `text`. Client gọi `strip()`, từ chối tin trắng hoặc quá 2.000 đơn vị UTF-16 như chat riêng. Chỉ hiển thị sau khi xác thực và giải mã thành công.
- Nếu hai thiết bị cùng cấp khóa, mỗi bên lấy lại grant đã commit của mình. Khi gửi gặp `CONFLICT` hoặc chưa nhận được ACK, S05 giữ bản nháp và tải lại lịch sử. Người dùng quyết định có gửi lại hay không.

### `GET_MEMBER_KEYS`

**Quyền** — UserApp. Chỉ tình trạng PENDING hiện hành của nhóm mở. Người gọi phải thuộc nhóm và có thiết bị đang bind hợp lệ trong tập người nhận. Thành viên offline vẫn có thể xuất hiện nếu thiết bị đã được ủy quyền.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "GET_MEMBER_KEYS",
  "reqId": 37,
  "payload": {
    "conversationId": 401
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_MEMBER_KEYS",
  "reqId": 37,
  "ok": true,
  "payload": {
    "epochId": 701,
    "startsAt": "2026-11-26T02:00:00Z",
    "recipients": [
      {
        "userId": 101,
        "deviceId": 801,
        "periodId": 901,
        "publicKey": "AQIDBA==",
        "keyFormatVersion": 1
      },
      {
        "userId": 102,
        "deviceId": 802,
        "periodId": 902,
        "publicKey": "BQYHCA==",
        "keyFormatVersion": 1
      }
    ]
  }
}
```

### `UPLOAD_KEY_GRANTS`

**Quyền** — UserApp. Một grant cho đúng mỗi thiết bị/lần tham gia hợp lệ. Kiểm tra lại tập đích dưới khóa nhóm. Ghi toàn bộ grant và ACTIVE trong cùng giao dịch. Batch bị thay thế hoặc khác batch đã kích hoạt trả CONFLICT. Lặp cùng batch chỉ thành công nếu epoch vẫn ACTIVE và người gọi vẫn đủ quyền.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "UPLOAD_KEY_GRANTS",
  "reqId": 38,
  "payload": {
    "conversationId": 401,
    "epochId": 701,
    "grants": [
      {
        "deviceId": 801,
        "periodId": 901,
        "wrappedKey": "AQIDBA==",
        "envelopeVersion": 2
      },
      {
        "deviceId": 802,
        "periodId": 902,
        "wrappedKey": "BQYHCA==",
        "envelopeVersion": 2
      }
    ]
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "UPLOAD_KEY_GRANTS",
  "reqId": 38,
  "ok": true,
  "payload": {
    "epochId": 701,
    "status": "ACTIVE",
    "activatedAt": "2026-11-26T02:00:05Z"
  }
}
```

### `GET_KEY_GRANTS`

**Quyền** — UserApp. Đọc đúng grant đã cấp cho thiết bị của phiên hiện tại. Có thể đọc grant hợp lệ thuộc lịch sử đã được cấp. Không phát sinh grant mới cho lịch sử và không trả grant của thiết bị khác.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "GET_KEY_GRANTS",
  "reqId": 39,
  "payload": {
    "conversationId": 401,
    "epochId": 701
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GET_KEY_GRANTS",
  "reqId": 39,
  "ok": true,
  "payload": {
    "epochId": 701,
    "deviceId": 801,
    "periodId": 901,
    "wrappedKey": "AQIDBA==",
    "envelopeVersion": 2
  }
}
```

### `SEND_MESSAGE · GROUP`

**Quyền** — UserApp. GROUP chỉ nhận bản mã. Kiểm tra nhóm mở, lần tham gia đang hiệu lực, thiết bị bind vào phiên, epoch hiện hành ACTIVE và grant khớp. Thiết bị và lần tham gia gửi lên phải khớp dữ liệu BE. PENDING hoặc epoch cũ trả CONFLICT.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Push liên quan** — MESSAGE_NEW.

**Yêu cầu**

```json
{
  "type": "SEND_MESSAGE",
  "reqId": 40,
  "payload": {
    "conversationId": 401,
    "conversationType": "GROUP",
    "ciphertext": "AQIDBA==",
    "payloadVersion": 2,
    "epochId": 701,
    "senderDeviceId": 801,
    "senderPeriodId": 901
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "SEND_MESSAGE",
  "reqId": 40,
  "ok": true,
  "payload": {
    "message": {
      "messageId": 601,
      "conversationId": 401,
      "conversationType": "GROUP",
      "sender": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "sentAt": "2026-11-27T03:30:00Z",
      "ciphertext": "AQIDBA==",
      "payloadVersion": 2,
      "epochId": 701,
      "senderDeviceId": 801,
      "senderPeriodId": 901
    }
  }
}
```

## Push từ server

Push phát sau khi thay đổi đã được ghi thành công. FE kiểm tra phạm vi của hội thoại và tải lại dữ liệu khi cần. Tài khoản offline đọc lại dữ liệu từ API đọc tương ứng khi đăng nhập.

| Push | Khi gửi | Người nhận và cách xử lý |
|---|---|---|
| `FORCE_LOGOUT` | Cuối phiên bị thu hồi | Phiên UserApp bị thay hoặc phiên của tài khoản bị thu hồi. reason ∈ REPLACED, LOCKED, DELETED. Nếu không nhận được push, EOF hoặc UNAUTHENTICATED cũng kết thúc phiên. |
| `FRIEND_STATUS` | Sau thay đổi online thực tế | Bạn bè còn quan hệ và đang kết nối. Cập nhật chấm trạng thái hoặc gọi GET_FRIENDS. |
| `FRIEND_REQUEST_NEW` | Lời mời mới đã lưu | Chỉ người nhận. Cập nhật badge/lời mời INCOMING. |
| `FRIEND_LIST_CHANGED` | Quan hệ, lời mời hoặc danh sách chặn đổi | Tải lại danh sách liên quan. Khi chặn, phía bị chặn nhận cùng payload như hủy kết bạn nếu danh sách bạn hoặc lời mời của họ thay đổi. Khi bỏ chặn, chỉ người thực hiện nhận push. |
| `MESSAGE_NEW` | Tin đã lưu | Người nhận đủ quyền và đang online. GROUP chỉ gửi ciphertext cho phiên/thiết bị hợp lệ. FE bỏ trùng theo messageId và tải lại lịch sử nếu đã ngắt mạng. |
| `GROUP_KEY_ROTATED` | Sau commit khi tạo epoch hoặc kích hoạt | Phiên thành viên có thiết bị hợp lệ tải lại trạng thái. Với `PENDING`, S05 gọi `GET_MEMBER_KEYS`. Với `ACTIVE`, S05 gọi `GET_KEY_GRANTS`. Có thể bấm Tải lại khi bỏ lỡ push. |

**`FORCE_LOGOUT`**

```json
{
  "type": "FORCE_LOGOUT",
  "payload": {
    "reason": "REPLACED"
  }
}
```

**`FRIEND_STATUS`**

```json
{
  "type": "FRIEND_STATUS",
  "payload": {
    "userId": 102,
    "online": true
  }
}
```

**`FRIEND_REQUEST_NEW`**

```json
{
  "type": "FRIEND_REQUEST_NEW",
  "payload": {
    "request": {
      "requestId": 201,
      "sender": {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An"
      },
      "recipient": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "status": "PENDING",
      "requestedAt": "2026-11-26T02:00:00Z",
      "resolvedAt": null
    }
  }
}
```

**`FRIEND_LIST_CHANGED`**

```json
{
  "type": "FRIEND_LIST_CHANGED",
  "payload": {
    "peerUserId": 102
  }
}
```

**`MESSAGE_NEW`**

```json
{
  "type": "MESSAGE_NEW",
  "payload": {
    "message": {
      "messageId": 501,
      "conversationId": 301,
      "conversationType": "PRIVATE",
      "sender": {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo"
      },
      "sentAt": "2026-11-27T03:30:00Z",
      "text": "Mình đã xem báo cáo."
    }
  }
}
```

**`GROUP_KEY_ROTATED`**

```json
{
  "type": "GROUP_KEY_ROTATED",
  "payload": {
    "conversationId": 401,
    "epochId": 701,
    "status": "PENDING"
  }
}
```

## Đối chiếu màn hình AdminApp

| Màn hình | JDBC | Socket |
|---|---|---|
| S10 Đăng nhập | Xác thực tài khoản admin và ghi audit. | — |
| S11 Người dùng | Quản lý tài khoản, bạn bè và nhật ký. Đặt lại mật khẩu bật `must_change_password` theo Q7. | `ADMIN_KICK` sau khi khóa hoặc xóa mềm. |
| S12 Nhật ký đăng nhập | Đọc nhật ký. | — |
| S13 Nhóm chat | Đọc thông tin nhóm và thành viên. | — |
| S14 Báo cáo spam | Đọc và xử lý báo cáo. Nếu chọn khóa, ghi trạng thái tài khoản cùng giao dịch xử lý báo cáo. | `ADMIN_KICK` sau khi khóa. |
| S15–S17 Báo cáo và biểu đồ | Đọc số liệu thống kê. | — |

Nếu chưa nhận ACK, AdminApp hiển thị trạng thái ngắt phiên chưa xác nhận và cho thử lại. Giao dịch khóa hoặc xóa mềm đã commit vẫn có hiệu lực.

## Theo dõi triển khai theo lệnh

Đánh dấu ✅ sau khi lệnh chạy với server thật và luồng tương ứng đã qua `FlowTest`, theo tiêu chí hoàn tất trong roadmap. ⬜ là chưa xác minh.

| Đợt | Lệnh | Đã kiểm chứng |
|---|---|---|
| 1 | `REGISTER` | ✅ |
| 1 | `LOGIN` | ✅ |
| 1 | `LOGOUT` | ✅ |
| 1 | `UPDATE_PROFILE` | ✅ |
| 1 | `CHANGE_PASSWORD` | ✅ |
| 1 | `GET_FRIENDS` | ✅ |
| 1 | `SEARCH_USERS` | ✅ |
| 1 | `FRIEND_REQUEST_SEND` | ✅ |
| 1 | `FRIEND_REQUEST_RESPOND` | ✅ |
| 1 | `GET_FRIEND_REQUESTS` | ✅ |
| 1 | `FRIEND_REMOVE` | ✅ |
| 1 | `BLOCK_USER` | ✅ |
| 1 | `UNBLOCK_USER` | ✅ |
| 1 | `GET_BLOCKED` | ✅ |
| 1 | `GET_CONVERSATIONS` | ✅ PRIVATE, GROUP |
| 1 | `OPEN_CONVERSATION` | ✅ PRIVATE |
| 1 | `SEND_MESSAGE · PRIVATE` | ✅ PRIVATE |
| 1 | `MARK_READ` | ✅ PRIVATE và GROUP |
| 1 | `LOAD_HISTORY` | ✅ PRIVATE, GROUP |
| 2 | `HIDE_MESSAGES` | ✅ PRIVATE |
| 2 | `CLEAR_HISTORY` | ✅ PRIVATE |
| 2 | `SEARCH_MESSAGES` | ✅ PRIVATE |
| 2 | `LOAD_AROUND` | ✅ PRIVATE |
| 2 | `RESET_PASSWORD` | ✅ |
| 2 | `LLM_REWRITE` | ✅ |
| 2 | `LLM_SUGGEST` | ✅ |
| 2 | `REPORT_SPAM` | ✅ PRIVATE |
| 2 | `GROUP_CREATE` | ✅ |
| 2 | `GET_GROUP_MEMBERS` | ✅ |
| 2 | `GROUP_RENAME` | ✅ |
| 2 | `GROUP_ADD_MEMBER` | ✅ |
| 2 | `GROUP_SET_ADMIN` | ✅ |
| 2 | `GROUP_REMOVE_MEMBER` | ✅ |
| 2 | `ADMIN_KICK` | ✅ |
| 3 | `UPLOAD_PUBLIC_KEY` | ✅ |
| 3 | `GET_MEMBER_KEYS` | ✅ |
| 3 | `UPLOAD_KEY_GRANTS` | ✅ |
| 3 | `GET_KEY_GRANTS` | ✅ |
| 3 | `SEND_MESSAGE · GROUP` | ✅ |

M4 đã kiểm chứng push `MESSAGE_NEW` cho PRIVATE cùng 5 lệnh trên bằng `ChatFlowTest`. M8 đã kiểm chứng sáu lệnh nhóm, `ADMIN_KICK`, `UPLOAD_PUBLIC_KEY` và hai lệnh đọc GROUP bằng `GroupFlowTest`. M9 đã kiểm chứng ba lệnh cấp khóa, gửi GROUP và mốc đã đọc bằng `GroupFlowTest`. T14 kiểm tra việc cấp khóa tự động, nhận tin và phục hồi lịch sử qua các phiên UserApp riêng. Phía AdminApp gọi lệnh ngắt phiên thuộc T11.

## Kiểm tra khi ghép nối

- Kiểm tra S09 sửa hồ sơ và báo lỗi tại email khi trùng. Đổi mật khẩu, nhận ACK trước khi socket đóng, rồi đăng nhập lại bằng mật khẩu mới.
- Hai client lần lượt đăng nhập cùng tài khoản. Phiên cũ nhận `FORCE_LOGOUT`, phiên mới vẫn dùng được. Kiểm tra danh sách bạn và trạng thái online khi mất kết nối.
- Gửi một tin PRIVATE, kiểm tra phản hồi có đúng reqId và đầu nhận thấy `MESSAGE_NEW`. Tắt đầu nhận rồi gửi thêm, đăng nhập lại và kiểm tra `LOAD_HISTORY` cùng số chưa đọc. Kiểm tra chặn hai chiều và không ảnh hưởng chat nhóm chung.
- Tìm và nhảy tới tin bằng `LOAD_AROUND`, sau đó tải thêm tin cũ và mới qua `LOAD_HISTORY`. Kiểm tra thứ tự và tin làm mốc chỉ xuất hiện một lần. Mô phỏng mất phản hồi gửi tin và kiểm tra client đọc bù trước khi quyết định hiển thị Thử lại.
- Chặn một người bạn đang online, kiểm tra hai bên nhận `FRIEND_LIST_CHANGED {peerUserId}` với ID của phía còn lại và giao diện bỏ quan hệ bạn bè. Kiểm tra `peerOnline` chỉ có giá trị khi là bạn.
- Kiểm tra lỗi ở từng ô đổi mật khẩu, lỗi email không hợp lệ và SMTP lỗi. Sau khi đặt lại mật khẩu thành công, đăng nhập thấy banner. Đổi mật khẩu thành công thì banner tắt.
- M8/T13 kiểm tra nhóm 2 và 3 người, thêm và xóa thành viên, đổi vai trò, thay thiết bị, lịch sử Q01 và từ chối gửi khi chờ khóa. M9/T14 kiểm tra từ chối batch grant cũ, kích hoạt batch hợp lệ, gửi nhận bản mã và giải mã theo quyền.
- Sau khi giao dịch khóa hoặc xóa mềm đã commit, gọi `ADMIN_KICK`. Kiểm tra token trống, token sai, mã lý do, thử lại khi đã offline và sau mở khóa. Phiên đăng nhập mới phải được giữ nguyên.
- Các ví dụ trên là fixture để làm client mock. Việc đánh dấu từng chức năng đã chạy theo roadmap cần kiểm tra với server thật.

## Cần xác nhận khi nối chức năng

- **Phiên** cần chốt thời gian chờ.
- **Nhóm** cần chốt chi tiết định dạng và kiểm tra mã hóa giữa hai client, giới hạn byte và thiết bị nào thay thế người đang chuẩn bị khóa nếu họ mất mạng. Chốt UI cho nhóm đã rời/đã đóng và việc có lưu lâu dài dòng sự kiện nhóm hay không.
- **Admin** cần chốt nhóm xử lý ra sao khi admin nhóm cuối bị khóa nhưng chưa rời nhóm.
