package com.college.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class ConflictResolveDto {
    private String conflictUuid;

    @NotNull(message = "Message ID is required")
    private Long messageId;

    @NotBlank(message = "Action is required (OVERWRITE or ACCEPT_SERVER)")
    private String action; // OVERWRITE, ACCEPT_SERVER

    private String resolvedContent;
    private Integer newBaseVersion;

    public ConflictResolveDto() {}

    public String getConflictUuid() { return conflictUuid; }
    public void setConflictUuid(String conflictUuid) { this.conflictUuid = conflictUuid; }

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getResolvedContent() { return resolvedContent; }
    public void setResolvedContent(String resolvedContent) { this.resolvedContent = resolvedContent; }

    public Integer getNewBaseVersion() { return newBaseVersion; }
    public void setNewBaseVersion(Integer newBaseVersion) { this.newBaseVersion = newBaseVersion; }
}
