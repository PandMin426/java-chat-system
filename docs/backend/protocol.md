# Hợp đồng socket Java Chat System

**Phiên bản giao thức 1 · Bản để Minh và Trang tích hợp.** UserApp và AdminApp kết nối đến server Java bằng TCP với `java.net.Socket` và `java.net.ServerSocket`. Cả hai app gửi lệnh JSON. Server truy cập PostgreSQL và trả kết quả. Tài liệu này xác định dữ liệu trao đổi để frontend làm mock và backend cài handler.

Tên lệnh và push của ba đợt giữ theo [Hợp đồng tích hợp trong roadmap](../project_roadmap.md). Mục AdminApp chuyển các thao tác S10–S17 mà roadmap cũ giao cho DAO thành lệnh socket, theo yêu cầu áp dụng socket cho toàn bộ giao tiếp. `ADMIN_KICK` dùng phiên ADMIN trên socket và giữ vai trò thử lại ngắt phiên. Quy tắc nghiệp vụ lấy từ [use cases](../ai/requirements-analysis/use-case-specification.md), [thiết kế PostgreSQL](../database/design-baseline.md) và [truy vấn mẫu](../../script/queries.sql).

## Đóng khung và phân luồng

- Một frame là đúng một JSON object UTF-8 trên một dòng, kết thúc bằng LF (`\n`). Xuống dòng trong nội dung tin được escape trong chuỗi JSON. Bên nhận đọc đến LF trước khi parse. Bên gửi ghi trọn từng frame rồi flush, kể cả khi phản hồi và push cùng chờ gửi.
- `reqId` là số nguyên dương Java `long`, tăng dần trên từng kết nối. Kết nối mới có dãy riêng. Client đối chiếu phản hồi theo `reqId`. Push có thể đến xen giữa các phản hồi, được nhận diện bằng việc không có `reqId`.
- `type` là tên lệnh chữ hoa. Phản hồi dùng lại `type` và `reqId` của request. `payload` luôn là object, kể cả lệnh không cần đầu vào hoặc kết quả rỗng. Thành công có `ok: true` và `payload`. Thất bại có `ok: false` và `error`.
- Payload sai kiểu, thiếu trường bắt buộc, thừa trường hoặc có khóa JSON trùng trả `VALIDATION` nếu xác định được `type` và `reqId`. Nếu frame bị lỗi đến mức không xác định được request nào, hoặc EOF đến giữa frame, kết thúc kết nối để client xử lý các request đang chờ. Lệnh chưa biết nhưng frame còn hợp lệ trả `VALIDATION` với cùng `type` và `reqId`.
- Đăng nhập gắn danh tính với chính socket. UserApp gọi `LOGIN`, AdminApp gọi `ADMIN_LOGIN`. `REGISTER`, `RESET_PASSWORD` và hai lệnh login dùng trước khi xác thực. `LOGOUT` dùng cho cả hai loại phiên. Các lệnh còn lại lấy người gọi, vai trò và quyền thiết bị từ phiên. `userId` trong payload, nếu có, là đối tượng thao tác.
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
| ID, số đếm | JSON integer. ID nghiệp vụ và `reqId` là Java `long` dương. Số đếm là `long` không âm. `deviceUid` và `operationId` là chuỗi UUID. |
| Ngày giờ | Instant ISO-8601 UTC ví dụ `2026-11-27T03:30:00Z`. `birthDate`, `from`, `to` là ngày `YYYY-MM-DD`. Ngày báo cáo dùng `Asia/Ho_Chi_Minh`, đếm từ đầu ngày `from` đến trước đầu ngày sau `to`. `from ≤ to`. |
| Optional và null | Trường có dấu `?` trong mô tả là tùy chọn. Các trường request trong mẫu còn lại là bắt buộc. Response giữ các trường như mẫu, kể cả key có giá trị `null`. Quy tắc PATCH ghi riêng theo từng lệnh. |
| Danh sách | `page` và `pageSize` tùy chọn, mặc định 1 và 50. Kích thước 1–50. Kết quả có `items,page,pageSize,totalItems`. Lọc trước khi đếm, trả `items: []` khi trang rỗng. Sort dạng `field,asc` hoặc `field,desc` theo whitelist mỗi lệnh, mặc định `createdAt,desc` cho các danh sách quản trị có trường đó, `reportedAt,desc` cho báo cáo spam. Dùng thêm ID để ổn định khi khóa sắp xếp chính trùng. |
| Tin nhắn | `limit` tùy chọn, mặc định 50 và trong khoảng 1–50. `nextBeforeMessageId` là ID cuối của trang nếu còn tin cũ hơn, `null` nếu hết. Tiếp trang bằng `beforeMessageId` của đúng hội thoại hoặc đúng bộ lọc tìm kiếm. |
| Báo cáo số lượng | `countOperator` nhận `EQ`, `LT`, `GT`. `countValue` là số nguyên không âm. Hai trường bỏ cùng nhau hoặc gửi cùng nhau. `year` là số nguyên 1–9999. |
| Hồ sơ | `PublicUser` gồm `userId,username,fullName`. Dữ liệu hồ sơ bản thân và cho ADMIN có thêm thông tin tương ứng trong từng mẫu. `address,birthDate,gender` có thể `null`. Ghi giới tính dùng `Nam`, `Nữ`, `Khác` hoặc null. Khi đọc có thể gặp nhãn cũ đã lưu. |
| Hội thoại | `conversationId` dùng chung cho PRIVATE và GROUP. Trường `conversationType` quyết định dạng JSON. PRIVATE có `peer` và nội dung xem trước. GROUP có `groupName,closedAt,myGroupRole,memberCount,epochStatus`, không có nội dung xem trước bằng văn bản. `lastMessageId,lastMessageAt` null nếu chưa có tin hiển thị. `myGroupRole` null nếu không còn role hiện hành. |
| Tin và mã hóa nhóm | PRIVATE có `text`. GROUP có `ciphertext,payloadVersion,epochId,senderDeviceId,senderPeriodId`. `publicKey,wrappedKey,ciphertext` là Base64 chuẩn của dữ liệu byte. `keyFormatVersion,envelopeVersion,payloadVersion` là số nguyên 1–32767. Các chuỗi Base64 mẫu chỉ minh họa định dạng truyền. |
| Trạng thái | Tài khoản `ACTIVE/LOCKED`, xóa mềm bằng `deletedAt`. Vai trò hệ thống `USER/ADMIN`. Vai trò nhóm `MEMBER/ADMIN`. Lời mời `PENDING/ACCEPTED/REJECTED/CANCELLED`. Spam `PENDING/RESOLVED/DISMISSED`. Epoch `PENDING/ACTIVE/CLOSED`. Trạng thái ngắt phiên `ACKNOWLEDGED/FAILED/UNKNOWN`. |
| Bảo mật dữ liệu | Mật khẩu chỉ có trong request tương ứng. Không gửi bản băm, khóa riêng, khóa nhóm dạng rõ, cấu hình DB hoặc bí mật SMTP/AI trong phản hồi/push. AdminApp xem siêu dữ liệu nhóm. Server lấy sender và phạm vi khóa từ phiên hiện tại. |

Mỗi lệnh có hai khối JSON riêng cho yêu cầu và phản hồi. Ví dụ ở các mục độc lập với nhau. Mật khẩu trong mẫu chỉ dùng minh họa.

## Mã lỗi

| Code | Trường hợp |
|---|---|
| `VALIDATION` | Frame nhận diện được nhưng dữ liệu sai kiểu, thiếu trường, giá trị sai hoặc lệnh không được hỗ trợ. |
| `UNAUTHENTICATED` | Chưa đăng nhập, sai thông tin đăng nhập, hoặc phiên đã bị thu hồi. |
| `FORBIDDEN` | Có phiên nhưng sai vai trò hoặc không có quyền làm hành động đó. |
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

**Quyền** — Chưa đăng nhập. username 3–30 ký tự ASCII chữ/số/gạch dưới, email đúng định dạng. username/email duy nhất không phân biệt hoa thường, gồm tài khoản đã xóa mềm. password ≥8 ký tự có chữ và số. address, birthDate, gender tùy chọn, có thể null. Tạo USER SELF_REGISTERED. Người dùng đăng nhập bằng LOGIN sau khi đăng ký.

**Lỗi** — `VALIDATION`, `CONFLICT`.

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
      "gender": "Nam",
      "createdAt": "2026-11-26T02:00:00Z",
      "mustChangePassword": false
    }
  }
}
```

### `LOGIN`

**Quyền** — Chưa đăng nhập. So username không phân biệt hoa thường. Kiểm tra mật khẩu trước khi báo LOCKED. Mỗi lần thành công ghi một login_history. Phiên UserApp mới thay phiên cũ. Sau khi trả kết quả, các client đọc lại danh sách hội thoại/lời mời để lấy dữ liệu bỏ lỡ.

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

**Quyền** — UserApp. Có ít nhất một trường trong fullName, email, address, birthDate, gender. Bỏ trường giữ nguyên. null chỉ cho address, birthDate, gender. Tên đăng nhập bất biến. Email trùng trả CONFLICT.

**Lỗi** — `VALIDATION`, `CONFLICT`.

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

**Quyền** — UserApp. Mật khẩu hiện tại phải đúng, mật khẩu mới đạt cùng điều kiện REGISTER và khác mật khẩu cũ. Hạ mustChangePassword sau khi lưu. Việc thu hồi phiên khi đổi mật khẩu xem mục Cần xác nhận.

**Lỗi** — `VALIDATION`.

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

### `GET_FRIENDS`

**Quyền** — UserApp. q và onlineOnly tùy chọn, lọc trước khi đếm và phân trang. q lọc tên/username không phân biệt hoa thường và dấu. Ưu tiên online, sau đó fullName rồi userId.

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

**Quyền** — UserApp. q ≥2 ký tự sau trim, chuỗi con đúng dấu, không phân biệt hoa thường. Loại mình, tài khoản khóa/xóa và người đã chặn mình. relation ∈ NONE, SENT, INCOMING, FRIEND. pendingRequestId có giá trị khi SENT/INCOMING. blockedByMe chỉ tiết lộ cạnh do chính người gọi tạo. Sắp userId tăng.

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

**Quyền** — UserApp. Không tự mời và không gửi nếu hai bên đã là bạn hoặc bị chặn. Trong cùng giao dịch, nếu có PENDING ngược chiều thì chấp nhận luôn và trả lời mời ACCEPTED. Lời mời cùng chiều đã PENDING trả CONFLICT.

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

**Quyền** — UserApp. Người nhận chọn ACCEPT hoặc REJECT. Người gửi chọn CANCEL để hủy lời mời của mình. Chỉ chuyển từ PENDING. Gửi lại cùng kết quả đã ghi trả kết quả đó. Trạng thái không tương thích trả CONFLICT. Lời mời ngoài quyền trả NOT_FOUND.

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

**Quyền** — UserApp. direction bắt buộc: INCOMING hoặc OUTGOING. Chỉ PENDING của người gọi. q tùy chọn, tìm bên còn lại theo quy tắc GET_FRIENDS. Sắp requestedAt rồi requestId giảm. Bỏ q nếu đọc tổng để hiện badge.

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

**Push liên quan** — FRIEND_LIST_CHANGED chỉ cho người chặn.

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

**Quyền** — UserApp. Chỉ danh sách người mà chính người gọi đã chặn. q tùy chọn, lọc như GET_FRIENDS. Sắp blockedAt rồi userId giảm.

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
        "canSend": true,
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
      "canSend": true,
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

**Quyền** — UserApp. Tin phải thuộc hội thoại và còn trong phạm vi thấy của phiên đang gọi. Mốc đọc chỉ tăng. GROUP đánh dấu sau khi FE giải mã và hiển thị được tin.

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

**Quyền** — UserApp. beforeMessageId? phân trang tin cũ hơn, cùng hội thoại. limit 1–50, mặc định 50. Sắp messageId giảm. Mốc phải còn nhìn thấy, mất quyền hoặc đã ẩn trả NOT_FOUND. Dùng điều kiện SQL Q01 gồm quyền, ẩn, xóa lịch sử riêng và grant thiết bị khi là GROUP.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "LOAD_HISTORY",
  "reqId": 19,
  "payload": {
    "conversationId": 301,
    "limit": 50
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
    "nextBeforeMessageId": null,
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

**Quyền** — UserApp. Mốc phải nhìn thấy và thuộc đúng hội thoại. Trả tối đa limit gồm mốc, theo ID tăng, phần dư ưu tiên phía tin mới. Thiếu tin ở rìa thì trả ít hơn.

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

**Quyền** — Chưa đăng nhập. Ví dụ theo roadmap dùng tên đăng nhập + email. S03 còn một ô email, xem mục Cần xác nhận. Với cặp khớp, gửi mật khẩu ngẫu nhiên 10 ký tự qua SMTP trước khi cập nhật bản băm và cờ nhắc đổi. Dùng cùng phản hồi cho cặp không khớp. UNAVAILABLE cho lỗi dịch vụ chung.

**Lỗi** — `VALIDATION`, `RATE_LIMITED`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "RESET_PASSWORD",
  "reqId": 24,
  "payload": {
    "username": "an_nguyen",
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
    "message": "Nếu thông tin đúng, mật khẩu mới đã được gửi."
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

**Quyền** — UserApp. Chỉ PRIVATE. 1–10 ID tin gần nhất FE đang dùng, duy nhất, tăng dần. BE kiểm tra scope và tải nội dung. Trả ba gợi ý, FE tự để người dùng chọn. Có thông báo chia sẻ và giới hạn 15 giây.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `RATE_LIMITED`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "LLM_SUGGEST",
  "reqId": 26,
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

**Push liên quan** — FRIEND_LIST_CHANGED chỉ cho người báo cáo khi blockUser=true.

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

### `GROUP_CREATE`

**Quyền** — UserApp. Tên khác rỗng sau trim. Ít nhất hai ID khác nhau ngoài người tạo, tất cả ACTIVE/chưa xóa. Kiểm tra chặn giữa người tạo và từng người được thêm. Người tạo là admin, tạo một epoch PENDING cùng giao dịch.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `BLOCKED`.

**Push liên quan** — GROUP_UPDATED, GROUP_KEY_ROTATED.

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
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GET_GROUP_MEMBERS`

**Quyền** — UserApp. Thành viên hiện tại của nhóm mở mới xem danh sách. successorEligible cho biết người đó có thể được chọn thay admin cuối tại lúc đọc. BE kiểm tra lại lúc ghi.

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
      "epochStatus": "PENDING",
      "canSend": false
    },
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "groupRole": "ADMIN",
        "online": true,
        "successorEligible": false
      },
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "groupRole": "MEMBER",
        "online": true,
        "successorEligible": true
      },
      {
        "userId": 103,
        "username": "binh_le",
        "fullName": "Lê Văn Bình",
        "groupRole": "MEMBER",
        "online": false,
        "successorEligible": true
      }
    ]
  }
}
```

### `GROUP_RENAME`

**Quyền** — UserApp. Chỉ admin nhóm đang mở. Tên sau trim dài 1–50 ký tự. Đổi tên không thay đổi epoch.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Push liên quan** — GROUP_UPDATED.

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
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GROUP_ADD_MEMBER`

**Quyền** — UserApp. Mọi thành viên hiện tại có quyền thêm. ID không trùng, chưa thuộc nhóm và đủ điều kiện. Kiểm tra chặn theo D20. Thêm cả danh sách cùng giao dịch và xoay khóa một lần. Vào lại nhóm giữ trạng thái ẩn riêng nhưng có lần tham gia mới.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `BLOCKED`.

**Push liên quan** — GROUP_UPDATED, GROUP_KEY_ROTATED.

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
      "epochStatus": "PENDING",
      "canSend": false
    }
  }
}
```

### `GROUP_SET_ADMIN`

**Quyền** — UserApp. Chỉ admin nhóm đang mở. groupRole ∈ ADMIN, MEMBER. Từ chối hạ admin cuối. Chỉ đổi vai trò thì không đổi khóa.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Push liên quan** — GROUP_UPDATED.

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
      "online": true,
      "successorEligible": true
    }
  }
}
```

### `GROUP_REMOVE_MEMBER`

**Quyền** — UserApp. Chỉ admin nhóm đang mở. Để tự rời dùng GROUP_LEAVE. successorUserId? khi cần chuyển admin cuối. Giữ lịch sử đã có quyền và xoay khóa. Nếu nhóm phải đóng vì không có người thay hợp lệ, đóng trước khi kết thúc lần tham gia.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Push liên quan** — GROUP_REMOVED_YOU và GROUP_UPDATED/GROUP_KEY_ROTATED hoặc GROUP_CLOSED.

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

### `GROUP_LEAVE`

**Quyền** — UserApp. successorUserId? chỉ cần nếu là admin cuối và còn người đủ điều kiện. Nếu thiếu trong trường hợp đó trả CONFLICT. Chuyển quyền và rời trong cùng giao dịch. Nhóm không còn ứng viên hợp lệ thì đóng và trả closed=true.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — GROUP_UPDATED/GROUP_KEY_ROTATED hoặc GROUP_CLOSED.

**Yêu cầu**

```json
{
  "type": "GROUP_LEAVE",
  "reqId": 34,
  "payload": {
    "conversationId": 401,
    "successorUserId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "GROUP_LEAVE",
  "reqId": 34,
  "ok": true,
  "payload": {
    "closed": false
  }
}
```

### `ADMIN_KICK`

**Quyền** — AdminApp · ADMIN hệ thống. Thử lại thao tác ngắt phiên ứng với lần khóa/xóa đã lưu, dùng đúng operationId cũ. Không thực hiện lại thay đổi trạng thái tài khoản. Server tự tra tài khoản và kiểm tra thao tác còn hiệu lực. ID không tìm thấy trả NOT_FOUND. Thao tác bị thay thế hoặc đang được xử lý trả CONFLICT.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — FORCE_LOGOUT nếu có phiên cần ngắt.

**Yêu cầu**

```json
{
  "type": "ADMIN_KICK",
  "reqId": 35,
  "payload": {
    "operationId": "4ea47902-0cf9-4ce9-82dd-79d0de824037"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_KICK",
  "reqId": 35,
  "ok": true,
  "payload": {
    "operationId": "4ea47902-0cf9-4ce9-82dd-79d0de824037",
    "targetUserId": 102,
    "deliveryStatus": "ACKNOWLEDGED"
  }
}
```

## Đợt 3 · Thiết bị và mã hóa nhóm

### `UPLOAD_PUBLIC_KEY`

**Quyền** — UserApp. Bind thiết bị vào phiên USER. Cùng installation còn hiệu lực, cùng khóa và version thì dùng lại. Đổi installation thu hồi đời thiết bị cũ và xoay epoch các nhóm mở liên quan. Cùng installation còn hiệu lực nhưng khóa/version không khớp trả CONFLICT.

**Lỗi** — `VALIDATION`, `CONFLICT`.

**Push liên quan** — GROUP_KEY_ROTATED khi đổi đời thiết bị.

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

### `GET_MEMBER_KEYS`

**Quyền** — UserApp. Chỉ tình trạng PENDING hiện hành của nhóm mở. Người gọi phải thuộc nhóm và có thiết bị đang bind hợp lệ trong tập người nhận. Thành viên offline vẫn có thể xuất hiện nếu thiết bị đã được ủy quyền.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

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

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`, `CONFLICT`.

**Push liên quan** — GROUP_UPDATED.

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
        "envelopeVersion": 1
      },
      {
        "deviceId": 802,
        "periodId": 902,
        "wrappedKey": "BQYHCA==",
        "envelopeVersion": 1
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

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `FORBIDDEN`.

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
    "wrappedKey": "AQIDBA==",
    "envelopeVersion": 1
  }
}
```

### `SEND_MESSAGE · GROUP`

**Quyền** — UserApp. GROUP chỉ nhận bản mã. Kiểm tra nhóm mở, lần tham gia đang hiệu lực, thiết bị bind vào phiên, epoch hiện hành ACTIVE và grant khớp. Thiết bị hoặc lần tham gia gửi lên phải khớp dữ liệu BE; PENDING hoặc epoch cũ trả CONFLICT.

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
    "payloadVersion": 1,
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
      "payloadVersion": 1,
      "epochId": 701,
      "senderDeviceId": 801,
      "senderPeriodId": 901
    }
  }
}
```

## AdminApp · Quản trị qua cùng giao thức

### `ADMIN_LOGIN`

**Quyền** — Chưa đăng nhập. Chỉ tài khoản ADMIN hệ thống hoạt động và chưa xóa. Kiểm tra mật khẩu trước khi báo khóa hoặc sai vai trò. Ghi audit LOGIN_SUCCESS, không ghi login_history của UserApp.

**Lỗi** — `VALIDATION`, `UNAUTHENTICATED`, `LOCKED`, `FORBIDDEN`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LOGIN",
  "reqId": 41,
  "payload": {
    "username": "demo_admin",
    "password": "MockAdmin2026"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LOGIN",
  "reqId": 41,
  "ok": true,
  "payload": {
    "admin": {
      "userId": 901,
      "username": "demo_admin",
      "fullName": "Quản trị Demo"
    },
    "systemRole": "ADMIN"
  }
}
```

### `ADMIN_LIST_USERS`

**Quyền** — AdminApp · ADMIN hệ thống. Bỏ bản ghi xóa mềm. q, accountStatus, online, sort và phân trang đều tùy chọn. q tìm chuỗi con theo username/họ tên. accountStatus ∈ ACTIVE, LOCKED. Áp dụng lọc online trước khi đếm. sort theo fullName hoặc createdAt.

**Lỗi** — `VALIDATION`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_USERS",
  "reqId": 42,
  "payload": {
    "q": "an",
    "accountStatus": "ACTIVE",
    "online": true,
    "sort": "createdAt,desc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_USERS",
  "reqId": 42,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "email": "an@example.test",
        "address": null,
        "birthDate": "2004-05-12",
        "gender": "Nam",
        "createdAt": "2026-11-26T02:00:00Z",
        "accountStatus": "ACTIVE",
        "online": true,
        "systemRole": "USER",
        "deletedAt": null
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_GET_USER`

**Quyền** — AdminApp · ADMIN hệ thống. Có thể đọc hồ sơ đã xóa theo ID từ lịch sử hoặc báo cáo. Hồ sơ đã xóa chỉ đọc và online=false.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "ADMIN_GET_USER",
  "reqId": 43,
  "payload": {
    "userId": 101
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_GET_USER",
  "reqId": 43,
  "ok": true,
  "payload": {
    "user": {
      "userId": 101,
      "username": "an_nguyen",
      "fullName": "Nguyễn Văn An",
      "email": "an@example.test",
      "address": null,
      "birthDate": "2004-05-12",
      "gender": "Nam",
      "createdAt": "2026-11-26T02:00:00Z",
      "accountStatus": "ACTIVE",
      "online": true,
      "systemRole": "USER",
      "deletedAt": null
    }
  }
}
```

### `ADMIN_CREATE_USER`

**Quyền** — AdminApp · ADMIN hệ thống. Validation như REGISTER. Tạo tài khoản USER nguồn INTERNAL và ghi audit. Không nhận systemRole hoặc registrationSource từ FE.

**Lỗi** — `VALIDATION`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "ADMIN_CREATE_USER",
  "reqId": 44,
  "payload": {
    "username": "hoa_nguyen",
    "fullName": "Nguyễn Hoa",
    "email": "hoa@example.test",
    "password": "MockOnly2026"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_CREATE_USER",
  "reqId": 44,
  "ok": true,
  "payload": {
    "user": {
      "userId": 104,
      "username": "hoa_nguyen",
      "fullName": "Nguyễn Hoa",
      "email": "hoa@example.test",
      "address": null,
      "birthDate": null,
      "gender": null,
      "createdAt": "2026-11-26T02:00:00Z",
      "accountStatus": "ACTIVE",
      "online": false,
      "systemRole": "USER",
      "deletedAt": null
    }
  }
}
```

### `ADMIN_UPDATE_USER`

**Quyền** — AdminApp · ADMIN hệ thống. patch như UPDATE_PROFILE. Chỉ sửa tài khoản chưa xóa và ghi audit cùng giao dịch.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`, `UNAVAILABLE`.

**Yêu cầu**

```json
{
  "type": "ADMIN_UPDATE_USER",
  "reqId": 45,
  "payload": {
    "userId": 101,
    "patch": {
      "fullName": "Nguyễn An"
    }
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_UPDATE_USER",
  "reqId": 45,
  "ok": true,
  "payload": {
    "user": {
      "userId": 101,
      "username": "an_nguyen",
      "fullName": "Nguyễn An",
      "email": "an@example.test",
      "address": null,
      "birthDate": "2004-05-12",
      "gender": "Nam",
      "createdAt": "2026-11-26T02:00:00Z",
      "accountStatus": "ACTIVE",
      "online": true,
      "systemRole": "USER",
      "deletedAt": null
    }
  }
}
```

### `ADMIN_GET_DELETE_REQUIREMENTS`

**Quyền** — AdminApp · ADMIN hệ thống. Đọc các nhóm mở mà tài khoản là admin cuối. Mảng ứng viên rỗng nghĩa nhóm có thể đóng nếu điều kiện vẫn giữ lúc xóa.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_GET_DELETE_REQUIREMENTS",
  "reqId": 46,
  "payload": {
    "userId": 101
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_GET_DELETE_REQUIREMENTS",
  "reqId": 46,
  "ok": true,
  "payload": {
    "userId": 101,
    "groups": [
      {
        "conversationId": 401,
        "groupName": "Đồ án Java",
        "eligibleSuccessors": [
          {
            "userId": 102,
            "username": "thao_tran",
            "fullName": "Trần Thu Thảo"
          },
          {
            "userId": 103,
            "username": "binh_le",
            "fullName": "Lê Văn Bình"
          }
        ]
      }
    ]
  }
}
```

### `ADMIN_DELETE_USER`

**Quyền** — AdminApp · ADMIN hệ thống. confirmUsername phải khớp tên đang hiển thị. groupSuccessors? mỗi nhóm tối đa một lựa chọn. Xóa mềm, giữ lịch sử. Chuyển quyền hoặc đóng tất cả nhóm liên quan cùng giao dịch với xóa và audit. Bảo vệ ADMIN hệ thống hoạt động cuối. Thử ngắt phiên sau commit. Lặp xác nhận xóa bản ghi đã xóa trả operation hiện có nếu có.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — FORCE_LOGOUT và các thay đổi nhóm tương ứng.

**Yêu cầu**

```json
{
  "type": "ADMIN_DELETE_USER",
  "reqId": 47,
  "payload": {
    "userId": 101,
    "confirmUsername": "an_nguyen",
    "groupSuccessors": [
      {
        "conversationId": 401,
        "successorUserId": 102
      }
    ]
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_DELETE_USER",
  "reqId": 47,
  "ok": true,
  "payload": {
    "operationId": "4ea47902-0cf9-4ce9-82dd-79d0de824037",
    "targetUserId": 101,
    "deliveryStatus": "UNKNOWN"
  }
}
```

### `ADMIN_LOCK_USER`

**Quyền** — AdminApp · ADMIN hệ thống. reason? báo lý do trong audit. Từ S14 gửi reportId còn PENDING của đúng tài khoản. Nếu đã xử lý trả CONFLICT, nếu sai đối tượng trả NOT_FOUND. D38 xử lý toàn bộ báo cáo về tài khoản, kể cả đã bỏ qua, và giữ các sự kiện audit trước đó. Khóa, xử lý báo cáo và audit cùng giao dịch. Bảo vệ ADMIN hệ thống hoạt động cuối.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Push liên quan** — FORCE_LOGOUT.

**Yêu cầu**

```json
{
  "type": "ADMIN_LOCK_USER",
  "reqId": 48,
  "payload": {
    "userId": 102,
    "reportId": 551
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LOCK_USER",
  "reqId": 48,
  "ok": true,
  "payload": {
    "operationId": "4ea47902-0cf9-4ce9-82dd-79d0de824037",
    "targetUserId": 102,
    "deliveryStatus": "UNKNOWN"
  }
}
```

### `ADMIN_UNLOCK_USER`

**Quyền** — AdminApp · ADMIN hệ thống. Chỉ tài khoản chưa xóa. Đã ACTIVE thì thành công. Không mở lại phiên cũ, không đổi lại trạng thái báo cáo. Vô hiệu lượt ngắt phiên cũ đã bị thay thế.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_UNLOCK_USER",
  "reqId": 49,
  "payload": {
    "userId": 102
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_UNLOCK_USER",
  "reqId": 49,
  "ok": true,
  "payload": {}
}
```

### `ADMIN_RESET_PASSWORD`

**Quyền** — AdminApp · ADMIN hệ thống. Áp dụng validation mật khẩu mới. Admin nhập mật khẩu, không gửi qua email. Lưu lại audit. Cờ nhắc đổi và thu hồi phiên xem mục Cần xác nhận.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_RESET_PASSWORD",
  "reqId": 50,
  "payload": {
    "userId": 102,
    "newPassword": "MockReset2026"
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_RESET_PASSWORD",
  "reqId": 50,
  "ok": true,
  "payload": {}
}
```

### `ADMIN_LIST_USER_FRIENDS`

**Quyền** — AdminApp · ADMIN hệ thống. Admin đọc danh sách bạn hiện tại theo ID, gồm tài khoản đã xóa được lưu để đối chiếu. Sắp fullName rồi userId.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_USER_FRIENDS",
  "reqId": 51,
  "payload": {
    "userId": 101,
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_USER_FRIENDS",
  "reqId": 51,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 102,
        "username": "thao_tran",
        "fullName": "Trần Thu Thảo",
        "friendsSince": "2026-11-26T02:00:00Z"
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_LIST_LOGIN_HISTORY`

**Quyền** — AdminApp · ADMIN hệ thống. Dùng cho S11/S12. userId? lấy lịch sử tài khoản, có thể bỏ cả hai ngày. Nếu thiếu userId, from và to bắt buộc. Nếu gửi một ngày phải gửi ngày còn lại. q? lọc tên lưu tại lúc đăng nhập. Sắp loggedInAt rồi loginId giảm. Chỉ UserApp, không trả IP. SQL Q03.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_LOGIN_HISTORY",
  "reqId": 52,
  "payload": {
    "userId": 101,
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_LOGIN_HISTORY",
  "reqId": 52,
  "ok": true,
  "payload": {
    "items": [
      {
        "loginId": 1001,
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn An tại lúc đăng nhập",
        "loggedInAt": "2026-11-27T03:30:00Z"
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_LIST_GROUPS`

**Quyền** — AdminApp · ADMIN hệ thống. Chỉ siêu dữ liệu. q? tìm tên nhóm, sort? groupName hoặc createdAt. Số đếm tính trên cùng danh sách thành viên như ADMIN_LIST_GROUP_MEMBERS.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_GROUPS",
  "reqId": 53,
  "payload": {
    "q": "Java",
    "sort": "createdAt,desc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_GROUPS",
  "reqId": 53,
  "ok": true,
  "payload": {
    "items": [
      {
        "conversationId": 401,
        "groupName": "Đồ án Java",
        "createdAt": "2026-11-26T02:00:00Z",
        "closedAt": null,
        "memberCount": 3,
        "adminCount": 1
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_LIST_GROUP_MEMBERS`

**Quyền** — AdminApp · ADMIN hệ thống. groupRole? giới hạn ADMIN/MEMBER. Mặc định danh sách thành viên hiện tại hoặc ngay trước khi nhóm đóng. Sắp joinedAt rồi periodId tăng. Không cấp quyền đọc tin hoặc khóa cho admin hệ thống. SQL Q09.

**Lỗi** — `VALIDATION`, `NOT_FOUND`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_GROUP_MEMBERS",
  "reqId": 54,
  "payload": {
    "conversationId": 401,
    "groupRole": "ADMIN",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_GROUP_MEMBERS",
  "reqId": 54,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "periodId": 901,
        "groupRole": "ADMIN",
        "joinedAt": "2026-11-26T02:00:00Z",
        "leftAt": null
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_LIST_SPAM_REPORTS`

**Quyền** — AdminApp · ADMIN hệ thống. from, to bắt buộc. status?, reportedUsername?, sort? lọc theo báo cáo, sort theo reportedAt hoặc reportedUsername. Trả lý do đã lưu, không trả nội dung tin làm căn cứ. SQL Q07.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_SPAM_REPORTS",
  "reqId": 55,
  "payload": {
    "from": "2026-11-01",
    "to": "2026-11-27",
    "reportedUsername": "thao",
    "status": "PENDING",
    "sort": "reportedAt,desc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_SPAM_REPORTS",
  "reqId": 55,
  "ok": true,
  "payload": {
    "items": [
      {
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
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_DISMISS_SPAM_REPORT`

**Quyền** — AdminApp · ADMIN hệ thống. Chỉ thay đổi báo cáo này. PENDING → DISMISSED và ghi audit. Lặp với DISMISSED trả trạng thái hiện có. RESOLVED trả CONFLICT.

**Lỗi** — `VALIDATION`, `NOT_FOUND`, `CONFLICT`.

**Yêu cầu**

```json
{
  "type": "ADMIN_DISMISS_SPAM_REPORT",
  "reqId": 56,
  "payload": {
    "reportId": 551
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_DISMISS_SPAM_REPORT",
  "reqId": 56,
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
      "status": "DISMISSED",
      "reportedAt": "2026-11-27T03:30:00Z",
      "resolvedAt": "2026-11-27T03:35:00Z"
    }
  }
}
```

### `ADMIN_LIST_NEW_REGISTRATIONS`

**Quyền** — AdminApp · ADMIN hệ thống. Chỉ SELF_REGISTERED, giữ số liệu tài khoản đã xóa mềm. q và sort tùy chọn. sort theo fullName hoặc createdAt. SQL Q06.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_NEW_REGISTRATIONS",
  "reqId": 57,
  "payload": {
    "from": "2026-11-01",
    "to": "2026-11-27",
    "q": "an",
    "sort": "createdAt,desc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_NEW_REGISTRATIONS",
  "reqId": 57,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "email": "an@example.test",
        "createdAt": "2026-11-26T02:00:00Z"
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_GET_MONTHLY_REGISTRATIONS`

**Quyền** — AdminApp · ADMIN hệ thống. Áp dụng SELF_REGISTERED như Q06. Mỗi tháng một mục, tháng không có dữ liệu count=0. total là tổng 12 tháng.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_GET_MONTHLY_REGISTRATIONS",
  "reqId": 58,
  "payload": {
    "year": 2026
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_GET_MONTHLY_REGISTRATIONS",
  "reqId": 58,
  "ok": true,
  "payload": {
    "year": 2026,
    "months": [
      {
        "month": 1,
        "count": 0
      },
      {
        "month": 2,
        "count": 0
      },
      {
        "month": 3,
        "count": 0
      },
      {
        "month": 4,
        "count": 0
      },
      {
        "month": 5,
        "count": 0
      },
      {
        "month": 6,
        "count": 0
      },
      {
        "month": 7,
        "count": 0
      },
      {
        "month": 8,
        "count": 0
      },
      {
        "month": 9,
        "count": 0
      },
      {
        "month": 10,
        "count": 0
      },
      {
        "month": 11,
        "count": 3
      },
      {
        "month": 12,
        "count": 0
      }
    ],
    "total": 3
  }
}
```

### `ADMIN_LIST_FRIEND_COUNTS`

**Quyền** — AdminApp · ADMIN hệ thống. countOperator và countValue tùy chọn nhưng đi cùng nhau, áp dụng trên số bạn trực tiếp. Chỉ đếm bạn cấp hai khác nhau, loại bản thân và bạn trực tiếp. q?, sort? theo fullName/createdAt. SQL Q02.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_FRIEND_COUNTS",
  "reqId": 59,
  "payload": {
    "q": "an",
    "countOperator": "GT",
    "countValue": 5,
    "sort": "fullName,asc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_FRIEND_COUNTS",
  "reqId": 59,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "createdAt": "2026-11-26T02:00:00Z",
        "directFriendCount": 6,
        "levelTwoFriendCount": 2
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_LIST_ACTIVE_USERS`

**Quyền** — AdminApp · ADMIN hệ thống. Chỉ tài khoản có đăng nhập UserApp trong kỳ. Đếm số lần mở, số đối phương nhận tin riêng đã gửi và số nhóm đã gửi, mỗi đối tượng đếm một lần. countOperator/countValue? lọc appOpens. q?, sort? theo fullName/createdAt. SQL Q05.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_LIST_ACTIVE_USERS",
  "reqId": 60,
  "payload": {
    "from": "2026-11-01",
    "to": "2026-11-27",
    "countOperator": "GT",
    "countValue": 5,
    "sort": "createdAt,desc",
    "page": 1,
    "pageSize": 50
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_LIST_ACTIVE_USERS",
  "reqId": 60,
  "ok": true,
  "payload": {
    "items": [
      {
        "userId": 101,
        "username": "an_nguyen",
        "fullName": "Nguyễn Văn An",
        "createdAt": "2026-11-26T02:00:00Z",
        "appOpens": 6,
        "peopleChatted": 3,
        "groupsChatted": 1
      }
    ],
    "page": 1,
    "pageSize": 50,
    "totalItems": 1
  }
}
```

### `ADMIN_GET_MONTHLY_ACTIVITY`

**Quyền** — AdminApp · ADMIN hệ thống. Đếm người khác nhau đã đăng nhập UserApp trong từng tháng. Đủ 12 tháng, tháng rỗng count=0. SQL Q04.

**Lỗi** — `VALIDATION`.

**Yêu cầu**

```json
{
  "type": "ADMIN_GET_MONTHLY_ACTIVITY",
  "reqId": 61,
  "payload": {
    "year": 2026
  }
}
```

**Phản hồi thành công**

```json
{
  "type": "ADMIN_GET_MONTHLY_ACTIVITY",
  "reqId": 61,
  "ok": true,
  "payload": {
    "year": 2026,
    "months": [
      {
        "month": 1,
        "count": 0
      },
      {
        "month": 2,
        "count": 0
      },
      {
        "month": 3,
        "count": 0
      },
      {
        "month": 4,
        "count": 0
      },
      {
        "month": 5,
        "count": 0
      },
      {
        "month": 6,
        "count": 0
      },
      {
        "month": 7,
        "count": 0
      },
      {
        "month": 8,
        "count": 0
      },
      {
        "month": 9,
        "count": 0
      },
      {
        "month": 10,
        "count": 0
      },
      {
        "month": 11,
        "count": 3
      },
      {
        "month": 12,
        "count": 0
      }
    ]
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
| `FRIEND_LIST_CHANGED` | Quan hệ hoặc lời mời đổi | Các phía liên quan được phép biết. Tải lại bạn và lời mời. Khi chặn/bỏ chặn chỉ gửi tới người thực hiện. |
| `MESSAGE_NEW` | Tin đã lưu | Người nhận đủ quyền và đang online. GROUP chỉ gửi ciphertext cho phiên/thiết bị hợp lệ. FE bỏ trùng theo messageId và tải lại lịch sử nếu đã ngắt mạng. |
| `GROUP_UPDATED` | Đổi tên, thành viên, vai trò hoặc epoch vừa ACTIVE | Thành viên hiện tại. Tải lại GET_CONVERSATIONS hoặc GET_GROUP_MEMBERS theo ID. |
| `GROUP_REMOVED_YOU` | Đã kết thúc lần tham gia | Chỉ người bị xóa. Bỏ nhóm khỏi sidebar theo quyền hiện thời. |
| `GROUP_CLOSED` | Đã lưu mốc đóng | Các phiên liên quan còn được phép biết trạng thái. Tắt gửi và tải lại siêu dữ liệu. |
| `GROUP_KEY_ROTATED` | Epoch mới đã lưu | Các phiên có thể tham gia chuẩn bị epoch mới. FE tắt gửi và lấy GET_MEMBER_KEYS. |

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

**`GROUP_UPDATED`**

```json
{
  "type": "GROUP_UPDATED",
  "payload": {
    "conversationId": 401
  }
}
```

**`GROUP_REMOVED_YOU`**

```json
{
  "type": "GROUP_REMOVED_YOU",
  "payload": {
    "conversationId": 401
  }
}
```

**`GROUP_CLOSED`**

```json
{
  "type": "GROUP_CLOSED",
  "payload": {
    "conversationId": 401,
    "closedAt": "2026-11-27T03:30:00Z"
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

| Màn hình | Lệnh |
|---|---|
| S10 Đăng nhập / thoát | `ADMIN_LOGIN`, `LOGOUT` |
| S11 Người dùng | `ADMIN_LIST_USERS`, `ADMIN_GET_USER`, `ADMIN_CREATE_USER`, `ADMIN_UPDATE_USER`, `ADMIN_GET_DELETE_REQUIREMENTS`, `ADMIN_DELETE_USER`, `ADMIN_LOCK_USER`, `ADMIN_UNLOCK_USER`, `ADMIN_RESET_PASSWORD`, `ADMIN_LIST_USER_FRIENDS`, `ADMIN_LIST_LOGIN_HISTORY`, `ADMIN_KICK` |
| S12 Nhật ký đăng nhập | `ADMIN_LIST_LOGIN_HISTORY`, `ADMIN_GET_USER` |
| S13 Nhóm chat | `ADMIN_LIST_GROUPS`, `ADMIN_LIST_GROUP_MEMBERS` |
| S14 Báo cáo spam | `ADMIN_LIST_SPAM_REPORTS`, `ADMIN_DISMISS_SPAM_REPORT`, `ADMIN_LOCK_USER`, `ADMIN_KICK` |
| S15–S17 Báo cáo và biểu đồ | `ADMIN_LIST_NEW_REGISTRATIONS`, `ADMIN_GET_MONTHLY_REGISTRATIONS`, `ADMIN_LIST_FRIEND_COUNTS`, `ADMIN_LIST_ACTIVE_USERS`, `ADMIN_GET_MONTHLY_ACTIVITY` |

Khi `ADMIN_LOCK_USER` hoặc `ADMIN_DELETE_USER` trả `ok: true`, trạng thái tài khoản đã được ghi. `deliveryStatus` là xác nhận cho bước ngắt phiên. `ACKNOWLEDGED` nghĩa là server đã xử lý ngắt hoặc xác định không có phiên cần ngắt. `FAILED` nghĩa là bước đó thất bại. `UNKNOWN` nghĩa là chưa có xác nhận. FE có thể thử lại qua `ADMIN_KICK` với cùng operationId khi FAILED hoặc UNKNOWN. Server từ chối thao tác cũ đã bị thay thế để tránh ngắt nhầm phiên mới.

## Kiểm tra khi ghép nối

- Hai client lần lượt đăng nhập cùng tài khoản. Phiên cũ nhận `FORCE_LOGOUT`, phiên mới vẫn dùng được. Kiểm tra danh sách bạn và trạng thái online khi mất kết nối.
- Gửi một tin PRIVATE, kiểm tra phản hồi có đúng reqId và đầu nhận thấy `MESSAGE_NEW`. Tắt đầu nhận rồi gửi thêm, đăng nhập lại và kiểm tra `LOAD_HISTORY` cùng số chưa đọc. Kiểm tra chặn hai chiều và không ảnh hưởng chat nhóm chung.
- Một người tạo nhóm rồi thêm người. Kiểm tra `PENDING`, từ chối gửi sớm và từ chối batch grant cũ. Khi batch hợp lệ chuyển `ACTIVE`, thử gửi GROUP và thử đọc với thiết bị mới không có grant cũ.
- Admin khóa tài khoản từ S14. Kiểm tra báo cáo cùng tài khoản được xử lý, đúng operationId và phiên mục tiêu mất quyền. Thử actor thường gọi lệnh ADMIN, rồi thử lại thao tác ngắt cũ sau mở khóa.
- Các ví dụ trên là fixture để làm client mock. Việc đánh dấu từng chức năng đã chạy theo roadmap cần kiểm tra với server thật.

## Cần xác nhận khi nối chức năng

- **S03** hiện chỉ hiện email, còn `RESET_PASSWORD` theo roadmap minh họa thêm username. Chốt form cùng thứ tự gửi mail/cập nhật dữ liệu khi có lỗi và cờ nhắc đổi sau khi admin đặt lại mật khẩu.
- **Phiên và gửi tin** cần chốt thời gian chờ, khi nào thu hồi phiên khi đổi mật khẩu, và có cần xác nhận đã nhận hoặc chống gửi trùng qua kết nối mới hay không. Phản hồi `SEND_MESSAGE` xác nhận đã lưu.
- **Nhóm** cần chốt chi tiết định dạng và kiểm tra mã hóa giữa hai client, giới hạn byte và thiết bị nào thay thế người đang chuẩn bị khóa nếu họ mất mạng. Chốt UI cho nhóm đã rời/đã đóng và việc có lưu lâu dài dòng sự kiện nhóm hay không.
- **Admin** cần chốt cách lấy lại operationId nếu mất cả phản hồi, và nhóm xử lý ra sao khi admin nhóm cuối bị khóa nhưng chưa rời nhóm.
