package com.chatapp.admin.dao;

import com.chatapp.admin.db.Db;
import com.chatapp.admin.model.GroupMember;
import com.chatapp.admin.model.GroupRow;
import com.chatapp.admin.model.Page;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** S13: group metadata and current membership (Q09). Never reads messages: every group is end-to-end encrypted. */
public final class GroupDao {

    public enum Sort {
        NAME_ASC("lower(c.group_name) ASC, c.conversation_id ASC"),
        NAME_DESC("lower(c.group_name) DESC, c.conversation_id DESC"),
        CREATED_ASC("c.created_at ASC, c.conversation_id ASC"),
        CREATED_DESC("c.created_at DESC, c.conversation_id DESC");

        private final String orderBy;

        Sort(String orderBy) {
            this.orderBy = orderBy;
        }
    }

    private final Db db;

    public GroupDao(Db db) {
        this.db = db;
    }

    /** Groups whose name contains {@code query} (case-insensitive); member and admin counts use open periods. */
    public Page<GroupRow> page(String query, Sort sort, int page) throws SQLException {
        StringBuilder where = new StringBuilder("c.conversation_type = 'GROUP'");
        List<Object> args = new ArrayList<>();
        if (query != null && !query.isBlank()) {
            where.append(" AND strpos(lower(c.group_name), lower(?)) > 0");
            args.add(query.strip());
        }
        return db.read(c -> {
            long total = Db.count(c, "SELECT count(*) FROM conversations c WHERE " + where, args.toArray());
            List<Object> pageArgs = new ArrayList<>(args);
            pageArgs.add(Page.SIZE);
            pageArgs.add((page - 1) * Page.SIZE);
            List<GroupRow> rows = Db.query(c, """
                    SELECT c.conversation_id, c.group_name, c.created_at, c.closed_at,
                           count(p.period_id) AS members,
                           count(p.period_id) FILTER (WHERE p.group_role = 'ADMIN') AS admins
                    FROM conversations c
                    LEFT JOIN membership_periods p ON p.conversation_id = c.conversation_id AND p.left_at IS NULL
                    WHERE %s
                    GROUP BY c.conversation_id
                    ORDER BY %s
                    LIMIT ? OFFSET ?
                    """.formatted(where, sort.orderBy),
                    row -> new GroupRow(row.getLong("conversation_id"), row.getString("group_name"),
                            row.getInt("members"), Db.localDate(row, "created_at"), row.getInt("admins"),
                            Db.localDate(row, "closed_at")),
                    pageArgs.toArray());
            return new Page<>(rows, page, Page.SIZE, total);
        });
    }

    /** UC-40 A3c/A3d: current members (open periods), admins first; {@code admin} = group role ADMIN. */
    public List<GroupMember> members(long conversationId) throws SQLException {
        return db.read(c -> Db.query(c, """
                SELECT CASE WHEN u.deleted_at IS NULL THEN u.full_name ELSE 'Người dùng đã bị xóa' END AS full_name,
                       CASE WHEN u.deleted_at IS NULL THEN u.username END AS username,
                       p.group_role, p.joined_at
                FROM membership_periods p JOIN users u USING (user_id)
                WHERE p.conversation_id = ? AND p.left_at IS NULL
                ORDER BY p.group_role = 'ADMIN' DESC, lower(u.full_name), p.period_id
                """, row -> new GroupMember(row.getString("full_name"), row.getString("username"),
                "ADMIN".equals(row.getString("group_role")), Db.localDate(row, "joined_at")), conversationId));
    }
}
