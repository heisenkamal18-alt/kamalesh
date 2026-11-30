package com.college.chat.repository;

import com.college.chat.model.Message;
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
public class MessageRepository {

    private final JdbcTemplate jdbcTemplate;

    public MessageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Message> messageRowMapper = (rs, rowNum) -> {
        Message msg = new Message();
        msg.setId(rs.getLong("id"));
        msg.setMessageUuid(rs.getString("message_uuid"));
        msg.setSenderId(rs.getLong("sender_id"));
        
        long recId = rs.getLong("recipient_id");
        msg.setRecipientId(rs.wasNull() ? null : recId);

        long roomId = rs.getLong("room_id");
        msg.setRoomId(rs.wasNull() ? null : roomId);

        msg.setContent(rs.getString("content"));
        msg.setVersion(rs.getInt("version"));
        msg.setClientSeq(rs.getInt("client_seq"));
        msg.setServerSeq(rs.getLong("server_seq"));
        msg.setStatus(rs.getString("status"));
        msg.setDeleted(rs.getBoolean("is_deleted"));

        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) msg.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) msg.setUpdatedAt(updated.toLocalDateTime());

        // Join fields if present in query
        try {
            msg.setSenderName(rs.getString("sender_name"));
            msg.setSenderAvatar(rs.getString("sender_avatar"));
        } catch (Exception ignored) {}

        try {
            msg.setRecipientName(rs.getString("recipient_name"));
        } catch (Exception ignored) {}

        try {
            msg.setRoomName(rs.getString("room_name"));
        } catch (Exception ignored) {}

        return msg;
    };

    public Optional<Message> findById(Long id) {
        String sql = """
            SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                   r.display_name AS recipient_name, cr.name AS room_name
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            LEFT JOIN users r ON m.recipient_id = r.id
            LEFT JOIN chat_rooms cr ON m.room_id = cr.id
            WHERE m.id = ?
        """;
        List<Message> list = jdbcTemplate.query(sql, messageRowMapper, id);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<Message> findByUuid(String uuid) {
        String sql = """
            SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                   r.display_name AS recipient_name, cr.name AS room_name
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            LEFT JOIN users r ON m.recipient_id = r.id
            LEFT JOIN chat_rooms cr ON m.room_id = cr.id
            WHERE m.message_uuid = ?
        """;
        List<Message> list = jdbcTemplate.query(sql, messageRowMapper, uuid);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Message save(Message msg) {
        String sql = "INSERT INTO messages (message_uuid, sender_id, recipient_id, room_id, content, version, client_seq, server_seq, status, is_deleted) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, msg.getMessageUuid());
            ps.setLong(2, msg.getSenderId());
            if (msg.getRecipientId() != null) ps.setLong(3, msg.getRecipientId());
            else ps.setNull(3, java.sql.Types.BIGINT);

            if (msg.getRoomId() != null) ps.setLong(4, msg.getRoomId());
            else ps.setNull(4, java.sql.Types.BIGINT);

            ps.setString(5, msg.getContent());
            ps.setInt(6, msg.getVersion() > 0 ? msg.getVersion() : 1);
            ps.setInt(7, msg.getClientSeq());
            ps.setLong(8, msg.getServerSeq());
            ps.setString(9, msg.getStatus() != null ? msg.getStatus() : "SENT");
            ps.setBoolean(10, msg.isDeleted());
            return ps;
        }, keyHolder);

        try {
            if (keyHolder.getKeyList() != null && !keyHolder.getKeyList().isEmpty()) {
                Object val = keyHolder.getKeyList().get(0).get("id");
                if (val instanceof Number n) msg.setId(n.longValue());
            } else if (keyHolder.getKey() != null) {
                msg.setId(keyHolder.getKey().longValue());
            }
        } catch (Exception ignored) {}
        return msg;
    }

    /**
     * Optimistic locking update: ONLY updates if version in DB matches expectedCurrentVersion.
     * Returns 1 if successful, 0 if conflict occurred!
     */
    public int updateContentAndVersion(Long id, String newContent, int expectedCurrentVersion, int newVersion, String newStatus) {
        String sql = "UPDATE messages SET content = ?, version = ?, status = ?, updated_at = ? WHERE id = ? AND version = ? AND is_deleted = FALSE";
        return jdbcTemplate.update(sql, newContent, newVersion, newStatus, Timestamp.valueOf(LocalDateTime.now()), id, expectedCurrentVersion);
    }

    /**
     * Soft delete with optimistic lock check.
     */
    public int softDelete(Long id, int expectedCurrentVersion) {
        String sql = "UPDATE messages SET is_deleted = TRUE, content = 'This message was deleted', status = 'DELETED', version = version + 1, updated_at = ? WHERE id = ? AND version = ?";
        return jdbcTemplate.update(sql, Timestamp.valueOf(LocalDateTime.now()), id, expectedCurrentVersion);
    }

    public List<Message> getRoomMessages(Long roomId, int limit) {
        String sql = """
            SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                   NULL AS recipient_name, cr.name AS room_name
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            JOIN chat_rooms cr ON m.room_id = cr.id
            WHERE m.room_id = ?
            ORDER BY m.id ASC
            LIMIT ?
        """;
        return jdbcTemplate.query(sql, messageRowMapper, roomId, limit);
    }

    public List<Message> getDirectMessages(Long user1, Long user2, int limit) {
        String sql = """
            SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                   r.display_name AS recipient_name, NULL AS room_name
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            JOIN users r ON m.recipient_id = r.id
            WHERE (m.sender_id = ? AND m.recipient_id = ?)
               OR (m.sender_id = ? AND m.recipient_id = ?)
            ORDER BY m.id ASC
            LIMIT ?
        """;
        return jdbcTemplate.query(sql, messageRowMapper, user1, user2, user2, user1, limit);
    }

    public List<Message> searchMessages(String keyword, Long roomId, Long userId) {
        String queryPattern = "%" + keyword.trim() + "%";
        if (roomId != null) {
            String sql = """
                SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                       NULL AS recipient_name, cr.name AS room_name
                FROM messages m
                JOIN users u ON m.sender_id = u.id
                JOIN chat_rooms cr ON m.room_id = cr.id
                WHERE m.room_id = ? AND m.content LIKE ? AND m.is_deleted = FALSE
                ORDER BY m.id DESC LIMIT 50
            """;
            return jdbcTemplate.query(sql, messageRowMapper, roomId, queryPattern);
        } else if (userId != null) {
            String sql = """
                SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                       r.display_name AS recipient_name, NULL AS room_name
                FROM messages m
                JOIN users u ON m.sender_id = u.id
                LEFT JOIN users r ON m.recipient_id = r.id
                WHERE (m.sender_id = ? OR m.recipient_id = ?) AND m.content LIKE ? AND m.is_deleted = FALSE
                ORDER BY m.id DESC LIMIT 50
            """;
            return jdbcTemplate.query(sql, messageRowMapper, userId, userId, queryPattern);
        } else {
            String sql = """
                SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                       r.display_name AS recipient_name, cr.name AS room_name
                FROM messages m
                JOIN users u ON m.sender_id = u.id
                LEFT JOIN users r ON m.recipient_id = r.id
                LEFT JOIN chat_rooms cr ON m.room_id = cr.id
                WHERE m.content LIKE ? AND m.is_deleted = FALSE
                ORDER BY m.id DESC LIMIT 50
            """;
            return jdbcTemplate.query(sql, messageRowMapper, queryPattern);
        }
    }

    public long getNextServerSeq() {
        Long maxSeq = jdbcTemplate.queryForObject("SELECT COALESCE(MAX(server_seq), 0) FROM messages", Long.class);
        return (maxSeq != null ? maxSeq : 0) + 1;
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM messages", Long.class);
        return count != null ? count : 0;
    }

    public List<Message> findRecentActivity(int limit) {
        String sql = """
            SELECT m.*, u.display_name AS sender_name, u.avatar_url AS sender_avatar,
                   r.display_name AS recipient_name, cr.name AS room_name
            FROM messages m
            JOIN users u ON m.sender_id = u.id
            LEFT JOIN users r ON m.recipient_id = r.id
            LEFT JOIN chat_rooms cr ON m.room_id = cr.id
            ORDER BY m.id DESC
            LIMIT ?
        """;
        return jdbcTemplate.query(sql, messageRowMapper, limit);
    }
}
