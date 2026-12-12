package com.zenzone.repository;

import com.zenzone.model.Category;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class CategoryRepository {

    private static final RowMapper<Category> MAPPER = (rs, rowNum) -> new Category(
            rs.getLong("category_id"),
            rs.getLong("user_id"),
            rs.getString("name"),
            rs.getString("color"),
            rs.getString("description"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public CategoryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Category> findByUserId(long userId) {
        return jdbc.query("""
                SELECT category_id, user_id, name, color, description, created_at, updated_at
                FROM category
                WHERE user_id = ?
                ORDER BY lower(name)
                """, MAPPER, userId);
    }

    public Optional<Category> findByIdAndUserId(long id, long userId) {
        List<Category> rows = jdbc.query("""
                SELECT category_id, user_id, name, color, description, created_at, updated_at
                FROM category
                WHERE category_id = ? AND user_id = ?
                """, MAPPER, id, userId);
        return rows.stream().findFirst();
    }

    public long insert(long userId, String name, String color, String description) {
        Long id = jdbc.queryForObject("""
                INSERT INTO category (user_id, name, color, description)
                VALUES (?, ?, ?, ?)
                RETURNING category_id
                """, Long.class, userId, name, color, description);
        return id == null ? 0 : id;
    }

    public void update(long id, long userId, String name, String color, String description) {
        jdbc.update("""
                UPDATE category
                SET name = ?, color = ?, description = ?
                WHERE category_id = ? AND user_id = ?
                """, name, color, description, id, userId);
    }

    public void delete(long id, long userId) {
        jdbc.update("DELETE FROM category WHERE category_id = ? AND user_id = ?", id, userId);
    }

    public boolean nameExists(long userId, String name, Long excludedId) {
        String sql = """
                SELECT count(*) FROM category
                WHERE user_id = ? AND lower(name) = lower(?)
                """;
        Integer count;
        if (excludedId == null) {
            count = jdbc.queryForObject(sql, Integer.class, userId, name);
        } else {
            count = jdbc.queryForObject(sql + " AND category_id <> ?", Integer.class, userId, name, excludedId);
        }
        return count != null && count > 0;
    }
}
