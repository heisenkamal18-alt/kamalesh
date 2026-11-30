package com.college.chat.dto;

import java.time.LocalDateTime;

public class ConflictAlertDto {
    private String conflictId;
    private String conflictType;
    private Long messageId;
    private Long roomId;
    private Integer expectedVersion;
    private Integer currentVersion;
    private String serverContent;
    private String clientContent;
    private String message;
    private String resolutionStatus;
    private LocalDateTime timestamp;

    public ConflictAlertDto() {
        this.timestamp = LocalDateTime.now();
    }

    public String getConflictId() { return conflictId; }
    public void setConflictId(String conflictId) { this.conflictId = conflictId; }

    public String getConflictType() { return conflictType; }
    public void setConflictType(String conflictType) { this.conflictType = conflictType; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public Integer getExpectedVersion() { return expectedVersion; }
    public void setExpectedVersion(Integer expectedVersion) { this.expectedVersion = expectedVersion; }

    public Integer getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(Integer currentVersion) { this.currentVersion = currentVersion; }

    public String getServerContent() { return serverContent; }
    public void setServerContent(String serverContent) { this.serverContent = serverContent; }

    public String getClientContent() { return clientContent; }
    public void setClientContent(String clientContent) { this.clientContent = clientContent; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getResolutionStatus() { return resolutionStatus; }
    public void setResolutionStatus(String resolutionStatus) { this.resolutionStatus = resolutionStatus; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
