package com.zenzone.repository;

import com.zenzone.model.AuditLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AuditLogRepository {

    private static final RowMapper<AuditLog> MAPPER = (rs, rowNum) -> new AuditLog(
            rs.getLong("audit_id"),
            rs.getString("table_name"),
            rs.getString("operation"),
            rs.getLong("record_id"),
            rs.getObject("changed_at", OffsetDateTime.class),
            rs.getString("old_values"),
            rs.getString("new_values")
    );

    private final JdbcTemplate jdbc;

    public AuditLogRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<AuditLog> search(String tableName, String operation,
                                 OffsetDateTime from, OffsetDateTime to, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT audit_id, table_name, operation, record_id, changed_at, old_values, new_values
                FROM audit_log
                WHERE 1 = 1
                """);
        List<Object> args = new ArrayList<>();

        if (tableName != null && !tableName.isBlank()) {
            sql.append(" AND table_name = ?");
            args.add(tableName);
        }
        if (operation != null && !operation.isBlank()) {
            sql.append(" AND operation = ?");
            args.add(operation);
        }
        if (from != null) {
            sql.append(" AND changed_at >= ?");
            args.add(from);
        }
        if (to != null) {
            sql.append(" AND changed_at < ?");
            args.add(to);
        }
        sql.append(" ORDER BY changed_at DESC, audit_id DESC LIMIT ?");
        args.add(limit);

        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public long count() {
        Long value = jdbc.queryForObject("SELECT count(*) FROM audit_log", Long.class);
        return value == null ? 0 : value;
    }
}
