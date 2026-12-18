package com.chatapp.user.sample;

import java.util.List;

/**
 * Hardcoded sample rows for V1 screenshots (same names as the prototype).
 * Delete this class when V2 loads real data from the server.
 */
public final class SampleData {

    private SampleData() {
    }

    /**
     * One row of the conversation list. {@code online == null} hides the status dot (groups, and people who are
     * not friends). Every group is end-to-end encrypted, so groups always get the lock icon.
     * {@code unread} counts messages after the member's last read message (D24); 0 hides the badge.
     */
    public record Conversation(String initials, String name, String preview, String time,
                               Boolean online, boolean group, String tag, int unread) {
    }

    public enum Kind { DAY, SYSTEM, IN, OUT }

    /** One line in a chat: a day separator, a system line, or an incoming/outgoing message. */
    public record Message(Kind kind, String sender, String initials, String text, String hit, String after,
                          String meta, boolean focus) {

        public static Message day(String text) {
            return new Message(Kind.DAY, null, null, text, null, null, null, false);
        }

        public static Message system(String text) {
            return new Message(Kind.SYSTEM, null, null, text, null, null, null, false);
        }

        public static Message in(String text, String meta) {
            return new Message(Kind.IN, null, null, text, null, null, meta, false);
        }

        public static Message out(String text, String meta) {
            return new Message(Kind.OUT, null, null, text, null, null, meta, false);
        }

        public static Message hit(Kind kind, String text, String hit, String after, String meta, boolean focus) {
            return new Message(kind, null, null, text, hit, after, meta, focus);
        }
    }

    public record Person(String initials, String name, String username, String sub, boolean online) {
    }

    public enum Relation { NONE, SENT, INCOMING, FRIEND }

    public record SearchUser(String initials, String name, String username, String sub, Relation relation) {
    }

    public record Member(String initials, String name, boolean online, boolean admin, boolean me) {
    }

    /** Message search covers 1-1 chats only: every group is end-to-end encrypted (D26, D35). */
    public record SearchHit(String conversation, String initials, String who,
                            String text, String hit, String after, String time) {
    }

    public static final List<String> ONLINE_FRIENDS = List.of("TB", "CL", "VM", "ĐH");

    public static final List<Message> CHAT = List.of(
            Message.system("Cuộn lên để tải thêm tin cũ hơn"),
            Message.day("Hôm nay · 08/11/2026"),
            Message.in("Chào An, phần màn hình đăng nhập xong chưa?", "09:12"),
            Message.hit(Kind.OUT, "Xong rồi, mình đang chỉnh lại ", "giao diện", " phần đăng ký.", "09:14", false),
            Message.in("Ok, nhớ thêm thông báo lỗi khi trùng tên đăng nhập nhé.", "09:15"),
            Message.out("Đã thêm. Màn hình quên mật khẩu cũng có rồi.", "09:20"),
            Message.hit(Kind.IN, "Tối nay mình ghép ", "giao diện", " với socket server được không?", "14:22", true),
            Message.in("Mình đẩy code lên nhánh feature/socket-client rồi.", "14:25"));

    public static final List<String> AI_SUGGESTIONS = List.of(
            "Được nha, 8 giờ tối nay mình online ghép luôn.",
            "Ok, để mình pull nhánh feature/socket-client về chạy thử trước.",
            "Tối nay hơi bận, mai 7 giờ sáng được không?");

    /** The current user is the only admin, so "Rời nhóm" asks for a new admin first (D33). */
    public static final List<Member> GROUP_MEMBERS = List.of(
            new Member("AN", "Nguyễn Văn An (bạn)", true, true, true),
            new Member("VM", "Võ Minh", true, false, false),
            new Member("TB", "Trần Thị Bích", true, false, false),
            new Member("ĐH", "Đỗ Hà", false, false, false));

    public static final List<SearchHit> SEARCH_HITS = List.of(
            new SearchHit("Trần Thị Bích", "TB", "", "Nhớ nộp ", "báo cáo", " V1 trước 19h30 nhé", "07/11 21:50"),
            new SearchHit("Trần Thị Bích", "TB", "Bạn: ", "Mình viết phần ", "báo cáo", " thiết kế CSDL", "05/11 10:02"),
            new SearchHit("Phạm Quốc Dũng", "PD", "Bạn: ", "Mai gửi bạn bản ", "báo cáo", " nhé", "07/11 20:15"),
            new SearchHit("Kevin Trần", "KT", "", "Viết hộ ", "báo cáo", " đồ án giá rẻ", "06/11 23:01"));

    /** Only online/offline is known: no last-seen time is stored. */
    public static final List<Person> FRIENDS = List.of(
            new Person("TB", "Trần Thị Bích", "bich_tran", "Đang online", true),
            new Person("CL", "Lê Cẩm Ly", "camly_le", "Đang online", true),
            new Person("VM", "Võ Minh", "minh_vo", "Đang online", true),
            new Person("ĐH", "Đỗ Hà", "ha_do", "Đang online", true),
            new Person("PD", "Phạm Quốc Dũng", "dung_pham", "Offline", false),
            new Person("NK", "Nguyễn Khang", "khang_nguyen", "Offline", false),
            new Person("HT", "Huỳnh Thư", "thu_huynh", "Offline", false));

    public static final List<Person> FRIEND_REQUESTS = List.of(
            new Person("LP", "Lâm Phong", "phong_lam", "Gửi lúc 14:02 hôm nay", false),
            new Person("MT", "Mai Trâm", "tram_mai", "Gửi lúc 09:40 hôm nay", false),
            new Person("QB", "Quách Bảo", "bao_quach", "Gửi ngày 06/11", false));

    public static final List<Person> BLOCKED = List.of(
            new Person("KT", "Kevin Trần", "kevin_tran", "Hai bên không nhắn tin 1-1 được với nhau", false));

    /** Results for "nguyễn": full names and usernames match case-insensitively; full names must keep their accents. */
    public static final List<SearchUser> SEARCH_USERS = List.of(
            new SearchUser("NH", "Nguyễn Thị Hoa", "hoa_nguyen", " · 2 bạn chung", Relation.NONE),
            new SearchUser("NT", "Nguyễn Minh Tuấn", "tuan_nguyen", "", Relation.SENT),
            new SearchUser("NL", "Nguyễn Gia Linh", "linh_ng", " · đã gửi lời mời cho bạn", Relation.INCOMING),
            new SearchUser("NK", "Nguyễn Khang", "khang_nguyen", "", Relation.FRIEND));
}
