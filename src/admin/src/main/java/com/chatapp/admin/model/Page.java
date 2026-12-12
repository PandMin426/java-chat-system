package com.chatapp.admin.model;

import java.util.List;

/** One page of a table; {@code page} starts at 1. */
public record Page<T>(List<T> items, int page, int pageSize, long total) {

    public static final int SIZE = 50;

    public int pages() {
        return (int) Math.max(1, (total + pageSize - 1) / pageSize);
    }

    /** "Hiển thị 1–50 / 123", or "Không có dòng nào" when empty. */
    public String summary() {
        if (items.isEmpty()) {
            return "Không có dòng nào";
        }
        long first = (long) (page - 1) * pageSize + 1;
        return "Hiển thị " + first + "–" + (first + items.size() - 1) + " / " + total;
    }
}
