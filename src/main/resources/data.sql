-- =============================================================================
-- Seed Data for Project Demonstration
-- =============================================================================

-- Seed Users (password is 'password123' for all demo accounts)
INSERT INTO users (id, username, email, password_hash, salt, display_name, avatar_url, bio, status) VALUES
(1, 'alice', 'alice@college.edu', 'bb4609fd7ede19a1a39bb73b2b84e41284e7df890458f63358323e81718a0954', 'salt123', 'Alice Johnson', 'https://api.dicebear.com/7.x/bottts/svg?seed=Alice', 'Software Engineer | Concurrency & Real-Time Systems', 'ONLINE'),
(2, 'bob', 'bob@college.edu', 'bb4609fd7ede19a1a39bb73b2b84e41284e7df890458f63358323e81718a0954', 'salt123', 'Bob Smith', 'https://api.dicebear.com/7.x/bottts/svg?seed=Bob', 'Distributed Systems Enthusiast | Cloud Architect', 'ONLINE'),
(3, 'charlie', 'charlie@college.edu', 'bb4609fd7ede19a1a39bb73b2b84e41284e7df890458f63358323e81718a0954', 'salt123', 'Charlie Davis', 'https://api.dicebear.com/7.x/bottts/svg?seed=Charlie', 'Full Stack Developer | B.Tech IT Finalist', 'AWAY');

-- Seed Chat Rooms
INSERT INTO chat_rooms (id, room_uuid, name, description, created_by, is_private) VALUES
(1, 'room-gen-001', 'General Discussion', 'Open forum for all students, developers, and project team members.', 1, FALSE),
(2, 'room-tech-002', 'Tech & Concurrency Hub', 'Deep dive into WebSocket STOMP, optimistic locking, and conflict resolution.', 2, FALSE),
(3, 'room-proj-003', 'Mini Project Evaluation', 'Project review, live demonstration tasks, and presentation checklist.', 1, FALSE);

-- Seed Room Members
INSERT INTO room_members (room_id, user_id, role) VALUES
(1, 1, 'ADMIN'),
(1, 2, 'MEMBER'),
(1, 3, 'MEMBER'),
(2, 1, 'MEMBER'),
(2, 2, 'ADMIN'),
(2, 3, 'MEMBER'),
(3, 1, 'ADMIN'),
(3, 2, 'MEMBER'),
(3, 3, 'MEMBER');

-- Seed Messages
INSERT INTO messages (id, message_uuid, sender_id, recipient_id, room_id, content, version, client_seq, server_seq, status, is_deleted) VALUES
(1, 'msg-seed-001', 1, NULL, 1, 'Welcome everyone to the SyncWave Real-Time Chat with Conflict Detection Engine!', 1, 1, 1, 'SENT', FALSE),
(2, 'msg-seed-002', 2, NULL, 1, 'Hello Alice! Glad to test the distributed conflict detection mechanisms today.', 1, 1, 2, 'SENT', FALSE),
(3, 'msg-seed-003', 3, NULL, 1, 'The UI design looks super sleek, just like WhatsApp with dark mode support!', 1, 1, 3, 'SENT', FALSE),
(4, 'msg-seed-004', 1, NULL, 2, 'Remember that version numbers increment monotonically with every edit.', 1, 2, 4, 'SENT', FALSE),
(5, 'msg-seed-005', 2, NULL, 2, 'Yes! If two users submit simultaneous updates based on version 1, one succeeds and the other gets an optimistic concurrency conflict.', 2, 2, 5, 'EDITED', FALSE),
(6, 'msg-seed-006', 1, 2, NULL, 'Hey Bob, this is a private one-to-one encrypted test channel.', 1, 3, 6, 'READ', FALSE),
(7, 'msg-seed-007', 2, 1, NULL, 'Received loud and clear, Alice. Sequence numbers are aligning nicely.', 1, 3, 7, 'READ', FALSE);

-- Seed Conflict Logs (Pre-recorded for viva demonstration)
INSERT INTO conflict_logs (id, conflict_uuid, conflict_type, user_id, message_id, room_id, expected_value, received_value, resolution_status, details) VALUES
(1, 'conf-seed-001', 'SIMULTANEOUS_EDIT', 2, 5, 2, 'Version: 1', 'Version: 1 (Stale)', 'REJECTED', 'Simultaneous edit collision detected. Client submitted update with baseVersion=1 while message was already at version 2.'),
(2, 'conf-seed-002', 'DUPLICATE_MESSAGE', 3, NULL, 1, 'Hash: d3b07384d113edec49eaa6238ad5ff00', 'Hash: d3b07384d113edec49eaa6238ad5ff00', 'SUPPRESSED', 'Duplicate message packet suppressed within 1200ms sliding window to prevent duplicate broadcast.'),
(3, 'conf-seed-003', 'OUT_OF_ORDER_PACKET', 1, NULL, 2, 'Expected Seq: 4', 'Received Seq: 6', 'DETECTED', 'Network jitter caused packet sequence gap (missing sequence 4 and 5). Engine buffered and resynchronized.'),
(4, 'conf-seed-004', 'DUPLICATE_LOGIN_SESSION', 2, NULL, NULL, 'Session: token-alpha-active', 'Session: token-beta-attempt', 'DETECTED', 'User logged in from another browser/workstation while active session was ongoing. Security alert triggered.');
