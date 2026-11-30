package com.college.chat.model;

import java.time.LocalDateTime;

public class RoomMember {
    private Long id;
    private Long roomId;
    private Long userId;
    private String role; // ADMIN, MEMBER
    private LocalDateTime joinedAt;

    public RoomMember() {}

    public RoomMember(Long id, Long roomId, Long userId, String role) {
        this.id = id;
        this.roomId = roomId;
        this.userId = userId;
        this.role = role;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }
}
