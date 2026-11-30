package com.college.chat.repository;

import com.college.chat.model.ChatRoom;
import com.college.chat.model.RoomMember;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class ChatRoomRepository {

    private final JdbcTemplate jdbcTemplate;

    public ChatRoomRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ChatRoom> roomRowMapper = (rs, rowNum) -> {
        ChatRoom room = new ChatRoom();
        room.setId(rs.getLong("id"));
        room.setRoomUuid(rs.getString("room_uuid"));
        room.setName(rs.getString("name"));
        room.setDescription(rs.getString("description"));
        room.setCreatedBy(rs.getLong("created_by"));
        room.setPrivate(rs.getBoolean("is_private"));
        
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) room.setCreatedAt(created.toLocalDateTime());

        return room;
    };

    public Optional<ChatRoom> findById(Long id) {
        String sql = "SELECT * FROM chat_rooms WHERE id = ?";
        List<ChatRoom> list = jdbcTemplate.query(sql, roomRowMapper, id);
        if (list.isEmpty()) return Optional.empty();
        ChatRoom room = list.get(0);
        room.setMemberCount(countMembers(room.getId()));
        return Optional.of(room);
    }

    public Optional<ChatRoom> findByUuid(String uuid) {
        String sql = "SELECT * FROM chat_rooms WHERE room_uuid = ?";
        List<ChatRoom> list = jdbcTemplate.query(sql, roomRowMapper, uuid);
        if (list.isEmpty()) return Optional.empty();
        ChatRoom room = list.get(0);
        room.setMemberCount(countMembers(room.getId()));
        return Optional.of(room);
    }

    public List<ChatRoom> findAll() {
        String sql = "SELECT * FROM chat_rooms ORDER BY id ASC";
        List<ChatRoom> rooms = jdbcTemplate.query(sql, roomRowMapper);
        for (ChatRoom r : rooms) {
            r.setMemberCount(countMembers(r.getId()));
        }
        return rooms;
    }

    public ChatRoom save(ChatRoom room) {
        String sql = "INSERT INTO chat_rooms (room_uuid, name, description, created_by, is_private) VALUES (?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, room.getRoomUuid());
            ps.setString(2, room.getName());
            ps.setString(3, room.getDescription());
            ps.setLong(4, room.getCreatedBy());
            ps.setBoolean(5, room.isPrivate());
            return ps;
        }, keyHolder);

        try {
            Number key = null;
            if (keyHolder.getKeyList() != null && !keyHolder.getKeyList().isEmpty()) {
                Object val = keyHolder.getKeyList().get(0).get("id");
                if (val instanceof Number n) key = n;
            } else if (keyHolder.getKey() != null) {
                key = keyHolder.getKey();
            }
            if (key != null) {
                room.setId(key.longValue());
                addMember(room.getId(), room.getCreatedBy(), "ADMIN");
            }
        } catch (Exception ignored) {}
        return room;
    }

    public void addMember(Long roomId, Long userId, String role) {
        String checkSql = "SELECT COUNT(*) FROM room_members WHERE room_id = ? AND user_id = ?";
        Integer count = jdbcTemplate.queryForObject(checkSql, Integer.class, roomId, userId);
        if (count != null && count == 0) {
            String sql = "INSERT INTO room_members (room_id, user_id, role) VALUES (?, ?, ?)";
            jdbcTemplate.update(sql, roomId, userId, role != null ? role : "MEMBER");
        }
    }

    public boolean isMember(Long roomId, Long userId) {
        String sql = "SELECT COUNT(*) FROM room_members WHERE room_id = ? AND user_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, roomId, userId);
        return count != null && count > 0;
    }

    public int countMembers(Long roomId) {
        String sql = "SELECT COUNT(*) FROM room_members WHERE room_id = ?";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, roomId);
        return count != null ? count : 0;
    }

    public List<Long> getMemberUserIds(Long roomId) {
        String sql = "SELECT user_id FROM room_members WHERE room_id = ?";
        return jdbcTemplate.queryForList(sql, Long.class, roomId);
    }
}
