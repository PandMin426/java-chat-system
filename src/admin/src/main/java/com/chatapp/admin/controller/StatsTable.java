package com.chatapp.admin.controller;

import com.chatapp.admin.AdminSession;
import com.chatapp.admin.db.Db;
import com.chatapp.common.DateFields;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.util.converter.IntegerStringConverter;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** S15–S17: query once per period, then filter and sort the entire result on the FX thread. */
final class StatsTable<T> {

    private final ObservableList<T> rows = FXCollections.observableArrayList();
    private final FilteredList<T> matches = new FilteredList<>(rows);
    private final Label placeholder = new Label();
    private final Label count;
    private final String suffix;
    private final TextField search;
    private final Function<T, String> searchText;
    private Predicate<T> numeric = row -> true;
    private boolean loaded;
    private int request;

    StatsTable(TableView<T> table, Label count, String suffix, TextField search, Function<T, String> searchText) {
        this.count = count;
        this.suffix = suffix;
        this.search = search;
        this.searchText = searchText;
        SortedList<T> sorted = new SortedList<>(matches);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setPlaceholder(placeholder);
        search.textProperty().addListener((obs, old, text) -> filter());
    }

    static void initDates(DatePicker from, DatePicker to) {
        DateFields.useDayMonthYear(from, to);
        LocalDate today = LocalDate.now(Db.ZONE);
        from.setValue(today.withDayOfMonth(1));
        to.setValue(today);
    }

    void loadPeriod(LocalDate from, LocalDate to, Label summary, Async.Call<List<T>> query) {
        summary.setText("");
        if (from == null || to == null || from.isAfter(to)) {
            request++;
            reset("Chọn khoảng ngày hợp lệ. Ngày bắt đầu không được sau ngày kết thúc.");
            return;
        }
        load(query, () -> summary.setText("Khoảng " + Tables.DATE.format(from) + " – " + Tables.DATE.format(to)));
    }

    void load(Async.Call<List<T>> query, Runnable onLoaded) {
        if (!AdminSession.signedIn()) {
            return;
        }
        int mine = ++request;
        reset("Đang tải dữ liệu…");
        Async.run(query, result -> {
            if (mine == request && AdminSession.signedIn()) {
                loaded = true;
                rows.setAll(result);
                filter();
                onLoaded.run();
            }
        }, error -> {
            if (mine == request && AdminSession.signedIn()) {
                reset(Async.message(error));
            }
        });
    }

    private void reset(String message) {
        loaded = false;
        rows.clear();
        count.setText("");
        placeholder.setText(message);
    }

    /** The editable spinner can contain an uncommitted value while the user is typing. */
    void compare(ToggleGroup operators, Spinner<Integer> spinner, ToIntFunction<T> metric) {
        spinner.getValueFactory().setConverter(new IntegerStringConverter() {
            @Override
            public Integer fromString(String text) {
                return valid(text) ? Integer.valueOf(text) : spinner.getValue();
            }
        });
        Runnable apply = () -> {
            String op = ((ToggleButton) operators.getSelectedToggle()).getText();
            String text = spinner.getEditor().getText();
            if ("Tất cả".equals(op)) {
                numeric = row -> true;
            } else if (!valid(text)) {
                numeric = null;
            } else {
                int limit = Integer.parseInt(text);
                numeric = switch (op) {
                    case "=" -> row -> metric.applyAsInt(row) == limit;
                    case "<" -> row -> metric.applyAsInt(row) < limit;
                    case ">" -> row -> metric.applyAsInt(row) > limit;
                    default -> throw new IllegalStateException(op);
                };
            }
            filter();
        };
        operators.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) {
                operators.selectToggle(old);
            } else {
                apply.run();
            }
        });
        spinner.getEditor().textProperty().addListener((obs, old, text) -> apply.run());
        apply.run();
    }

    private static boolean valid(String text) {
        return text != null && text.matches("[0-9]{1,4}");
    }

    private void filter() {
        if (!loaded) {
            return;
        }
        if (numeric == null) {
            matches.setPredicate(row -> false);
            count.setText("");
            placeholder.setText("Nhập số nguyên từ 0 đến 9999.");
            return;
        }
        String key = search.getText().strip().toLowerCase(Locale.ROOT);
        matches.setPredicate(numeric.and(row -> key.isEmpty()
                || searchText.apply(row).toLowerCase(Locale.ROOT).contains(key)));
        count.setText(matches.size() + suffix);
        placeholder.setText("Không có dữ liệu phù hợp.");
    }
}
