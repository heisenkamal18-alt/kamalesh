-- =============================================================================
-- Java Real-Time Chat Application with Conflict Detection
-- B.Tech Information Technology Mini Project
-- Database Schema (MySQL Compatible)
-- =============================================================================

-- Drop tables in reverse dependency order if recreating
DROP TABLE IF EXISTS conflict_logs;
DROP TABLE IF EXISTS user_sessions;
DROP TABLE IF EXISTS messages;
DROP TABLE IF EXISTS room_members;
DROP TABLE IF EXISTS chat_rooms;
DROP TABLE IF EXISTS users;

-- 1. Users Table
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(64) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(255) DEFAULT NULL,
    bio VARCHAR(255) DEFAULT 'Hey there! I am using SyncWave Chat.',
    status VARCHAR(20) DEFAULT 'ONLINE', -- ONLINE, AWAY, BUSY, OFFLINE
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Chat Rooms Table
CREATE TABLE chat_rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_uuid VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) DEFAULT '',
    created_by BIGINT NOT NULL,
    is_private BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. Room Members Table
CREATE TABLE room_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) DEFAULT 'MEMBER', -- ADMIN, MEMBER
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_room_user UNIQUE (room_id, user_id)
);

-- 4. Messages Table with Versioning & Sequence Counters
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_uuid VARCHAR(64) NOT NULL UNIQUE,
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT DEFAULT NULL,    -- NULL for room messages
    room_id BIGINT DEFAULT NULL,         -- NULL for direct private messages
    content TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,       -- Increments on every edit for optimistic concurrency
    client_seq INT NOT NULL DEFAULT 1,    -- Monotonic client sequence number
    server_seq BIGINT NOT NULL DEFAULT 1, -- Monotonic server sequence number
    status VARCHAR(30) DEFAULT 'SENT',   -- SENT, DELIVERED, READ, EDITED, DELETED, CONFLICT_RESOLVED
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. User Sessions Table (For Duplicate Login Detection)
CREATE TABLE user_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_token VARCHAR(128) NOT NULL UNIQUE,
    device_info VARCHAR(255) DEFAULT 'Web Browser',
    ip_address VARCHAR(64) DEFAULT '127.0.0.1',
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_heartbeat TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 6. Conflict Logs Table (Audit Trail for Conflict Detection Engine)
CREATE TABLE conflict_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conflict_uuid VARCHAR(64) NOT NULL UNIQUE,
    conflict_type VARCHAR(50) NOT NULL,  -- SIMULTANEOUS_EDIT, DUPLICATE_MESSAGE, OUT_OF_ORDER_PACKET, DUPLICATE_LOGIN_SESSION, SIMULTANEOUS_DELETE
    user_id BIGINT NOT NULL,
    message_id BIGINT DEFAULT NULL,
    room_id BIGINT DEFAULT NULL,
    expected_value TEXT DEFAULT NULL,
    received_value TEXT DEFAULT NULL,
    resolution_status VARCHAR(35) DEFAULT 'DETECTED', -- DETECTED, REJECTED, RESOLVED_CLIENT_OVERWRITE, RESOLVED_ACCEPTED_SERVER, SUPPRESSED
    details TEXT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Indexes for optimal query performance
CREATE INDEX idx_messages_room ON messages(room_id);
CREATE INDEX idx_messages_direct ON messages(sender_id, recipient_id);
CREATE INDEX idx_messages_uuid ON messages(message_uuid);
CREATE INDEX idx_conflict_logs_user ON conflict_logs(user_id);
CREATE INDEX idx_conflict_logs_type ON conflict_logs(conflict_type);
CREATE INDEX idx_sessions_user ON user_sessions(user_id, is_active);
