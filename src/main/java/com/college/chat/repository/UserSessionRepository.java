package com.college.chat.repository;

import com.college.chat.model.UserSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class UserSessionRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserSessionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<UserSession> sessionRowMapper = (rs, rowNum) -> {
        UserSession s = new UserSession();
        s.setId(rs.getLong("id"));
        s.setUserId(rs.getLong("user_id"));
        s.setSessionToken(rs.getString("session_token"));
        s.setDeviceInfo(rs.getString("device_info"));
        s.setIpAddress(rs.getString("ip_address"));
        s.setActive(rs.getBoolean("is_active"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) s.setCreatedAt(created.toLocalDateTime());
        Timestamp hb = rs.getTimestamp("last_heartbeat");
        if (hb != null) s.setLastHeartbeat(hb.toLocalDateTime());

        return s;
    };

    public Optional<UserSession> findActiveByUserId(Long userId) {
        String sql = "SELECT * FROM user_sessions WHERE user_id = ? AND is_active = TRUE ORDER BY id DESC LIMIT 1";
        List<UserSession> list = jdbcTemplate.query(sql, sessionRowMapper, userId);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<UserSession> findByToken(String token) {
        String sql = "SELECT * FROM user_sessions WHERE session_token = ? AND is_active = TRUE";
        List<UserSession> list = jdbcTemplate.query(sql, sessionRowMapper, token);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public void save(UserSession session) {
        String sql = "INSERT INTO user_sessions (user_id, session_token, device_info, ip_address, is_active) VALUES (?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, session.getUserId(), session.getSessionToken(), session.getDeviceInfo(), session.getIpAddress(), session.isActive());
    }

    public void updateHeartbeat(String sessionToken) {
        String sql = "UPDATE user_sessions SET last_heartbeat = ? WHERE session_token = ?";
        jdbcTemplate.update(sql, Timestamp.valueOf(LocalDateTime.now()), sessionToken);
    }

    public void invalidateAllForUser(Long userId) {
        String sql = "UPDATE user_sessions SET is_active = FALSE WHERE user_id = ?";
        jdbcTemplate.update(sql, userId);
    }

    public void invalidateByToken(String token) {
        String sql = "UPDATE user_sessions SET is_active = FALSE WHERE session_token = ?";
        jdbcTemplate.update(sql, token);
    }
}
