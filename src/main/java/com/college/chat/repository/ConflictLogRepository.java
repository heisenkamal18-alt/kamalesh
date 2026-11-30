package com.college.chat.repository;

import com.college.chat.model.ConflictLog;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ConflictLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public ConflictLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ConflictLog> logRowMapper = (rs, rowNum) -> {
        ConflictLog log = new ConflictLog();
        log.setId(rs.getLong("id"));
        log.setConflictUuid(rs.getString("conflict_uuid"));
        log.setConflictType(rs.getString("conflict_type"));
        log.setUserId(rs.getLong("user_id"));

        long msgId = rs.getLong("message_id");
        log.setMessageId(rs.wasNull() ? null : msgId);

        long roomId = rs.getLong("room_id");
        log.setRoomId(rs.wasNull() ? null : roomId);

        log.setExpectedValue(rs.getString("expected_value"));
        log.setReceivedValue(rs.getString("received_value"));
        log.setResolutionStatus(rs.getString("resolution_status"));
        log.setDetails(rs.getString("details"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) log.setCreatedAt(created.toLocalDateTime());

        try {
            log.setUsername(rs.getString("username"));
        } catch (Exception ignored) {}

        return log;
    };

    public ConflictLog save(ConflictLog log) {
        String sql = "INSERT INTO conflict_logs (conflict_uuid, conflict_type, user_id, message_id, room_id, expected_value, received_value, resolution_status, details) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, log.getConflictUuid());
            ps.setString(2, log.getConflictType());
            ps.setLong(3, log.getUserId());
            if (log.getMessageId() != null) ps.setLong(4, log.getMessageId());
            else ps.setNull(4, java.sql.Types.BIGINT);

            if (log.getRoomId() != null) ps.setLong(5, log.getRoomId());
            else ps.setNull(5, java.sql.Types.BIGINT);

            ps.setString(6, log.getExpectedValue());
            ps.setString(7, log.getReceivedValue());
            ps.setString(8, log.getResolutionStatus() != null ? log.getResolutionStatus() : "DETECTED");
            ps.setString(9, log.getDetails());
            return ps;
        }, keyHolder);

        try {
            if (keyHolder.getKeyList() != null && !keyHolder.getKeyList().isEmpty()) {
                Object val = keyHolder.getKeyList().get(0).get("id");
                if (val instanceof Number n) log.setId(n.longValue());
            } else if (keyHolder.getKey() != null) {
                log.setId(keyHolder.getKey().longValue());
            }
        } catch (Exception ignored) {}

        return log;
    }

    public Optional<ConflictLog> findById(Long id) {
        String sql = """
            SELECT c.*, u.display_name AS username
            FROM conflict_logs c
            JOIN users u ON c.user_id = u.id
            WHERE c.id = ?
        """;
        List<ConflictLog> list = jdbcTemplate.query(sql, logRowMapper, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<ConflictLog> findByUuid(String uuid) {
        String sql = """
            SELECT c.*, u.display_name AS username
            FROM conflict_logs c
            JOIN users u ON c.user_id = u.id
            WHERE c.conflict_uuid = ?
        """;
        List<ConflictLog> list = jdbcTemplate.query(sql, logRowMapper, uuid);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<ConflictLog> findAll(int limit) {
        String sql = """
            SELECT c.*, u.display_name AS username
            FROM conflict_logs c
            JOIN users u ON c.user_id = u.id
            ORDER BY c.id DESC
            LIMIT ?
        """;
        return jdbcTemplate.query(sql, logRowMapper, limit);
    }

    public List<ConflictLog> findByUserId(Long userId, int limit) {
        String sql = """
            SELECT c.*, u.display_name AS username
            FROM conflict_logs c
            JOIN users u ON c.user_id = u.id
            WHERE c.user_id = ?
            ORDER BY c.id DESC
            LIMIT ?
        """;
        return jdbcTemplate.query(sql, logRowMapper, userId, limit);
    }

    public int updateResolutionStatus(String conflictUuid, String newStatus, String resolutionDetails) {
        String sql = "UPDATE conflict_logs SET resolution_status = ?, details = CONCAT(COALESCE(details, ''), ' | Resolution: ', ?) WHERE conflict_uuid = ?";
        return jdbcTemplate.update(sql, newStatus, resolutionDetails, conflictUuid);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM conflict_logs", Long.class);
        return count != null ? count : 0;
    }

    public long countResolved() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM conflict_logs WHERE resolution_status LIKE 'RESOLVED%' OR resolution_status = 'SUPPRESSED'", Long.class);
        return count != null ? count : 0;
    }

    public Map<String, Integer> getConflictCountsByType() {
        String sql = "SELECT conflict_type, COUNT(*) as cnt FROM conflict_logs GROUP BY conflict_type";
        Map<String, Integer> map = new HashMap<>();
        jdbcTemplate.query(sql, rs -> {
            map.put(rs.getString("conflict_type"), rs.getInt("cnt"));
        });
        return map;
    }
}
