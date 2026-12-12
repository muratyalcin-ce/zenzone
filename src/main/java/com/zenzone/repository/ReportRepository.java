package com.zenzone.repository;

import com.zenzone.model.CategorySummary;
import com.zenzone.model.DailyCount;
import com.zenzone.model.UserSummary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class ReportRepository {

    private static final RowMapper<CategorySummary> CATEGORY_MAPPER = (rs, rowNum) -> new CategorySummary(
            rs.getString("category_name"),
            rs.getString("category_color"),
            rs.getLong("event_count"),
            rs.getLong("done_count"),
            rs.getLong("total_minutes")
    );

    private static final RowMapper<DailyCount> DAILY_MAPPER = (rs, rowNum) -> new DailyCount(
            rs.getDate("day").toLocalDate(),
            rs.getLong("event_count")
    );

    private static final RowMapper<UserSummary> USER_MAPPER = (rs, rowNum) -> new UserSummary(
            rs.getLong("user_id"),
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("role_name"),
            rs.getBoolean("is_active"),
            rs.getLong("event_count"),
            rs.getLong("category_count"),
            rs.getObject("last_event_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public ReportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<CategorySummary> categorySummary(long userId, OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query("SELECT * FROM fn_category_summary(?, ?, ?)",
                CATEGORY_MAPPER, userId, from, to);
    }

    public List<DailyCount> dailyCounts(long userId, OffsetDateTime from, OffsetDateTime to) {
        return jdbc.query("SELECT * FROM fn_daily_event_counts(?, ?, ?)",
                DAILY_MAPPER, userId, from, to);
    }

    public List<UserSummary> adminUserSummary() {
        return jdbc.query("SELECT * FROM fn_admin_user_summary()", USER_MAPPER);
    }
}
