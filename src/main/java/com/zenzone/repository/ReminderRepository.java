package com.zenzone.repository;

import com.zenzone.exception.BusinessException;
import com.zenzone.model.Reminder;
import com.zenzone.util.DbErrors;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class ReminderRepository {

    private static final RowMapper<Reminder> MAPPER = (rs, rowNum) -> new Reminder(
            rs.getLong("reminder_id"),
            rs.getLong("event_id"),
            rs.getString("event_title"),
            rs.getObject("remind_at", OffsetDateTime.class),
            rs.getString("message"),
            rs.getBoolean("is_sent"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public ReminderRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Reminder> findByEventId(long eventId) {
        return jdbc.query("""
                SELECT r.reminder_id, r.event_id, e.title AS event_title, r.remind_at,
                       r.message, r.is_sent, r.created_at, r.updated_at
                FROM reminder r
                JOIN agenda_event e ON e.event_id = r.event_id
                WHERE r.event_id = ?
                ORDER BY r.remind_at
                """, MAPPER, eventId);
    }

    public long createReminder(long eventId, long userId, OffsetDateTime remindAt, String message) {
        try {
            Long id = jdbc.execute((ConnectionCallback<Long>) connection -> {
                try (CallableStatement call = connection.prepareCall(
                        "{call sp_create_reminder(?, ?, ?, ?, ?)}")) {
                    call.setLong(1, eventId);
                    call.setLong(2, userId);
                    call.setObject(3, remindAt);
                    call.setString(4, message);
                    call.registerOutParameter(5, Types.BIGINT);
                    call.execute();
                    return call.getLong(5);
                }
            });
            return id == null ? 0 : id;
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void updateReminder(long reminderId, long userId, OffsetDateTime remindAt, String message) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall(
                        "{call sp_update_reminder(?, ?, ?, ?)}")) {
                    call.setLong(1, reminderId);
                    call.setLong(2, userId);
                    call.setObject(3, remindAt);
                    call.setString(4, message);
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }

    public void deleteReminder(long reminderId, long userId) {
        try {
            jdbc.execute((ConnectionCallback<Void>) connection -> {
                try (CallableStatement call = connection.prepareCall("{call sp_delete_reminder(?, ?)}")) {
                    call.setLong(1, reminderId);
                    call.setLong(2, userId);
                    call.execute();
                }
                return null;
            });
        } catch (DataAccessException ex) {
            throw new BusinessException(DbErrors.message(ex), ex);
        }
    }
}
