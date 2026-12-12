# Tracking công việc: Final + Seminar

*Cập nhật: Final T7 12/12/2026 (khuya: chia lại việc còn lại theo trọng số Excel) · Seminar T5 10/12/2026.* Đối chiếu với:
- **Final:** repo `java-chat-system` (`docs/project_roadmap.md` bản 3, mọi nhánh trên `origin`, PR #1–#25), file tự đánh giá `docs/Bao cao tu danh gia 2025 (1).xlsx`, đề `docs/Final_Project_He_Thong_Chat_Chi_Tiet.md`, `script/schema.sql`, `docs/backend/protocol.md` trên `main`
- **Seminar:** repo `seminar-java` (`canteen-order`, PR #1–#17, mọi nhánh trên `origin`), file `Kế hoạch Seminar Servlet – Nhóm 5 (Java KTMP2).md`, file Word báo cáo (bản trong máy, vẫn là bản 26/11)

Ký hiệu: ✅ xong · 🔄 đang làm / xong một phần · ⬜ chưa làm · ⚠️ quá hạn

## Thay đổi so với lần trước

**Final: 12/12 khuya — chia lại việc còn lại theo trọng số Excel**

| Project | Ai | Việc |
|---|---|---|
| Final | Trang | Tính điểm theo công thức Excel: điểm = trọng số đã xong − 9.75 (dưới 9.75 là 0). Sau khi merge hết PR đang mở có **9.5** trọng số (dòng làm chung chia đôi: Trang 6.625, Minh 2.875), nghĩa là vẫn 0 điểm. Chia server/client như cũ thì cuối cùng Trang ≈ 13.6, Minh ≈ 6.1, và mọi dòng user còn lại đều chờ server của Minh. **Đổi sang chia theo tính năng trọn gói (một người làm cả server lẫn UI):** Trang nhận M6 + T8, M7 + T9 + T19, T11 và M11; Minh nhận T12, M8 + T13, M9 + T14. Kết quả ≈ **Trang 10.1 / Minh 9.6** (51/49); muốn đúng 50/50 thì chuyển T19 sang Minh (mỗi người 9.875). Mã việc giữ nguyên, chỉ chuyển dòng giữa 1.2 và 1.3; thêm cột "Người làm" ở 1.5 (dùng cho cột D của Excel); viết lại lịch ở mục 3. **Cần Minh đồng ý** |

**Final: 12/12 tối — chốt phạm vi theo file tự đánh giá**

| Project | Ai | Việc |
|---|---|---|
| Final | Trang | Đọc mẫu tự đánh giá V2 (`docs/Bao cao tu danh gia 2025 (1).xlsx`): 68 dòng chức năng, tổng trọng số **19.75** (admin 7.75, user 12.0), điểm = max(10 − Σ trọng số × phần chưa xong, 0). Không có dòng cộng điểm làm thêm nên **không bỏ dòng nào**, chỉ cắt phần vượt tiêu chí. Thêm **mục 1.5** (đối chiếu từng dòng với việc), viết lại phạm vi T3, T7–T17, M4–M15, C2–C11 và lịch ở mục 3. Phát hiện: (a) dòng admin 1.5 "khởi tạo lại mật khẩu random + gửi email" chưa có việc nào (D10 cho admin tự gõ) → thêm **T19**; (b) `schema.sql` bắt tin GROUP phải có `ciphertext` + `key_epoch_id` + `sender_device_id` + grant (F22, F23), nên **không cắt hẳn mã hóa được**: cắt là mất luôn chat nhóm 12.6 (1.0) → đề xuất Q8 bản "server sinh khóa nhóm" (M9, T14); (c) dòng 11.8 ghi "chỉnh **và** gợi ý" → giữ cả `LLM_REWRITE` + `LLM_SUGGEST`, dùng chung code; (d) `GROUP_CREATE` đòi ≥ 2 người ngoài người tạo, đề chỉ cần "tối thiểu một tên đăng nhập" → đề xuất hạ xuống ≥ 1; (e) `plan.md` T11 (chờ duyệt, `wt/admin-spam`) rộng hơn tiêu chí → cắt bớt trước khi duyệt. Các phần cắt bên Minh (M8, M9, M10) cần Minh đồng ý |

**Seminar: 08/12 → 10/12**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Trang | 10/12 (sáng): **tách lớp Service** cho đúng kiến trúc kế hoạch (Servlet → Service → DAO) trên nhánh `trang/service-layer` (từ `main` `b914ec5`, **chưa commit**). Thêm `service/`: `AuthService`, `DishService`, `CartService`, `OrderService`, `ServiceException`; servlet chỉ còn route, kiểm input, cookie/session, ghi JSON; `DatabaseContextListener.dataSource()` dùng chung. Mã lỗi, thứ tự kiểm tra, khóa `synchronized (session)` giữ nguyên. Build xanh, chạy trên Tomcat 10.1.62 + Supabase: 5 bộ test API đạt (6/6, 4/4, 4/4, 5/5, 6/6), Newman 52/52, 192/192 assertion, `ui_cart_flow.py` 44/44. Tomcat `C:\tools` đã trả lại WAR `main`. **Gói nộp** `Seminar/nop-bai/CanteenOrder-Nhom5/` (không zip): Tomcat 10.1.62 có sẵn WAR mới + `run.bat`/`run.sh` (tự tìm JDK ≥ 17, kiểm cổng 8080, mở trình duyệt) + `source/` + `HUONG-DAN-CHAY.txt`; chạy thử ở đường dẫn có dấu cách, không `JAVA_HOME`: lên sau ~4 giây, test đạt. Thu gọn 27 → 9.8 MB cho giới hạn nộp 20 MB (bỏ `tcnative-2.dll`, exe service, `ecj`, `jakartaee-migration`, `tomcat-i18n-*`, file log/work, file `.docx` báo cáo trong `source/`), chạy lại vẫn đạt. Gói có `db.properties` chứa mật khẩu Supabase. Test tạo thêm đơn đã hủy trên DB → **nạp lại 01 + 02** trước demo/nộp. Còn: commit + PR + merge nhánh; cập nhật báo cáo nếu có mô tả package (Bảng 8, 11.2) |

**Seminar: 07/12 20:00 → 08/12**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Trang | 08/12 (tối): **SC5 xong: quay video demo** `Seminar/video/demo-canteen-order.mp4` (2:58, 1080p, không tiếng) theo kịch bản demo 5 cụm A–E, quay thật trên Edge InPrivate có DevTools + log Tomcat, mỗi bằng chứng (Network, Console, log) có ảnh phóng to 4 giây; 24 ảnh ở `video/demo-shots/` cho slide ẩn. Cụm C xem cookie ở tab Cookies của request `login` (Application không hiện `JSESSIONID` trong InPrivate); cụm E dùng trình duyệt thứ hai + Console thay Postman. Đã cập nhật hai file kịch bản theo video. CSDL còn thêm 2 đơn test đã hủy (#2, #3; tồn kho đúng seed) → **nạp lại 01 + 02 trước demo 10/12**. Còn: nhúng video vào slide 9, slide ẩn ảnh, chép USB |
| Seminar | Trang | 08/12 (tối): viết `Seminar/Kịch bản demo – Canteen Order (Nhóm 5).md`: video quay sẵn 5 cụm A–E (~3:05) trong khung 8:00–11:30, thao tác quay từng bước, khung dừng, lời Minh, checklist sau khi quay, phương án lố giờ/video hỏng. Video cũ `demo-backup-2026-12-07.mp4` không khớp (caption bước 2 sai) → quay lại theo file này (SC5) |
| Seminar | Trang | 08/12 (tối): đối chiếu Google Doc "…Nhóm 5-final" với `docs/bao-cao/…docx` trên `main` (`b914ec5`): nội dung khớp. Sửa `Kịch bản thuyết trình…md` theo báo cáo: số hình 11.x → Hình 1–6; cụm B demo (401 là `GET /api/auth/me`, bấm Thêm vào giỏ chỉ chuyển sang đăng nhập); cụm C (món bấm ở cụm B tự vào giỏ, thêm cho đủ 3 món); bỏ [CẦN XÁC NHẬN] Postman (dùng request đăng nhập tài khoản khác ở thư mục 5 + "Hủy đơn của người khác → 403", thay `{{cancelledOrderId}}` bằng đơn của Minh); câu hỏi 8 thêm `hello_forward.py` 6/6 + Playwright không nằm trong repo; số từ 1.531. Còn: `Kế hoạch…md` mục demo và caption bước 2 trong `tools/demo_rehearsal.py` vẫn ghi "Thêm vào giỏ → 401" |
| Seminar | Trang | 08/12: duyệt lại Google Doc "…Nhóm 5-final" như giảng viên, chia lỗi A (sai so với code) / B (dễ bị hỏi) / C (mâu thuẫn nhỏ) / D (hình thức). **Đã sửa xong nhóm A trên Doc:** 11.8 bước 2 (401 là `GET /api/auth/me`, không phải nút Thêm vào giỏ), bước 4 (trình duyệt khác đăng nhập Minh rồi đăng xuất trước bước 6), ghi rõ Hình 11.5–11.6 khác lần chạy với 11.2–11.4 (đơn #5 vs #3), code 11.5.2 (thêm `context` trong `contextDestroyed`, `catch IOException`), code 5.5 (kiểm `pathInfo == null`), Bảng 5 định nghĩa lại 409 + đoạn giải thích `CART_EMPTY`/`CART_QUANTITY_LIMIT` trả 400, 8.3 + 11.5.3 ghi nhánh form đăng xuất của AuthFilter. **Nhóm B:** B8 xong (5.4 "Method HTTP": hủy đơn idempotent về trạng thái server, lần đầu 200, các lần sau 409 `ORDER_NOT_PENDING`, trỏ sang 11.5.5); B9 xong (đoạn mới sau Bảng 10: `POST /api/cart/items` trả 200 vì cộng dồn vào giỏ trong session, không tạo tài nguyên có URL riêng, không idempotent nên dùng POST; 201 chỉ cho thao tác 1 và 11); B10 xong (11.5.6 thêm 1 câu: `synchronized (session)` dựa trên việc Tomcat 10.1 trả cùng một `StandardSessionFacade` cho mọi request của một phiên, đặc tả Servlet không bảo đảm; 2.4 đã trỏ sang 11.5.6 nên không thêm); B11 xong (7.5 gạch Cookie: cả hai cookie HttpOnly + SameSite=Lax, Secure tự bật qua HTTPS bằng `setSecure(request.isSecure())` và Tomcat cho JSESSIONID, demo HTTP nên chưa có); B12 xong (Bảng 11: dòng Giao diện ghi rõ script Playwright viết lúc làm từng trang, không nằm trong repo, 94 = 18 thực đơn + 32 Đơn của tôi + 44 giỏ hàng, chỉ `tools/ui_cart_flow.py` còn; thêm dòng `hello_forward.py` 6/6; câu trên bảng "bộ test API" → "script kiểm thử"). **Nhóm B xong.** **Nhóm C xong** (sửa 1 lượt, đã đọc lại kiểm chữ/font/cột): C1 3.2 "ba lần" → "hai lần" khớp 3.5; C2 khối quan sát 3.5 đổi sang format thật của LoggingFilter `GET /canteen/hello -> 200 (<số ms>)` + chú thích "log rút gọn"; C3 Bảng 8 thêm `CartRequest` vào controller; C4 SessionCounterListener đặt SameSite=Lax (11.2, Bảng 8, 11.5.2) khớp 9.2; C5 mở đầu Ch.5 "repo JuliaTrang/seminar-java"; C6 5.4 + 11.2 "servlet API" ghi đè `service()` (HelloServlet/CanteenInfoServlet chỉ doGet); C7 JSON 5.4: id 2 (Cơm gà xối mỡ theo seed) + `category`, `description`; C8 1.2 "xem tồn kho" → "xem một món còn hay đã hết" (API chỉ trả `available`); C9 12.1 thêm "khóa session"; C10 5.4 + 11.4 ngày chốt contract 28/11 → 30/11/2026 theo commit, 5.4 "trước khi viết code" → "trước khi viết các servlet API". **Nhóm D xong** (đọc lại + xuất PDF 45 trang xem từng trang đã sửa): "HaiServlet" → "Hai Servlet"; thuật ngữ thống nhất (văn xuôi dùng "cơ sở dữ liệu", CSDL chỉ trong bảng; "stock" → "tồn kho"; "người dùng" chung, "khách" = chưa đăng nhập, "sinh viên" chỉ ở bài toán 11.1); Bảng 1 thành 23 từ viết tắt xếp ABC (thêm CORS, CSS, EL, HTML, HTTPS, ID, JDK, JSTL, PR, SQL, URI, UTF-8); hình đánh số liên tục Hình 1–6 như bảng (chú thích, chữ dẫn, danh mục); bỏ 3 chú thích khối code/log (3.5, 6.1, 8.4) thành câu dẫn; đánh số mọi heading 4 (5.2.1–5.5.2, 11.1.1, 11.2.1–2, 11.6.1–2); thêm 1 câu mở đầu cho Ch.1–4, 6–10, 12; bớt lặp: 5.1 thread-per-request trỏ 2.4, 6.3 + Bảng 4 + 11.5.4 trỏ 5.5 cho logout 303, 2.3 trỏ 11.5.1, ngày chốt contract chỉ còn ở 11.4; Bảng 2 Trang "Chương 5, 11, 12"; bìa thêm "Nhóm thực hiện: Nhóm 5"; Tài liệu tham khảo 9 mục kiểu IEEE có ngày truy cập + trích dẫn [1]–[9] trong bài (thêm RFC 9110, Gson, HikariCP, MDN Set-Cookie, PostgreSQL 16 ILIKE); Phụ lục A: link GitHub Projects (400, repo không có project) → danh sách PR đã đóng; repo public; cập nhật số trang Mục lục, Danh mục hình, Danh mục bảng theo PDF. Không làm: rút gọn Ch.5; giữ "Mục lục" style Title (để mục lục không tự liệt kê chính nó); MSSV Minh `24127203` giữ nguyên, cần Minh xác nhận. Còn: `Kịch bản thuyết trình…md` câu hỏi 8 vẫn ghi "Playwright … 94/94 ca" như cũ, cần sửa giống Bảng 11; `Kế hoạch…md` mục demo, `Kịch bản thuyết trình…md` dòng bước 2 và caption bước 2 trong `tools/demo_rehearsal.py` vẫn ghi "Thêm vào giỏ → 401" |

**Seminar: 07/12 19:30 → 20:00**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Trang | 07/12 (đêm, đợt 3): format lại Google Doc báo cáo theo một chuẩn: thân bài Times New Roman 13, căn đều, giãn dòng 1.3; chương 16 đậm căn giữa, mỗi chương sang trang mới; mục 14 đậm; mục con 13 đậm nghiêng; chú thích hình/bảng 12 nghiêng căn giữa; code Courier New 11 nền xám; bảng chữ 12, hàng tiêu đề đậm nền xám; ảnh căn giữa; bỏ tô nền tên biến trong câu. 46 trang. Đã cập nhật số trang mục lục + danh mục |
| Seminar | Trang | 07/12 (đêm, đợt 2): rút gọn Google Doc báo cáo **55 → 43 trang**, chỉ giữ phần liên quan Servlet. Ch.5: bỏ Bảng 5 (method), code DishServlet ở 5.5, phần lớn 5.6, "Tóm tắt chương". Ch.11: bỏ yêu cầu phi chức năng, đường đi request (trùng 2.3), quyết định thiết kế CSDL + dữ liệu mẫu, quy ước chung + ví dụ API, 11.5.5 DishDao, 11.5.7 fetch, code transaction OrderDao, Bảng 12, Bảng 14, 5 ảnh UI; gộp Bảng 13 còn 3 dòng; gộp Phụ lục B, C vào A. Đánh số lại Bảng 1–11, Hình 11.1–11.6, 11.5.1–11.5.6; cập nhật số trang mục lục + danh mục. Mục lục (bản Minh/Trang cập nhật) không có dòng "Chương 1–12" |
| Seminar | Trang | 07/12 (đêm): duyệt và sửa thẳng trên Google Doc "Báo cáo Seminar Java Servlet – Nhóm 5-final" (đối chiếu `main` `f3978f0`). Sửa sai so với code (`AuthJson` → `JsonUtil` ở Ch.5, 4.3 mô tả ngược mapping web.xml, lớp `KTMP2` → `24KTPM2`); bỏ phần trùng Ch.5/Ch.11 (11.5.7 Ghi JSON, code DishServlet ở 11.5.5, UPDATE hủy đơn ở 5.5), bỏ cột "Trạng thái"/"Tình trạng" ở Bảng 11, 12; viết lại 1.1, 2.3, 2.4, 6.2, 6.3, 7.5 (so sánh thật 3 cách), 8.4, 10.2, 11.8 (7 bước demo), Ch.12; thêm 4 từ viết tắt, cột Ưu/Hạn chế cho Bảng 7. Còn: % đóng góp, link GitHub Projects (repo chưa có project), cập nhật số trang mục lục/danh mục, đồng bộ lại file `.docx` trên `main` |
| Seminar | Minh | 21:21: **merge PR #19** (`f3978f0`). Bản báo cáo final trên `main`: `docs/bao-cao/Báo cáo Seminar Java Servlet – Nhóm 5.docx` (44 trang, A4). % đóng góp để Minh chốt |
| Seminar | Trang | 21:35: PR #19 thêm `3d569f6`: danh mục hình (11) + danh mục bảng (14) tự động có số trang, chú thích Bảng 1–14 trên mỗi bảng, chú thích hình rút gọn, khổ A4 (bảng co vừa lề). 44 trang. Còn: % đóng góp, merge PR #19, xuất PDF + DOCX nộp |
| Seminar | Minh + Trang | 21:15: Minh xong bản SM8–SM10 (bìa, lời cảm ơn, mục lục, Ch.1–4, 6–10, 12, TLTK, phụ lục). PR #19 cập nhật (`f855e1d`): nền là bản của Minh, Ch.5 + Ch.11 bản đầy đủ của Trang thay phần tóm tắt, "Kịch bản demo" của Minh thành 11.8, mục lục cập nhật trong Word, 45 trang. Còn: % đóng góp, danh mục bảng/hình cho Ch.5 + 11, A4?, xuất PDF + DOCX nộp |
| Seminar | Trang | 21:00: **PR #19** (`trang/report-merge-ch5-ch11`): ghép Chương 5 + Chương 11 (bảng, code, sơ đồ, 10 ảnh, Hình 11.1–11.11) vào `docs/bao-cao/Báo cáo ... .docx`. Đánh số theo kế hoạch (phần đánh số của SM9): bỏ khung "Các chủ đề nâng cao", So sánh = Ch.10, Canteen Order = Ch.11, Kết luận = Ch.12. File 32 trang, validate qua. Còn cho SM10: khổ Letter → A4, mục lục tự động |
| Seminar | Trang | 20:20: file Word trong máy: điền cột "Công việc đảm nhận" của Minh + Trang theo mục 5 kế hoạch, "Mức độ hoàn thành" của Trang. Mức độ của Minh và % đóng góp để trống, chờ hai người chốt |
| Seminar | Trang | 20:15: **PR #18** (`trang/readme-run-guide`): README thêm tạo CSDL, 5 trang, chỗ xem log app, chạy 5 test + Newman, lỗi thường gặp; `docs/postman/README.md` ghi kết quả trên `main`. Chạy lại trên `main` `f1c767a`: 5 bộ test đều qua, Newman 52/52, 192/192 assertion, `stock` đúng seed. DB đang có 11 đơn (10 đơn test đã hủy) → seed lại trước demo |
| Seminar | Trang | 19:45: Trang chạy lại seed, kiểm `StockCheck`: `orders=1`, `stock` đúng seed. 20:00: Chương 11 xong: thêm 3 ảnh thật (DevTools Network Headers + Response của `PUT /api/orders/5/cancel`, log Tomcat `localhost.2026-12-07.log` có HikariCP, `HelloServlet`, `SessionCounterListener`, `LoggingFilter`), bỏ "chờ Minh duyệt" ở 11.5.6, 11.6 ghi mọi phần đã gộp `main`. Chụp trên `main` `f1c767a`; DB thêm 4 đơn test (đều đã hủy, `stock` hoàn lại) |
| Seminar | Trang | 19:39: **merge #9** (`f1c767a`). GitHub báo conflict giả (2 merge-base do #13 đã kéo code Cart vào `main`), ghép `main` vào `feat/servlet-cart` không xung đột (`96f58e5`), build WAR xanh, khác `main` đúng 2 dòng sửa `CartServlet`. Nhánh `feat/servlet-cart` vẫn còn trên origin (nhánh của Minh) |

**Seminar: 07/12 chiều → 07/12 19:30**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Minh | 07/12 18:21–18:32: sửa theo review. **#9**: đổi base sang `main`, commit `9d020c6` (tải lại giỏ thì bỏ món đã bị xóa khỏi DB khỏi session, không còn trả 500). Chốt giữ `synchronized (session)` cho Cart và `POST /api/orders` (trả lời góp ý `SessionCart.lock`). **#10**: `9c552b1` (`/hello/` trả 200, đường dẫn sai toàn app hiện trang 404 chung qua `web.xml`), `ccf52a2` (test 6 ca). Nhờ Trang xem lại cả hai |
| Seminar | Minh | 07/12 18:32: **tự merge #10** (chưa đợi Trang xem lại). 19:03: **merge #11 → #17** vào `main` (đổi base #12–#14 sang `main` trước khi merge), xóa các nhánh `trang/*` và `feat/servlet-auth`, `feat/servlet-error-forward` trên origin. Câu hỏi hủy đơn hoàn `stock` không trả lời trực tiếp, nhưng #13 đã merge kèm commit `82a584d` → coi như giữ |
| Seminar | — | **#9 vẫn mở.** `main` đã có code Cart (đi kèm #13) nhưng là bản trước `9d020c6` → trên `main` món bị xóa khỏi DB vẫn làm giỏ trả 500 cho tới khi merge #9 |
| Seminar | Trang | 07/12 19:30: kiểm `main` (`79975bc`) + ghép thử #9: không xung đột, #9 chỉ còn thêm 2 dòng trong `CartServlet`, sửa đúng (bỏ món thiếu bằng `retainAll` trên bản sao giỏ rồi ghi lại session). Build WAR, chạy trên Tomcat 10.1.62 + Supabase: `hello_forward` 6/6, `cart_flow` 4/4, `dish_flow` 4/4, `order_flow` 5/5, `order_place_flow` 6/6, Newman 52/52 request, 192/192 assertion. Sau test `stock` đúng seed, DB có 26 đơn (đơn test đều đã hủy) → vẫn cần chạy lại seed trước demo. Chưa comment/approve #9 trên GitHub |

**Seminar: 06/12 → 07/12**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Minh | 07/12: sửa #5–#8 theo review. #5 (`9dffbcc`): `canteenName` mặc định `Canteen Order`, README hướng dẫn `db.properties`. #7 (`b772c1a`): `AuthJson` → `JsonUtil` + `serializeNulls()`, bỏ `.vscode`, register thu hồi token cũ, logout bằng form khi hết phiên trả 303. #8 (`920402b`): ghi nguồn ảnh trong README. Sửa mã việc trong mô tả #5 (SM1, SM3), #6 (SM2) |
| Seminar | Trang | 07/12: kiểm lại 4 commit sửa, ghép thử #5 → #8 không xung đột, `mvnw clean package` xanh. **Đã merge #5, #6, #7, #8 vào `main`** (giữ nhánh vì #9 lấy `feat/servlet-auth` làm base). Nhánh Dish/Order cần đổi `AuthJson` → `JsonUtil` khi rebase |
| Seminar | Minh | 07/12: mở **PR #9** Cart API (SM6, base `feat/servlet-auth`, có hướng dẫn `SessionCart.snapshot/clear` cho `POST /api/orders`) và **PR #10** forward trang lỗi + test lifecycle (SM7, base `main`) |
| Seminar | Trang | 07/12: review #9, #10. Ghép cả hai với `main` không xung đột, build xanh, chạy trên Tomcat + Supabase: `cart_flow.py` 4/4, `hello_forward.py` 3/3. **#9 phải đổi base sang `main` trước khi merge**; góp ý thêm: khóa session bằng object riêng (`SessionCart.lock`), món bị xóa khỏi DB làm giỏ trả 500. #10 không có lỗi chặn; gợi ý `<error-page>` 404 cho cả app và xử lý `/hello/`. Chờ Minh phản hồi rồi merge |
| Seminar | Trang | 07/12: xóa nhánh thừa `trang/add-gson-jbcrypt`, `trang/database-schema`, `feat/servlet-foundation`, `feat/servlet-filters`, `feat/servlet-auth-ui` (giữ `feat/servlet-auth` vì là base của #9). Rebase `trang/dish-api` lên `main` (đổi sang `JsonUtil`, bỏ commit `serializeNulls`), thêm `tests/dish_flow.py` (4/4), Playwright 18/18, mở **PR #11** (ST1–ST4) |
| Seminar | Trang | 07/12: rebase `trang/order-api` lên `trang/dish-api` mới (bỏ commit menu cũ `a4d24d9`, không xung đột), đổi `AuthJson` → `JsonUtil` ngay trong commit tạo `OrderServlet` (`409331b`), thêm `tests/order_flow.py` (`c0286fb`, 5/5; `dish_flow.py` vẫn 4/4). Playwright trên Edge: `orders.html` desktop + mobile 390px đạt. Force-push, mở **PR #12** (ST5–ST6 phần 1, base `trang/dish-api` để diff chỉ có phần Order) |
| Seminar | Trang | 07/12: ST5 phần 2 `POST /api/orders` trên `trang/place-order` (từ `trang/order-api` + merge `feat/servlet-cart`). Một transaction trừ `stock` theo id tăng dần; thiếu phần thì `409 DISH_UNAVAILABLE` + rollback, giỏ giữ nguyên; giỏ rỗng `400 CART_EMPTY`; chỉ xóa giỏ sau commit. Khóa bằng `synchronized (session)` theo hướng dẫn của Minh ở #9 (góp ý `SessionCart.lock` chưa có trả lời). Thêm commit riêng: **hủy đơn hoàn lại `stock`** (contract chưa nói, đã hỏi Minh trong PR). `tests/order_place_flow.py` 6/6 (gồm double-submit cùng session, 4 session tranh 15 phần bún chả, 4 lệnh hủy đồng thời), chạy lặp 4 lần đều đạt; `stock` sau test đúng bằng seed. Mở **PR #13** (base `trang/order-api`) |
| Seminar | Trang | 07/12: ST6 phần 2 trên `trang/cart-page` (từ `trang/place-order`): `cart.html` (sửa số lượng, xóa, tổng, "Đặt đơn" khóa khi chờ và khi giỏ có món hết, `201` → "Đơn của tôi", `409`/`CART_EMPTY` → tải lại giỏ), link "Giỏ hàng" + số phần trên header mọi trang, `cartApi` đủ 4 hàm + `ordersApi.place`. Mobile: nút tài khoản lên cùng hàng logo để 3 link không rớt dòng. Playwright Edge desktop + mobile 44/44; 4 bộ test API vẫn đạt. Mở **PR #14** (base `trang/place-order`). Lưu ý: DB Supabase giờ có ~33 đơn test (đều đã hủy, `stock` đúng seed) → chạy lại seed trước khi demo |
| Seminar | Trang | 07/12 (chiều): kiểm lại #9–#14, Minh chưa có comment/review/commit mới, chưa trả lời 2 câu hỏi (khóa giỏ, hủy đơn hoàn `stock`). ST10: rebase `trang/postman-collection` lên `main`, thêm 4 request "đặt đơn khi không đủ phần" (`409 DISH_UNAVAILABLE`, giỏ giữ nguyên rồi đặt lại) → 52 request; bỏ ghi chú "đang trả 404". Newman trên WAR từ `trang/cart-page`: 52/52 request, 192/192 assertion; đơn tạo ra đã hủy, `stock` đúng seed (DB giờ 41 đơn, thêm 2 tài khoản `postman.*`). Force-push (`6ad2b31`, `37372f6`), mở **PR #15** (base `main`; Cart/Order cần #9, #13 merge mới chạy) |
| Seminar | Trang | 07/12 (chiều): rebase `trang/report-ch5` (3 commit → `b5fc1f0`, `c7d8ba8`, `741d7f1`) và `trang/slides` (`df47168`) lên `main`, không xung đột, diff chỉ có file `.txt` trong `docs/bao-cao/`, `docs/slide/`. Force-push, mở **PR #16** (link Chương 5 + Chương 11, ST7/ST9) và **PR #17** (link slide, ST11), cùng base `main`. Ghi chú Chương 11 trong `.txt` còn câu "Cart, đặt đơn đang làm" → sửa ở #16 sau khi cập nhật chương (việc 7) |
| Seminar | Trang | 07/12 (chiều): ST9 cập nhật Chương 11 cho giỏ + đặt đơn. 11.2: sơ đồ kiến trúc vẽ lại (`CartServlet`, `CartDishDao`, bỏ nét đứt), bảng package thêm lớp Cart. 11.4: thao tác 7–11 "Xong". 11.5: `AuthJson` → `JsonUtil` (9 chỗ trong code + 11.5.7), 11.5.6 thêm hủy đơn hoàn `stock` (ghi chờ Minh duyệt), 11.5.9 viết lại (`SessionCart`, `synchronized (session)`, `UPDATE … stock >= ?` khóa theo id, `409` + rollback, xóa giỏ sau commit). 11.6: bảng tình trạng + kiểm thử số liệu mới. **Đã chạy lại seed trên Supabase** (Trang chạy, `orders=1`), chụp 7 ảnh bằng `tools/report_shots.py` (Edge 1280 px) rồi chèn vào doc; sau khi chụp DB có 3 đơn (đều đã hủy), `stock` đúng seed. Commit `bf64097` sửa ghi chú `.txt` ở **PR #16**, cập nhật mô tả PR |
| Seminar | Trang | 07/12 (chiều): ghép slide (ST11 + SM11) **bỏ qua**: Minh chưa có slide SM11 trên repo, PR hay Drive, chưa trả lời gì từ 07:42 |
| Seminar | Trang | 07/12 (chiều): **tổng duyệt demo 7 bước 2 lần** bằng `Seminar/tools/demo_rehearsal.py` (Playwright Edge + API + log Tomcat, WAR `trang/cart-page`): lần 1, lần 2 đều 17/17. Phát hiện cho kịch bản: (a) bước 2 khách bấm "Thêm vào giỏ" thì FE chuyển thẳng sang đăng nhập, 401 thấy trong Network là `GET /api/auth/me`; (b) bước 6 log ghi "Active HTTP sessions = 2" chỉ khi khởi động lại Tomcat ngay trước demo và đăng xuất trình duyệt thứ hai ở bước 4. **Video dự phòng** 3:24, 1280×720, có chú thích từng bước, log/cookie/Network/Postman hiện bằng màn hình terminal lấy số liệu thật: `Seminar/video/demo-backup-2026-12-07.mp4` (lần quay cũng 17/17). Điền họ tên + MSSV Trang (24127565, theo sheet đăng ký lớp) vào bìa + bảng phân công của file Word trong máy (bản cũ ở scratchpad). **Chưa chạy lại seed được**: lệnh JDBC `tools/Reseed.java` bị chặn → Trang tự chạy trong SQL Editor. DB hiện 10 đơn (đều đã hủy), `stock` đúng seed |

**Seminar: 30/11 21:30 → 06/12**

| Project | Ai | Việc |
|---|---|---|
| Seminar | Minh | 01/12: mở 4 PR xếp chồng **#5–#8** (SM1–SM5: `web.xml`, listener, filter, Auth API, trang đăng nhập/đăng ký), cùng base `main`. **Tới 06/12 chưa sửa theo review, chưa merge.** Chưa có nhánh Cart (SM6) |
| Seminar | Trang | 03/12: review #5–#8 (cả 4 build xanh, góp ý ở từng PR). `trang/add-gson-jbcrypt` bỏ vì #7 đã có Gson + jBCrypt |
| Seminar | Trang | 03/12: ST1–ST4 (Dish API + trang menu/chi tiết món) trên `trang/dish-api`, test trên Tomcat + Supabase + 13 test Playwright |
| Seminar | Trang | 06/12: ST5 phần 1 (`GET /api/orders/my`, `PUT /api/orders/{id}/cancel`) trên `trang/order-api`, test đủ mã lỗi + hủy đồng thời. `POST /api/orders` chờ SM6 |
| Seminar | Trang | 06/12: ST6 phần 1, trang "Đơn của tôi" (`orders.html`) có hộp xác nhận hủy, trên `trang/order-api`. 32/32 test trên Chrome (desktop + mobile 390px) |
| Seminar | Trang | 06/12: ST7, bản nháp Chương 5 – Request và Response trên [Claude Doc](https://claude.ai/artifact/7bQQgsEyJkPBvWkjRpjsAh); link lưu ở `docs/bao-cao/chuong-5-request-response.txt` (nhánh `trang/report-ch5`) |
| Seminar | Trang | 06/12 (tối): ST9, bản nháp Chương 11 – Ứng dụng Canteen Order trên [Claude Doc](https://claude.ai/artifact/ENiDMU4BQR2cwRoNfHnqDZ) (yêu cầu, sơ đồ kiến trúc, CSDL, 13 API, code chính, kết quả test, hướng dẫn chạy); link ở `docs/bao-cao/chuong-11-ung-dung-canteen-order.txt` (`trang/report-ch5`, commit `edd5dfa`, đã push) |
| Seminar | Trang | 06/12 (tối): ST10, Postman collection 48 request (Auth, Thực đơn, Giỏ, Đơn, Phân quyền) + `docs/postman/README.md` trên `trang/postman-collection` (`96053af`, đã push). Cart và `POST /api/orders` đang trả 404, chờ SM6 |
| Seminar | Trang | 06/12 (tối): ST11, bản nháp slide 10 trang (đường đi request, HttpServletRequest, HttpServletResponse, REST, hủy đơn 4 status code, demo 7 bước, Servlet ngày nay, kết luận) trên [Claude Slides](https://claude.ai/artifact/FPCT29WhLU11ttPmFq6gE6); link ở `docs/slide/` (`trang/slides`) |
| Seminar | — | 06/12 (tối) kiểm lại: #5–#8 vẫn không có commit/comment mới từ 03/12, Minh chưa có nhánh mới (chưa có SM6). Nhánh `trang/db-align-contract` đã xóa trên origin (PR #3 merged) |

**Final: 06/12 → 12/12: merge #14–#16, gỡ xung đột #17, #18, #23**

| Project | Ai | Việc |
|---|---|---|
| Final | Minh | 08/12: mở **PR #24** `chat-1-1-server` (M4) và **PR #25** `profile-server` (M5), xếp chồng trên #16 / #15 |
| Final | Trang | 12/12 sáng: **T5 xong**, `TcpServerConnection` + tự nối lại khi server đóng (`d33b113`, #17). **T2:** `AuthApi` đọc profile + `error.field` từ server thật (`050c086`, #18), S09 chạy trên server thật, đổi mật khẩu xong về S01 (`af0ebf3`, #21), `FriendApi` theo protocol thật: trang, `requestId`, `blockedByMe` (`be60ec0`, #19), `ChatApi` theo protocol thật, không tự gửi lại tin chưa xác nhận (`8b449ab`, #20) |
| Final | Trang | 12/12: review #24 (không lỗi chặn merge) và #25 (còn `birthDate` tương lai + xung đột). **#14 merge** 12/12 sáng |
| Final | Minh | 12/12 20:11: sửa #15 (`61c4834`: thứ tự push/`FORCE_LOGOUT`, seed chạy lại được, chặn ngày sinh tương lai) và #16 (`775c430`: `PushService` truy vấn DB ngoài khóa, ẩn lời mời từ tài khoản bị khóa/xóa) theo review |
| Final | Trang | **#15 merge** (`029b486`). #16 xung đột với #15 ở `ClientSession`, `SessionRegistry`, `work-log.md`, và `SocketServerTest` của #15 không biên dịch được với constructor mới của #16 → merge `main` vào `feature/friend-server` (`916427c`), giữ logic của cả hai. `mvnw verify` trên PostgreSQL 17 tạm: **80/80**, không bỏ qua ca nào (`AuthFlowTest` 6, `FriendFlowTest` 11). **#16 merge** (`c51fe87`) |
| Final | Trang | Đổi base #24 (M4) và #25 (M5) sang `main`. Cả hai đang xung đột: #24 chỉ ở `work-log.md`; #25 ở `work-log.md`, `protocol.md`, `MessageType.java`, `AuthHandler.java`. #17, #23 xung đột `work-log.md`; #22 sạch |
| Final | Trang | Comment #24, #25 nhờ Minh tự gỡ xung đột và chạy lại FlowTest (#25 còn chặn `birthDate` tương lai). Merge `main` vào `feature/socket-client` (`147c8c6`, **#17**) và `feature/admin-user-mgmt` (`d08b83e`, **#23**), chỉ gỡ `work-log.md`; verify trên PostgreSQL tạm: #17 102/102, #23 106/106. #17–#22 **chưa có review** của Minh nên chưa merge; #23 vẫn draft (mang theo #17) |
| Final | Trang | #18 xung đột `work-log.md` với base mới (`feature/socket-client`) → merge `feature/socket-client` vào `feature/auth-ui` (`636e5d3`), giữ dòng `auth-ui` trong bảng tiến độ; `mvnw verify` 100/100 (không DB). Cả chuỗi #17 → #21 và #22, #23 đều mergeable, **chỉ còn chờ Minh review** |

**Final: 03/12 08:45 → 06/12**

| Project | Ai | Việc |
|---|---|---|
| Final | Trang | 03/12: review PR #14–#16 (T18). #14, #15 không có lỗi chặn merge; **#16 có 2 lỗi phải sửa** (ADMIN lọt vào `SEARCH_USERS` và nhận được lời mời) |
| Final | Minh | **Từ 02/12 không có commit/comment mới**: #14–#16 chưa sửa theo review, M4 trở đi chưa có nhánh |
| Final | Trang | 03/12: T10 `admin-user-mgmt` code xong bước 1–5 trên `feature/admin-user-mgmt` (`Db`, 5 DAO, S10–S13 nối DB, `AdminDaoTest`, `AdminScreensTest`). Build xanh khi không có DB; **chưa chạy test trên Supabase, chưa commit** |
| Final | Trang | 06/12: push banner D9 (T6). Merge `main` vào 6 nhánh UserApp (chỉ xung đột `work-log.md`, giữ cả 2 phần), build lại xanh, mở **PR #17–#21** (xếp chồng, base là nhánh trước) và **PR #22** `e2ee-client` (base `main`), nhờ Minh review (T1) |
| Final | Trang | 06/12: T10 chuyển sang PostgreSQL 17 local (`chatdb`). Sửa 2 lỗi trong test (ép kiểu ngày giờ ở dữ liệu mẫu, `AdminScreensTest` không tìm trong cửa sổ chính); `AdminDaoTest` 10/10, `AdminScreensTest` 4/4, build cả project 71 test xanh. Commit `6b35862`, **PR #23 (draft)** vì nhánh mang theo #14–#15 và #17 |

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
| **Final** (nộp **19/12**, dời từ 12/12) | Đã có `TcpServerConnection` (T5) và `AuthApi`/`FriendApi`/`ChatApi`/S09 theo protocol thật (T2) ở PR #17–#21; cả chuỗi mergeable, **chờ Minh review** (M15). #22 `e2ee-client` chờ review. AdminApp S10–S13 (T10, #23 draft) test DB xanh, chờ #17 merge. **Theo cách chia 12/12 khuya**, còn tự làm cả server lẫn UI: chat nâng cao (M6 + T8), reset/AI/spam (M7 + T9 + T19), T11, M11 (**3.5** trọng số) | M1–M3 đã merge vào `main` 12/12 (80/80 test trên PostgreSQL). M4 (#24) đã review, M5 (#25) còn 1 lỗi; cả hai đang xung đột với `main`, Minh tự gỡ. **Theo cách chia 12/12 khuya**, còn tự làm cả server lẫn UI: T12 thống kê admin, nhóm chat (M8 + T13), chat nhóm + mã hóa (M9 + T14) (**6.75** trọng số); M10 cắt |
| **Seminar** (thuyết trình 10/12) | **Code + tài liệu repo xong, đã merge hết vào `main` 07/12** (ST1–ST6 ở #11–#14, Postman ST10 ở #15, link Chương 5/11 ở #16, link slide ở #17). `main` + #9 chạy đủ 13 API: 5 bộ test API + Newman 52/52 đạt (19:30). Chương 11 xong 20:00, seed đã chạy lại. Còn: README chạy cả app, bảng phân công, ghép slide khi có SM11, luyện nói (ST12), phần chung SC4–SC8 | SM1–SM5, SM7 ✅ đã merge. SM6 ✅ (#9 merge 07/12 19:39). Chưa có slide SM11, báo cáo SM8–SM10 chưa kiểm được |

Theo file tự đánh giá (mục 1.5), điểm = trọng số đã xong − 9.75 (dưới 9.75 là 0). Code đã có phủ **9.5 / 19.75** trọng số nhưng chưa merge, nên dừng ở đây vẫn **0 điểm**; muốn ≥ 9 thì chỉ được thiếu tối đa 1.0, muốn 10 phải đủ hết. Rủi ro lớn nhất: (1) chuỗi UI #17 → #21, #23 và M4 (#24), M5 (#25) chưa merge, đang giữ toàn bộ 9.5 trọng số đã code xong; (2) **nhóm chat 3.75** (12.1–12.7 + phần tạo nhóm ở 8.2, 9) nằm ở Minh, chưa bắt đầu, và không tách được khỏi mã hóa vì schema; mất phần này còn khoảng 6.25 điểm. Chỉ còn một tuần tới hạn 19/12.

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
| `socket-client`: `AppConfig`, `ServerConnection`, `MockServerConnection`, `AppSession` + test | PR #17 (`feature/socket-client`) | 🔄 có `TcpServerConnection` từ 12/12, đã merge `main` mới, 102/102 test trên PostgreSQL; chờ review |
| `auth-ui` vòng 1: S01 đăng nhập, S02 đăng ký, đăng xuất, `AuthApi` | PR #18 (trên #17) | 🔄 theo protocol thật 12/12, đã gỡ xung đột với #17; chờ review |
| `friend-ui`: S06 bạn bè, S07 tìm người, D05 xác nhận chặn, `FriendApi` | PR #19 (trên #18) | 🔄 theo protocol thật 12/12; chờ review |
| `chat-1-1-ui` vòng 1: S04 khung chat, danh sách hội thoại, badge chưa đọc, `ChatApi` | PR #20 (trên #19) | 🔄 theo protocol thật 12/12 (cần M4 #24 để chạy thật); chờ review |
| `auth-ui` vòng 2: S09 Hồ sơ (xem, sửa, đổi mật khẩu, lỗi theo `error.field`) + banner D9 + `ProfileScreenTest` | PR #21 (trên #20) | 🔄 S09 theo server thật 12/12 (cần M5 #25); chờ review |
| `e2ee-client` vòng 1: `CryptoUtil` (RSA-OAEP + AES-256-GCM) + 12 test | PR #22 (base `main`) | 🔄 `clean verify` xanh 06/12, chờ review |
| `admin-user-mgmt` (T10): S10 đăng nhập admin, S11 + 3 hộp thoại, S12, S13 trên PostgreSQL qua JDBC | PR #23 (draft) | 🔄 đã merge `main` mới 12/12, 106/106 test trên PostgreSQL (`AdminDaoTest` 10, `AdminScreensTest` 4); #14, #15 đã merge, còn chờ #17 merge rồi chuyển sang Ready for review |

> Theo *Definition of Done*, chưa feature code nào được tick ✅ vì chưa merge, chưa chạy với server thật và chưa có `FlowTest` phía server.

**Minh**

| Việc | Chỗ | Ghi chú |
|---|---|---|
| Phase 1: `script/schema.sql` 15 bảng, `seed.sql`, `queries.sql` Q01–Q09, `tests/` | `main` | ✅ |
| `protocol.md` đợt 1–3 + AdminApp, đã sửa theo góp ý của Trang | `main` (PR #10) | ✅ |
| M1 `socket-server`: module server, TCP + JSON theo dòng, `Dispatcher`, `common/protocol`, config mẫu, kiểm DB | `main` (PR #14) | ✅ merge 12/12 |
| M2 `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, BCrypt, `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `AuthFlowTest`, `demo_data.sql` | `main` (PR #15) | ✅ merge 12/12 |
| M3 `friend-server`: 9 lệnh + 3 push, `FriendFlowTest` | `main` (PR #16) | ✅ merge 12/12, 80/80 test trên PostgreSQL |

### 1.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| T1 | **Mở PR** cho `socket-client` → `auth-ui` → `friend-ui` → `chat-1-1-ui` → `auth-ui-2` (xếp chồng, mở theo thứ tự) và `e2ee-client` (tách riêng, tạo từ `main`) | ngay | ✅ 06/12: PR #17–#21 (base là nhánh trước) + #22 (base `main`), đã merge `main` vào cả 6 nhánh, nhờ Minh review. Merge theo thứ tự #17 → #21 bằng merge commit |
| T2 | Sửa `api/` + mock của UserApp theo `protocol.md` đã merge (`afterMessageId`, `peerIsFriend`/`peerOnline`, luật `null`/trường lạ, người dùng đã xóa, không tự gửi lại…), xem known issues trong `chat-1-1-ui.md` §7. Thay record tạm bằng `AuthDto`/`FriendDto` trong `common` (PR #15–#16); `FriendApi` lệch nhiều nhất: danh sách phải đọc dạng trang, `FRIEND_REQUEST_CANCEL` không tồn tại, `RESPOND` dùng `requestId` + `action`, `GET_FRIEND_REQUESTS` bắt buộc `direction` | sớm | ✅ 12/12: `AuthApi` (`050c086`), S09 (`af0ebf3`), `FriendApi` (`be60ec0`), `ChatApi` (`8b449ab`) theo protocol thật, nằm trong #18–#21; chạy với server thật ở T15 |
| T3 | Gửi Minh định dạng byte của `CryptoUtil` (khóa công khai, khóa bọc, ciphertext) để server lưu đúng. **Phạm vi mới (Q8, xem M9):** server dùng `CryptoUtil` trong `common` để tự bọc khóa nhóm, nên chỉ cần chốt 1 lần với Minh: AAD (đề xuất không dùng), `version = 1`, giới hạn byte. **Không làm:** viết lại `e2ee-client.md`; định dạng chỉ ghi thêm 1 đoạn vào `protocol.md` đợt 3 trong PR M9 | 13/12 | 🔄 12/12 đã gửi ở [comment #22](https://github.com/PandMin426/java-chat-system/pull/22#issuecomment-7652988581) (publicKey 294 B, wrappedKey 256 B, ciphertext = IV 12 B ‖ GCM ‖ tag 16 B); chờ Minh xác nhận |
| T4 | Đồng bộ `error.field` vào Claude Doc (Minh nhờ; PR #12 mới sửa roadmap) | sớm | ✅ theo `work-log.md` (30/11 20:55): Claude Doc rev 187→189 đã thêm `error = {code, message, field?}` ở mục 4 |
| T5 | `TcpServerConnection` (bản thật: socket, thread đọc, map `reqId` → future) | 26/11 | ✅ 12/12 (`d33b113`, PR #17): `TcpServerConnection` + tự nối lại khi server đóng, `TcpServerConnectionTest` 8/8 |
| T6 | Banner D9 ở MainView (phần còn lại của `auth-ui` vòng 2) | 30/11 | ✅ push 06/12 (`6c9959d`), nằm trong PR #21 |
| T7 | Build thử `user.jar` (shade) 1 lần | ~~30/11~~ 14/12 | ➖ gộp vào T17: build thử 1 lần ngay khi #17 merge, chỉ để bắt sớm lỗi đóng gói JavaFX |
| T8 | `chat-1-1-ui` vòng 2 (Excel user 11.4–11.7, **1.5 điểm**). **Làm:** S04b chọn 1 hoặc vài tin → `HIDE_MESSAGES`; D03 → `CLEAR_HISTORY`; ô tìm trong hội thoại + S08 tìm trong tất cả (`SEARCH_MESSAGES` có/không `conversationId`, hiện trang đầu + `totalMatches`); bấm kết quả → mở hội thoại bằng `LOAD_AROUND`, cuộn tới tin đó (đề USR-11 mục C đòi "di chuyển đến đúng đoạn chat"); nút "Về tin mới nhất" tải lại `LOAD_HISTORY`. Làm trên mock trước, chạy thật khi có M6. **Không làm:** tô sáng/hiệu ứng, cuộn tải thêm hai chiều từ mốc, phân trang kết quả tìm | ~~01/12~~ 14/12 | ⬜ Trang làm cùng M6 (M6 đã chuyển sang Trang) |
| T9 | S03, khung AI, D02 (Excel user 3, 10, 11.8, **1.0 điểm**). **Làm:** S03 gửi `RESET_PASSWORD {email}`, lỗi theo `error.field`, xong về S01 (banner D9 có sẵn); khung AI ở S04 có 2 nút: "Sửa câu" (`LLM_REWRITE`, 3 `style` theo protocol) và "Gợi ý" (`LLM_SUGGEST`, bấm 1 gợi ý → điền vào ô soạn), 1 dòng báo nội dung sẽ gửi cho AI, khóa nút khi chờ; D02 chọn `reasons` theo enum protocol, ô "Chặn luôn" chỉ giữ nếu V1 đã có. **Không làm:** xử lý riêng `RATE_LIMITED` (dùng `ErrorText` chung), lưu lịch sử gợi ý, D02 ở chỗ khác ngoài khung chat 1-1 | ~~02/12~~ 15/12 | ⬜ Trang làm cùng M7; cần Q4, Q5 |
| T10 | `admin-user-mgmt` A1–A3: `Db`, `model/`, `AdminAuthDao` + S10, `UserDao` + S11/S11a/S11b/S11c, `LoginHistoryDao` + S12, `GroupDao` + S13 | 03/12 | ✅ 06/12: 9/9 tiêu chí của `plan.md` PASS trên PostgreSQL local, PR #23 (draft tới khi #14, #15, #17 merge) |
| T11 | `admin-spam` S14 (Excel admin 4.1–4.3, **0.75 điểm**). **Làm:** `SpamDao` theo Q07 (lọc khoảng ngày + tên đăng nhập, sắp xếp thời gian / tên đăng nhập, phân trang); "Bỏ qua" → DISMISSED; "Khóa tài khoản" dùng lại `UserDao.setLocked`, mọi báo cáo PENDING về user đó → RESOLVED trong cùng giao dịch, audit `USER_LOCKED` + `SPAM_RESOLVED`; sau commit gọi `KickClient.kick` 1 lần (nếu server có `ADMIN_KICK`), lỗi thì hiện 1 dòng báo. `KickClient` 1 kết nối ngắn/lệnh, dùng chung với T19. Test: `SpamDaoTest`, `KickClientTest` 2 ca (ACK, không có server), 1 ca màn hình S14. **Không làm** (cắt khỏi `plan.md` đang chờ duyệt ở `wt/admin-spam` trước khi duyệt): `operation_id` + chuỗi `CONTROL_*`, ghi chú kick + "Thử lại", đọc lại kick lỗi khi mở lại màn hình (bỏ bước 4), kick khi xóa mềm ở S11, `ADMIN_ONLINE_USERS` (badge Online + bộ lọc "Kết nối" ở S11) | ~~04/12~~ 14/12 | ⬜ `plan.md` viết 12/12, cần sửa theo phạm vi này rồi mới duyệt |
| T15 | Chạy lại toàn bộ UI với server thật, sửa chỗ lệch. **Làm:** sau mỗi lần merge (#17 → #21, M4–M9), chạy 2–3 UserApp + AdminApp trên `main` theo đúng các dòng Excel ở mục 1.5; lượt cuối gộp vào C9. **Không làm:** chạy riêng K1–K8 | 14 → 16/12 | ⬜ |
| T16 | Khung `BaoCao_V2` + ảnh. **Làm:** khung đủ 9 mục đề yêu cầu (đề 5.2.2); mỗi màn hình 1 ảnh chính (S01–S09, S10–S17, các dialog có dùng) trên dữ liệu demo M11, chụp sau khi đóng băng tối 16/12 (chụp tay, hoặc `ScreenshotTool` nếu chạy được ngay). **Không làm:** ảnh cho mọi trạng thái lỗi | ~~07/12~~ 17/12 | ⬜ |
| T17 | Build + HDSD + kịch bản video (gộp T7). **Làm:** `user.jar`, `admin.jar` (`UserLauncher`, `AdminLauncher`) chạy trên máy khác chỉ bằng cách sửa `config.properties`; **Hướng dẫn sử dụng** có hình, ghi thứ tự DB → `server.jar` → admin/user; kịch bản video đi **theo thứ tự các dòng Excel** (admin 1 → 9, user 1 → 12) để thầy dò từng dòng. **Không làm:** installer, script chạy ngoài 1 file `.bat` | ~~09/12~~ 17/12 | ⬜ |
| T18 | Review PR server của Minh trong 2 giờ | liên tục | ✅ đã review #14–#16 ngày 03/12, #24–#25 ngày 12/12; #14–#16 đã merge 12/12 |
| T19 | **Mới 12/12:** admin "Khởi tạo lại mật khẩu: random + gửi email" (Excel admin 1.5, **0.25 điểm**; D10 chỉ có cách admin tự gõ = dòng 1.4). **Làm:** S11c thêm nút "Gửi mật khẩu ngẫu nhiên qua email": `KickClient` (T11) gửi `RESET_PASSWORD {email của user}` tới ChatServer, server tự sinh mật khẩu, gửi mail, bật `must_change_password` (M7); thành công thì ghi audit `PASSWORD_RESET` như nút cũ. **Không làm:** SMTP riêng trong `admin.jar`, đổi D10 (nút tự gõ giữ nguyên) | 15/12 | ⬜ làm sau M7 + T11 (đều của Trang) |
| M6 | **Chuyển từ Minh 12/12 khuya.** Chat nâng cao (Excel user 11.4–11.7, **1.5 điểm**). **Làm:** `HIDE_MESSAGES`, `CLEAR_HISTORY` (chỉ phía mình, D25), `SEARCH_MESSAGES` (1 hội thoại hoặc mọi PRIVATE, D26), `LOAD_AROUND`; dùng lại Q01 trong `queries.sql` (đã viết sẵn cho HISTORY/SEARCH/AROUND). **Không làm:** tìm trong tin nhóm (ciphertext; protocol đã chốt chỉ PRIVATE, "nhiều người" = mọi chat 1-1) | ~~01/12~~ 14/12 | ⬜ Trang làm cùng T8, cần #24 merge; để trong handler/service riêng, không sửa `ChatHandler`/`ChatService` của M8, M9 |
| M7 | **Chuyển từ Minh 12/12 khuya.** Reset, AI, spam (Excel user 3, 10, 11.8 + admin 1.5 qua T19, **1.25 điểm**). **Làm:** `RESET_PASSWORD` đúng protocol (gửi mail trước, mail được chấp nhận mới ghi DB; T19 gọi lại đúng lệnh này); `LLM_REWRITE` + `LLM_SUGGEST` dùng chung 1 `LlmService`, chỉ khác prompt, timeout 15 giây (Excel ghi "chỉnh **và** gợi ý" nên giữ cả hai); `REPORT_SPAM` (đối phương đã gửi ≥ 1 tin, 1 PENDING mỗi chiều, `reasons` nối `"; "` vào `reason`, `blockUser` dùng lại logic `BLOCK_USER`). **Không làm:** `RATE_LIMITED` cho reset và LLM, hàng đợi/gửi lại mail, nhiều nhà cung cấp LLM | ~~02/12~~ 15/12 | ⬜ Trang làm cùng T9, T19; cần Q4, Q5 (Trang tự tạo Gmail App Password và API key) |
| M11 | **Chuyển từ Minh 12/12 khuya.** `demo_data.sql` + `create_db.sql`. **Làm:** đủ dữ liệu cho mọi dòng Excel: 10–15 user (1 bị khóa, 1 đã xóa), `created_at` rải 2 năm (biểu đồ dòng 6), `login_history` rải nhiều tháng (S17, biểu đồ dòng 9), quan hệ bạn bè có bạn của bạn (S16), vài hội thoại 1-1 có tin, 2–3 báo cáo spam PENDING, 2 nhóm chỉ có thành viên + admin (S13). Tin nhóm không seed (ciphertext phải do app tạo), nhóm để chat lúc quay video thì tạo bằng app. `create_db.sql` = `schema.sql` + `demo_data.sql` (Q9). **Không làm:** dữ liệu lớn, script sinh ngẫu nhiên | ~~06/12~~ 16/12 | ⬜ (`demo_data.sql` tối thiểu đã có từ M2); phần nhóm theo lệnh M8 của Minh |

### 1.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| M1 | `socket-server`: parent POM thêm module `src/server`, `ServerApp`, `ChatServer`, `Dispatcher`, `ClientSession`, `config.example.properties`, `.gitignore`, `common/protocol` (Request/Response/Push, `ErrorCode`, `JsonCodec`), kết nối DB `SELECT 1` | 26/11 | ✅ PR #14 merge 12/12 |
| M2 | `auth-server`: `REGISTER`, `LOGIN`, `LOGOUT`, `Passwords` (jBCrypt), `SessionRegistry` + `FORCE_LOGOUT`, `TestClient`, `demo_data.sql` tối thiểu | 27/11 | ✅ PR #15 merge 12/12 |
| M3 | `friend-server`: 9 command bạn bè/chặn + 3 push | 28/11 | ✅ PR #16 merge 12/12 (Trang gỡ xung đột với #15) |
| M4 | `chat-1-1-server`: `GET_CONVERSATIONS`, `OPEN_CONVERSATION`, `SEND_MESSAGE`, `MESSAGE_NEW`, `MARK_READ`, `LOAD_HISTORY` (Excel user 11.1–11.3, **2.5 điểm**, nặng nhất). Chỉ còn gỡ xung đột rồi merge, không thêm gì | ~~29/11~~ 13/12 | 🔄 PR #24 (base `main` từ 12/12), Trang đã review, không lỗi chặn merge; còn xung đột `work-log.md` |
| M5 | `UPDATE_PROFILE`, `CHANGE_PASSWORD` (trả `error.field`) (Excel user 2, 4, **0.75 điểm**). Chỉ sửa `birthDate` tương lai + gỡ xung đột | ~~30/11~~ 13/12 | 🔄 PR #25 (base `main` từ 12/12); còn chặn `birthDate` tương lai + xung đột `protocol.md`, `MessageType`, `AuthHandler`, `work-log.md` |
| M8 | `group-server` (Excel user 12.1–12.5, **1.5 điểm**, và dữ liệu thật cho admin 3.x; `ADMIN_KICK` cho 4.3). **Làm:** `GROUP_CREATE`, `GET_GROUP_MEMBERS`, `GROUP_RENAME`, `GROUP_ADD_MEMBER` (thành viên nào cũng thêm được, D32), `GROUP_SET_ADMIN`, `GROUP_REMOVE_MEMBER` (chỉ admin, không tự xóa mình); nhóm có trong `GET_CONVERSATIONS`/`LOAD_HISTORY`; `GROUP_CREATE` gọi `rotate` của M9 nên epoch ACTIVE ngay, không qua PENDING; `ADMIN_KICK` dùng lại `SessionRegistry` + `FORCE_LOGOUT` của M2. **Đề xuất:** hạ "≥ 2 người ngoài người tạo" xuống ≥ 1 theo đề ("tối thiểu một tên đăng nhập"), sửa 1 hằng số + `protocol.md`. **Không làm:** `GROUP_LEAVE`, `successorUserId`, đóng nhóm (D33, `GROUP_CLOSED`), `ADMIN_ONLINE_USERS`; push `GROUP_UPDATED`/`GROUP_REMOVED_YOU` chỉ làm nếu dư giờ. Sửa `protocol.md` cho các lệnh bỏ trong cùng PR | ~~03/12~~ 15/12 | ⚠️ chưa làm; Minh làm cùng T13 |
| M9 | `e2ee-server` (Excel user 12.6 phía server + 12.7). **Bắt buộc phải có** vì `schema.sql` không cho lưu tin GROUP dạng chữ thường (F22, F23). **Bản Q8 mới, giữ đúng schema:** `UPLOAD_PUBLIC_KEY` (1 thiết bị/tài khoản, đổi máy thì thu hồi máy cũ); hàm `rotate(conversationId)`: đóng epoch cũ, tạo epoch ACTIVE, sinh AES-256, bọc bằng khóa công khai thiết bị hiện tại của từng thành viên (`CryptoUtil` trong `common`), ghi `group_key_grants`, không lưu khóa thô; gọi khi tạo nhóm, thêm, xóa thành viên và khi một thành viên đổi thiết bị; `GET_KEY_GRANTS`; `SEND_MESSAGE` GROUP chỉ nhận ciphertext, kiểm epoch ACTIVE + grant; push `GROUP_KEY_ROTATED`. Kết quả: DB chỉ có ciphertext, thành viên mới không đọc được tin cũ. Báo cáo ghi rõ "khóa nhóm do server sinh, chưa đầu-cuối đúng nghĩa". **Không làm:** `GET_MEMBER_KEYS`, `UPLOAD_KEY_GRANTS`, PENDING + kích hoạt theo lô, epoch kẹt. SQL khóa từ báo cáo (D38): T11 tự viết, bỏ việc "đưa Trang" | ~~04/12~~ 16/12 | ⬜ Minh làm cùng T14; cần Minh đồng ý Q8 mới (C6) |
| M10 | ~~Xoay khóa + `GROUP_KEY_ROTATED`, D33 (chuyển quyền / đóng nhóm); đưa Trang SQL xóa mềm admin cuối~~ | — | ➖ cắt 12/12: xoay khóa đã nằm trong `rotate` của M9; D33 và xóa mềm admin cuối không có trong Excel lẫn đề |
| M12 | Báo cáo phần **Thiết kế CSDL**. **Làm:** ERD 15 bảng + bảng mô tả ngắn từng bảng + ràng buộc chính, lấy từ `docs/database/design-baseline.md`. **Không làm:** chép nguyên baseline | ~~07/12~~ 17/12 | ⬜ |
| M13 | `server.jar` + báo cáo **Thiết kế hệ thống**. **Làm:** `server.jar` chạy trên máy khác chỉ bằng cách sửa `config.properties`; sơ đồ 3 jar, dạng message, danh sách lệnh, các quyết định chính, có link `protocol.md` và Claude Doc D1–D43. **Không làm:** chép đủ bảng D1–D43, SD1–SD12 vào báo cáo | ~~09/12~~ 17/12 | ⬜ |
| M14 | FlowTest + ✅ `protocol.md`. **Làm:** mỗi miền mới 1 lớp test, ai viết server miền nào thì viết test miền đó: `HistoryFlowTest` + 1 lớp cho reset/LLM/spam dùng SMTP + LLM giả (Trang, theo M6, M7), `GroupFlowTest` có gửi tin mã hóa (Minh, theo M8, M9), mỗi lệnh 1 ca đúng + 1 ca bị từ chối. **Không làm:** test cho phần đã cắt, test tải | liên tục | 🔄 `AuthFlowTest` + `FriendFlowTest`, ✅ 12/41 lệnh (trong PR #15–#16) |
| M15 | Review các PR UI của Trang (khi Trang mở T1). Đang chặn khoảng 5.75 điểm phía user đã code xong | ~~ngay khi có PR~~ 13/12 | ⚠️ PR #17–#22 mở 06/12, đã tag Minh; 12/12 vẫn chưa có review nào, cả 6 PR đều mergeable |
| T12 | **Chuyển từ Trang 12/12 khuya.** `admin-stats` S15–S17 (Excel admin 5–9, **3.0 điểm**, không phụ thuộc ai). **Làm:** `StatsDao` dùng lại Q02, Q04, Q05, Q06 có sẵn trong `queries.sql`. S15: chọn khoảng ngày, sắp xếp tên / ngày tạo / email, lọc tên / email; biểu đồ đăng ký mới chọn năm, X = tháng (`MonthlyChart` có sẵn). S16: cột bạn trực tiếp + bạn của bạn (Q02 đã tính), sắp xếp tên / ngày tạo, lọc tên, lọc số bạn trực tiếp `=` / `<` / `>` số nhập. S17: chọn khoảng ngày, 3 cột mở app / số người chat / số nhóm chat, sắp xếp tên / ngày tạo, lọc tên, lọc "số lượng hoạt động" `=` / `<` / `>` (chốt = số lần mở app, ghi rõ trong HDSD vì đề chưa định nghĩa); biểu đồ hoạt động chọn năm, Y = số người có mở app (Q04). Test: `StatsDaoTest` 1–2 ca mỗi truy vấn trên `TestDb` + 1 ca màn hình. **Không làm:** gộp 2 biểu đồ, biểu đồ thêm, xuất file, chọn kiểu biểu đồ | ~~04/12~~ 14/12 | ⬜ làm ngay khi #23 merge: dùng `Db`, `MonthlyChart`, `TestDb` có sẵn; S15–S17 đang chạy `SampleData`, chỉ thay bằng `StatsDao` |
| T13 | **Chuyển từ Trang 12/12 khuya.** `group-ui` (Excel user 12.1–12.5 phía client + phần "tạo group" của 8.2, 9). **Làm:** D01 tạo nhóm (tên + chọn người qua `SEARCH_USERS`/danh sách bạn; mở từ S06, S07 hay dải online thì chọn sẵn người đó); S05: thành viên + nhãn admin (`GET_GROUP_MEMBERS`), đổi tên, thêm (D04), gán admin, xóa (nút chỉ hiện với admin, server vẫn chặn); nhóm hiện trong danh sách hội thoại, `MESSAGE_NEW` của nhóm vào S05; `DeviceKeyStore` (cặp RSA tạo 1 lần, lưu file theo tài khoản + `device_uid`) + `UPLOAD_PUBLIC_KEY` ngay sau `LOGIN`. **Không làm:** D06 chuyển quyền, nút rời nhóm, nhóm đã đóng; push `GROUP_UPDATED`/`GROUP_REMOVED_YOU` không bắt buộc (tải lại khi mở nhóm hoặc khi gặp `FORBIDDEN`) | ~~05/12~~ 15/12 | ⬜ Minh làm cùng M8; cần #17–#21 merge (D01, D04, S05 đang chạy `SampleData`) |
| T14 | **Chuyển từ Trang 12/12 khuya.** `e2ee-client` vòng 2 (Excel user 12.6 phía client + 12.7), **bản Q8 mới: server sinh và bọc khóa nhóm** (xem M9). **Làm:** `GroupKeyCache`: `GET_KEY_GRANTS(conversationId, epochId)` → mở bằng khóa riêng của thiết bị → giữ trong phiên; gửi: mã hóa AES-GCM bằng `CryptoUtil` với epoch hiện hành rồi `SEND_MESSAGE` GROUP; nhận và lịch sử: giải mã theo `epochId` từng tin, không có grant thì hiện "Không đọc được tin này"; `GROUP_KEY_ROTATED` hoặc `CONFLICT` khi gửi → lấy lại epoch, người dùng bấm gửi lại. **Không làm:** sinh/bọc/phát khóa nhóm phía client, `GET_MEMBER_KEYS`, `UPLOAD_KEY_GRANTS`, chờ epoch PENDING, `closedNote`, nhãn "Đã đóng" ở S13, SQL xóa mềm admin cuối (S11 xóa mềm giữ như T10; nhóm có thể còn lại không có admin, ghi vào phần hạn chế của báo cáo) | ~~06/12~~ 16/12 | ⬜ Minh làm cùng M9; dùng `CryptoUtil` ở #22 |

### 1.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| C1 | Chốt `protocol.md` đợt 1 / đợt 2 / đợt 3 | 26/11 · 30/11 · 03/12 | ✅ đã merge (PR #10); muốn đổi command thì sửa trong cùng PR |
| C2 | Chốt Q1 (JdbcTemplate), Q2 (DAO admin sang Trang), Q3 (số giờ/ngày) | 26/11 | ➖ bỏ 12/12: không có điểm, thực tế đã theo (Q1 = Spring `JdbcTemplate` ở PR #14, Q2 = AdminApp dùng JDBC); không cần ghi vào roadmap |
| C3 | Chốt Q4: 1 nhà cung cấp LLM có gói miễn phí, gọi HTTP/JSON, API key để trong `config.properties` (không đưa vào zip) | ~~29/11~~ 13/12 | ⚠️ chặn M7 (Excel 11.8); M7 giờ là của Trang nên Trang chọn nhà cung cấp và tạo key |
| C4 | Chốt Q5 (Gmail + App Password, Trang tạo vì M7 chuyển sang Trang), Q6 (lưu lý do spam) | ~~30/11~~ 13/12 | ⚠️ Q5 chặn M7, T9, T19. Q6 coi như đã chốt trong `protocol.md` (`reasons` theo enum, server nối `"; "` vào `reason`) |
| C5 | Q7 (admin reset mật khẩu bật `must_change_password`) | 02/12 | ✅ "Có" |
| C6 | Q8 (phạm vi mã hóa nhóm), Q9 (file nào trong `script/`) | ~~03/12 · 09/12~~ 13/12 | ⬜ đề xuất 12/12: **Q8 = server sinh khóa nhóm** mỗi lần đổi thành viên/thiết bị, bọc bằng khóa công khai thiết bị, client chỉ mở khóa + mã hóa/giải mã (chi tiết ở M9, T14); lý do: Excel 12.7 chỉ 0.25 điểm nhưng schema bắt tin nhóm phải mã hóa nên vẫn phải có bản tối thiểu. **Q9 = chỉ `create_db.sql`** (schema + demo) |
| C7 | Checkpoint 1: K1–K3 với 2 UserApp | 30/11 tối | ✅ 12/12: cắt giảm theo mục 1.5 (theo file tự đánh giá) thay cho bảng Cắt giảm của roadmap |
| C8 | Checkpoint 2 (K1–K6, K8), Checkpoint 3 (K7) | 05/12 · 06/12 | ➖ gộp vào T15 (chạy sau mỗi lần merge) và C9 |
| C9 | Bug bash. **Làm:** đi qua cả 68 dòng Excel ở mục 1.5 trên `main` + dữ liệu M11, mỗi người dò các dòng người kia làm (cột "Người làm" ở 1.5), ghi % luôn vào cột E của file Excel; sửa lỗi làm hỏng một dòng trước, lỗi giao diện nhỏ để sau. **Không làm:** chạy riêng K1–K8 và UC01–UC31 | ~~08/12~~ 17/12 sáng | ⬜ |
| C10 | Bài nộp. **Làm:** (1) video YouTube theo kịch bản T17; (2) `BaoCao_V2.pdf` đủ 9 mục của đề: thông tin nhóm, công việc từng người, bảng đóng góp (tổng 100), chức năng nổi bật (chỉ ghi phần chạy được: đá phiên realtime, nhảy tới tin, `CryptoUtil` RSA-OAEP + AES-GCM, LLM…), thiết kế hệ thống (M13), thiết kế CSDL (M12), HDSD có hình (T16, T17), link YouTube, link GitHub; (3) **file tự đánh giá = chính file Excel mẫu (thiếu = 0đ):** sheet "Thong tin nhom" (mã nhóm, email, điện thoại, 2 thành viên, % đóng góp tổng 100) + sheet "Tu danh gia" cột D (người làm, lấy từ cột "Người làm" ở 1.5) và E (% hoàn thành) đủ 68 dòng; ô E4, E5 trong mẫu đang có sẵn 100%, phải sửa theo thực tế; nộp đúng file mẫu, kèm PDF nếu muốn; (4) ảnh commit V2 của 2 người (ảnh V1 còn ở nhánh `docs/git-commit-history`, chưa merge) | 17/12 | ⬜ |
| C11 | Đóng zip đúng cây thư mục ở roadmap (`src/`, `release/` 3 jar + `config.properties`, `script/create_db.sql`, `git/`, 2 báo cáo); `config.properties` trong zip bỏ mật khẩu DB, App Password, API key, `admin.token`; mỗi người kiểm checklist 1 lần | 18/12 (nộp 19/12) | ⬜ |

### 1.5. Đối chiếu file tự đánh giá (Excel)

*Thêm 12/12 tối; cột "Người làm" thêm 12/12 khuya.* Nguồn: `docs/Bao cao tu danh gia 2025 (1).xlsx`, sheet "Tu danh gia". Tổng trọng số 19.75 (admin 7.75, user 12.0); điểm = max(10 − Σ trọng số × (1 − % hoàn thành), 0). Không có dòng cộng điểm làm thêm.

**Quy tắc phạm vi cho mọi việc còn lại:**
1. Dòng Excel nào cũng phải có ít nhất 1 luồng chạy được trên server thật; thiếu dòng nào bị trừ đủ trọng số dòng đó.
2. Không có trong Excel lẫn đề thì **không làm**: rời nhóm, chuyển quyền admin (D06), đóng nhóm (D33, `GROUP_CLOSED`, `closedNote`, nhãn "Đã đóng"), SQL xóa mềm admin cuối, phát khóa nhóm phía client (`GET_MEMBER_KEYS`, `UPLOAD_KEY_GRANTS`, PENDING), `ADMIN_ONLINE_USERS` (badge/bộ lọc Online ở S11), chuỗi `CONTROL_*` + "Thử lại" khi kick lỗi, `RATE_LIMITED`, tô sáng tin.
3. Đề có nhưng Excel không ghi riêng thì làm bản đơn giản nhất: nhảy tới tin (`LOAD_AROUND`, không tô sáng), cột "bạn của bạn" (Q02 đã có), 3 số liệu hoạt động ở S17.
4. Quy tắc đã chốt trong `protocol.md` (D1–D43) giữ nguyên, không viết lại. Lệnh/push bị cắt thì sửa `protocol.md` trong cùng PR.
5. Test: mỗi miền mới 1 FlowTest hoặc DaoTest, mỗi lệnh 1 ca đúng + 1 ca bị từ chối. Tài liệu AI: `plan.md` + 1 dòng `work-log.md`, `<feature>.md` ngắn.

| Dòng Excel | Trọng số | Việc | Người làm | Hiện trạng 12/12 |
|---|---|---|---|---|
| **Admin** 1.1 xem/lọc/sắp xếp người dùng · 1.2 thêm/sửa/xóa · 1.3 khóa/mở · 1.4 cập nhật mật khẩu · 1.6 lịch sử đăng nhập · 1.7 bạn bè | 2.25 | T10 | Trang | 🔄 code + test xong, PR #23 draft chờ #17 |
| Admin 1.5 khởi tạo lại mật khẩu random + gửi email | 0.25 | **T19** + M7 | Trang | ⬜ trước 12/12 chưa có việc nào |
| Admin 2 danh sách đăng nhập theo thời gian | 0.5 | T10 (S12) | Trang | 🔄 PR #23 |
| Admin 3.1–3.4 nhóm chat: sắp xếp, lọc, thành viên, admin | 1.0 | T10 (S13); dữ liệu từ M8, M11 | Trang | 🔄 PR #23 |
| Admin 4.1–4.3 báo cáo spam: sắp xếp, lọc, khóa | 0.75 | T11; báo cáo thật từ M7, kick từ M8 | Trang | ⬜ |
| Admin 5.1–5.2 đăng ký mới · 6 biểu đồ đăng ký theo năm | 1.0 | T12 (S15) | Minh | ⬜ |
| Admin 7.1–7.3 người dùng + số bạn bè | 0.75 | T12 (S16) | Minh | ⬜ |
| Admin 8.1–8.3 người dùng hoạt động · 9 biểu đồ hoạt động theo năm | 1.25 | T12 (S17) | Minh | ⬜ |
| **User** 1 đăng ký · 5 đăng nhập | 0.75 | M2 ✅ + #18 | Minh + Trang | 🔄 chờ merge #17, #18 |
| User 2 cập nhật thông tin · 4 cập nhật mật khẩu | 0.75 | M5 (#25) + #21 | Minh + Trang | 🔄 |
| User 3 khởi tạo lại mật khẩu qua email | 0.25 | M7 + T9 (S03) | Trang | ⬜ |
| User 6.1–6.4 bạn bè · 7.1–7.2 lời mời · 8.1 bạn online | 1.75 | M3 ✅ + #19 | Minh + Trang | 🔄 chờ merge #19 |
| User 8.2 từ bạn online: chat, tạo group, block · 9 tìm người rồi chat, tạo group | 1.0 | #19, #20 (chat, chặn) + T13 (tạo nhóm) | Minh + Trang (phần tạo nhóm: Minh) | 🔄 phần tạo nhóm chờ M8 |
| User 10 báo cáo spam | 0.25 | M7 + T9 (D02) | Trang | ⬜ |
| User 11.1 realtime · 11.2 offline · 11.3 lịch sử | 2.5 | M4 (#24) + #20 | Minh + Trang | 🔄 |
| User 11.4 xóa hết lịch sử · 11.5 xóa 1/vài dòng · 11.6 tìm với 1 người · 11.7 tìm với nhiều người | 1.5 | M6 + T8 | Trang | ⬜ |
| User 11.8 LLM chỉnh và gợi ý | 0.5 | M7 + T9 | Trang | ⬜ |
| User 12.1 tạo nhóm · 12.2 đổi tên · 12.3 thêm · 12.4 gán admin · 12.5 xóa thành viên | 1.5 | M8 + T13 | Minh | ⬜ |
| User 12.6 chat nhóm | 1.0 | M8 + M9 + T13 + T14 | Minh | ⬜ không tách được khỏi mã hóa (schema F22, F23) |
| User 12.7 mã hóa nhóm | 0.25 | M9 + T14 | Minh | ⬜ |

Code đã có (chờ merge / chạy thật): admin 3.75 + user 5.75 = **9.5 / 19.75**. Còn 10.25: T12 3.0, nhóm 2.75 + phần tạo nhóm ở 8.2, 9 (1.0), chat nâng cao 1.5, reset/AI/spam 1.0, T11 0.75, T19 0.25.

**Chia trọng số (12/12 khuya).** Dòng "Minh + Trang" chia đôi; 8.2, 9 tính cho Minh vì phần còn thiếu là tạo nhóm. Điểm nhóm = trọng số xong − 9.75: đủ hết = 10; thiếu ≤ 1.0 = từ 9 trở lên; mất cả nhóm chat (3.75) ≈ 6.25; dưới 9.75 = 0.

| | Đã có (sau khi merge) | Còn phải làm | Tổng cuối | Tỉ lệ |
|---|---|---|---|---|
| Trang | 6.625 (admin 3.75 + nửa của 5.75 dòng user làm chung) | 3.5 (user 11.4–11.8, 3, 10; admin 1.5, 4.1–4.3) | **10.125** | ≈ 51% |
| Minh | 2.875 (nửa của 5.75 dòng user làm chung) | 6.75 (admin 5–9 3.0; user 12.1–12.7 2.75; 8.2, 9 1.0) | **9.625** | ≈ 49% |

Muốn đúng 50/50: chuyển T19 (admin 1.5) sang Minh, mỗi người 9.875.

---

## 2. SEMINAR — Canteen Order (Java Servlet)

*Phần này cập nhật T2 07/12/2026 19:40, theo repo `seminar-java` (PR #1–#17, `main` = `f1c767a`, mọi nhánh trên `origin`).*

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
| Trang | Thêm Gson + jBCrypt vào `pom.xml` | `trang/add-gson-jbcrypt` | ➖ thừa: PR #7 của Minh thêm đúng 2 dependency này. Đã xóa nhánh 07/12 |
| Minh | File báo cáo Word: trang bìa + khung mục lục | Drive | 🔄 chưa có nội dung (chưa kiểm lại bản Drive) |
| Minh | SM1 + SM3: `web.xml` (`context-param` `canteenName`, `dbConfigPath`), `CanteenInfoServlet` khai báo bằng `web.xml`; `DatabaseContextListener` (HikariCP), `SessionCounterListener` | PR #5 | ✅ sửa theo review, merge 07/12 |
| Minh | SM2: `EncodingFilter`, `LoggingFilter`, `AuthFilter` (401 `AUTH_REQUIRED`) | PR #6 | ✅ merge 07/12 |
| Minh | SM4: Auth API 4 route đúng contract, remember-me băm SHA-256, kiểm `Origin`; `UserDao`, `AuthJson`, `AuthSessions`; thêm Gson + jBCrypt (xong SC0) | PR #7 | ✅ merge 07/12 (`AuthJson` đổi tên thành `JsonUtil`) |
| Minh | SM5: `auth.html`, `css/layout.css`, `css/auth.css`, `js/api.js`, `js/auth.js` | PR #8 | ✅ merge 07/12 |
| Minh | SM6: Cart API trên session (`CartServlet`, `CartRequest`, `CartDishDao`, `SessionCart`, `tests/cart_flow.py`); 07/12 sửa món bị xóa khỏi DB (`9d020c6`), chốt `synchronized (session)` | **PR #9** (`feat/servlet-cart`, base `main`) | ✅ Trang merge 07/12 19:39 (`f1c767a`) |
| Minh | SM7: log lifecycle `init`/`destroy`, `loadOnStartup`; `/hello/missing` forward sang trang lỗi, 404 chung cho cả app qua `web.xml`; `tests/hello_forward.py` | PR #10 | ✅ Minh tự merge 07/12 18:32; `hello_forward` 6/6 trên `main` |
| Trang | ST1–ST3: `Dish`, `DishSummary`, `DishDao`, `DishServlet` (`GET /api/dishes`, `GET /api/dishes/{id}`, 400/404/405 đúng contract); dùng `JsonUtil` (đã có `serializeNulls()`) | **PR #11** (`trang/dish-api`) | ✅ merge 07/12 (Minh), `tests/dish_flow.py` 4/4 trên `main` |
| Trang | ST4: `index.html` (thực đơn, lọc/tìm giữ trên URL) + `dish.html?id=`, `menu.css`, `menu.js`, `dish.js`, `shop.js`; `dishApi`, `cartApi.addItem` trong `api.js`. 13/13 test Playwright qua | PR #11 | ✅ merge 07/12. Playwright trên Edge 18/18 (desktop + mobile 390px) |
| Trang | ST5 phần 1 (06/12): `Order`, `OrderDao`, `OrderServlet`: `GET /api/orders/my` (mới nhất trước, tên + giá lấy từ dòng đơn), `PUT /api/orders/{id}/cancel` (UPDATE kèm điều kiện chủ đơn + `PENDING`, rồi trả 404/403/409 theo đúng thứ tự contract). Test trên Tomcat + Supabase: 401, 400, 403, 404, 405 + `Allow`, 409, 403 `ORIGIN_NOT_ALLOWED`, hủy thành công, 4 request hủy cùng lúc chỉ 1 cái `200` | **PR #12** (`trang/order-api`, commit `409331b`) | ✅ merge 07/12 (Minh đổi base sang `main`), `tests/order_flow.py` 5/5 trên `main` |
| Trang | ST7 (06/12): bản nháp **Chương 5 – Request và Response**: 5.1 đường đi của request (filter → `service()` → `doXxx`), 5.2 `HttpServletRequest` (path info, query, header, cookie, body JSON + UTF-8), 5.3 `HttpServletResponse` (status, header, commit/buffer, ghi JSON), 5.4 REST (method an toàn/idempotent, bảng mã trạng thái, dạng `data`/`error`), 5.5 code thật từ `DishServlet`, `OrderServlet`, `AuthServlet` (logout 303), 5.6 kiểm thử bằng curl + tóm tắt | [Claude Doc](https://claude.ai/artifact/7bQQgsEyJkPBvWkjRpjsAh); link trong `docs/bao-cao/chuong-5-request-response.txt` (**PR #16**, `trang/report-ch5`, base `main`) | 🔄 link đã vào `main` (#16 merge 07/12); chờ Minh ghép vào file Word |
| Trang | ST9 (06/12): bản nháp **Chương 11 – Ứng dụng Canteen Order**: 11.1 yêu cầu, 11.2 kiến trúc (sơ đồ Filter → Servlet → DAO → PostgreSQL, đường đi request hủy đơn, bảng package), 11.3 CSDL 4 bảng + quyết định thiết kế, 11.4 bảng 13 API + trạng thái, 11.5 code chính (`web.xml`, listener, `AuthFilter`, `signIn`, `DishServlet`/`DishDao`, hủy đơn + hoàn `stock`, `JsonUtil`, `api.js`, giỏ trong session + đặt đơn), 11.6 kết quả + bảng kiểm thử + 7 ảnh chụp màn hình, 11.7 hướng dẫn chạy + lỗi thường gặp. 07/12 cập nhật đủ giỏ + đặt đơn | [Claude Doc](https://claude.ai/artifact/ENiDMU4BQR2cwRoNfHnqDZ); link trong `docs/bao-cao/chuong-11-ung-dung-canteen-order.txt` (**PR #16**, `trang/report-ch5`, base `main`) | 🔄 link đã vào `main` (#16). Chờ Minh ghép. Còn 2 ảnh (tab Network, log Tomcat). Hủy đơn hoàn `stock` được giữ (#13 đã merge) → bỏ chữ "chờ Minh duyệt" ở 11.5.6 |
| Trang | ST6 phần 1 (06/12): `orders.html`, `orders.css`, `orders.js`; `ordersApi` trong `api.js`; `signInThenReturn` trong `shop.js` (khách hoặc session hết hạn → đăng nhập → mở lại đúng trang, không tự gửi lại lệnh hủy); header menu + chi tiết món có link "Đơn của tôi". Hủy qua hộp xác nhận (Giữ đơn / Xác nhận hủy, Esc = giữ); đơn đã bị hủy ở tab khác → báo 409 rồi tải lại. Test trên Chrome: 32/32 qua (gồm luồng thêm món cũ vẫn quay về đúng trang, mobile 390px không cuộn ngang) | PR #12 (commit `0532c5e`) | ✅ merge 07/12. Playwright trên Edge (desktop + mobile 390px): chưa đăng nhập → đăng nhập → quay lại đúng trang, đơn đã hủy không có nút hủy, không cuộn ngang |
| Trang | ST5 phần 2 (07/12): `POST /api/orders`: `OrderServlet.place` giữ `synchronized (session)` từ `SessionCart.snapshot` tới hết transaction, `clear` sau commit; `OrderDao.place` trừ `stock` (`UPDATE ... WHERE stock >= ? RETURNING name, price`, khóa theo id tăng dần), ghi `orders` + `order_items`, thiếu phần thì rollback → `409 DISH_UNAVAILABLE`; `GET /api/orders` → `405 Allow: POST`. Commit riêng `82a584d`: hủy đơn cộng lại `stock` trong cùng transaction. Test: `order_place_flow.py` 6/6 (lặp 4 lần), kiểm DB: đặt 3 bún chả + 2 trà đá → `stock` 12/98, hủy → 15/100; `order_flow` 5/5, `dish_flow` 4/4, `cart_flow` 4/4 | **PR #13** (`trang/place-order`, `0bd7a9c`, `82a584d`, `05098b1`) | ✅ merge 07/12 (kèm code Cart bản trước `9d020c6` của #9). `order_place_flow` 6/6 trên `main` |
| Trang | ST6 phần 2 (07/12): `cart.html`, `cart.css`, `cart.js`: mỗi dòng có giá hiện hành, ô số lượng 1–99 + "Cập nhật", "Xóa", thành tiền; tổng + "Đặt đơn" + "Chọn thêm món"; món hết → nhãn "Hết món", khóa "Đặt đơn"; một request một lúc, double-click chỉ 1 đơn; `201` → `orders.html` kèm thông báo; `409 DISH_UNAVAILABLE`/`400 CART_EMPTY`/`404 CART_ITEM_NOT_FOUND` → báo + tải lại giỏ; hết session → đăng nhập rồi quay lại, không tự gửi lại. Header mọi trang: link "Giỏ hàng" + số phần (`showCartCount`), `goWithFeedback` trong `shop.js`. Playwright Edge desktop 1280 + mobile 390: 44/44 | **PR #14** (`trang/cart-page`, `06a7a75`, `5942004`) | ✅ merge 07/12 |
| Trang | ST10 (06/12–07/12): Postman collection 52 request / 5 thư mục (Xác thực, Thực đơn, Giỏ hàng, Đơn hàng, Phân quyền), test status + `error.code` + cấu trúc `data` theo contract, script chung kiểm JSON UTF-8 + `no-store`; có ca đặt đơn không đủ phần → `409`, giỏ giữ nguyên. `docs/postman/README.md` ghi cách import, Newman, biến, kết quả. Newman trên WAR `trang/cart-page`: 52/52 request, 192/192 assertion, `stock` sau khi chạy đúng seed | **PR #15** (`trang/postman-collection`, `6ad2b31`, `37372f6`) | ✅ merge 07/12. Newman trên `main` + #9: 52/52 request, 192/192 assertion |

### 2.2. Chưa xong — Trang

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| ST5 | Order API phần 2: `POST /api/orders` (transaction, trừ `stock`, hết món thì `409 DISH_UNAVAILABLE` + rollback, `400 CART_EMPTY`, chỉ xóa giỏ sau commit) | 05/12 | ✅ 07/12 merge (PR #12, #13), hủy đơn hoàn `stock` được giữ |
| ST6 | FE phần 2: trang giỏ hàng (gọi Cart API của Minh), nút Đặt đơn, link "Giỏ hàng" + số món trên header | 05/12 | ✅ 07/12 merge (PR #12, #14) |
| ST8 | Review PR của Minh (filter, listener, Auth, Cart) | liên tục | 🔄 #5–#8 review 03/12, merge 07/12; #9, #10 review 07/12. #10 Minh đã tự merge. #9 merge 07/12 19:39 → ✅ hết PR chờ review |
| ST9 | Báo cáo **chương ứng dụng Canteen Order** (kế hoạch: Ch.11, file Word: Ch.12), gửi Minh ghép | 07/12 | ✅ 07/12 20:00: đủ 10 ảnh (thêm Network Headers/Response + log Tomcat), 11.5.6 và 11.6 cập nhật theo các PR đã merge. Chờ Minh ghép vào file Word |
| ST10 | Postman collection cho tất cả API, lưu vào `docs/postman/` | 09/12 | ✅ 07/12 merge (PR #15). Newman trên `main` + #9: 52/52 request, 192/192 assertion. README đã sửa thành `main` ở PR #18 |
| ST11 | Slide phần mình: Request/Response, REST, kết luận | 09/12 | 🔄 06/12: bản nháp 10 slide có ghi chú người nói trên [Claude Slides](https://claude.ai/artifact/FPCT29WhLU11ttPmFq6gE6) (xuất PPTX/PDF được); link ở `docs/slide/slide-trang-request-response-rest.txt` (PR #17 merge 07/12). Còn: ghép với slide của Minh (SM11); 07/12 19:30 Minh vẫn chưa có SM11 |
| ST12 | Luyện nói Request/Response + REST (4 phút), kết luận (2 phút), điều khiển demo (6 phút) | 10/12 | ⬜ Trang tự luyện. Ghi chú người nói có sẵn trong slide; kịch bản demo đã chạy thử 3 lần (xem SC4) |
| — | Khi #5–#8 merge: rebase + mở PR `trang/dish-api`, `trang/order-api`; xóa `trang/add-gson-jbcrypt` | — | ✅ 07/12: PR #11, PR #12, đã xóa nhánh |

### 2.3. Chưa xong — Minh

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SM1–SM5 | Xem 2.1 (PR #5–#8) | 02/12 | ✅ sửa theo review, merge 07/12 |
| SM6 | Cart API trên session: `GET /api/cart`, `POST /api/cart/items`, `PUT`/`DELETE /api/cart/items/{dishId}` | 05/12 | ✅ PR #9 merge 07/12 19:39 |
| SM7 | Log lifecycle `init`/`destroy`, `loadOnStartup`; forward sang trang lỗi | 05/12 | ✅ PR #10 merge 07/12 |
| SM8 | Báo cáo Chương 1–4, 6–10 (bản nháp) | 05/12 | ⚠️ chưa kiểm được |
| SM9 | Sửa mục lục file Word theo kế hoạch (bỏ "Các chủ đề nâng cao", đánh lại số chương) | sớm | ⬜ chưa kiểm được |
| SM10 | Ghép file báo cáo, định dạng, xuất PDF + DOCX | 09/12 | ⬜ |
| SM11 | Slide phần mình: mở đầu, Lifecycle, Session/Cookie, Filter/Listener | 09/12 | ⬜ 07/12 19:30 chưa có trên repo/PR |
| SM12 | Tạo GitHub Projects cho seminar | sớm | ⬜ |

### 2.4. Chưa xong — Làm chung

| # | Việc | Hạn | Trạng thái |
|---|---|---|---|
| SC0 | Thêm dependency vào `pom.xml`: PostgreSQL JDBC, HikariCP, Gson, jBCrypt | ngay | ✅ PR #4 + PR #7 |
| SC1 | Mốc 1: schema DB + bảng API + mẫu JSON | 28/11 | ✅ merge 30/11 |
| SC2 | Mốc 2: đăng nhập → xem menu chạy thật từ FE xuống DB, các filter chạy | 02/12 | ✅ 07/12 (#5–#8, #11) |
| SC3 | Mốc 3: đủ MVP, báo cáo lý thuyết xong bản nháp | 05/12 | ⚠️ code MVP ✅ trên `main` 07/12 (#9 merge 19:39). Báo cáo lý thuyết của Minh (SM8) chưa kiểm được |
| SC4 | Test, sửa lỗi, tổng duyệt 2 lần theo kịch bản demo 7 bước | 06/12–09/12 | 🔄 07/12 tổng duyệt tự động 2 lần, 17/17 mỗi lần (Trang, bản `trang/cart-page`); 19:30 `main` + #9 qua đủ test API + Newman. Còn: chạy lại seed (Trang tự chạy, DB đang có 26 đơn đã hủy), tổng duyệt người thật cả 2 người trên `main` (đã có #9). Trước demo: khởi động lại Tomcat, ở bước 4 đăng xuất trình duyệt thứ hai |
| SC5 | Quay video demo dự phòng 3–5 phút | 09/12 | 🔄 07/12 bản không lời 3:24 (`Seminar/video/demo-backup-2026-12-07.mp4`). Nếu cần lời thuyết minh thì quay lại hoặc lồng tiếng |
| SC6 | Báo cáo: lời cảm ơn, tổng quan, chương kết luận, tài liệu tham khảo, phụ lục; điền họ tên + MSSV Trang ở trang bìa và bảng phân công | 09/12 | 🔄 07/12 đã điền họ tên + MSSV Trang vào file Word trong máy (bìa + bảng phân công). MSSV Minh trong sheet lớp ghi `241272003` (9 số, có vẻ sai) → để trống, hỏi Minh. 07/12 20:20: điền công việc cả hai + mức độ của Trang. Còn: mức độ của Minh, % đóng góp (hai người chốt), lời cảm ơn, kết luận, tài liệu tham khảo |
| SC7 | Mốc 4 — checklist nộp: README hướng dẫn chạy · file SQL · Postman collection · báo cáo PDF + DOCX · slide PPTX + PDF · video · bảng phân công + mức độ hoàn thành | 09/12 | 🔄 07/12 kiểm: ✅ file SQL (`main`); ✅ README (PR #18, Minh merge 07/12 20:08); file Word báo cáo đã lên repo `docs/bao-cao/` (`cfc430b`); ✅ Postman (`main`); 🔄 video (bản dự phòng không lời); ⬜ báo cáo PDF + DOCX (chờ Minh ghép, Ch.5 + Ch.11 xong); ⬜ slide PPTX + PDF (phần Trang xong, chờ SM11); 🔄 bảng phân công (đã có công việc, chờ chốt % và mức độ của Minh) |
| SC8 | Chạy thử demo trên laptop mang lên lớp (cả 2 máy) | 09/12 | ⬜ |

---

## 3. Nên làm ngay (thứ tự gợi ý)

**Final — xếp lại 12/12 khuya theo cách chia trọn gói (nộp 19/12).** Nguyên tắc: merge trước những dòng đã có code, rồi dòng nhiều điểm tự làm được, rồi các dòng cần server. Không bỏ dòng Excel nào; trễ thì cắt độ sâu theo danh sách bên dưới. Phạm vi từng việc ở 1.2–1.4, đối chiếu dòng ở 1.5.

| Ngày | 🟠 Trang | 🔵 Minh | Dòng Excel mở ra |
|---|---|---|---|
| 13/12 (CN) | Merge #17 → #21 theo thứ tự khi có review, rồi #22, chuyển #23 sang Ready rồi merge. Chốt với Minh: C3 (Q4), C4 (Q5), C6 (Q8 bản server sinh khóa, Q9), T3, cách chia 12/12 khuya, ngưỡng tạo nhóm ≥ 1 → sửa `plan.md` T11 theo 1.2 | **M15** review #17 → #23 → gỡ xung đột, merge **M4** (#24); sửa `birthDate`, gỡ xung đột, merge **M5** (#25) | 9.5 trọng số đã có code |
| 14/12 (T2) | **M6** + **T8** (cần #24) → build thử `user.jar` (T7) → T15 lượt 1 | **T12** S15–S17 (cần #23) → bắt đầu **M8** | admin 5–9 (3.0), user 11.4–11.7 (1.5) |
| 15/12 (T3) | **M7** + **T9** → **T11** → **T19** | **M8** + **T13** | user 3, 10, 11.8, admin 1.5, 4.1–4.3, user 12.1–12.5, 8.2, 9 |
| 16/12 (T4) | **M11** → T15 lượt 2; rảnh thì đỡ Minh phần T14 | **M9** + **T14**. **Tối 16/12 đóng băng tính năng** | user 12.6, 12.7 |
| 17/12 (T5) | **C9** sáng (dò các dòng của Minh) → **T16**, **T17** → **C10** | **C9** sáng (dò các dòng của Trang) → **M12**, **M13** (`server.jar`) → **C10** | — |
| 18/12 (T6) | **C11** | **C11** | — |

**Tránh đụng code nhau:** M6 để trong handler/service riêng; nhánh `SEND_MESSAGE` GROUP trong `ChatService` chỉ Minh sửa. UI: Trang sửa `ChatController`, `SearchMessagesController`, `ForgotPasswordController`, `ReportSpamController`; Minh sửa `GroupChatController`, `CreateGroupController`, `AddMemberController`. `MessageType` và `protocol.md` thì merge sớm, merge thường xuyên. PR mới của ai thì người kia review trong ngày.

**Thứ tự cắt nếu trễ** (cắt mục trên trước; mỗi mục chỉ mất một phần dòng):
1. Push `GROUP_UPDATED`/`GROUP_REMOVED_YOU` (client tải lại khi mở nhóm).
2. `blockUser` trong D02; "Về tin mới nhất" sau khi nhảy tới tin (mở lại hội thoại là đủ).
3. `LOAD_AROUND`: bấm kết quả tìm chỉ mở hội thoại (mất một phần 11.6, 11.7 theo đề).
4. `LLM_SUGGEST` (mất khoảng nửa dòng 11.8).
5. T19 (admin 1.5, 0.25).
6. Kick sau khi khóa (T11 + `ADMIN_KICK`): chỉ khóa trong DB, user bị chặn ở lần đăng nhập sau.

**Không cắt:** merge chuỗi PR (≈ 9.5 điểm), T12 (3.0), nhóm + mã hóa bản server (2.75).

1. **Minh – Final:** 13/12 review chuỗi #17 → #21 và #22 (M15), gỡ xung đột và merge #24, #25 (sửa `birthDate` ở #25). Đồng ý hoặc góp ý cách chia 12/12 khuya (nhận T12, T13, T14; giao M6, M7, M11 cho Trang) và phạm vi mới của M8, M9, M10 (1.3). ~~Sửa #14–#16~~ ✅ đã merge 12/12.
2. **Trang – Final:** merge #17 → #21 theo thứ tự khi có review, rồi #22, #23. Sau đó M6 + T8 → M7 + T9 → T11 (`plan.md` đã cắt) → T19 → M11. ~~T5, T2~~ ✅ 12/12.
3. **Minh – Final:** sau #24, #25 là T12 trước (3.0 điểm, chỉ cần #23), rồi M8 + T13 → M9 + T14. Nhóm chat (3.75) là đường găng tới hạn 19/12, nên bắt đầu M8 xen với T12, không dồn tới 16/12.
4. **Cả hai – Final:** 13/12 chốt Q4, Q5, Q8, Q9 (C3, C4, C6). Q1–Q3, Q6 không cần chốt thêm (C2, C4).
5. **Seminar (07/12 tối):** ~~merge #9~~ ✅ 19:39. Trang: chạy lại seed, chụp 2 ảnh còn thiếu cho Chương 11 và sửa 11.4/11.5.6/11.6 theo các PR đã merge, viết README hướng dẫn chạy cả app (SC7), điền bảng phân công (SC6). Minh: slide SM11 (để ghép với ST11), báo cáo SM8–SM10. Cả hai: tổng duyệt người thật trên `main` + chạy thử trên laptop (SC4, SC8) trước 09/12.
