package com.zenzone.repository;

import com.zenzone.model.Tag;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class TagRepository {

    private static final RowMapper<Tag> MAPPER = (rs, rowNum) -> new Tag(
            rs.getLong("tag_id"),
            rs.getLong("user_id"),
            rs.getString("name"),
            rs.getString("color"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public TagRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Tag> findByUserId(long userId) {
        return jdbc.query("""
                SELECT tag_id, user_id, name, color, created_at, updated_at
                FROM tag
                WHERE user_id = ?
                ORDER BY lower(name)
                """, MAPPER, userId);
    }

    public Optional<Tag> findByIdAndUserId(long id, long userId) {
        List<Tag> rows = jdbc.query("""
                SELECT tag_id, user_id, name, color, created_at, updated_at
                FROM tag
                WHERE tag_id = ? AND user_id = ?
                """, MAPPER, id, userId);
        return rows.stream().findFirst();
    }

    public long insert(long userId, String name, String color) {
        Long id = jdbc.queryForObject("""
                INSERT INTO tag (user_id, name, color)
                VALUES (?, ?, ?)
                RETURNING tag_id
                """, Long.class, userId, name, color);
        return id == null ? 0 : id;
    }

    public void update(long id, long userId, String name, String color) {
        jdbc.update("""
                UPDATE tag
                SET name = ?, color = ?
                WHERE tag_id = ? AND user_id = ?
                """, name, color, id, userId);
    }

    public void delete(long id, long userId) {
        jdbc.update("DELETE FROM tag WHERE tag_id = ? AND user_id = ?", id, userId);
    }

    public boolean nameExists(long userId, String name, Long excludedId) {
        String sql = """
                SELECT count(*) FROM tag
                WHERE user_id = ? AND lower(name) = lower(?)
                """;
        Integer count;
        if (excludedId == null) {
            count = jdbc.queryForObject(sql, Integer.class, userId, name);
        } else {
            count = jdbc.queryForObject(sql + " AND tag_id <> ?", Integer.class, userId, name, excludedId);
        }
        return count != null && count > 0;
    }

    public List<Long> findTagIdsByEventId(long eventId) {
        return jdbc.queryForList(
                "SELECT tag_id FROM event_tag WHERE event_id = ? ORDER BY tag_id",
                Long.class, eventId);
    }
}
