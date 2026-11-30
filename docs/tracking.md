# Tracking công việc: Final + Seminar

*Cập nhật: T2 30/11/2026.* Đối chiếu với:
- **Final:** repo `java-chat-system` (`docs/project_roadmap.md` bản 3, mọi nhánh trên `origin`, PR #1–#10)
- **Seminar:** repo `seminar-java` (`canteen-order`), file `Kế hoạch Seminar Servlet – Nhóm 5 (Java KTMP2).md`, file Word báo cáo

Ký hiệu: ✅ xong · 🔄 đang làm / xong một phần · ⬜ chưa làm · ⚠️ quá hạn

## Tóm tắt

| | Trang | Minh |
|---|---|---|
| **Final** (xong 10/12, nộp 12/12) | Đi đúng tiến độ FE tới 29/11, nhưng **mới chạy trên mock** và **chưa mở PR nào**, nên chưa có gì vào `main` | **Chưa có dòng code server nào.** Chỉ có bản nháp `protocol.md` (PR #10, chưa merge). Toàn bộ việc 26/11–30/11 đều trễ |
| **Seminar** (thuyết trình 10/12) | Xong CSDL (PR #1 đã merge), PR #3 chờ review. Chưa bắt đầu code Java | Đã làm skeleton + API contract + wireframe nhưng **PR #2 chưa merge và đang conflict** với `main` |

Rủi ro lớn nhất: ở cả hai project, phần của Trang đang bị chặn vì phần nền của Minh chưa vào `main` (server Final, skeleton Maven Seminar). Hai project lại cùng mốc 10/12.

---

## 1. FINAL — Java Chat System

### 1.1. Đã xong

**Trang**

| Việc | Nhánh | Ghi chú |
|---|---|---|
| Phase 0–1: setup Maven multi-module, UI V1 (User S01–S09 + D01–D06, Admin S10–S17), đồng bộ CSDL ↔ UI, nộp V1 22/11 | `main` | ✅ |
| Dựng cây thư mục Phase 2 | `main` (PR #9) | ✅ |
| `socket-client`: `AppConfig`, `ServerConnection`, `MockServerConnection`, `AppSession` + test | `feature/socket-client` | 🔄 chạy trên mock; **còn thiếu `TcpServerConnection`** |
| `auth-ui` vòng 1: S01 đăng nhập, S02 đăng ký, đăng xuất, `AuthApi` | `feature/auth-ui` | 🔄 chạy trên mock |
| `friend-ui`: S06 bạn bè, S07 tìm người, D05 xác nhận chặn, `FriendApi` | `feature/friend-ui` | 🔄 chạy trên mock |
| `chat-1-1-ui` vòng 1: S04 khung chat, danh sách hội thoại, badge chưa đọc, `ChatApi` | `feature/chat-1-1-ui` | 🔄 chạy trên mock |
| `use-case-sync`: căn use case theo Claude Doc D1–D43, góp ý PR #10, chốt Q7 | `docs/use-case-sync` | 🔄 đã push, chưa PR |

> Theo *Definition of Done*, chưa feature nào được tick ✅ vì chưa merge, chưa chạy với server thật và chưa có `FlowTest` phía server.

**Minh**

| Việc | Nhánh | Ghi chú |
|---|---|---|
| Phase 1: `script/schema.sql` 15 bảng, `seed.sql`, `queries.sql` Q01–Q09, `tests/` | `main` | ✅ |
| `protocol.md` bản nháp, đủ đợt 1–2 và một phần đợt 3 + AdminApp | `feature/create-protocol` (PR #10) | 🔄 PR mở, chưa merge, còn góp ý chưa trả lời |

### 1.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| T1 | **Mở PR** cho `socket-client` → `auth-ui` → `friend-ui` → `chat-1-1-ui` (các nhánh xếp chồng, mở theo thứ tự) và `docs/use-case-sync` | ngay | ⚠️ chưa có PR nào |
| T2 | Commit 2 file đang sửa trên `feature/auth-ui-2` (`docs/ai/work-log.md`, `docs/frontend/ai/auth-ui/plan.md`) | ngay | ⬜ |
| T3 | `TcpServerConnection` (bản thật: socket, thread đọc, map `reqId` → future) | 26/11 | ⚠️ chờ server của Minh |
| T4 | `auth-ui` vòng 2: S09 Hồ sơ (xem, sửa, đổi mật khẩu) + banner D9 ở MainView | 30/11 | 🔄 plan đã chốt giả định 7, 9, 11, 13; **chưa code** |
| T5 | Build thử `user.jar` (shade) 1 lần | 30/11 | ⬜ |
| T6 | `chat-1-1-ui` vòng 2: S04b chọn tin để xóa, D03 xóa lịch sử, tìm trong hội thoại, S08 tìm trong tất cả, nhảy tới tin + tô sáng | 01/12 | ⬜ |
| T7 | S03 Quên mật khẩu, khung trợ lý AI (`llm-ui`), D02 báo cáo spam (`spam-ui`) | 02/12 | ⬜ |
| T8 | `CryptoUtil` (RSA-OAEP + AES-GCM) + unit test | 02/12 | ⬜ |
| T9 | `admin-user-mgmt` A1–A3: `Db`, `model/`, `AdminAuthDao` + S10, `UserDao` + S11/S11a/S11b/S11c, `LoginHistoryDao` + S12, `GroupDao` + S13 | 03/12 | ⬜ |
| T10 | `admin-spam` A4: `SpamDao` + S14, `KickClient` + audit + nút "Thử lại" | 04/12 | ⬜ |
| T11 | `admin-stats` A5–A9: `StatsDao` + S15, S16, S17, 2 biểu đồ | 04/12 | ⬜ |
| T12 | `group-ui`: D01, D04, S05, D06; `DeviceKeyStore` + `UPLOAD_PUBLIC_KEY` khi đăng nhập | 05/12 | ⬜ |
| T13 | `e2ee-client`: luồng khóa nhóm, `GroupKeyCache`, mã hóa/giải mã ở S05; `closedNote`, nhãn "Đã đóng" ở S13; gắn SQL xóa mềm admin cuối vào `UserDao` | 06/12 | ⬜ |
| T14 | Sửa các known issue khi có protocol chính thức (null field, `afterMessageId`, dạng response, push payload… xem `chat-1-1-ui.md` §7) và chạy lại toàn bộ UI với server thật | khi có server | ⬜ |
| T15 | Dựng khung báo cáo, chụp ảnh màn hình (`ScreenshotTool`) | 07/12 | ⬜ |
| T16 | Build `user.jar`, `admin.jar` (`UserLauncher`, `AdminLauncher`); viết **Hướng dẫn sử dụng** + kịch bản video | 09/12 | ⬜ |
| T17 | Review PR của Minh (PR #10 và các PR server sau này) trong 2 giờ | liên tục | 🔄 đã góp ý PR #10 |

### 1.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| M1 | Trả lời góp ý PR #10 (điểm 1, 6, 7: đường admin, dạng response, `RESET_PASSWORD`; comment mới về lỗi `CHANGE_PASSWORD` dùng `error.field`) rồi **merge PR #10** | ngay | ⚠️ |
| M2 | `socket-server`: parent POM thêm module `src/server`, `ServerApp`, `ChatServer`, `Dispatcher`, `ClientSession`, `config.example.properties`, `.gitignore`, `common/protocol` (Request/Response/Push, `ErrorCode`, `JsonCodec`), kết nối DB `SELECT 1` | 26/11 | ⚠️ `src/server` mới chỉ có `.gitkeep` |
| M3 | `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, `Passwords` (jBCrypt), `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `demo_data.sql` tối thiểu | 27/11 | ⚠️ |
| M4 | `friend-server`: 8 command bạn bè/chặn + 3 push | 28/11 | ⚠️ |
| M5 | `chat-1-1-server`: `GET_CONVERSATIONS`, `OPEN_CONVERSATION`, `SEND_MESSAGE`, `MESSAGE_NEW`, `MARK_READ`, `LOAD_HISTORY` | 29/11 | ⚠️ |
| M6 | `UPDATE_PROFILE`, `CHANGE_PASSWORD` | 30/11 | ⬜ |
| M7 | `HIDE_MESSAGES`, `CLEAR_HISTORY`, `SEARCH_MESSAGES`, `LOAD_AROUND` | 01/12 | ⬜ |
| M8 | `RESET_PASSWORD` + gửi mail, `LLM_REWRITE`/`LLM_SUGGEST`, `REPORT_SPAM` | 02/12 | ⬜ |
| M9 | `group-server` (7 command + push), `ADMIN_KICK` | 03/12 | ⬜ |
| M10 | `e2ee-server` (4 command + `SEND_MESSAGE` GROUP); đưa Trang SQL khóa từ báo cáo (D38) | 04/12 | ⬜ |
| M11 | Xoay khóa + `GROUP_KEY_ROTATED`, D33 (chuyển quyền / đóng nhóm); đưa Trang SQL xóa mềm admin cuối | 05/12 | ⬜ |
| M12 | `demo_data.sql` đầy đủ + `create_db.sql` | 06/12 | ⬜ |
| M13 | Báo cáo phần **Thiết kế CSDL** | 07/12 | ⬜ |
| M14 | Build `server.jar`, chạy thử máy sạch; báo cáo phần **Thiết kế hệ thống** | 09/12 | ⬜ |
| M15 | Mỗi command server: `<Miền>FlowTest` + đánh dấu ✅ trong `protocol.md` | liên tục | ⬜ |

### 1.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| C1 | Chốt `protocol.md` đợt 1 / đợt 2 / đợt 3 | 26/11 · 30/11 · 03/12 | ⚠️ đợt 1 chưa merge |
| C2 | Chốt Q1 (JdbcTemplate), Q2 (DAO admin sang Trang), Q3 (số giờ/ngày) | 26/11 | ⚠️ chưa thấy ghi chốt trong repo |
| C3 | Chốt Q4 (nhà cung cấp LLM + API key) | 29/11 | ⚠️ |
| C4 | Chốt Q5 (Gmail + App Password, Minh), Q6 (lưu lý do spam) | 30/11 | ⬜ |
| C5 | Q7 (admin reset mật khẩu bật `must_change_password`) | 02/12 | ✅ đã chốt "Có" (nhánh `docs/use-case-sync`) |
| C6 | Q8 (phạm vi E2EE tối thiểu), Q9 (file nào trong `script/`) | 03/12 · 09/12 | ⬜ |
| C7 | Checkpoint 1: K1–K3 với 2 UserApp | 30/11 tối | ⚠️ không chạy được vì chưa có server → cân nhắc **cắt giảm** theo bảng Cắt giảm |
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
| Trang | `tools/DbCheck.java` kiểm tra kết nối DB | thư mục `Seminar/tools` | ✅ (không nằm trong repo) |
| Trang | Sửa schema + seed cho khớp API contract | PR #3 | 🔄 chờ Minh review |
| Minh | Skeleton Maven WAR + `HelloServlet` + README | PR #2 | 🔄 chưa merge, **đang conflict** |
| Minh | API contract (`docs/api-contract.md`, `docs/openapi.yaml`) — Mốc 1 | PR #2 | 🔄 như trên |
| Minh | Wireframe (`wireframe/`) | PR #2 | 🔄 như trên |
| Minh | File báo cáo Word: trang bìa + khung mục lục | Drive | 🔄 chưa có nội dung |

### 2.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| ST1 | Review + approve PR #2 của Minh (sau khi Minh sửa conflict) | ngay | ⬜ |
| ST2 | `JsonUtil`: trả JSON kèm status 200/201/400/401/403/404 | 02/12 | ⬜ |
| ST3 | `Dish` (model) + `DishDao`: danh sách có lọc danh mục, tìm theo tên; chi tiết theo id | 02/12 | ⬜ |
| ST4 | `DishServlet`: `GET /api/dishes?category=&q=`, `GET /api/dishes/{id}` | 02/12 | ⬜ |
| ST5 | FE: trang menu + trang chi tiết món (mock trước, có API thì nối) | 02/12 | ⬜ |
| ST6 | Order API: `POST /api/orders` (transaction, trừ `stock`, hết món thì rollback), `GET /api/orders/my`, `PUT /api/orders/{id}/cancel` (chỉ `PENDING`, người khác → 403) | 05/12 | ⬜ |
| ST7 | FE: trang giỏ hàng (gọi Cart API của Minh) + trang "Đơn của tôi" có nút hủy | 05/12 | ⬜ |
| ST8 | Báo cáo **Chương 5 – Request và Response** (bản nháp) | 05/12 | ⬜ |
| ST9 | Báo cáo **chương ứng dụng Canteen Order** (kế hoạch: Ch.11, file Word: Ch.12), gửi Minh ghép | 07/12 | ⬜ |
| ST10 | Postman collection cho tất cả API, export vào `docs/postman/` | 09/12 | ⬜ |
| ST11 | Slide phần mình: Request/Response, REST, kết luận | 09/12 | ⬜ |
| ST12 | Luyện nói Request/Response + REST (4 phút), kết luận (2 phút), điều khiển demo (6 phút) | 10/12 | ⬜ |

### 2.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SM1 | Sửa conflict PR #2 với `main` rồi merge (skeleton hạn 27/11, contract hạn 28/11) | ngay | ⚠️ |
| SM2 | Review + merge PR #3 của Trang | ngay | ⬜ |
| SM3 | Cấu hình `context-param` (DB, tên quán), 1 servlet khai báo bằng `web.xml` để so sánh annotation | 02/12 | ⬜ |
| SM4 | 3 filter: `EncodingFilter`, `LoggingFilter`, `AuthFilter` (401) | 02/12 | ⬜ |
| SM5 | 2 listener: `ServletContextListener` (mở/đóng HikariCP), `HttpSessionListener` (đếm session) | 02/12 | ⬜ |
| SM6 | Auth API: register, login (session + cookie remember-me HttpOnly), logout (redirect), `me` | 02/12 | ⬜ |
| SM7 | FE: trang đăng nhập/đăng ký, layout chung + `api.js` | 02/12 | ⬜ |
| SM8 | Cart API trên session: `GET /api/cart`, `POST /api/cart/items`, `PUT`/`DELETE /api/cart/items/{dishId}` | 05/12 | ⬜ |
| SM9 | Log lifecycle `init`/`destroy`, `loadOnStartup`; forward sang trang lỗi | 05/12 | ⬜ |
| SM10 | Báo cáo Chương 1–4, 6–10 (bản nháp) | 05/12 | ⬜ |
| SM11 | Sửa mục lục file Word theo kế hoạch (bỏ "Các chủ đề nâng cao", đánh lại số chương) | sớm | ⬜ |
| SM12 | Ghép file báo cáo, định dạng, xuất PDF + DOCX | 09/12 | ⬜ |
| SM13 | Slide phần mình: mở đầu, Lifecycle, Session/Cookie, Filter/Listener | 09/12 | ⬜ |
| SM14 | Tạo GitHub Projects cho seminar (kế hoạch có ghi, hiện chưa có) | sớm | ⬜ |

### 2.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SC1 | Mốc 1: schema DB + bảng API + mẫu JSON | 28/11 | 🔄 có đủ nhưng contract chưa vào `main` |
| SC2 | Mốc 2: đăng nhập → xem menu chạy thật từ FE xuống DB, các filter chạy | 02/12 | ⬜ |
| SC3 | Mốc 3: đủ MVP, báo cáo lý thuyết xong bản nháp; từ đây chỉ sửa lỗi | 05/12 | ⬜ |
| SC4 | Test, sửa lỗi, tổng duyệt 2 lần theo kịch bản demo 7 bước | 06/12–09/12 | ⬜ |
| SC5 | Quay video demo dự phòng 3–5 phút | 09/12 | ⬜ |
| SC6 | Báo cáo: lời cảm ơn, tổng quan, chương 13 kết luận, tài liệu tham khảo, phụ lục; điền họ tên + MSSV Trang ở trang bìa và bảng phân công | 09/12 | ⬜ |
| SC7 | Mốc 4 — checklist nộp: README hướng dẫn chạy · file SQL · Postman collection · báo cáo PDF + DOCX · slide PPTX + PDF · video · bảng phân công + mức độ hoàn thành | 09/12 | ⬜ (0/7) |
| SC8 | Chạy thử demo trên laptop mang lên lớp (cả 2 máy) | 09/12 | ⬜ |

---

## 3. Nên làm ngay (thứ tự gợi ý)

1. **Minh – Seminar:** sửa conflict PR #2 → Trang review → merge, để Trang có `pom.xml` mà code `DishServlet` (hạn 02/12).
2. **Minh – Final:** chốt PR #10 và dựng `socket-server` tối thiểu (M2–M3). Không có server thì Trang không qua được Checkpoint nào.
3. **Trang – Final:** mở PR cho 4 nhánh UI + `docs/use-case-sync`, commit 2 file đang sửa, rồi làm S09 + D9.
4. **Trang – Seminar:** làm `JsonUtil`, `DishDao`, `DishServlet` song song (code trước, build khi skeleton đã merge).
5. **Cả hai:** chốt Q1–Q6 của Final và quyết định cắt giảm tại Checkpoint 1 (tối nay), vì Final và Seminar cùng dồn về 10/12.
