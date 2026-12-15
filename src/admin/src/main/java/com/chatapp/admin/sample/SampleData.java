package com.chatapp.admin.sample;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** S14 sample reports until admin-spam connects to PostgreSQL. */
public final class SampleData {

    private SampleData() {
    }

    /** D38: locking the account resolves every report about it; "Bỏ qua" dismisses one report. */
    public enum SpamStatus { PENDING, RESOLVED, DISMISSED }

    /** One spam report with the reasons ticked by the reporter (D37), joined with "; ". */
    public record SpamRow(LocalDateTime time, String username, String fullName, String reporter, String reasons,
                          SpamStatus status) {
    }

    public static final LocalDate TODAY = LocalDate.of(2026, 11, 8);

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
}
