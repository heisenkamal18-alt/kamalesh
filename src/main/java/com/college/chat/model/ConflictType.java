package com.college.chat.model;

/**
 * Enumeration of detected conflict types in real-time communication.
 */
public enum ConflictType {
    SIMULTANEOUS_EDIT,       // Multiple users edit the same message concurrently (optimistic lock breach)
    DUPLICATE_MESSAGE,       // Identical payload or UUID submitted repeatedly within threshold window
    OUT_OF_ORDER_PACKET,     // Packet sequence regression or gap detected
    DUPLICATE_LOGIN_SESSION, // Concurrent login from another browser or device detected
    SIMULTANEOUS_DELETE      // Message edited while simultaneously deleted by another user
}
