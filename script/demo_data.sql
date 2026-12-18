-- Demo data for an EMPTY database initialized with script/schema.sql (M11).
-- Run once; to reload, drop and recreate the database, then run schema.sql and
-- this file again (or script/create_db.sql, which holds both).
-- Dates are fixed (latest messages 10-17/12/2026) so screenshots match the report.
-- Every password is real BCrypt for the pair below. The admin is for AdminApp.
-- demo_admin  / DemoAdmin2026   system ADMIN
-- demo_an     / DemoAn2026      main account for the video
-- demo_binh   / DemoBinh2026
-- demo_chi    / DemoChi2026
-- demo_dung   / DemoDung2026
-- demo_giang  / DemoGiang2026
-- demo_hai    / DemoHai2026     LOCKED after two spam reports
-- demo_khanh  / DemoKhanh2026
-- demo_linh   / DemoLinh2026
-- demo_nam    / DemoNam2026     created by the admin (INTERNAL)
-- demo_phuong / DemoPhuong2026
-- demo_quan   / DemoQuan2026    soft-deleted by the admin
-- demo_son    / DemoSon2026
-- demo_tam    / DemoTam2026     sends spam; reported, still PENDING
-- Group chats are seeded with members only: group messages are ciphertext that
-- only the app can make, and key epochs start when members log in.
BEGIN;

DO $guard$
BEGIN
    IF EXISTS (SELECT 1 FROM users) THEN
        RAISE EXCEPTION 'demo_data.sql needs an empty database right after schema.sql; drop and recreate it to reload';
    END IF;
END;
$guard$;

-- Explicit IDs keep the rows below readable. Sequences are aligned at the end.
-- created_at spans 2025-2026 for the S15 registration chart.
INSERT INTO users (user_id, username, email, password_hash, full_name, address, birth_date, gender,
                   system_role, account_status, registration_source, created_at, deleted_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'demo_admin', 'demo_admin@example.test',
 '$2a$10$ox2m2PORaWddZelqZN05EenO53b37wPkdd4.9MqiQGt9wGeaJE2.u',
 'Quản trị Demo', NULL, NULL, NULL,
 'ADMIN', 'ACTIVE', 'INTERNAL', '2025-01-06 08:30+07', NULL),
(2, 'demo_an', 'demo_an@example.test',
 '$2a$10$aVie9tZqfihuFpC6NNlN5u/kaOTXcMIkJ2LJ9F3dgGJAu2yMdbU/W',
 'Nguyễn Văn An', '227 Nguyễn Văn Cừ, Quận 5, TP.HCM', '2004-03-12', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-02-14 19:20+07', NULL),
(3, 'demo_binh', 'demo_binh@example.test',
 '$2a$10$6q4wLgLaszw1ZNCiPxgtMO6a/hdUarCRA4VTkN9OsqrS2avyGySA.',
 'Trần Gia Bình', '12 Lê Lợi, Quận 1, TP.HCM', '2004-07-25', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-03-21 10:05+07', NULL),
(4, 'demo_chi', 'demo_chi@example.test',
 '$2a$10$Tpj6TqaQgUvz7SxjiGdRuON/GqXAczlrcudU3AxDMOWnlOc5jX5rK',
 'Lê Mai Chi', '45 Trần Hưng Đạo, Quận 5, TP.HCM', '2004-11-02', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-05-09 21:40+07', NULL),
(5, 'demo_dung', 'demo_dung@example.test',
 '$2a$10$.06KFZUOopCWUTX9cNEk5ewiA6xdTTqB0dSU1DCKGjUjPL/oxx4gu',
 'Phạm Tiến Dũng', '8 Võ Văn Ngân, TP. Thủ Đức', '2003-09-18', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-07-18 14:15+07', NULL),
(6, 'demo_giang', 'demo_giang@example.test',
 '$2a$10$HPVFskXw8Ap1xpCSS0ii7.7RLScsvviXNk2z0WY.KbwphqwKE1OSi',
 'Võ Hương Giang', '102 Phan Đăng Lưu, Bình Thạnh, TP.HCM', '2004-01-30', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2025-09-02 09:00+07', NULL),
(7, 'demo_hai', 'demo_hai@example.test',
 '$2a$10$qV5I7WVBv9IX75NqVoo4gOKAzBa6haXHU9cOiVW36.b8FBYRYdqvO',
 'Đặng Minh Hải', 'Biên Hòa, Đồng Nai', '2002-05-06', 'Nam',
 'USER', 'LOCKED', 'SELF_REGISTERED', '2025-11-25 23:10+07', NULL),
(8, 'demo_khanh', 'demo_khanh@example.test',
 '$2a$10$bHQLPXSOyVU81W.4qKLqte0okZO.Gwn5LFflbzNxIgGBoEWHGuBYC',
 'Bùi Ngọc Khánh', '33 Hai Bà Trưng, Quận 3, TP.HCM', '2005-02-14', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-01-12 16:45+07', NULL),
(9, 'demo_linh', 'demo_linh@example.test',
 '$2a$10$VK19Yh20SF1XvhdA/ePJYe7bWSHxqeSmmDtJVzkeBTtr7Gltwhpde',
 'Hoàng Diệu Linh', 'Dĩ An, Bình Dương', '2004-08-08', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-02-27 20:30+07', NULL),
(10, 'demo_nam', 'demo_nam@example.test',
 '$2a$10$qCym.T55pF3hk3JVJ3t4RuiEKSe28BcZDmQ8N1gLKJp7cqqJUhiwG',
 'Đỗ Hoàng Nam', '56 Cách Mạng Tháng 8, Quận 10, TP.HCM', '2003-12-21', 'Nam',
 'USER', 'ACTIVE', 'INTERNAL', '2026-04-08 08:15+07', NULL),
(11, 'demo_phuong', 'demo_phuong@example.test',
 '$2a$10$YXrtCf5y0sDo7K5NterIr./R9Vph6IY8TwApK/Q8OmG2uXjbWZkEW',
 'Mai Thu Phương', 'Thủ Dầu Một, Bình Dương', '2004-06-01', 'Nữ',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-06-15 11:20+07', NULL),
(12, 'demo_quan', 'demo_quan@example.test',
 '$2a$10$uhPmj3PbZqypdEOyEKmTB.7yUosbpp49gmhLVXYnC6gh2VPKUc3VC',
 'Lý Minh Quân', 'Gò Vấp, TP.HCM', '2004-10-10', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-08-30 15:00+07', '2026-11-20 09:30+07'),
(13, 'demo_son', 'demo_son@example.test',
 '$2a$10$DHaUYZw8.Qvj3.o4fX19luZTJ7IxENT8/7bsmkgsISNValOZGUT.e',
 'Trịnh Hải Sơn', 'Tân Bình, TP.HCM', '2005-04-22', 'Nam',
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-10-05 18:00+07', NULL),
(14, 'demo_tam', 'demo_tam@example.test',
 '$2a$10$CgBG0sUJ9nBH/HJ.jFlmLuyRSSGSddeVOrX292VPCI4HLiO91hDwS',
 'Ngô Thanh Tâm', NULL, NULL, NULL,
 'USER', 'ACTIVE', 'SELF_REGISTERED', '2026-12-03 22:05+07', NULL);

-- UserApp logins for S12 and the S17 chart: 1-3 a month in about three of four
-- months of each user's lifetime, from created_at until now, the lock or the delete.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT u.user_id, l.at, u.username, u.full_name, ('192.168.1.' || (10 + u.user_id))::inet
FROM users u
CROSS JOIN generate_series(timestamp '2025-01-01', timestamp '2026-12-01', interval '1 month') AS m(month)
CROSS JOIN LATERAL (
    SELECT ((extract(year FROM m.month) - 2025) * 12 + extract(month FROM m.month) - 1)::int AS idx
) i
CROSS JOIN LATERAL generate_series(1, 1 + (u.user_id + i.idx) % 3) AS k(n)
CROSS JOIN LATERAL (
    SELECT (m.month
            + make_interval(days => ((u.user_id * 7 + k.n * 9 + i.idx * 5) % 27)::int)
            + make_interval(mins => (420 + (u.user_id * 37 + k.n * 53) % 900)::int))
           AT TIME ZONE 'Asia/Ho_Chi_Minh' AS at
) l
WHERE u.system_role = 'USER'
  AND (u.user_id * 3 + i.idx) % 4 <> 0
  AND l.at > u.created_at
  AND l.at < COALESCE(u.deleted_at,
                      CASE WHEN u.account_status = 'LOCKED' THEN timestamptz '2025-12-04 09:00+07' END,
                      timestamptz '2026-12-17 06:00+07');

-- Today's logins so S12 and S17 have something for 17/12.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT user_id, at, username, full_name, ('192.168.1.' || (10 + user_id))::inet
FROM users JOIN (VALUES
    (2, timestamptz '2026-12-17 07:10+07'), (3, '2026-12-17 08:20+07'),
    (4, '2026-12-17 09:05+07'), (5, '2026-12-17 06:55+07'), (13, '2026-12-17 10:30+07')
) AS t(user_id, at) USING (user_id);

-- demo_an's friends (binh, chi, dung, giang, deleted quan) have friends of their
-- own, so S16 shows friends of friends. demo_hai is binh's friend.
INSERT INTO friendships (user_low_id, user_high_id, created_at) VALUES
(2, 3, '2025-03-25 21:00+07'),
(2, 4, '2025-05-12 19:50+07'),
(2, 5, '2025-07-20 17:30+07'),
(2, 6, '2025-09-05 12:00+07'),
(2, 12, '2026-09-02 20:00+07'),
(3, 4, '2025-05-15 08:00+07'),
(3, 7, '2025-12-01 10:00+07'),
(3, 8, '2026-01-20 13:00+07'),
(4, 9, '2026-03-01 21:15+07'),
(5, 10, '2026-04-10 08:30+07'),
(6, 9, '2026-03-10 18:00+07'),
(6, 11, '2026-06-20 09:45+07'),
(8, 9, '2026-03-05 16:20+07'),
(9, 13, '2026-10-07 19:00+07'),
(11, 13, '2026-10-09 22:10+07');

-- Two invitations waiting for demo_an and one sent by demo_an.
INSERT INTO friend_requests (sender_id, recipient_id, status, requested_at) VALUES
(14, 2, 'PENDING', '2026-12-04 22:00+07'),
(13, 2, 'PENDING', '2026-12-12 18:40+07'),
(2, 8, 'PENDING', '2026-12-15 20:15+07');

-- PRIVATE conversations 1-10, GROUP conversations 11-12.
INSERT INTO conversations (conversation_id, conversation_type, created_by_user_id,
                           private_user_low_id, private_user_high_id, group_name, created_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 'PRIVATE', 3, 2, 3, NULL, '2025-03-25 21:05+07'),
(2, 'PRIVATE', 4, 2, 4, NULL, '2025-05-12 20:00+07'),
(3, 'PRIVATE', 5, 2, 5, NULL, '2025-07-21 09:00+07'),
(4, 'PRIVATE', 14, 2, 14, NULL, '2026-12-04 22:10+07'),
(5, 'PRIVATE', 14, 3, 14, NULL, '2026-12-04 22:11+07'),
(6, 'PRIVATE', 14, 8, 14, NULL, '2026-12-05 08:02+07'),
(7, 'PRIVATE', 7, 4, 7, NULL, '2025-12-02 21:00+07'),
(8, 'PRIVATE', 7, 6, 7, NULL, '2025-12-03 21:05+07'),
(9, 'PRIVATE', 10, 9, 10, NULL, '2026-11-28 20:00+07'),
(10, 'PRIVATE', 10, 5, 10, NULL, '2026-04-10 09:00+07'),
(11, 'GROUP', 2, NULL, NULL, 'Nhóm đồ án Java', '2026-11-20 20:00+07'),
(12, 'GROUP', 6, NULL, NULL, 'CLB Guitar cuối tuần', '2026-10-10 19:00+07');

INSERT INTO conversation_members (conversation_id, user_id, member_created_at)
SELECT conversation_id, user_id, joined_at FROM (VALUES
    (1, 2, timestamptz '2025-03-25 21:05+07'), (1, 3, '2025-03-25 21:05+07'),
    (2, 2, '2025-05-12 20:00+07'), (2, 4, '2025-05-12 20:00+07'),
    (3, 2, '2025-07-21 09:00+07'), (3, 5, '2025-07-21 09:00+07'),
    (4, 2, '2026-12-04 22:10+07'), (4, 14, '2026-12-04 22:10+07'),
    (5, 3, '2026-12-04 22:11+07'), (5, 14, '2026-12-04 22:11+07'),
    (6, 8, '2026-12-05 08:02+07'), (6, 14, '2026-12-05 08:02+07'),
    (7, 4, '2025-12-02 21:00+07'), (7, 7, '2025-12-02 21:00+07'),
    (8, 6, '2025-12-03 21:05+07'), (8, 7, '2025-12-03 21:05+07'),
    (9, 9, '2026-11-28 20:00+07'), (9, 10, '2026-11-28 20:00+07'),
    (10, 5, '2026-04-10 09:00+07'), (10, 10, '2026-04-10 09:00+07'),
    (11, 2, '2026-11-20 20:00+07'), (11, 3, '2026-11-20 20:00+07'),
    (11, 4, '2026-11-20 20:00+07'), (11, 5, '2026-11-20 20:00+07'),
    (12, 6, '2026-10-10 19:00+07'), (12, 9, '2026-10-10 19:00+07'),
    (12, 11, '2026-10-10 19:00+07'), (12, 13, '2026-10-10 19:00+07'),
    (12, 8, '2026-11-02 18:30+07')
) AS m(conversation_id, user_id, joined_at);

-- One period per member. PRIVATE: 2k-1 = low user, 2k = high user of conversation k.
-- demo_khanh joined group 12 later; demo_linh was made its second admin.
INSERT INTO membership_periods (period_id, conversation_id, user_id, conversation_type, group_role, joined_at)
OVERRIDING SYSTEM VALUE VALUES
(1, 1, 2, 'PRIVATE', 'MEMBER', '2025-03-25 21:05+07'),
(2, 1, 3, 'PRIVATE', 'MEMBER', '2025-03-25 21:05+07'),
(3, 2, 2, 'PRIVATE', 'MEMBER', '2025-05-12 20:00+07'),
(4, 2, 4, 'PRIVATE', 'MEMBER', '2025-05-12 20:00+07'),
(5, 3, 2, 'PRIVATE', 'MEMBER', '2025-07-21 09:00+07'),
(6, 3, 5, 'PRIVATE', 'MEMBER', '2025-07-21 09:00+07'),
(7, 4, 2, 'PRIVATE', 'MEMBER', '2026-12-04 22:10+07'),
(8, 4, 14, 'PRIVATE', 'MEMBER', '2026-12-04 22:10+07'),
(9, 5, 3, 'PRIVATE', 'MEMBER', '2026-12-04 22:11+07'),
(10, 5, 14, 'PRIVATE', 'MEMBER', '2026-12-04 22:11+07'),
(11, 6, 8, 'PRIVATE', 'MEMBER', '2026-12-05 08:02+07'),
(12, 6, 14, 'PRIVATE', 'MEMBER', '2026-12-05 08:02+07'),
(13, 7, 4, 'PRIVATE', 'MEMBER', '2025-12-02 21:00+07'),
(14, 7, 7, 'PRIVATE', 'MEMBER', '2025-12-02 21:00+07'),
(15, 8, 6, 'PRIVATE', 'MEMBER', '2025-12-03 21:05+07'),
(16, 8, 7, 'PRIVATE', 'MEMBER', '2025-12-03 21:05+07'),
(17, 9, 9, 'PRIVATE', 'MEMBER', '2026-11-28 20:00+07'),
(18, 9, 10, 'PRIVATE', 'MEMBER', '2026-11-28 20:00+07'),
(19, 10, 5, 'PRIVATE', 'MEMBER', '2026-04-10 09:00+07'),
(20, 10, 10, 'PRIVATE', 'MEMBER', '2026-04-10 09:00+07'),
(21, 11, 2, 'GROUP', 'ADMIN', '2026-11-20 20:00+07'),
(22, 11, 3, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(23, 11, 4, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(24, 11, 5, 'GROUP', 'MEMBER', '2026-11-20 20:00+07'),
(25, 12, 6, 'GROUP', 'ADMIN', '2026-10-10 19:00+07'),
(26, 12, 9, 'GROUP', 'ADMIN', '2026-10-10 19:00+07'),
(27, 12, 11, 'GROUP', 'MEMBER', '2026-10-10 19:00+07'),
(28, 12, 13, 'GROUP', 'MEMBER', '2026-10-10 19:00+07'),
(29, 12, 8, 'GROUP', 'MEMBER', '2026-11-02 18:30+07');

-- "báo cáo" appears in four chats for the search across conversations.
INSERT INTO messages (message_id, conversation_id, conversation_type, sender_user_id, sender_period_id,
                      sent_at, text_content)
OVERRIDING SYSTEM VALUE VALUES
-- 1: demo_an - demo_binh
(1, 1, 'PRIVATE', 3, 2, '2025-03-25 21:05+07', 'Chào An, mình là Bình lớp 24KTPM2 nè.'),
(2, 1, 'PRIVATE', 2, 1, '2025-03-25 21:07+07', 'Chào Bình! Kết bạn rồi nha.'),
(3, 1, 'PRIVATE', 3, 2, '2026-12-10 19:30+07', 'An ơi, tối nay họp nhóm đồ án Java lúc 9h nha.'),
(4, 1, 'PRIVATE', 2, 1, '2026-12-10 19:32+07', 'Ok, mình sẽ chuẩn bị phần chat 1-1.'),
(5, 1, 'PRIVATE', 3, 2, '2026-12-12 22:10+07', 'Bạn gửi mình file báo cáo tuần trước được không?'),
(6, 1, 'PRIVATE', 2, 1, '2026-12-12 22:12+07', 'Đây, mình gửi qua email rồi đó.'),
(7, 1, 'PRIVATE', 3, 2, '2026-12-15 08:45+07', 'Nhớ push code lên GitHub trước 12h trưa nha.'),
(8, 1, 'PRIVATE', 2, 1, '2026-12-15 08:47+07', 'Ừ, mình push xong rồi.'),
(9, 1, 'PRIVATE', 3, 2, '2026-12-16 21:00+07', 'Mai thuyết trình rồi, ngủ sớm nha!'),
-- 2: demo_an - demo_chi
(10, 2, 'PRIVATE', 4, 4, '2025-05-12 20:00+07', 'Hi An, cho mình xin slide môn Mạng máy tính với.'),
(11, 2, 'PRIVATE', 2, 3, '2025-05-12 20:03+07', 'Có liền nè.'),
(12, 2, 'PRIVATE', 4, 4, '2026-12-11 14:20+07', 'Phần báo cáo CSDL bạn viết tới đâu rồi?'),
(13, 2, 'PRIVATE', 2, 3, '2026-12-11 14:25+07', 'Còn mục sơ đồ ERD, tối nay xong.'),
(14, 2, 'PRIVATE', 4, 4, '2026-12-14 10:00+07', 'Mình sửa lỗi chính tả trong báo cáo rồi nha.'),
(15, 2, 'PRIVATE', 2, 3, '2026-12-14 10:02+07', 'Cảm ơn Chi nhiều!'),
-- 3: demo_an - demo_dung; 18-20 arrived while demo_an was offline
(16, 3, 'PRIVATE', 5, 6, '2025-07-21 09:00+07', 'An ơi, chiều nay đá banh không?'),
(17, 3, 'PRIVATE', 2, 5, '2025-07-21 09:10+07', 'Có, 5h sân trường nha.'),
(18, 3, 'PRIVATE', 5, 6, '2026-12-16 23:15+07', 'Ê An, mai đi ăn sáng trước giờ thi không?'),
(19, 3, 'PRIVATE', 5, 6, '2026-12-16 23:16+07', 'Mình đợi ở căn tin lúc 6h30 nhé.'),
(20, 3, 'PRIVATE', 5, 6, '2026-12-17 07:05+07', 'Nhớ đem theo báo cáo in sẵn nha.'),
-- 4-6: demo_tam spams demo_an, demo_binh, demo_khanh
(21, 4, 'PRIVATE', 14, 8, '2026-12-04 22:10+07', 'Chào bạn! Nhận ngay voucher 500K, bấm link: bit.ly/qua-tang-free'),
(22, 4, 'PRIVATE', 14, 8, '2026-12-05 08:00+07', 'Cơ hội cuối cùng, chỉ còn hôm nay!!!'),
(23, 5, 'PRIVATE', 14, 10, '2026-12-04 22:11+07', 'Chào bạn! Nhận ngay voucher 500K, bấm link: bit.ly/qua-tang-free'),
(24, 5, 'PRIVATE', 14, 10, '2026-12-05 08:01+07', 'Cơ hội cuối cùng, chỉ còn hôm nay!!!'),
(25, 6, 'PRIVATE', 14, 12, '2026-12-05 08:02+07', 'Bạn ơi đầu tư 1 lời 10, inbox mình nhé.'),
-- 7-8: demo_hai spams demo_chi and demo_giang (locked on 04/12/2025)
(26, 7, 'PRIVATE', 7, 14, '2025-12-02 21:00+07', 'Cần tiền gấp? Vay nhanh không cần giấy tờ, gọi ngay!'),
(27, 7, 'PRIVATE', 7, 14, '2025-12-03 21:00+07', 'Vay nhanh lãi thấp, liên hệ ngay!'),
(28, 8, 'PRIVATE', 7, 16, '2025-12-03 21:05+07', 'Vay nhanh lãi thấp, liên hệ ngay!'),
-- 9: demo_linh - demo_nam
(29, 9, 'PRIVATE', 10, 18, '2026-11-28 20:00+07', 'Linh ơi mua khóa học IELTS giảm 70% không?'),
(30, 9, 'PRIVATE', 10, 18, '2026-11-28 20:01+07', 'Mua 1 tặng 1 nè, chốt đơn liền!'),
(31, 9, 'PRIVATE', 9, 17, '2026-11-28 20:30+07', 'Mình không có nhu cầu, đừng nhắn nữa nha.'),
(32, 9, 'PRIVATE', 10, 18, '2026-11-29 07:00+07', 'Khóa học còn 3 suất cuối nè Linh ơi.'),
-- 10: demo_dung - demo_nam
(33, 10, 'PRIVATE', 10, 20, '2026-04-10 09:00+07', 'Dũng ơi, cuối tuần qua nhà mình học nhóm nha.'),
(34, 10, 'PRIVATE', 5, 19, '2026-04-10 09:05+07', 'Ok Nam.'),
(35, 10, 'PRIVATE', 10, 20, '2026-12-01 21:00+07', 'Ê cho mình mượn 50k, mai trả nha.'),
(36, 10, 'PRIVATE', 5, 19, '2026-12-01 21:02+07', 'Lại nữa hả, mình báo cáo bạn với admin bây giờ :))');

-- Read pointers: demo_an still has 3 unread from demo_dung and 2 from demo_tam.
UPDATE conversation_members m SET last_read_message_id = r.message_id
FROM (VALUES
    (1, 2, 9), (1, 3, 9), (2, 2, 15), (2, 4, 15), (3, 2, 17), (3, 5, 20),
    (5, 3, 24), (6, 8, 25), (7, 4, 27), (8, 6, 28), (9, 9, 32), (9, 10, 31),
    (10, 5, 36), (10, 10, 36)
) AS r(conversation_id, user_id, message_id)
WHERE m.conversation_id = r.conversation_id AND m.user_id = r.user_id;

-- Each report follows an incoming message from the reported user. demo_an has
-- not reported demo_tam yet, so the video can do it live.
INSERT INTO spam_reports (report_id, reporter_id, reported_user_id, reason, status,
                          reported_at, resolved_at, resolved_by_user_id)
OVERRIDING SYSTEM VALUE VALUES
(1, 3, 14, 'Gửi link quảng cáo lạ', 'PENDING', '2026-12-05 09:00+07', NULL, NULL),
(2, 8, 14, 'Rủ đầu tư, có dấu hiệu lừa đảo', 'PENDING', '2026-12-05 12:30+07', NULL, NULL),
(3, 9, 10, 'Nhắn quảng cáo khóa học liên tục', 'PENDING', '2026-11-29 07:30+07', NULL, NULL),
(4, 5, 10, 'Hỏi mượn tiền', 'DISMISSED', '2026-12-01 21:05+07', '2026-12-02 08:30+07', 1),
(5, 4, 7, 'Quảng cáo cho vay', 'RESOLVED', '2025-12-03 21:30+07', '2025-12-04 09:00+07', 1),
(6, 6, 7, NULL, 'RESOLVED', '2025-12-03 22:00+07', '2025-12-04 09:00+07', 1);

-- AdminApp history behind the rows above (event types AdminApp writes).
INSERT INTO admin_audit_log (actor_user_id, actor_username_snapshot, actor_full_name_snapshot,
                             operation_id, event_type, outcome, target_user_id, target_report_id, event_at)
VALUES
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000001', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2025-12-04 08:55+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'USER_LOCKED', 'SUCCESS', 7, NULL, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'SPAM_RESOLVED', 'SUCCESS', 7, 5, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000002', 'SPAM_RESOLVED', 'SUCCESS', 7, 6, '2025-12-04 09:00+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000003', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-04-08 08:10+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000004', 'USER_CREATED', 'SUCCESS', 10, NULL, '2026-04-08 08:15+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000005', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-11-20 09:25+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000006', 'USER_SOFT_DELETED', 'SUCCESS', 12, NULL, '2026-11-20 09:30+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000007', 'LOGIN_SUCCESS', 'SUCCESS', NULL, NULL, '2026-12-02 08:25+07'),
(1, 'demo_admin', 'Quản trị Demo', '6d3f0a10-0000-4000-8000-000000000008', 'SPAM_DISMISSED', 'SUCCESS', 10, 4, '2026-12-02 08:30+07');

-- A sender was logged in on every day they sent a message.
INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot, remote_ip)
SELECT u.user_id, d.first_sent - interval '5 minutes', u.username, u.full_name,
       ('192.168.1.' || (10 + u.user_id))::inet
FROM (
    SELECT sender_user_id, min(sent_at) AS first_sent FROM messages
    GROUP BY sender_user_id, (sent_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
) d
JOIN users u ON u.user_id = d.sender_user_id
WHERE NOT EXISTS (SELECT 1 FROM login_history l WHERE l.user_id = u.user_id
                  AND (l.logged_in_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                      = (d.first_sent AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                  AND l.logged_in_at <= d.first_sent);

DO $align$
BEGIN
    PERFORM setval(pg_get_serial_sequence('users', 'user_id'), (SELECT max(user_id) FROM users), true);
    PERFORM setval(pg_get_serial_sequence('conversations', 'conversation_id'), (SELECT max(conversation_id) FROM conversations), true);
    PERFORM setval(pg_get_serial_sequence('membership_periods', 'period_id'), (SELECT max(period_id) FROM membership_periods), true);
    PERFORM setval(pg_get_serial_sequence('messages', 'message_id'), (SELECT max(message_id) FROM messages), true);
    PERFORM setval(pg_get_serial_sequence('spam_reports', 'report_id'), (SELECT max(report_id) FROM spam_reports), true);
END;
$align$;

-- Rules the application normally enforces; fail loudly if an edit above breaks one.
DO $demo_check$
BEGIN
    IF EXISTS (SELECT 1 FROM conversations c WHERE conversation_type = 'GROUP' AND (
        (SELECT count(*) FROM membership_periods p WHERE p.conversation_id = c.conversation_id AND p.left_at IS NULL) < 3
        OR NOT EXISTS (SELECT 1 FROM membership_periods p WHERE p.conversation_id = c.conversation_id
                       AND p.left_at IS NULL AND p.group_role = 'ADMIN'))) THEN
        RAISE EXCEPTION 'Every demo group needs at least three members and one admin';
    END IF;
    IF EXISTS (SELECT 1 FROM conversations c WHERE conversation_type = 'PRIVATE'
        AND (SELECT count(*) FROM membership_periods p WHERE p.conversation_id = c.conversation_id) <> 2) THEN
        RAISE EXCEPTION 'Every PRIVATE conversation needs exactly two member periods';
    END IF;
    IF EXISTS (SELECT 1 FROM spam_reports r WHERE NOT EXISTS (
        SELECT 1 FROM messages m JOIN conversations c USING (conversation_id)
        WHERE c.conversation_type = 'PRIVATE' AND m.sender_user_id = r.reported_user_id
          AND c.private_user_low_id = LEAST(r.reporter_id, r.reported_user_id)
          AND c.private_user_high_id = GREATEST(r.reporter_id, r.reported_user_id)
          AND m.sent_at <= r.reported_at)) THEN
        RAISE EXCEPTION 'A demo report lacks an earlier incoming PRIVATE message';
    END IF;
    IF EXISTS (SELECT 1 FROM messages m JOIN conversations c USING (conversation_id)
               JOIN users u ON u.user_id = m.sender_user_id
               WHERE m.sent_at < c.created_at OR m.sent_at < u.created_at
                  OR m.sent_at > COALESCE(u.deleted_at, 'infinity')) THEN
        RAISE EXCEPTION 'A demo message is outside its conversation or sender lifetime';
    END IF;
    IF EXISTS (SELECT 1 FROM messages m WHERE NOT EXISTS (
        SELECT 1 FROM login_history l WHERE l.user_id = m.sender_user_id AND l.logged_in_at <= m.sent_at)) THEN
        RAISE EXCEPTION 'A demo message was sent before its sender ever logged in';
    END IF;
    IF EXISTS (SELECT 1 FROM login_history l JOIN users u USING (user_id)
               WHERE l.logged_in_at < u.created_at OR l.logged_in_at > COALESCE(u.deleted_at, 'infinity')) THEN
        RAISE EXCEPTION 'A demo login is outside its user lifetime';
    END IF;
    IF EXISTS (SELECT 1 FROM friendships f JOIN users a ON a.user_id = f.user_low_id
               JOIN users b ON b.user_id = f.user_high_id
               WHERE f.created_at < GREATEST(a.created_at, b.created_at)) THEN
        RAISE EXCEPTION 'A demo friendship is older than one of its users';
    END IF;
END;
$demo_check$;

COMMIT;
