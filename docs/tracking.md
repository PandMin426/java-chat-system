# Tracking công việc: Final + Seminar

*Cập nhật: Final T5 03/12/2026, 08:45 · Seminar CN 06/12/2026.* Đối chiếu với:
- **Final:** repo `java-chat-system` (`docs/project_roadmap.md` bản 3, mọi nhánh trên `origin`, PR #1–#16). *Lần cập nhật 06/12 chưa kiểm lại phần Final.*
- **Seminar:** repo `seminar-java` (`canteen-order`, PR #1–#8, mọi nhánh trên `origin`), file `Kế hoạch Seminar Servlet – Nhóm 5 (Java KTMP2).md`, file Word báo cáo (bản trong máy, vẫn là bản 26/11)

Ký hiệu: ✅ xong · 🔄 đang làm / xong một phần · ⬜ chưa làm · ⚠️ quá hạn

## Thay đổi so với lần trước

**Seminar: 30/11 21:30 → 06/12**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Minh | 01/12: mở 4 PR xếp chồng **#5–#8** (SM1–SM5: `web.xml`, listener, filter, Auth API, trang đăng nhập/đăng ký), cùng base `main`. **Tới 06/12 chưa sửa theo review, chưa merge.** Chưa có nhánh Cart (SM6) |
| Seminar | Trang | 03/12: review #5–#8 (cả 4 build xanh, góp ý ở từng PR). `trang/add-gson-jbcrypt` bỏ vì #7 đã có Gson + jBCrypt |
| Seminar | Trang | 03/12: ST1–ST4 (Dish API + trang menu/chi tiết món) trên `trang/dish-api`, test trên Tomcat + Supabase + 13 test Playwright |
| Seminar | Trang | 06/12: ST5 phần 1 (`GET /api/orders/my`, `PUT /api/orders/{id}/cancel`) trên `trang/order-api`, test đủ mã lỗi + hủy đồng thời. `POST /api/orders` chờ SM6 |
| Seminar | Trang | 06/12: ST6 phần 1, trang "Đơn của tôi" (`orders.html`) có hộp xác nhận hủy, trên `trang/order-api`. 32/32 test trên Chrome (desktop + mobile 390px) |
| Seminar | Trang | 06/12: ST7, bản nháp Chương 5 – Request và Response trên [Claude Doc](https://claude.ai/artifact/7bQQgsEyJkPBvWkjRpjsAh); link lưu ở `docs/bao-cao/chuong-5-request-response.txt` (nhánh `trang/report-ch5`) |

**Final: 30/11 21:30 → 03/12 08:45**

| Project | Ai | Việc |
|---|---|---|
| Final | Minh | **PR #14** `socket-server` (M1): module `src/server` (Spring Boot headless + `JdbcTemplate`), `ChatServer`, `ClientSession`, `Dispatcher`, `common/protocol` (`Request`/`Response`/`Push`/`ErrorCode`/`ErrorInfo`/`JsonCodec` Jackson), `config.example.properties`, kiểm DB `SELECT 1`. Mở 02/12, **chưa review/merge** |
| Final | Minh | **PR #15** `auth-server` (M2): `REGISTER`/`LOGIN`/`LOGOUT`, `Passwords` (jBCrypt, ≤72 byte), `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `AuthFlowTest` (6 ca), `demo_data.sql` (1 admin + 3 user). Xếp chồng trên #14, **chưa merge** |
| Final | Minh | **PR #16** `friend-server` (M3): 9 lệnh bạn bè/chặn + 3 push (`FRIEND_STATUS`, `FRIEND_REQUEST_NEW`, `FRIEND_LIST_CHANGED`), `PushService`, `FriendFlowTest` (9 ca). Xếp chồng trên #15, **chưa merge**. Sửa `protocol.md`: thêm luật 72 byte, luật bạn bị khóa/xóa, tick ✅ 12 lệnh |
| Final | Trang | Không có commit mới trên `origin`. Banner D9 (T6) đã commit **local** ở `feature/auth-ui-2` (`6c9959d`, 30/11 20:29), **chưa push** |
| Final | — | Build thử nhánh `feature/friend-server` (gồm cả 3 PR): `mvnw verify` xanh. `AuthFlowTest`/`FriendFlowTest` bị bỏ qua (0 test chạy) nếu không truyền `-Dchat.config` trỏ tới DB thật |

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
| **Final** (xong 10/12, nộp 12/12) | FE vẫn **chỉ chạy trên mock**, **6 nhánh code chưa có PR**, `main` chưa có code UserApp Phase 2. `api/` + mock lệch nhiều so với server thật (xem T2). Đang nợ review 3 PR server | M1–M3 (socket, auth, friend) **code xong + có FlowTest**, nằm ở PR #14–#16 chờ Trang review/merge. M4–M8 (chat 1-1, hồ sơ, lịch sử, reset/LLM/spam, nhóm/admin) **chưa bắt đầu**, trễ 1–4 ngày |
| **Seminar** (thuyết trình 10/12) | Dish API + menu (ST1–ST4), Order API `my`/`cancel` (ST5 phần 1) và trang "Đơn của tôi" (ST6 phần 1) xong trên nhánh, chờ #5–#8 merge mới mở PR. Chương 5 (ST7) xong bản nháp trên Claude Doc. **Quá hạn 05/12:** đặt đơn + trang giỏ (chờ SM6) | SM1–SM5 ở PR #5–#8, **chưa sửa theo review 03/12** nên chưa merge được. Cart API (SM6), lifecycle + trang lỗi (SM7), báo cáo chưa bắt đầu |

Rủi ro lớn nhất bây giờ là **ghép nối Final**: server đã có auth + friend nhưng chưa merge, client chưa có `TcpServerConnection` và `FriendApi` chưa khớp protocol, nên K1–K2 vẫn chưa chạy được với 2 UserApp. Sau đó là **chat 1-1 server (M4)**, vì K3 và hầu hết màn hình còn lại phụ thuộc vào nó.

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
| M1 `socket-server`: module server, TCP + JSON theo dòng, `Dispatcher`, `common/protocol`, config mẫu, kiểm DB | PR #14 | 🔄 code + test xong, chờ review/merge |
| M2 `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, BCrypt, `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `AuthFlowTest`, `demo_data.sql` | PR #15 (trên #14) | 🔄 code + FlowTest xong, chờ review/merge |
| M3 `friend-server`: 9 lệnh + 3 push, `FriendFlowTest` | PR #16 (trên #15) | 🔄 code + FlowTest xong, chờ review/merge |

### 1.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| T1 | **Mở PR** cho `socket-client` → `auth-ui` → `friend-ui` → `chat-1-1-ui` → `auth-ui-2` (xếp chồng, mở theo thứ tự) và `e2ee-client` (tách riêng, tạo từ `main`) | ngay | ⚠️ 6 nhánh chưa có PR |
| T2 | Sửa `api/` + mock của UserApp theo `protocol.md` đã merge (`afterMessageId`, `peerIsFriend`/`peerOnline`, luật `null`/trường lạ, người dùng đã xóa, không tự gửi lại…), xem known issues trong `chat-1-1-ui.md` §7. Thay record tạm bằng `AuthDto`/`FriendDto` trong `common` (PR #15–#16); `FriendApi` lệch nhiều nhất: danh sách phải đọc dạng trang, `FRIEND_REQUEST_CANCEL` không tồn tại, `RESPOND` dùng `requestId` + `action`, `GET_FRIEND_REQUESTS` bắt buộc `direction` | sớm | ⬜ làm được ngay |
| T3 | Gửi Minh định dạng byte của `CryptoUtil` (khóa công khai, khóa bọc, ciphertext) để server lưu đúng | sớm | ⬜ |
| T4 | Đồng bộ `error.field` vào Claude Doc (Minh nhờ; PR #12 mới sửa roadmap) | sớm | ⬜ chưa kiểm được |
| T5 | `TcpServerConnection` (bản thật: socket, thread đọc, map `reqId` → future) | 26/11 | ⚠️ hết bị chặn: server đã có ở PR #14–#16, dùng lại `JsonCodec`/`Request`/`Response`/`Push` trong `common` |
| T6 | Banner D9 ở MainView (phần còn lại của `auth-ui` vòng 2) | 30/11 | 🔄 đã commit local `6c9959d`, **chưa push** |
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
| T18 | Review PR server của Minh trong 2 giờ | liên tục | ⚠️ PR #14, #15, #16 mở từ 02/12, chưa review |

### 1.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| M1 | `socket-server`: parent POM thêm module `src/server`, `ServerApp`, `ChatServer`, `Dispatcher`, `ClientSession`, `config.example.properties`, `.gitignore`, `common/protocol` (Request/Response/Push, `ErrorCode`, `JsonCodec`), kết nối DB `SELECT 1` | 26/11 | 🔄 PR #14 mở 02/12, chờ merge (trễ 6 ngày) |
| M2 | `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, `Passwords` (jBCrypt), `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `demo_data.sql` tối thiểu | 27/11 | 🔄 PR #15 mở 02/12, chờ merge |
| M3 | `friend-server`: 9 command bạn bè/chặn + 3 push | 28/11 | 🔄 PR #16 mở 02/12, chờ merge |
| M4 | `chat-1-1-server`: `GET_CONVERSATIONS`, `OPEN_CONVERSATION`, `SEND_MESSAGE`, `MESSAGE_NEW`, `MARK_READ`, `LOAD_HISTORY` | 29/11 | ⚠️ chưa có nhánh |
| M5 | `UPDATE_PROFILE`, `CHANGE_PASSWORD` (trả `error.field`) | 30/11 | ⚠️ chưa làm |
| M6 | `HIDE_MESSAGES`, `CLEAR_HISTORY`, `SEARCH_MESSAGES`, `LOAD_AROUND` | 01/12 | ⚠️ chưa làm |
| M7 | `RESET_PASSWORD` (chỉ email) + gửi mail, `LLM_REWRITE`/`LLM_SUGGEST`, `REPORT_SPAM` | 02/12 | ⚠️ chưa làm |
| M8 | `group-server` (7 command + push), `ADMIN_KICK`, `ADMIN_ONLINE_USERS` | 03/12 | ⚠️ hạn hôm nay, chưa làm |
| M9 | `e2ee-server` (4 command + `SEND_MESSAGE` GROUP); đưa Trang SQL khóa từ báo cáo (D38) | 04/12 | ⬜ |
| M10 | Xoay khóa + `GROUP_KEY_ROTATED`, D33 (chuyển quyền / đóng nhóm); đưa Trang SQL xóa mềm admin cuối | 05/12 | ⬜ |
| M11 | `demo_data.sql` đầy đủ + `create_db.sql` | 06/12 | ⬜ |
| M12 | Báo cáo phần **Thiết kế CSDL** | 07/12 | ⬜ |
| M13 | Build `server.jar`, chạy thử máy sạch; báo cáo phần **Thiết kế hệ thống** | 09/12 | ⬜ |
| M14 | Mỗi command server: `<Miền>FlowTest` + đánh dấu ✅ trong `protocol.md` | liên tục | 🔄 `AuthFlowTest` + `FriendFlowTest`, ✅ 12/41 lệnh (trong PR #15–#16) |
| M15 | Review các PR UI của Trang (khi Trang mở T1) | ngay khi có PR | ⬜ |

### 1.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| C1 | Chốt `protocol.md` đợt 1 / đợt 2 / đợt 3 | 26/11 · 30/11 · 03/12 | ✅ đã merge (PR #10); muốn đổi command thì sửa trong cùng PR |
| C2 | Chốt Q1 (JdbcTemplate), Q2 (DAO admin sang Trang), Q3 (số giờ/ngày) | 26/11 | ⚠️ chưa thấy ghi chốt trong repo. Thực tế Q1 = Spring `JdbcTemplate` (server PR #14 đã dùng), Q2 đã theo (AdminApp dùng JDBC). Nên ghi chốt vào roadmap |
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

*Phần này cập nhật CN 06/12/2026, theo repo `seminar-java` (PR #1–#8, mọi nhánh trên `origin`).*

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
| Trang | Thêm Gson + jBCrypt vào `pom.xml` | `trang/add-gson-jbcrypt` | ➖ thừa: PR #7 của Minh thêm đúng 2 dependency này. Xóa nhánh sau khi #7 merge |
| Minh | File báo cáo Word: trang bìa + khung mục lục | Drive | 🔄 chưa có nội dung (chưa kiểm lại bản Drive) |
| Minh | SM1 + SM3: `web.xml` (`context-param` `canteenName`, `dbConfigPath`), `CanteenInfoServlet` khai báo bằng `web.xml`; `DatabaseContextListener` (HikariCP), `SessionCounterListener` | PR #5 | 🔄 build xanh, đã review 03/12, **chờ Minh sửa** |
| Minh | SM2: `EncodingFilter`, `LoggingFilter`, `AuthFilter` (401 `AUTH_REQUIRED`) | PR #6 (trên #5) | 🔄 như trên |
| Minh | SM4: Auth API 4 route đúng contract, remember-me băm SHA-256, kiểm `Origin`; `UserDao`, `AuthJson`, `AuthSessions`; thêm Gson + jBCrypt (xong SC0) | PR #7 (trên #6) | 🔄 như trên |
| Minh | SM5: `auth.html`, `css/layout.css`, `css/auth.css`, `js/api.js`, `js/auth.js` | PR #8 (trên #7) | 🔄 như trên |
| Trang | ST1–ST3: `Dish`, `DishSummary`, `DishDao`, `DishServlet` (`GET /api/dishes`, `GET /api/dishes/{id}`, 400/404/405 đúng contract); dùng lại `AuthJson` + thêm `serializeNulls()` | `trang/dish-api` (trên #8) | 🔄 test trên Tomcat 10.1.62 + Supabase, chờ #5–#8 merge rồi mở PR |
| Trang | ST4: `index.html` (thực đơn, lọc/tìm giữ trên URL) + `dish.html?id=`, `menu.css`, `menu.js`, `dish.js`, `shop.js`; `dishApi`, `cartApi.addItem` trong `api.js`. 13/13 test Playwright qua | `trang/dish-api` | 🔄 như trên; nút thêm món chờ Cart API (SM6) |
| Trang | ST5 phần 1 (06/12): `Order`, `OrderDao`, `OrderServlet`: `GET /api/orders/my` (mới nhất trước, tên + giá lấy từ dòng đơn), `PUT /api/orders/{id}/cancel` (UPDATE kèm điều kiện chủ đơn + `PENDING`, rồi trả 404/403/409 theo đúng thứ tự contract). Test trên Tomcat + Supabase: 401, 400, 403, 404, 405 + `Allow`, 409, 403 `ORIGIN_NOT_ALLOWED`, hủy thành công, 4 request hủy cùng lúc chỉ 1 cái `200` | `trang/order-api` (trên `trang/dish-api`, commit `705592b`) | 🔄 đã push, chờ #5–#8 merge rồi mở PR |
| Trang | ST7 (06/12): bản nháp **Chương 5 – Request và Response**: 5.1 đường đi của request (filter → `service()` → `doXxx`), 5.2 `HttpServletRequest` (path info, query, header, cookie, body JSON + UTF-8), 5.3 `HttpServletResponse` (status, header, commit/buffer, ghi JSON), 5.4 REST (method an toàn/idempotent, bảng mã trạng thái, dạng `data`/`error`), 5.5 code thật từ `DishServlet`, `OrderServlet`, `AuthServlet` (logout 303), 5.6 kiểm thử bằng curl + tóm tắt | [Claude Doc](https://claude.ai/artifact/7bQQgsEyJkPBvWkjRpjsAh); link trong `docs/bao-cao/chuong-5-request-response.txt` (`trang/report-ch5`) | 🔄 chờ Minh ghép vào file Word |
| Trang | ST6 phần 1 (06/12): `orders.html`, `orders.css`, `orders.js`; `ordersApi` trong `api.js`; `signInThenReturn` trong `shop.js` (khách hoặc session hết hạn → đăng nhập → mở lại đúng trang, không tự gửi lại lệnh hủy); header menu + chi tiết món có link "Đơn của tôi". Hủy qua hộp xác nhận (Giữ đơn / Xác nhận hủy, Esc = giữ); đơn đã bị hủy ở tab khác → báo 409 rồi tải lại. Test trên Chrome: 32/32 qua (gồm luồng thêm món cũ vẫn quay về đúng trang, mobile 390px không cuộn ngang) | `trang/order-api` (commit `e8f6fff`) | 🔄 như trên |

### 2.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| ST5 | Order API phần 2: `POST /api/orders` (transaction, trừ `stock`, hết món thì `409 DISH_UNAVAILABLE` + rollback, `400 CART_EMPTY`, chỉ xóa giỏ sau commit) | 05/12 | ⚠️ **chờ Minh chốt tên attribute + cấu trúc giỏ trong session (SM6)**. Phần 1 (`my`, `cancel`) xong 06/12 |
| ST6 | FE phần 2: trang giỏ hàng (gọi Cart API của Minh), nút Đặt đơn, link "Giỏ hàng" + số món trên header | 05/12 | ⚠️ phần 1 ("Đơn của tôi") xong 06/12; trang giỏ làm theo contract trước, có SM6 thì nối |
| ST8 | Review PR của Minh (filter, listener, Auth, Cart) | liên tục | 🔄 đã review #5–#8 ngày 03/12. **06/12 kiểm lại: Minh chưa có commit mới, chưa đổi base, chưa sửa mô tả, chưa trả lời** → chưa PR nào merge được |
| ST9 | Báo cáo **chương ứng dụng Canteen Order** (kế hoạch: Ch.11, file Word: Ch.12), gửi Minh ghép | 07/12 | ⬜ |
| ST10 | Postman collection cho tất cả API, lưu vào `docs/postman/` | 09/12 | ⬜ |
| ST11 | Slide phần mình: Request/Response, REST, kết luận | 09/12 | ⬜ |
| ST12 | Luyện nói Request/Response + REST (4 phút), kết luận (2 phút), điều khiển demo (6 phút) | 10/12 | ⬜ |
| — | Khi #5–#8 merge: rebase + mở PR `trang/dish-api`, `trang/order-api`; xóa `trang/add-gson-jbcrypt` | — | ⬜ |

### 2.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SM1–SM5 | Xem 2.1 (PR #5–#8) | 02/12 | ⚠️ code xong nhưng **chưa sửa theo review 03/12**. Bắt buộc sửa: `canteenName` null (#5), đổi tên `AuthJson` → `JsonUtil` + `serializeNulls()`, bỏ `.vscode/settings.json` (#7). Nên sửa: logout khi hết session, register thu hồi token (#7), README `db.properties` (#5). Merge theo thứ tự #5 → #6 → #7 → #8 |
| SM6 | Cart API trên session: `GET /api/cart`, `POST /api/cart/items`, `PUT`/`DELETE /api/cart/items/{dishId}` | 05/12 | ⚠️ chưa có nhánh. Cần báo Trang tên attribute + cấu trúc giỏ (ST5 phần 2 phụ thuộc) |
| SM7 | Log lifecycle `init`/`destroy`, `loadOnStartup`; forward sang trang lỗi | 05/12 | ⚠️ chưa có |
| SM8 | Báo cáo Chương 1–4, 6–10 (bản nháp) | 05/12 | ⚠️ chưa kiểm được |
| SM9 | Sửa mục lục file Word theo kế hoạch (bỏ "Các chủ đề nâng cao", đánh lại số chương) | sớm | ⬜ chưa kiểm được |
| SM10 | Ghép file báo cáo, định dạng, xuất PDF + DOCX | 09/12 | ⬜ |
| SM11 | Slide phần mình: mở đầu, Lifecycle, Session/Cookie, Filter/Listener | 09/12 | ⬜ |
| SM12 | Tạo GitHub Projects cho seminar | sớm | ⬜ |

### 2.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SC0 | Thêm dependency vào `pom.xml`: PostgreSQL JDBC, HikariCP, Gson, jBCrypt | ngay | 🔄 JDBC + HikariCP đã merge (PR #4); Gson + jBCrypt xong khi #7 merge |
| SC1 | Mốc 1: schema DB + bảng API + mẫu JSON | 28/11 | ✅ merge 30/11 |
| SC2 | Mốc 2: đăng nhập → xem menu chạy thật từ FE xuống DB, các filter chạy | 02/12 | ⚠️ chạy được trên nhánh `trang/dish-api` (gồm #5–#8), **chưa vào `main`** |
| SC3 | Mốc 3: đủ MVP, báo cáo lý thuyết xong bản nháp | 05/12 | ⚠️ còn thiếu Cart (SM6), đặt đơn (ST5 phần 2), trang giỏ (ST6 phần 2), báo cáo |
| SC4 | Test, sửa lỗi, tổng duyệt 2 lần theo kịch bản demo 7 bước | 06/12–09/12 | ⬜ |
| SC5 | Quay video demo dự phòng 3–5 phút | 09/12 | ⬜ |
| SC6 | Báo cáo: lời cảm ơn, tổng quan, chương kết luận, tài liệu tham khảo, phụ lục; điền họ tên + MSSV Trang ở trang bìa và bảng phân công | 09/12 | ⬜ |
| SC7 | Mốc 4 — checklist nộp: README hướng dẫn chạy · file SQL · Postman collection · báo cáo PDF + DOCX · slide PPTX + PDF · video · bảng phân công + mức độ hoàn thành | 09/12 | 🔄 1/7 (file SQL) |
| SC8 | Chạy thử demo trên laptop mang lên lớp (cả 2 máy) | 09/12 | ⬜ |

---

## 3. Nên làm ngay (thứ tự gợi ý)

1. **Trang – Final:** review + merge PR #14 → #15 → #16 (T18). Sau đó push `feature/auth-ui-2`, rebase các nhánh FE lên `main` mới (xung đột nhỏ ở `src/common/pom.xml`, `docs/ai/work-log.md`) và mở PR (T1).
2. **Trang – Final:** `TcpServerConnection` (T5) + sửa `AuthApi`/`FriendApi` theo DTO thật (T2) → chạy K1–K2 với 2 UserApp.
3. **Minh – Final:** `chat-1-1-server` (M4) rồi M5. Đây là đường găng mới của Final.
4. **Cả hai – Final:** Checkpoint 1 đã trễ → quyết định cắt giảm, chốt Q4–Q6 và ghi chốt Q1–Q3 vào roadmap.
5. **Seminar (06/12):** Minh sửa #5–#8 theo review rồi merge theo thứ tự #5 → #8, làm Cart API (SM6) và báo cấu trúc giỏ trong session. Trang: chương ứng dụng (ST9, hạn 07/12) → `POST /api/orders` + trang giỏ khi có SM6.
