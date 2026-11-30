# Tracking công việc: Final + Seminar

*Cập nhật: T2 30/11/2026, 21:30.* Đối chiếu với:
- **Final:** repo `java-chat-system` (`docs/project_roadmap.md` bản 3, mọi nhánh trên `origin`, PR #1–#12)
- **Seminar:** repo `seminar-java` (`canteen-order`, PR #1–#4, nhánh `trang/add-gson-jbcrypt`), file `Kế hoạch Seminar Servlet – Nhóm 5 (Java KTMP2).md`, file Word báo cáo (bản trong máy)

Ký hiệu: ✅ xong · 🔄 đang làm / xong một phần · ⬜ chưa làm · ⚠️ quá hạn

## Thay đổi so với lần trước

**21:21 → 21:30**

| Project | Ai | Việc |
|---|---|---|
| Final | — | Không có commit hay PR mới (ngoài nhánh `docs/tracking-update` của file này) |
| Seminar | Trang | Thêm Gson 2.15.0 + jBCrypt 0.4 vào `pom.xml` (nhánh `trang/add-gson-jbcrypt`, commit `acc9381`, đã push). `mvnw clean package` thành công, WAR có đủ postgresql, HikariCP, gson, jbcrypt. **Chưa mở PR** |

**21:05 → 21:21**

| Project | Ai | Việc |
|---|---|---|
| Final | — | Không có commit hay PR mới |
| Seminar | Minh | **PR #4** thêm PostgreSQL JDBC + HikariCP vào `pom.xml`, đã merge. Còn thiếu Gson và jBCrypt |

**19:19 → 21:05**

| Project | Ai | Việc |
|---|---|---|
| Final | Minh | Sửa `protocol.md` theo góp ý (AdminApp dùng JDBC + `ADMIN_KICK`/`ADMIN_ONLINE_USERS`, `RESET_PASSWORD` chỉ nhận email, `error.field`, `afterMessageId`, quy tắc gửi lại, push khi chặn…). **PR #10 đã merge** |
| Final | Trang | **PR #11** (`docs/use-case-sync`) và **PR #12** (`error.field` vào roadmap) đã merge |
| Final | Trang | S09 Hồ sơ (xem, sửa, đổi mật khẩu) chạy trên mock, có test (`feature/auth-ui-2`) |
| Final | Trang | `CryptoUtil` + 12 test, `mvnw verify` xanh (`feature/e2ee-client`), xong sớm hơn hạn 02/12 |
| Final | Minh | Commit `docs/tracking.md` (bản sao file này) vào `main` |
| Seminar | Minh, Trang | **PR #2** (skeleton Maven + `HelloServlet` + API contract + OpenAPI + wireframe) và **PR #3** (schema/seed khớp contract) đã merge. Mốc 1 xong |

## Tóm tắt

| | Trang | Minh |
|---|---|---|
| **Final** (xong 10/12, nộp 12/12) | FE đi trước tiến độ (đã có S09, `CryptoUtil`), nhưng vẫn **chỉ chạy trên mock** và **6 nhánh code chưa có PR**, nên `main` vẫn chưa có code UserApp Phase 2 | Protocol đã chốt và merge. **Server vẫn chưa có dòng code nào**: `main` chỉ có `.gitkeep` trong `src/server`. Việc từ 26/11 tới 30/11 đều trễ |
| **Seminar** (thuyết trình 10/12) | Đã hết bị chặn: skeleton đã vào `main`. Chưa bắt đầu code Java | Skeleton + contract + wireframe đã vào `main`. Filter, listener, Auth, Cart chưa bắt đầu |

Rủi ro lớn nhất bây giờ là **server Final**. Không có server thì không qua được checkpoint nào, và mọi màn hình của Trang mới chỉ chạy được với mock.

---

## 1. FINAL — Java Chat System

### 1.1. Đã xong

**Trang**

| Việc | Chỗ | Ghi chú |
|---|---|---|
| Phase 0–1: setup Maven multi-module, UI V1 (User S01–S09 + D01–D06, Admin S10–S17), đồng bộ CSDL ↔ UI, nộp V1 22/11 | `main` | ✅ |
| Dựng cây thư mục Phase 2 | `main` (PR #9) | ✅ |
| `use-case-sync`: căn use case theo Claude Doc D1–D43, góp ý PR #10, chốt Q7 | `main` (PR #11) | ✅ |
| `error-field-sync`: thêm `error.field` vào dạng lỗi trong roadmap | `main` (PR #12) | ✅ |
| `socket-client`: `AppConfig`, `ServerConnection`, `MockServerConnection`, `AppSession` + test | `feature/socket-client` | 🔄 chạy trên mock, chưa PR; **còn thiếu `TcpServerConnection`** |
| `auth-ui` vòng 1: S01 đăng nhập, S02 đăng ký, đăng xuất, `AuthApi` | `feature/auth-ui` | 🔄 chạy trên mock, chưa PR |
| `friend-ui`: S06 bạn bè, S07 tìm người, D05 xác nhận chặn, `FriendApi` | `feature/friend-ui` | 🔄 chạy trên mock, chưa PR |
| `chat-1-1-ui` vòng 1: S04 khung chat, danh sách hội thoại, badge chưa đọc, `ChatApi` | `feature/chat-1-1-ui` | 🔄 chạy trên mock, chưa PR |
| `auth-ui` vòng 2: S09 Hồ sơ (xem, sửa, đổi mật khẩu, lỗi theo `error.field`) + `ProfileScreenTest` | `feature/auth-ui-2` | 🔄 chạy trên mock, chưa PR; **còn banner D9** |
| `e2ee-client` vòng 1: `CryptoUtil` (RSA-OAEP + AES-256-GCM) + 12 test | `feature/e2ee-client` | 🔄 code xong + `verify` xanh, chưa PR |

> Theo *Definition of Done*, chưa feature code nào được tick ✅ vì chưa merge, chưa chạy với server thật và chưa có `FlowTest` phía server.

**Minh**

| Việc | Chỗ | Ghi chú |
|---|---|---|
| Phase 1: `script/schema.sql` 15 bảng, `seed.sql`, `queries.sql` Q01–Q09, `tests/` | `main` | ✅ |
| `protocol.md` đợt 1–3 + AdminApp, đã sửa theo góp ý của Trang | `main` (PR #10) | ✅ |

### 1.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| T1 | **Mở PR** cho `socket-client` → `auth-ui` → `friend-ui` → `chat-1-1-ui` → `auth-ui-2` (xếp chồng, mở theo thứ tự) và `e2ee-client` (tách riêng, tạo từ `main`) | ngay | ⚠️ 6 nhánh chưa có PR |
| T2 | Sửa `api/` + mock của UserApp theo `protocol.md` đã merge (`afterMessageId`, `peerIsFriend`/`peerOnline`, luật `null`/trường lạ, người dùng đã xóa, không tự gửi lại…), xem known issues trong `chat-1-1-ui.md` §7 | sớm | ⬜ làm được ngay, không cần chờ server |
| T3 | Gửi Minh định dạng byte của `CryptoUtil` (khóa công khai, khóa bọc, ciphertext) để server lưu đúng | sớm | ⬜ |
| T4 | Đồng bộ `error.field` vào Claude Doc (Minh nhờ; PR #12 mới sửa roadmap) | sớm | ⬜ chưa kiểm được |
| T5 | `TcpServerConnection` (bản thật: socket, thread đọc, map `reqId` → future) | 26/11 | ⚠️ chờ server của Minh |
| T6 | Banner D9 ở MainView (phần còn lại của `auth-ui` vòng 2) | 30/11 | 🔄 S09 xong, banner chưa |
| T7 | Build thử `user.jar` (shade) 1 lần | 30/11 | ⬜ |
| T8 | `chat-1-1-ui` vòng 2: S04b chọn tin để xóa, D03 xóa lịch sử, tìm trong hội thoại, S08 tìm trong tất cả, nhảy tới tin + tô sáng | 01/12 | ⬜ |
| T9 | S03 Quên mật khẩu (chỉ nhập email), khung trợ lý AI (`llm-ui`), D02 báo cáo spam (`spam-ui`) | 02/12 | ⬜ |
| T10 | `admin-user-mgmt` A1–A3: `Db`, `model/`, `AdminAuthDao` + S10, `UserDao` + S11/S11a/S11b/S11c, `LoginHistoryDao` + S12, `GroupDao` + S13 | 03/12 | ⬜ |
| T11 | `admin-spam` A4: `SpamDao` + S14, `KickClient` + audit + nút "Thử lại" | 04/12 | ⬜ |
| T12 | `admin-stats` A5–A9: `StatsDao` + S15, S16, S17, 2 biểu đồ | 04/12 | ⬜ |
| T13 | `group-ui`: D01, D04, S05, D06; `DeviceKeyStore` + `UPLOAD_PUBLIC_KEY` khi đăng nhập | 05/12 | ⬜ |
| T14 | `e2ee-client` vòng 2: luồng khóa nhóm, `GroupKeyCache`, mã hóa/giải mã ở S05; `closedNote`, nhãn "Đã đóng" ở S13; gắn SQL xóa mềm admin cuối vào `UserDao` | 06/12 | ⬜ |
| T15 | Chạy lại toàn bộ UI với server thật, sửa chỗ lệch | khi có server | ⬜ |
| T16 | Dựng khung báo cáo, chụp ảnh màn hình (`ScreenshotTool`) | 07/12 | ⬜ |
| T17 | Build `user.jar`, `admin.jar` (`UserLauncher`, `AdminLauncher`); viết **Hướng dẫn sử dụng** + kịch bản video | 09/12 | ⬜ |
| T18 | Review PR server của Minh trong 2 giờ | liên tục | 🔄 đã review xong PR #10 |

### 1.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| M1 | `socket-server`: parent POM thêm module `src/server`, `ServerApp`, `ChatServer`, `Dispatcher`, `ClientSession`, `config.example.properties`, `.gitignore`, `common/protocol` (Request/Response/Push, `ErrorCode`, `JsonCodec`), kết nối DB `SELECT 1` | 26/11 | ⚠️ `src/server` mới chỉ có `.gitkeep` |
| M2 | `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, `Passwords` (jBCrypt), `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `demo_data.sql` tối thiểu | 27/11 | ⚠️ |
| M3 | `friend-server`: 8 command bạn bè/chặn + 3 push | 28/11 | ⚠️ |
| M4 | `chat-1-1-server`: `GET_CONVERSATIONS`, `OPEN_CONVERSATION`, `SEND_MESSAGE`, `MESSAGE_NEW`, `MARK_READ`, `LOAD_HISTORY` | 29/11 | ⚠️ |
| M5 | `UPDATE_PROFILE`, `CHANGE_PASSWORD` (trả `error.field`) | 30/11 | ⚠️ hết hôm nay, chưa làm |
| M6 | `HIDE_MESSAGES`, `CLEAR_HISTORY`, `SEARCH_MESSAGES`, `LOAD_AROUND` | 01/12 | ⬜ |
| M7 | `RESET_PASSWORD` (chỉ email) + gửi mail, `LLM_REWRITE`/`LLM_SUGGEST`, `REPORT_SPAM` | 02/12 | ⬜ |
| M8 | `group-server` (7 command + push), `ADMIN_KICK`, `ADMIN_ONLINE_USERS` | 03/12 | ⬜ |
| M9 | `e2ee-server` (4 command + `SEND_MESSAGE` GROUP); đưa Trang SQL khóa từ báo cáo (D38) | 04/12 | ⬜ |
| M10 | Xoay khóa + `GROUP_KEY_ROTATED`, D33 (chuyển quyền / đóng nhóm); đưa Trang SQL xóa mềm admin cuối | 05/12 | ⬜ |
| M11 | `demo_data.sql` đầy đủ + `create_db.sql` | 06/12 | ⬜ |
| M12 | Báo cáo phần **Thiết kế CSDL** | 07/12 | ⬜ |
| M13 | Build `server.jar`, chạy thử máy sạch; báo cáo phần **Thiết kế hệ thống** | 09/12 | ⬜ |
| M14 | Mỗi command server: `<Miền>FlowTest` + đánh dấu ✅ trong `protocol.md` | liên tục | ⬜ |
| M15 | Review các PR UI của Trang (khi Trang mở T1) | ngay khi có PR | ⬜ |

### 1.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| C1 | Chốt `protocol.md` đợt 1 / đợt 2 / đợt 3 | 26/11 · 30/11 · 03/12 | ✅ đã merge (PR #10); muốn đổi command thì sửa trong cùng PR |
| C2 | Chốt Q1 (JdbcTemplate), Q2 (DAO admin sang Trang), Q3 (số giờ/ngày) | 26/11 | ⚠️ chưa thấy ghi chốt trong repo (Q2 có vẻ đã theo, vì protocol ghi AdminApp dùng JDBC) |
| C3 | Chốt Q4 (nhà cung cấp LLM + API key) | 29/11 | ⚠️ |
| C4 | Chốt Q5 (Gmail + App Password, Minh), Q6 (lưu lý do spam) | 30/11 | ⚠️ hết hôm nay |
| C5 | Q7 (admin reset mật khẩu bật `must_change_password`) | 02/12 | ✅ "Có" |
| C6 | Q8 (phạm vi E2EE tối thiểu), Q9 (file nào trong `script/`) | 03/12 · 09/12 | ⬜ |
| C7 | Checkpoint 1: K1–K3 với 2 UserApp | 30/11 tối | ⚠️ không chạy được vì chưa có server → quyết định **cắt giảm** theo bảng Cắt giảm |
| C8 | Checkpoint 2 (K1–K6, K8), Checkpoint 3 (K7) | 05/12 · 06/12 | ⬜ |
| C9 | Bug bash K1–K8, UC01–UC31 | 08/12 | ⬜ |
| C10 | Quay video YouTube, `BaoCao_V2.pdf`, **`BaoCaoTuDanhGia.pdf` (thiếu = 0đ)**, bảng công việc + đóng góp, ảnh commit V2 (ảnh V1 còn nằm ở nhánh `docs/git-commit-history`, chưa merge) | 10/12 | ⬜ |
| C11 | Đóng zip, mỗi người kiểm checklist 1 lần; bỏ mật khẩu/API key khỏi `config.properties` | 11/12 | ⬜ |

---

## 2. SEMINAR — Canteen Order (Java Servlet)

### 2.1. Đã xong

| Người | Việc | Chỗ | Ghi chú |
|---|---|---|---|
| Trang | Script SQL `01_schema.sql` + `02_seed.sql`, `db.properties.example`, chạy được trên Supabase | `main` (PR #1) | ✅ |
| Trang | Sửa schema + seed cho khớp API contract | `main` (PR #3) | ✅ |
| Trang | `tools/DbCheck.java` kiểm tra kết nối DB | thư mục `Seminar/tools` | ✅ (không nằm trong repo) |
| Trang | Review PR #2 của Minh | PR #2 | ✅ |
| Minh | Skeleton Maven WAR (JDK 17, `jakarta.servlet-api` 6.0) + `HelloServlet` + README cách chạy | `main` (PR #2) | ✅ |
| Minh | API contract 13 thao tác (`docs/api-contract.md`, `docs/openapi.yaml`) — Mốc 1 | `main` (PR #2) | ✅ |
| Minh | Wireframe tương tác 6 màn hình (`wireframe/`) | `main` (PR #2) | ✅ |
| Minh | Thêm PostgreSQL JDBC + HikariCP vào `pom.xml` | `main` (PR #4) | ✅ |
| Trang | Thêm Gson + jBCrypt vào `pom.xml`, build WAR thử thành công | `trang/add-gson-jbcrypt` | 🔄 đã push, chưa PR |
| Minh | File báo cáo Word: trang bìa + khung mục lục | Drive | 🔄 chưa có nội dung |

### 2.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| ST1 | `JsonUtil`: trả JSON kèm status 200/201/400/401/403/404 | 02/12 | ⬜ làm được ngay trên nhánh có Gson |
| ST2 | `Dish` (model) + `DishDao`: danh sách có lọc danh mục, tìm theo tên; chi tiết theo id | 02/12 | ⬜ làm được ngay (đã có JDBC + HikariCP) |
| ST3 | `DishServlet`: `GET /api/dishes?category=&q=`, `GET /api/dishes/{id}` | 02/12 | ⬜ |
| ST4 | FE: trang menu + trang chi tiết món (dựa wireframe, mock trước, có API thì nối) | 02/12 | ⬜ |
| ST5 | Order API: `POST /api/orders` (transaction, trừ `stock`, hết món thì rollback), `GET /api/orders/my`, `PUT /api/orders/{id}/cancel` (chỉ `PENDING`, người khác → 403) | 05/12 | ⬜ |
| ST6 | FE: trang giỏ hàng (gọi Cart API của Minh) + trang "Đơn của tôi" có nút hủy | 05/12 | ⬜ |
| ST7 | Báo cáo **Chương 5 – Request và Response** (bản nháp) | 05/12 | ⬜ |
| ST8 | Review PR của Minh (filter, listener, Auth, Cart) | liên tục | ⬜ |
| ST9 | Báo cáo **chương ứng dụng Canteen Order** (kế hoạch: Ch.11, file Word: Ch.12), gửi Minh ghép | 07/12 | ⬜ |
| ST10 | Postman collection cho tất cả API (có thể import từ `docs/openapi.yaml` rồi thêm ví dụ), lưu vào `docs/postman/` | 09/12 | ⬜ |
| ST11 | Slide phần mình: Request/Response, REST, kết luận | 09/12 | ⬜ |
| ST12 | Luyện nói Request/Response + REST (4 phút), kết luận (2 phút), điều khiển demo (6 phút) | 10/12 | ⬜ |

### 2.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SM1 | Cấu hình `context-param` (DB, tên quán), 1 servlet khai báo bằng `web.xml` để so sánh annotation | 02/12 | ⬜ |
| SM2 | 3 filter: `EncodingFilter`, `LoggingFilter`, `AuthFilter` (401) | 02/12 | ⬜ |
| SM3 | 2 listener: `ServletContextListener` (mở/đóng HikariCP), `HttpSessionListener` (đếm session) | 02/12 | ⬜ |
| SM4 | Auth API: register, login (session + cookie remember-me HttpOnly), logout (redirect), `me` | 02/12 | ⬜ |
| SM5 | FE: trang đăng nhập/đăng ký, layout chung + `api.js` | 02/12 | ⬜ |
| SM6 | Cart API trên session: `GET /api/cart`, `POST /api/cart/items`, `PUT`/`DELETE /api/cart/items/{dishId}` | 05/12 | ⬜ |
| SM7 | Log lifecycle `init`/`destroy`, `loadOnStartup`; forward sang trang lỗi | 05/12 | ⬜ |
| SM8 | Báo cáo Chương 1–4, 6–10 (bản nháp) | 05/12 | ⬜ |
| SM9 | Sửa mục lục file Word theo kế hoạch (bỏ "Các chủ đề nâng cao", đánh lại số chương) | sớm | ⬜ |
| SM10 | Ghép file báo cáo, định dạng, xuất PDF + DOCX | 09/12 | ⬜ |
| SM11 | Slide phần mình: mở đầu, Lifecycle, Session/Cookie, Filter/Listener | 09/12 | ⬜ |
| SM12 | Tạo GitHub Projects cho seminar (kế hoạch có ghi, hiện chưa có) | sớm | ⬜ |

### 2.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SC0 | Thêm dependency vào `pom.xml`: PostgreSQL JDBC, HikariCP, Gson, jBCrypt. Ai làm trước thì mở PR, người kia duyệt | ngay | 🔄 JDBC + HikariCP đã merge (PR #4); Gson + jBCrypt đã push ở `trang/add-gson-jbcrypt` → **Trang mở PR, Minh duyệt** |
| SC1 | Mốc 1: schema DB + bảng API + mẫu JSON | 28/11 | ✅ merge 30/11 |
| SC2 | Mốc 2: đăng nhập → xem menu chạy thật từ FE xuống DB, các filter chạy | 02/12 | ⬜ |
| SC3 | Mốc 3: đủ MVP, báo cáo lý thuyết xong bản nháp; từ đây chỉ sửa lỗi | 05/12 | ⬜ |
| SC4 | Test, sửa lỗi, tổng duyệt 2 lần theo kịch bản demo 7 bước | 06/12–09/12 | ⬜ |
| SC5 | Quay video demo dự phòng 3–5 phút | 09/12 | ⬜ |
| SC6 | Báo cáo: lời cảm ơn, tổng quan, chương kết luận, tài liệu tham khảo, phụ lục; điền họ tên + MSSV Trang ở trang bìa và bảng phân công | 09/12 | ⬜ |
| SC7 | Mốc 4 — checklist nộp: README hướng dẫn chạy · file SQL · Postman collection · báo cáo PDF + DOCX · slide PPTX + PDF · video · bảng phân công + mức độ hoàn thành | 09/12 | 🔄 1/7 (file SQL); README mới có phần Hello Servlet |
| SC8 | Chạy thử demo trên laptop mang lên lớp (cả 2 máy) | 09/12 | ⬜ |

---

## 3. Nên làm ngay (thứ tự gợi ý)

1. **Minh – Final:** dựng `socket-server` tối thiểu + `auth-server` (M1–M2). Đây là đường găng của cả Final.
2. **Cả hai – Final, tối nay:** Checkpoint 1 chắc chắn trễ → quyết định cắt giảm, đồng thời chốt Q4–Q6.
3. **Trang – Final:** mở PR cho 6 nhánh (T1), rồi sửa `api/` theo protocol đã merge (T2) và làm banner D9 (T6).
4. **Seminar:** Trang mở PR cho `trang/add-gson-jbcrypt`, Minh duyệt (SC0). Sau đó Trang làm `DishDao` → `JsonUtil` → `DishServlet`; Minh làm filter + listener + Auth, để kịp Mốc 2 ngày 02/12.
