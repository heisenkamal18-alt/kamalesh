package com.college.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class EditMessageDto {
    @NotNull(message = "Message ID is required")
    private Long messageId;

    @NotBlank(message = "New content cannot be empty")
    private String newContent;

    @NotNull(message = "Base version is required for optimistic locking")
    private Integer baseVersion;

    private Integer clientSeq;

    public EditMessageDto() {}

    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }

    public String getNewContent() { return newContent; }
    public void setNewContent(String newContent) { this.newContent = newContent; }

    public Integer getBaseVersion() { return baseVersion; }
    public void setBaseVersion(Integer baseVersion) { this.baseVersion = baseVersion; }

    public Integer getClientSeq() { return clientSeq; }
    public void setClientSeq(Integer clientSeq) { this.clientSeq = clientSeq; }
}
