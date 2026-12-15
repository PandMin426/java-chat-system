package com.chatapp.admin.sample;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Hardcoded sample rows and chart values for the screens not on the database yet (S14–S17, same names as the prototype).
 * S10–S13 read the database since admin-user-mgmt; delete this class when admin-spam and admin-stats do the same.
 */
public final class SampleData {

    private SampleData() {
    }

    /** D38: locking the account resolves every report about it; "Bỏ qua" dismisses one report. */
    public enum SpamStatus { PENDING, RESOLVED, DISMISSED }

    /** One spam report with the reasons ticked by the reporter (D37), joined with "; ". */
    public record SpamRow(LocalDateTime time, String username, String fullName, String reporter, String reasons,
                          SpamStatus status) {
    }

    public record NewUserRow(String username, String fullName, String email, LocalDateTime created) {
    }

    /** {@code friendsOfFriends}: distinct friends of friends, not counting direct friends or the user (D22). */
    public record FriendStatRow(String username, String fullName, LocalDate created, int direct, int friendsOfFriends) {
    }

    public record ActiveRow(String username, String fullName, LocalDate created, int appOpens, int peopleChatted, int groupsChatted) {
    }

    /** The last month with data is drawn as the current (partial) month. */
    public static final LocalDate TODAY = LocalDate.of(2026, 11, 8);

    private static LocalDate d(int day, int month, int year) {
        return LocalDate.of(year, month, day);
    }

    private static LocalDateTime t(int day, int month, int hour, int minute) {
        return LocalDateTime.of(2026, month, day, hour, minute);
    }

    /** kevin_tran and spam_bot99 are locked, so all their reports are RESOLVED. */
    public static final List<SpamRow> SPAM_REPORTS = List.of(
            new SpamRow(t(8, 11, 10, 21), "kevin_tran", "Kevin Trần", "an_nguyen", "Quảng cáo, bán hàng", SpamStatus.RESOLVED),
            new SpamRow(t(8, 11, 9, 47), "hoa_nguyen", "Nguyễn Thị Hoa", "bich_tran", "Gửi tin nhắn hàng loạt", SpamStatus.PENDING),
            new SpamRow(t(7, 11, 22, 40), "kevin_tran", "Kevin Trần", "camly_le", "Quảng cáo, bán hàng; Lừa đảo, giả mạo", SpamStatus.RESOLVED),
            new SpamRow(t(7, 11, 15, 5), "spam_bot99", "Khuyến Mãi 99", "minh_vo", "Quảng cáo, bán hàng; Gửi tin nhắn hàng loạt", SpamStatus.RESOLVED),
            new SpamRow(t(6, 11, 19, 30), "spam_bot99", "Khuyến Mãi 99", "ha_do", "Lừa đảo, giả mạo", SpamStatus.RESOLVED),
            new SpamRow(t(5, 11, 8, 12), "dung_pham", "Phạm Quốc Dũng", "thu_huynh", "Khác", SpamStatus.DISMISSED),
            new SpamRow(t(2, 11, 11, 30), "kevin_tran", "Kevin Trần", "minh_vo", "Quấy rối, xúc phạm", SpamStatus.RESOLVED));

    /** Self-registered accounts per month (index 0 = January); null = no data yet. Same years as ACTIVE_BY_MONTH. */
    public static final Map<Integer, Integer[]> NEW_USERS_BY_MONTH = Map.of(
            2025, new Integer[]{28, 24, 35, 40, 33, 45, 48, 41, 97, 88, 52, 31},
            2026, new Integer[]{42, 38, 55, 61, 47, 70, 66, 58, 132, 118, 49, null});

    public static final List<NewUserRow> NEW_USERS = List.of(
            new NewUserRow("hoa_nguyen", "Nguyễn Thị Hoa", "hoa.nguyen@gmail.com", t(7, 11, 19, 40)),
            new NewUserRow("thao_le", "Lê Phương Thảo", "thao.le@gmail.com", t(6, 11, 8, 2)),
            new NewUserRow("spam_bot99", "Khuyến Mãi 99", "km99@mail.com", t(4, 11, 2, 13)),
            new NewUserRow("quang_ho", "Hồ Đăng Quang", "quang.ho@gmail.com", t(3, 11, 15, 27)),
            new NewUserRow("thu_huynh", "Huỳnh Thư", "thu.huynh@gmail.com", t(2, 11, 10, 55)),
            new NewUserRow("bao_quach", "Quách Bảo", "bao.quach@gmail.com", t(1, 11, 21, 8)));

    /** an_nguyen has the 7 friends shown in the user app. */
    public static final List<FriendStatRow> FRIEND_STATS = List.of(
            new FriendStatRow("bich_tran", "Trần Thị Bích", d(12, 9, 2026), 4, 22),
            new FriendStatRow("an_nguyen", "Nguyễn Văn An", d(12, 9, 2026), 7, 34),
            new FriendStatRow("minh_vo", "Võ Minh", d(14, 9, 2026), 15, 56),
            new FriendStatRow("ha_do", "Đỗ Hà", d(20, 9, 2026), 7, 32),
            new FriendStatRow("camly_le", "Lê Cẩm Ly", d(1, 10, 2026), 5, 28),
            new FriendStatRow("dung_pham", "Phạm Quốc Dũng", d(5, 10, 2026), 3, 18),
            new FriendStatRow("kevin_tran", "Kevin Trần", d(28, 10, 2026), 0, 0),
            new FriendStatRow("thu_huynh", "Huỳnh Thư", d(2, 11, 2026), 4, 22),
            new FriendStatRow("khang_nguyen", "Nguyễn Khang", d(18, 9, 2026), 8, 36),
            new FriendStatRow("hoa_nguyen", "Nguyễn Thị Hoa", d(7, 11, 2026), 1, 8));

    public static final List<ActiveRow> ACTIVE_USERS = List.of(
            new ActiveRow("bich_tran", "Trần Thị Bích", d(12, 9, 2026), 14, 6, 3),
            new ActiveRow("an_nguyen", "Nguyễn Văn An", d(12, 9, 2026), 11, 5, 2),
            new ActiveRow("minh_vo", "Võ Minh", d(14, 9, 2026), 9, 4, 3),
            new ActiveRow("ha_do", "Đỗ Hà", d(20, 9, 2026), 6, 3, 2),
            new ActiveRow("camly_le", "Lê Cẩm Ly", d(1, 10, 2026), 5, 2, 1),
            new ActiveRow("dung_pham", "Phạm Quốc Dũng", d(5, 10, 2026), 3, 2, 0),
            new ActiveRow("kevin_tran", "Kevin Trần", d(28, 10, 2026), 7, 12, 0),
            new ActiveRow("thu_huynh", "Huỳnh Thư", d(2, 11, 2026), 4, 1, 1),
            new ActiveRow("hoa_nguyen", "Nguyễn Thị Hoa", d(7, 11, 2026), 2, 1, 0));

    /** Distinct users who opened the app per month. */
    public static final Map<Integer, Integer[]> ACTIVE_BY_MONTH = Map.of(
            2025, new Integer[]{180, 172, 210, 225, 198, 160, 140, 155, 390, 420, 410, 300},
            2026, new Integer[]{310, 295, 340, 362, 330, 270, 250, 280, 610, 655, 402, null});
}
