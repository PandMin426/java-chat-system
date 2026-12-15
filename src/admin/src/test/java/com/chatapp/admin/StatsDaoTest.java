package com.chatapp.admin;

import com.chatapp.admin.dao.StatsDao;
import com.chatapp.admin.model.ActiveRow;
import com.chatapp.admin.model.FriendStatRow;
import com.chatapp.admin.model.NewUserRow;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StatsDaoTest {

    private static TestDb test;
    private static StatsDao stats;

    @BeforeAll
    static void open() throws Exception {
        test = TestDb.create();
        stats = new StatsDao(test.db);
        test.execute("""
                UPDATE users SET created_at = '2025-12-31 23:59:59.999999+07' WHERE username LIKE 'demo%';
                UPDATE users SET created_at = '2026-01-01 00:00+07' WHERE username = 'demo_chi';
                INSERT INTO friendships (user_low_id, user_high_id)
                SELECT least(a.user_id,b.user_id), greatest(a.user_id,b.user_id)
                FROM (VALUES ('fx_an','fx_chi'), ('fx_binh','fx_chi'), ('fx_binh','fx_gone'),
                             ('fx_chi','fx_gone')) AS pair(src,dst)
                JOIN users a ON a.username = pair.src JOIN users b ON b.username = pair.dst;
                INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot)
                SELECT user_id, '2026-11-30 23:59:59.999999+07', username, full_name FROM users WHERE username = 'fx_binh';
                """);
        // An sends twice to Bình. Chi sends to An without signing in during the reporting period.
        test.execute("""
                INSERT INTO conversations (conversation_type, created_by_user_id, private_user_low_id, private_user_high_id)
                SELECT 'PRIVATE', a.user_id, least(a.user_id,b.user_id), greatest(a.user_id,b.user_id)
                FROM users a, users b WHERE a.username = 'fx_an' AND b.username IN ('fx_binh','fx_chi');
                INSERT INTO conversation_members (conversation_id, user_id)
                SELECT conversation_id, unnest(ARRAY[private_user_low_id,private_user_high_id])
                FROM conversations WHERE conversation_type = 'PRIVATE';
                INSERT INTO membership_periods (conversation_id, user_id, conversation_type)
                SELECT conversation_id, user_id, conversation_type FROM conversation_members JOIN conversations
                USING (conversation_id) WHERE conversation_type = 'PRIVATE';
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id, text_content, sent_at)
                SELECT p.conversation_id, 'PRIVATE', p.user_id, p.period_id, 'test', '2026-11-15 10:00+07'
                FROM membership_periods p JOIN users u USING (user_id) JOIN conversations c USING (conversation_id)
                CROSS JOIN generate_series(1, 2)
                WHERE p.conversation_type = 'PRIVATE' AND (u.username = 'fx_chi' OR
                    (u.username = 'fx_an' AND c.private_user_high_id = (SELECT user_id FROM users WHERE username = 'fx_binh')));
                """);
        // A real grant is required even though the report only reads sender, target and time.
        test.execute("""
                INSERT INTO e2ee_devices (user_id, device_uid, public_key)
                SELECT user_id, gen_random_uuid(), decode('aa11','hex') FROM users WHERE username = 'fx_an';
                INSERT INTO group_key_epochs (conversation_id, epoch_status, starts_at, activated_at)
                SELECT conversation_id, 'ACTIVE', created_at, created_at FROM conversations WHERE group_name = 'Nhóm Fx mở';
                INSERT INTO group_key_grants (key_epoch_id, device_id, conversation_id, user_id, period_id, wrapped_key)
                SELECT k.key_epoch_id, d.device_id, p.conversation_id, p.user_id, p.period_id, decode('bb01','hex')
                FROM group_key_epochs k JOIN membership_periods p USING (conversation_id) JOIN e2ee_devices d USING (user_id);
                INSERT INTO messages (conversation_id, conversation_type, sender_user_id, sender_period_id,
                                      ciphertext, payload_version, key_epoch_id, sender_device_id, sent_at)
                SELECT conversation_id, 'GROUP', user_id, period_id, decode('cc01','hex'), 1, key_epoch_id, device_id,
                       '2026-11-10 11:00+07'
                FROM group_key_grants CROSS JOIN generate_series(1, 2);
                """);
        assertEquals(6, test.count("SELECT count(*) FROM messages"));
        assertEquals(5, test.count("SELECT count(*) FROM login_history"));
    }

    @AfterAll
    static void close() throws Exception {
        if (test != null) {
            test.close();
        }
    }

    @Test
    void registrationsRespectLocalMidnightAndExcludeInternalAccounts() throws Exception {
        LocalDate last = LocalDate.of(2025, 12, 31);
        assertEquals(List.of("demo_an", "demo_binh"), stats.newUsers(last, last).stream()
                .map(NewUserRow::username).sorted().toList());
        assertEquals("demo_chi", stats.newUsers(last.plusDays(1), last.plusDays(1)).getFirst().username());
    }

    @Test
    void monthlyRegistrationsIncludeRetainedAccountsAndEmptyMonths() throws Exception {
        Integer[] months = stats.newUsersMonthly(2026);
        assertArrayEquals(new Integer[]{1, 0, 0, 0, 0, 0, 0, 0, 0, 4, 0, 0}, months);
        assertEquals(2, stats.newUsersMonthly(2025)[11]);
        assertEquals(0, Arrays.stream(stats.newUsersMonthly(2024)).mapToInt(Integer::intValue).sum());
        assertEquals(stats.newUsers(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).size(),
                Arrays.stream(months).mapToInt(Integer::intValue).sum());
    }

    @Test
    void secondDegreeFriendsExcludeSelfAndDirectFriendsAndCountSharedTargetsOnce() throws Exception {
        List<FriendStatRow> rows = stats.friendCounts();
        FriendStatRow an = rows.stream().filter(r -> r.username().equals("fx_an")).findFirst().orElseThrow();
        assertEquals(2, an.direct());
        assertEquals(1, an.friendsOfFriends());
        FriendStatRow alone = rows.stream().filter(r -> r.username().equals("demo_an")).findFirst().orElseThrow();
        assertEquals(0, alone.direct());
        assertEquals(0, alone.friendsOfFriends());
    }

    @Test
    void activityCountsEachSentTargetOnceWithoutMultiplyingLogins() throws Exception {
        List<ActiveRow> rows = stats.activity(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));
        assertEquals(List.of("fx_an", "fx_binh"), rows.stream().map(ActiveRow::username).toList());
        ActiveRow an = rows.getFirst();
        assertEquals(3, an.appOpens());
        assertEquals(1, an.peopleChatted());
        assertEquals(1, an.groupsChatted());
        ActiveRow binh = rows.getLast();
        assertEquals(1, binh.appOpens());
        assertEquals(0, binh.peopleChatted());
        assertEquals(0, binh.groupsChatted());
        LocalDate december = LocalDate.of(2026, 12, 1);
        assertEquals(0, stats.activity(december, december).getFirst().peopleChatted());
    }

    @Test
    void activityChartCountsPeopleOncePerVietnamMonth() throws Exception {
        assertArrayEquals(new Integer[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 2, 1}, stats.activityMonthly(2026));
        assertArrayEquals(new Integer[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}, stats.activityMonthly(2025));
    }
}
