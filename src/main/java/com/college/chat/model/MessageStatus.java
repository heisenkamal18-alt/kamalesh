package com.college.chat.model;

/**
 * Message status tracking lifecycle.
 */
public enum MessageStatus {
    SENT,
    DELIVERED,
    READ,
    EDITED,
    DELETED,
    CONFLICT_FLAGGED,
    CONFLICT_RESOLVED
}
