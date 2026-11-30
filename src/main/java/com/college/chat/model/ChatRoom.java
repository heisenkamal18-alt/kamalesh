package com.college.chat.model;

import java.time.LocalDateTime;

public class ChatRoom {
    private Long id;
    private String roomUuid;
    private String name;
    private String description;
    private Long createdBy;
    private boolean isPrivate;
    private LocalDateTime createdAt;
    private int memberCount;

    public ChatRoom() {}

    public ChatRoom(Long id, String roomUuid, String name, String description, Long createdBy, boolean isPrivate) {
        this.id = id;
        this.roomUuid = roomUuid;
        this.name = name;
        this.description = description;
        this.createdBy = createdBy;
        this.isPrivate = isPrivate;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRoomUuid() { return roomUuid; }
    public void setRoomUuid(String roomUuid) { this.roomUuid = roomUuid; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public boolean isPrivate() { return isPrivate; }
    public void setPrivate(boolean aPrivate) { isPrivate = aPrivate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getMemberCount() { return memberCount; }
    public void setMemberCount(int memberCount) { this.memberCount = memberCount; }
}
