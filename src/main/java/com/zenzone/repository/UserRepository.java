package com.zenzone.repository;

import com.zenzone.model.AppUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {

    private static final String SELECT_USER = """
            SELECT u.user_id, u.username, u.email, u.password_hash, u.full_name,
                   r.name AS role_name, u.is_active, u.created_at, u.updated_at
            FROM app_user u
            JOIN role r ON r.role_id = u.role_id
            """;

    private static final RowMapper<AppUser> MAPPER = (rs, rowNum) -> new AppUser(
            rs.getLong("user_id"),
            rs.getString("username"),
            rs.getString("email"),
            rs.getString("password_hash"),
            rs.getString("full_name"),
            rs.getString("role_name"),
            rs.getBoolean("is_active"),
            rs.getObject("created_at", OffsetDateTime.class),
            rs.getObject("updated_at", OffsetDateTime.class)
    );

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<AppUser> findByLogin(String login) {
        List<AppUser> users = jdbc.query(
                SELECT_USER + " WHERE lower(u.username) = lower(?) OR lower(u.email) = lower(?)",
                MAPPER, login, login
        );
        return users.stream().findFirst();
    }

    public Optional<AppUser> findByUsername(String username) {
        List<AppUser> users = jdbc.query(
                SELECT_USER + " WHERE lower(u.username) = lower(?)",
                MAPPER, username
        );
        return users.stream().findFirst();
    }

    public Optional<AppUser> findById(long id) {
        List<AppUser> users = jdbc.query(SELECT_USER + " WHERE u.user_id = ?", MAPPER, id);
        return users.stream().findFirst();
    }

    public List<AppUser> findAll() {
        return jdbc.query(SELECT_USER + " ORDER BY u.user_id", MAPPER);
    }

    public long insert(String username, String email, String passwordHash, String fullName,
                       String roleName, boolean active) {
        Long id = jdbc.queryForObject("""
                INSERT INTO app_user (username, email, password_hash, full_name, role_id, is_active)
                VALUES (?, ?, ?, ?, (SELECT role_id FROM role WHERE name = ?), ?)
                RETURNING user_id
                """, Long.class, username, email, passwordHash, fullName, roleName, active);
        return id == null ? 0 : id;
    }

    public void update(long id, String username, String email, String fullName,
                       String roleName, boolean active) {
        jdbc.update("""
                UPDATE app_user
                SET username = ?, email = ?, full_name = ?,
                    role_id = (SELECT role_id FROM role WHERE name = ?),
                    is_active = ?
                WHERE user_id = ?
                """, username, email, fullName, roleName, active, id);
    }

    public void updateProfile(long id, String fullName, String email) {
        jdbc.update("UPDATE app_user SET full_name = ?, email = ? WHERE user_id = ?",
                fullName, email, id);
    }

    public void updatePassword(long id, String passwordHash) {
        jdbc.update("UPDATE app_user SET password_hash = ? WHERE user_id = ?", passwordHash, id);
    }

    public void setActive(long id, boolean active) {
        jdbc.update("UPDATE app_user SET is_active = ? WHERE user_id = ?", active, id);
    }

    public void delete(long id) {
        jdbc.update("DELETE FROM app_user WHERE user_id = ?", id);
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM app_user WHERE lower(username) = lower(?)",
                Integer.class, username);
        return count != null && count > 0;
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM app_user WHERE lower(email) = lower(?)",
                Integer.class, email);
        return count != null && count > 0;
    }

    public boolean existsByUsernameExcluding(String username, long excludedId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM app_user WHERE lower(username) = lower(?) AND user_id <> ?",
                Integer.class, username, excludedId);
        return count != null && count > 0;
    }

    public boolean existsByEmailExcluding(String email, long excludedId) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM app_user WHERE lower(email) = lower(?) AND user_id <> ?",
                Integer.class, email, excludedId);
        return count != null && count > 0;
    }

    public long countAdmins() {
        Long count = jdbc.queryForObject(
                "SELECT count(*) FROM app_user u JOIN role r ON r.role_id = u.role_id WHERE r.name = 'ADMIN' AND u.is_active",
                Long.class);
        return count == null ? 0 : count;
    }
}
