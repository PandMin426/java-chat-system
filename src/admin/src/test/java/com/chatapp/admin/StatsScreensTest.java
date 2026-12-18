package com.chatapp.admin;

import com.chatapp.admin.dao.AdminAuthDao;
import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.AdminUser;
import com.zaxxer.hikari.HikariConfig;
import javafx.scene.Parent;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.ServerSocket;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StatsScreensTest {

    private static TestDb test;
    private static AdminUser admin;
    private Parent view;

    @BeforeAll
    static void open() throws Exception {
        test = TestDb.create();
        FxTestSupport.startToolkit();
        admin = new AdminAuthDao(test.db).login("demo_admin", "DemoAdmin2026");
        // The three rows have 4/5/6 friends and opens. Names, emails and timestamps sort differently.
        test.execute("""
                UPDATE users SET created_at = '2024-01-01 10:00+07' WHERE username LIKE 'demo%';
                INSERT INTO users (username, full_name, email, password_hash, registration_source, created_at)
                VALUES ('stat4', 'B Sample', 'z@example.test', 'x', 'SELF_REGISTERED', '2026-06-01 09:00+07'),
                       ('stat5', 'C Sample', 'a@example.test', 'x', 'SELF_REGISTERED', '2026-06-01 08:00+07'),
                       ('stat6', 'A Sample', 'b@example.test', 'x', 'SELF_REGISTERED', '2026-06-02 09:00+07');
                INSERT INTO login_history (user_id, logged_in_at, username_snapshot, full_name_snapshot)
                SELECT user_id, '2026-06-01 11:00+07', username, full_name
                FROM users JOIN generate_series(1, 6) n ON n <= CASE username
                    WHEN 'stat4' THEN 4 WHEN 'stat5' THEN 5 WHEN 'stat6' THEN 6 ELSE 0 END;
                INSERT INTO friendships (user_low_id, user_high_id)
                SELECT least(s.user_id, target.user_id), greatest(s.user_id, target.user_id)
                FROM users s JOIN (
                    SELECT user_id, row_number() OVER (ORDER BY user_id) AS n FROM users
                    WHERE system_role='USER' AND username NOT LIKE 'stat%' AND deleted_at IS NULL
                ) target ON target.n <= CASE s.username
                    WHEN 'stat4' THEN 4 WHEN 'stat5' THEN 5 WHEN 'stat6' THEN 6 ELSE 0 END;
                """);
    }

    @BeforeEach
    void signIn() {
        AdminSession.useDb(test.db);
        AdminSession.signIn(admin);
    }

    @AfterAll
    static void close() throws Exception {
        AdminSession.signOut();
        AdminSession.useDb(null);
        if (test != null) {
            test.close();
        }
    }

    @Test
    void registrationsFilterByEmailAndSortActualTimesWithinADay() throws Exception {
        openReport("NewUsersView");
        june();
        waitForCount("3 người đăng ký trong khoảng");
        fx(() -> {
            assertEquals(List.of("stat6", "stat4", "stat5"), usernames());
            checkSorts();
            sort("emailColumn", List.of("stat5", "stat6", "stat4"));
            search("Z@EXAMPLE");
            assertEquals(List.of("stat4"), usernames());
            assertEquals("1 người đăng ký trong khoảng", label("countLabel"));
            search("no matches");
            assertTrue(table().getItems().isEmpty());
            assertEquals("0 người đăng ký trong khoảng", label("countLabel"));
            assertEquals("Không có dữ liệu phù hợp.", placeholder());
        });
        checkYears(List.of(0, 0, 0, 0, 0, 3, 0, 0, 0, 4, 0, 0), true);
    }

    @Test
    void friendshipFilterUsesDirectCountOnly() throws Exception {
        openReport("FriendStatsView");
        checkFilters("1 người phù hợp");
    }

    @Test
    void activityFiltersByOpensAndChartsDistinctUsers() throws Exception {
        openReport("ActiveUsersView");
        june();
        checkFilters("1 người");
        checkYears(List.of(0, 0, 0, 0, 0, 3, 0, 0, 0, 0, 1, 1), false);
    }

    @Test
    void invalidDatesClearThePriorRangeAndRecover() throws Exception {
        openReport("NewUsersView");
        june();
        waitForCount("3 người đăng ký trong khoảng");
        fx(() -> {
            for (LocalDate end : new LocalDate[]{null, LocalDate.of(2026, 5, 31)}) {
                node("toDate", DatePicker.class).setValue(end);
                button("Xem").fire();
                assertTrue(placeholder().contains("khoảng ngày hợp lệ"));
                assertTrue(table().getItems().isEmpty());
                assertEquals("", label("countLabel"));
                assertEquals("", label("rangeLabel"));
            }
        });
        june();
        waitForCount("3 người đăng ký trong khoảng");
    }

    @Test
    void missingDatabaseShowsAnErrorInsteadOfZeroResults() throws Exception {
        HikariConfig config = new HikariConfig();
        try (ServerSocket unused = new ServerSocket(0)) {
            config.setJdbcUrl("jdbc:postgresql://127.0.0.1:" + unused.getLocalPort() + "/postgres");
        }
        config.setInitializationFailTimeout(-1);
        config.setConnectionTimeout(500);
        try (Db unavailable = new Db(config)) {
            AdminSession.useDb(unavailable);
            openReport("FriendStatsView");
            FxTestSupport.waitUntil("database error", () -> placeholder().contains("Không kết nối được CSDL"));
            fx(() -> assertEquals("", label("countLabel")));
        } finally {
            AdminSession.useDb(test.db);
        }
    }

    private void openReport(String name) throws Exception {
        fx(() -> view = AdminNavigator.load(name));
    }

    private void june() throws Exception {
        fx(() -> {
            node("fromDate", DatePicker.class).setValue(LocalDate.of(2026, 6, 1));
            node("toDate", DatePicker.class).setValue(LocalDate.of(2026, 6, 30));
            button("Xem").fire();
        });
    }

    private void checkFilters(String single) throws Exception {
        fx(() -> search("SAMPLE"));
        waitForCount(single);
        fx(() -> {
            Spinner<?> spinner = node("limit", Spinner.class);
            assertEquals(5, spinner.getValue());
            assertTrue(((ToggleButton) button(">")).isSelected());
            assertEquals(List.of("stat6"), usernames());
            button(">").fire();
            assertTrue(((ToggleButton) button(">")).isSelected());
            spinner.increment();
            assertTrue(usernames().isEmpty());
            spinner.decrement();
            assertEquals(List.of("stat6"), usernames());
            button("=").fire();
            assertEquals(List.of("stat5"), usernames());
            button("<").fire();
            assertEquals(List.of("stat4"), usernames());
            button("Tất cả").fire();
            assertEquals(3, usernames().size());
            checkSorts();
            button(">").fire();
            spinner.getEditor().setText("x");
            assertTrue(placeholder().contains("Nhập số nguyên"));
            assertEquals("", label("countLabel"));
            spinner.getEditor().setText("4");
            assertEquals(2, usernames().size());
            search("Stat6");
            assertEquals(List.of("stat6"), usernames());
        });
    }

    private void checkSorts() {
        sort("nameColumn", List.of("stat6", "stat4", "stat5"));
        sort("createdColumn", List.of("stat5", "stat4", "stat6"));
    }

    private void sort(String id, List<String> ascending) {
        TableView<Object> table = table();
        TableColumn<Object, ?> column = table.getColumns().stream()
                .filter(c -> id.equals(c.getId())).findFirst().orElseThrow();
        assertTrue(column.isSortable());
        column.setSortType(TableColumn.SortType.ASCENDING);
        table.getSortOrder().setAll(List.of(column));
        assertEquals(ascending, usernames());
        column.setSortType(TableColumn.SortType.DESCENDING);
        assertEquals(ascending.reversed(), usernames());
    }

    private void checkYears(List<Integer> expected, boolean registrations) throws Exception {
        waitForChart(2026, expected);
        fx(() -> {
            assertTrue(((ToggleButton) button("2026")).isSelected());
            if (registrations) {
                assertEquals("Tổng năm 2026: 7 người", label("totalLabel"));
            }
            button("2025").fire();
        });
        waitForChart(2025, Collections.nCopies(12, 0));
        fx(() -> {
            assertTrue(((NumberAxis) chart().getYAxis()).getUpperBound() > 0);
            if (registrations) {
                assertEquals("Tổng năm 2025: 0 người", label("totalLabel"));
            }
            button("2026").fire();
            button("2025").fire();
            button("2026").fire();
        });
        waitForChart(2026, expected);
    }

    private void waitForChart(int year, List<Integer> expected) throws Exception {
        FxTestSupport.waitUntil("chart for " + year, () -> label("chartTitle").endsWith(String.valueOf(year)));
        fx(() -> {
            List<XYChart.Data<String, Number>> months = chart().getData().getFirst().getData();
            assertEquals(expected, months.stream().map(m -> m.getYValue().intValue()).toList());
            for (int i = 0; i < 12; i++) {
                assertEquals("T" + (i + 1), months.get(i).getXValue());
                String tip = "Tháng " + (i + 1) + "/" + year + ": " + expected.get(i) + " người";
                Tooltip tooltip = months.get(i).getNode().getProperties().values().stream()
                        .filter(Tooltip.class::isInstance).map(Tooltip.class::cast).findFirst().orElseThrow();
                assertTrue(tooltip.getText().startsWith(tip));
            }
        });
    }

    private void waitForCount(String text) throws Exception {
        FxTestSupport.waitUntil(text, () -> text.equals(label("countLabel")));
    }

    private void search(String text) {
        node("searchField", TextField.class).setText(text);
    }

    private String placeholder() {
        return ((Label) table().getPlaceholder()).getText();
    }

    private String label(String id) {
        return node(id, Label.class).getText();
    }

    private List<String> usernames() {
        TableView<Object> t = table();
        return IntStream.range(0, t.getItems().size())
                .mapToObj(i -> (String) t.getColumns().getFirst().getCellData(i)).toList();
    }

    @SuppressWarnings("unchecked")
    private TableView<Object> table() {
        return node("table", TableView.class);
    }

    @SuppressWarnings("unchecked")
    private BarChart<String, Number> chart() {
        return node("chart", BarChart.class);
    }

    private ButtonBase button(String text) {
        return FxTestSupport.nodes(view).stream().filter(n -> n instanceof ButtonBase b && text.equals(b.getText()))
                .map(ButtonBase.class::cast).findFirst().orElseThrow();
    }

    private <T> T node(String id, Class<T> type) {
        return type.cast(FxTestSupport.nodes(view).stream().filter(n -> id.equals(n.getId())).findFirst().orElseThrow());
    }

    private static void fx(Runnable task) throws Exception {
        FxTestSupport.onFx(() -> {
            task.run();
            return null;
        });
    }
}
