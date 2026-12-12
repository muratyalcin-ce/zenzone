package com.zenzone.repository;

import com.zenzone.dto.EventFilter;
import com.zenzone.exception.BusinessException;
import com.zenzone.model.AgendaEvent;
import com.zenzone.model.DashboardStats;
import com.zenzone.util.DbErrors;
import com.zenzone.util.TimeUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class EventRepository {

    private static final String BASE_SELECT = """
            SELECT e.event_id, e.user_id, e.category_id, c.name AS category_name,
                   c.color AS category_color,
                   (SELECT string_agg(t.name, ', ' ORDER BY t.name)
                    FROM event_tag et JOIN tag t ON t.tag_id = et.tag_id
                    WHERE et.event_id = e.event_id) AS tag_names,
                   e.title, e.description, e.location,
                   e.starts_at, e.ends_at, e.status, e.priority,
                   e.created_at, e.updated_at,
                   (SELECT count(*) FROM reminder r WHERE r.event_id = e.event_id) AS reminder_count
            FROM agenda_event e
            LEFT JOIN category c ON c.category_id = e.category_id
            """;

    private static final RowMapper<AgendaEvent> MAPPER = (rs, rowNum) -> new AgendaEvent(
            rs.getLong("event_id"),
            rs.getLong("user_id"),
            (Long) rs.getObject("category_id"),
            rs.getString("category_name"),
            rs.getString("category_color"),
            rs.getString("tag_names"),
            rs.getString("title"),
            rs.getString("description"),
            rs.getString("location"),
            rs.getObject("starts_at", OffsetDateTime.class),
            rs.getObject("ends_at", OffsetDateTime.class),
            rs.getString("status"),
            rs.getInt("priority"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class),
            rs.getLong("reminder_count")
    );

    private final JdbcTemplate jdbc;

    public EventRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<AgendaEvent> search(long userId, EventFilter filter,
                                    OffsetDateTime from, OffsetDateTime toExclusive) {
        StringBuilder sql = new StringBuilder(BASE_SELECT + " WHERE e.user_id = ?");
        List<Object> args = new ArrayList<>();
        args.add(userId);

        if (from != null) {
            sql.append(" AND e.starts_at >= ?");
            args.add(from);
        }
        if (toExclusive != null) {
            sql.append(" AND e.starts_at < ?");
            args.add(toExclusive);
        }
        if (filter.getCategoryId() != null) {
            sql.append(" AND e.category_id = ?");
            args.add(filter.getCategoryId());
        }
        if (filter.getTagId() != null) {
            sql.append("""
                     AND EXISTS (
                         SELECT 1 FROM event_tag et
                         WHERE et.event_id = e.event_id AND et.tag_id = ?
                     )
                    """);
            args.add(filter.getTagId());
        }
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            sql.append(" AND e.status = ?");
            args.add(filter.getStatus());
        }
        if (filter.getQ() != null && !filter.getQ().isBlank()) {
            sql.append("""
                     AND (e.title ILIKE ? OR coalesce(e.description, '') ILIKE ?
                          OR coalesce(e.location, '') ILIKE ?)
                    """);
            String pattern = "%" + filter.getQ().trim() + "%";
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }

        sql.append(" ORDER BY e.starts_at, e.event_id");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public Optional<AgendaEvent> findByIdAndUserId(long eventId, long userId) {
        List<AgendaEvent> rows = jdbc.query(
                BASE_SELECT + " WHERE e.event_id = ? AND e.user_id = ?",
                MAPPER, eventId, userId);
        return rows.stream().findFirst();
    }

    public List<AgendaEvent> findToday(long userId) {
        OffsetDateTime start = TimeUtils.startOfDay(TimeUtils.today());
        OffsetDateTime end = start.plusDays(1);
        return jdbc.query(BASE_SELECT + """
                 WHERE e.user_id = ? AND e.starts_at >= ? AND e.starts_at < ?
                   AND e.status <> 'CANCELLED'
                 ORDER BY e.starts_at
                """, MAPPER, userId, start, end);
    }

    public List<AgendaEvent> findUpcoming(long userId, int days) {
        OffsetDateTime start = TimeUtils.startOfDay(TimeUtils.today()).plusDays(1);
        OffsetDateTime end = start.plusDays(days);
        return jdbc.query(BASE_SELECT + """
                 WHERE e.user_id = ? AND e.starts_at >= ? AND e.starts_at < ?
                   AND e.status <> 'CANCELLED'
                 ORDER BY e.starts_at
                 LIMIT 12
                """, MAPPER, userId, start, end);
    }

    public DashboardStats stats(long userId) {
        LocalDate today = TimeUtils.today();
        OffsetDateTime todayStart = TimeUtils.startOfDay(today);
        OffsetDateTime tomorrow = todayStart.plusDays(1);
        OffsetDateTime weekEnd = todayStart.plusDays(7);
        OffsetDateTime monthStart = TimeUtils.startOfDay(today.withDayOfMonth(1));
        OffsetDateTime nextMonth = TimeUtils.startOfDay(today.withDayOfMonth(1).plusMonths(1));

        long todayCount = count("""
                SELECT count(*) FROM agenda_event
                WHERE user_id = ? AND starts_at >= ? AND starts_at < ? AND status <> 'CANCELLED'
                """, userId, todayStart, tomorrow);

        long weekCount = count("""
                SELECT count(*) FROM agenda_event
                WHERE user_id = ? AND starts_at >= ? AND starts_at < ? AND status <> 'CANCELLED'
                """, userId, todayStart, weekEnd);

        long overdueCount = count("""
                SELECT count(*) FROM agenda_event
                WHERE user_id = ? AND ends_at < ? AND status = 'PLANNED'
                """, userId, TimeUtils.now());

        long doneCount = count("""
                SELECT count(*) FROM agenda_event
                WHERE user_id = ? AND status = 'DONE' AND starts_at >= ? AND starts_at < ?
                """, userId, monthStart, nextMonth);

        return new DashboardStats(todayCount, weekCount, overdueCount, doneCount);
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    public long createEvent(long userId, Long categoryId, String title, String description,
                            String location, OffsetDateTime startsAt, OffsetDateTime endsAt,
                            int priority) {
        try {
            Long id = jdbc.execute((ConnectionCallback<Long>) connection -> {
                try (CallableStatement call = connection.prepareCall(
                        "{call sp_create_event(?, ?, ?, ?, ?, ?, ?, ?, ?)}")) {
                    call.setLong(1, userId);
                    if (categoryId == null) {
                        call.setNull(2, Types.BIGINT);
                    } else {
                        call.setLong(2, categoryId);
                    }
                    call.setString(3, title);
                    call.setString(4, description);
                    call.setString(5, location);
                    call.setObject(6, startsAt);
                    call.setObject(7, endsAt);
                    call.setShort(8, (short) priority);
                    call.registerOutParameter(9, Types.BIGINT);
                    call.execute();
                    return call.getLong(9);
                }
            });
            return id == null ? 0 : id;
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void updateEvent(long eventId, long userId, Long categoryId, String title,
                            String description, String location, OffsetDateTime startsAt,
                            OffsetDateTime endsAt, String status, int priority) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall(
                        "{call sp_update_event(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}")) {
                    call.setLong(1, eventId);
                    call.setLong(2, userId);
                    if (categoryId == null) {
                        call.setNull(3, Types.BIGINT);
                    } else {
                        call.setLong(3, categoryId);
                    }
                    call.setString(4, title);
                    call.setString(5, description);
                    call.setString(6, location);
                    call.setObject(7, startsAt);
                    call.setObject(8, endsAt);
                    call.setString(9, status);
                    call.setShort(10, (short) priority);
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void deleteEvent(long eventId, long userId) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall("{call sp_delete_event(?, ?)}")) {
                    call.setLong(1, eventId);
                    call.setLong(2, userId);
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void setStatus(long eventId, long userId, String status) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall("{call sp_set_event_status(?, ?, ?)}")) {
                    call.setLong(1, eventId);
                    call.setLong(2, userId);
                    call.setString(3, status);
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void setEventTags(long eventId, long userId, List<Long> tagIds) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall("{call sp_set_event_tags(?, ?, ?)}")) {
                    call.setLong(1, eventId);
                    call.setLong(2, userId);
                    List<Long> ids = tagIds == null ? List.of() : tagIds;
                    call.setArray(3, connection.createArrayOf("bigint", ids.toArray(Long[]::new)));
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }
}
