package com.college.chat.repository;

import com.college.chat.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<User> userRowMapper = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setSalt(rs.getString("salt"));
        user.setDisplayName(rs.getString("display_name"));
        user.setAvatarUrl(rs.getString("avatar_url"));
        user.setBio(rs.getString("bio"));
        user.setStatus(rs.getString("status"));
        
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) user.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) user.setUpdatedAt(updated.toLocalDateTime());

        return user;
    };

    public Optional<User> findById(Long id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        List<User> list = jdbcTemplate.query(sql, userRowMapper, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        List<User> list = jdbcTemplate.query(sql, userRowMapper, username);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        List<User> list = jdbcTemplate.query(sql, userRowMapper, email);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public User save(User user) {
        String sql = "INSERT INTO users (username, email, password_hash, salt, display_name, avatar_url, bio, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getSalt());
            ps.setString(5, user.getDisplayName());
            ps.setString(6, user.getAvatarUrl());
            ps.setString(7, user.getBio());
            ps.setString(8, user.getStatus() != null ? user.getStatus() : "ONLINE");
            return ps;
        }, keyHolder);

        try {
            if (keyHolder.getKeyList() != null && !keyHolder.getKeyList().isEmpty()) {
                Object val = keyHolder.getKeyList().get(0).get("id");
                if (val instanceof Number n) user.setId(n.longValue());
            } else if (keyHolder.getKey() != null) {
                user.setId(keyHolder.getKey().longValue());
            }
        } catch (Exception ignored) {}
        return user;
    }

    public int updateProfile(Long userId, String displayName, String bio, String avatarUrl) {
        String sql = "UPDATE users SET display_name = ?, bio = ?, avatar_url = ?, updated_at = ? WHERE id = ?";
        return jdbcTemplate.update(sql, displayName, bio, avatarUrl, Timestamp.valueOf(LocalDateTime.now()), userId);
    }

    public int updateStatus(Long userId, String status) {
        String sql = "UPDATE users SET status = ?, updated_at = ? WHERE id = ?";
        return jdbcTemplate.update(sql, status, Timestamp.valueOf(LocalDateTime.now()), userId);
    }

    public List<User> findAll() {
        String sql = "SELECT * FROM users ORDER BY display_name ASC";
        return jdbcTemplate.query(sql, userRowMapper);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Long.class);
        return count != null ? count : 0;
    }

    public long countActive() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE status != 'OFFLINE'", Long.class);
        return count != null ? count : 0;
    }
}
