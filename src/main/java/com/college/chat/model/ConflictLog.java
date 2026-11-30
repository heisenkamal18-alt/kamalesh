package com.college.chat.model;

import java.time.LocalDateTime;

public class ConflictLog {
    private Long id;
    private String conflictUuid;
    private String conflictType; // SIMULTANEOUS_EDIT, DUPLICATE_MESSAGE, OUT_OF_ORDER_PACKET, DUPLICATE_LOGIN_SESSION, SIMULTANEOUS_DELETE
    private Long userId;
    private String username;
    private Long messageId;
    private Long roomId;
    private String expectedValue;
    private String receivedValue;
    private String resolutionStatus; // DETECTED, REJECTED, RESOLVED_CLIENT_OVERWRITE, RESOLVED_ACCEPTED_SERVER, SUPPRESSED
    private String details;
    private LocalDateTime createdAt;

    public ConflictLog() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getConflictUuid() { return conflictUuid; }
    public void setConflictUuid(String conflictUuid) { this.conflictUuid = conflictUuid; }

    public String getConflictType() { return conflictType; }
    public void setConflictType(String conflictType) { this.conflictType = conflictType; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public String getExpectedValue() { return expectedValue; }
    public void setExpectedValue(String expectedValue) { this.expectedValue = expectedValue; }

    public String getReceivedValue() { return receivedValue; }
    public void setReceivedValue(String receivedValue) { this.receivedValue = receivedValue; }

    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
