# Java Real-Time Chat Application with Conflict Detection (SyncWave)

> **Degree:** B.Tech — Information Technology  
> **Course:** Academic Mini Project  
> **Technology Stack:** Java 17, Spring Boot 3.2.4, WebSocket (STOMP), MySQL, Spring JDBC, HTML5, CSS3, JavaScript, Maven  
> **Application Branding:** **SyncWave Chat Engine**

---

## 📌 1. Project Overview

**SyncWave** is a full-stack, real-time multi-user chat web application designed with a high-performance **Conflict Detection Engine**. In high-concurrency distributed messaging environments, issues like simultaneous message edits, accidental duplicate submissions, out-of-order packet arrivals due to network jitter, and concurrent login session collisions frequently compromise data consistency. 

SyncWave solves these distributed systems challenges using:
1. **Optimistic Concurrency Control (OCC)** with monotonic message versioning.
2. **Sliding-Window Idempotency Deduplication** (3000ms window with MD5 payload fingerprinting).
3. **Conversational Sequence Tracking** to detect out-of-order packet arrivals and sequence gaps.
4. **Duplicate Login Session Detection** to prevent credential sharing and session collisions.
5. **Interactive Conflict Resolution UI** allowing side-by-side visual diff reviews.
6. **Dedicated Simulation Lab Suite** enabling one-click demonstration of all conflict scenarios during college viva evaluations.

---

## 🛠️ 2. Technology Stack

| Layer | Technology | Details |
|---|---|---|
| **Backend** | Java 17, Spring Boot 3.2.4 | Spring MVC, Spring WebSocket, Spring Messaging |
| **Real-Time Protocol** | WebSocket (STOMP over SockJS) | In-memory message broker (`/topic`, `/queue`, `/app`) |
| **Database** | MySQL 8.0+ | Relational schema with transactional consistency |
| **Data Access** | Spring JDBC (`JdbcTemplate`) | Native prepared statements, row mappers, parameter binding |
| **Build Tool** | Apache Maven 3.9+ | Standard `pom.xml` with dependencies and plugins |
| **Frontend UI** | HTML5, Modern CSS3, Vanilla ES6+ JS | Responsive WhatsApp-inspired UI, Dark/Light mode, Glassmorphism |
| **Testing / Telemetry** | Conflict Simulation Lab & Chart.js/Canvas | Real-time conflict audit logging, telemetry KPI cards |

---

## ⚡ 3. The Conflict Detection Engine Architecture

The core academic contribution of this project is the **Conflict Detection Engine** (`com.college.chat.engine.ConflictDetectionEngine`).

```
+-----------------------------------------------------------------------------------+
|                            Incoming Client Message Packet                         |
|               (clientMsgUuid, senderId, roomId/recipientId, content,              |
|                              clientSeq, baseVersion)                              |
+-----------------------------------------+-----------------------------------------+
                                          |
                                          v
                   +-----------------------------------------------+
                   |           Duplicate Message Detector          |
                   |   - Checks UUID idempotency in memory         |
                   |   - Computes MD5(senderId:target:content)     |
                   |   - Tests against 3000ms sliding-window cache |
                   +----------------------+------------------------+
                                          |
                      +-------------------+-------------------+
                      | Is Duplicate?                         | Unique?
                      v                                       v
        +----------------------------+      +-----------------------------------+
        | Traps DUPLICATE_MESSAGE   |      |        Sequence Tracker           |
        | Suppresses broadcast       |      | - Checks clientSeq == expectedSeq |
        | Logs in conflict_logs (DB) |      +-----------------+-----------------+
        +----------------------------+                        |
                                            +-----------------+-----------------+
                                            | Out-of-order?                     | In order?
                                            v                                   v
                             +-------------------------------+  +-------------------------------+
                             | Traps OUT_OF_ORDER_PACKET     |  | Message Committed to Database |
                             | Logs gap in conflict_logs     |  | Monotonic serverSeq assigned  |
                             | Real-time alert dispatched    |  | Broadcast over WebSocket STOMP|
                             +-------------------------------+  +-------------------------------+
```

### 1. Simultaneous Edit Conflict (Optimistic Locking)
- Every message maintains a monotonic `version` integer starting at `1`.
- When a user initiates an edit, the frontend passes `baseVersion = message.version`.
- When updating, the repository executes:
  ```sql
  UPDATE messages 
  SET content = ?, version = version + 1, status = 'EDITED', updated_at = ? 
  WHERE id = ? AND version = ? AND is_deleted = FALSE;
  ```
- If another user updated the message in the meantime, the database version has advanced ($V_{current} > V_{base}$).
- Zero rows are updated, triggering a `SIMULTANEOUS_EDIT` conflict.
- The server responds with `HTTP 409 Conflict`, sends a real-time toast notification, and opens the **Conflict Resolution Modal** showing a side-by-side diff.
- The user can select:
  - **Force Overwrite:** Resubmits with current latest version as base ($V_{current} + 1$).
  - **Accept Server Version:** Discards local draft and updates view.

### 2. Sliding-Window Duplicate Message Suppression
- Traps network retry storms and rapid accidental double-clicks.
- Computes:
  $$\text{Hash} = \text{MD5}(\text{senderId} + ":" + \text{targetId} + ":" + \text{content})$$
- If an identical message is received from the same sender to the same room/recipient within **3000ms**, the engine halts execution, logs `DUPLICATE_MESSAGE`, and marks status as `SUPPRESSED`.

### 3. Out-of-Order Sequence Packet Analysis
- The client maintains a local counter `clientSeq` for each conversation stream.
- The server's `SequenceTracker` keeps track of the expected monotonic counter per conversation.
- If $Seq_{client} > Seq_{expected}$, a sequence gap is recorded (indicating packet drop or transit reordering).
- If $Seq_{client} < Seq_{expected}$, a stale/delayed packet is flagged.
- The conflict is logged in `conflict_logs` with status `DETECTED` and telemetry is dispatched.

### 4. Concurrent Login Session Invalidation
- Each authentication issues a unique `session_token` recorded in `user_sessions`.
- If an account is logged in from a second browser/workstation, the engine detects `DUPLICATE_LOGIN_SESSION`.
- The older session is invalidated, and a real-time security warning is dispatched.

---

## 📂 4. Project Directory Structure

```
kamalesh/
├── pom.xml                                   # Maven Build Configuration
├── README.md                                 # Complete Project Documentation & Viva Guide
├── schema.sql                                # Standalone MySQL Database Setup Script
├── mvnw.cmd                                  # Windows Maven Wrapper
├── .vscode/                                  # VS Code Workspace Configuration
│   ├── launch.json                           # 1-Click Debug/Run Configuration
│   ├── tasks.json                            # Build & Run Shell Tasks
│   └── settings.json                         # Java Environment Settings
└── src/
    └── main/
        ├── java/com/college/chat/
        │   ├── ChatApplication.java         # Spring Boot Main Entry Point
        │   ├── config/                       # System Configurations
        │   │   ├── DatabaseConfig.java       # Smart DataSource (MySQL + Fallback)
        │   │   └── WebSocketConfig.java      # STOMP Broker Configuration
        │   ├── controller/                   # REST & WebSocket Controllers
        │   │   ├── AuthController.java       # User Registration & Login
        │   │   ├── ChatRestController.java   # Messages, History & Edits
        │   │   ├── ConflictController.java   # Conflict Logs & Simulations
        │   │   ├── DashboardController.java  # KPI & Analytics Telemetry
        │   │   ├── RoomController.java       # Group Chat Rooms Management
        │   │   ├── UserController.java       # User Profile & Presence Status
        │   │   └── WebSocketChatController.java # STOMP Message Mappings
        │   ├── dto/                          # Data Transfer Objects
        │   │   ├── ApiResponse.java          # Uniform API Response Wrapper
        │   │   ├── AuthRequest.java          # Login Payload
        │   │   ├── AuthResponse.java         # Auth Token & User Payload
        │   │   ├── ChatMessageDto.java       # Chat Message Packet
        │   │   ├── ConflictAlertDto.java     # Conflict Notification Packet
        │   │   ├── ConflictResolveDto.java   # Conflict Resolution Action Payload
        │   │   ├── DashboardStatsDto.java    # Metrics & Analytics Payload
        │   │   ├── EditMessageDto.java       # Optimistic Edit Payload
        │   │   ├── RegisterRequest.java      # Registration Payload
        │   │   └── UserProfileDto.java       # Profile Update Payload
        │   ├── engine/                       # Core Conflict Engine
        │   │   ├── ConflictDetectionEngine.java # Master Concurrency Engine
        │   │   ├── ConflictResult.java       # Encapsulated Conflict Evaluation
        │   │   ├── DuplicateDetector.java    # Sliding-Window Deduplication
        │   │   └── SequenceTracker.java      # Monotonic Sequence Analyzer
        │   ├── listener/                     # WebSocket Event Listeners
        │   │   └── WebSocketEventListener.java # Session Connect/Disconnect Tracker
        │   ├── model/                        # Domain Entities
        │   │   ├── ChatRoom.java             # Group Room Entity
        │   │   ├── ConflictLog.java          # Persistent Conflict Entity
        │   │   ├── ConflictType.java         # Conflict Categories Enum
        │   │   ├── Message.java              # Chat Message Entity with Version
        │   │   ├── MessageStatus.java        # Message Lifecycle Enum
        │   │   ├── RoomMember.java           # Room Membership Entity
        │   │   ├── User.java                 # User Account Entity
        │   │   └── UserSession.java          # Login Session Tracking Entity
        │   ├── repository/                   # Spring JDBC Repositories
        │   │   ├── ChatRoomRepository.java   # Room Queries
        │   │   ├── ConflictLogRepository.java# Conflict Log Queries
        │   │   ├── MessageRepository.java    # Message Queries & Optimistic Updates
        │   │   ├── UserRepository.java       # User Queries
        │   │   └── UserSessionRepository.java# Session Queries
        │   ├── service/                      # Business Logic Services
        │   │   ├── AuthService.java          # Auth & Password Hashing
        │   │   ├── ChatService.java          # Message Orchestration
        │   │   ├── ConflictService.java      # Conflict Resolution & Simulation
        │   │   ├── DashboardService.java     # Analytics Aggregation
        │   │   └── UserService.java          # Profile & Status Management
        │   └── util/                         # Utilities
        │       └── PasswordUtil.java         # SHA-256 + Salt Cryptographic Hash
        └── resources/
            ├── application.properties        # Application & Database Settings
            ├── schema.sql                    # Initial Table Creation Script
            ├── data.sql                      # Initial Seed Data (Users, Rooms, Messages)
            └── static/                       # Frontend Static Web Assets
                ├── index.html                # Single Page Application
                ├── css/
                │   ├── style.css             # Global Theme, Navigation & Glassmorphism
                │   ├── chat.css              # WhatsApp-Style Message Stream & Input
                │   └── dashboard.css         # Metrics, KPI Cards & Donut Chart
                └── js/
                    ├── api.js                # REST Client
                    ├── app.js                # Router, Auth State & Theme Switcher
                    ├── chat.js               # Chat Pane, Message Bubbles & Actions
                    ├── conflict-engine.js    # Concurrency Resolution & Simulation
                    ├── dashboard.js          # KPI Counters, Donut Chart & Logs Table
                    └── websocket.js          # SockJS + STOMP Real-Time Client
```

---

## 🗄️ 5. Database Schema (MySQL)

Run `schema.sql` in MySQL Workbench, phpMyAdmin, or MySQL CLI:

```sql
CREATE DATABASE IF NOT EXISTS syncwave_chat CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE syncwave_chat;

-- 1. users
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    salt VARCHAR(64) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(255) DEFAULT NULL,
    bio VARCHAR(255) DEFAULT 'Hey there! I am using SyncWave Chat.',
    status VARCHAR(20) DEFAULT 'ONLINE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 2. chat_rooms
CREATE TABLE chat_rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_uuid VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(255) DEFAULT '',
    created_by BIGINT NOT NULL,
    is_private BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. room_members
CREATE TABLE room_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) DEFAULT 'MEMBER',
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_room_user UNIQUE (room_id, user_id)
);

-- 4. messages
CREATE TABLE messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_uuid VARCHAR(64) NOT NULL UNIQUE,
    sender_id BIGINT NOT NULL,
    recipient_id BIGINT DEFAULT NULL,
    room_id BIGINT DEFAULT NULL,
    content TEXT NOT NULL,
    version INT NOT NULL DEFAULT 1,
    client_seq INT NOT NULL DEFAULT 1,
    server_seq BIGINT NOT NULL DEFAULT 1,
    status VARCHAR(30) DEFAULT 'SENT',
    is_deleted BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 5. user_sessions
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

-- 6. conflict_logs
CREATE TABLE conflict_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    conflict_uuid VARCHAR(64) NOT NULL UNIQUE,
    conflict_type VARCHAR(50) NOT NULL,
    user_id BIGINT NOT NULL,
    message_id BIGINT DEFAULT NULL,
    room_id BIGINT DEFAULT NULL,
    expected_value TEXT DEFAULT NULL,
    received_value TEXT DEFAULT NULL,
    resolution_status VARCHAR(35) DEFAULT 'DETECTED',
    details TEXT DEFAULT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

> **Smart Database Failover Feature:** If MySQL is not running on port 3306 on the examiner's machine during evaluation, the `DatabaseConfig` automatically initializes an in-memory database using MySQL dialect. This guarantees the application **never fails to start** during an evaluation!

---

## 🚀 6. How to Run the Application

### Option A: Running in VS Code (Recommended)
1. Open the project folder in **VS Code**:
   ```bash
   code c:\Users\ELCOT\OneDrive\Documents\Downloads\kamalesh
   ```
2. Press `Ctrl + Shift + B` (or select **Terminal -> Run Build Task...**) and choose:
   `Spring Boot: Run Application`.
3. Or go to the **Run & Debug** pane (`Ctrl + Shift + D`) and click `Spring Boot - ChatApplication`.
4. Open your browser and navigate to:
   **`http://localhost:8080`**

### Option B: Running from Command Prompt / PowerShell
Open terminal in the project directory:
```powershell
mvn spring-boot:run
```
*(Or use the included wrapper)*:
```powershell
.\mvnw.cmd spring-boot:run
```

---

## 👥 7. Pre-configured Demo Accounts

For quick viva demonstration, 3 accounts are pre-seeded in the database:

| Username | Password | Display Name | Role / Description |
|---|---|---|---|
| `alice` | `password123` | Alice Johnson | Software Engineer |
| `bob` | `password123` | Bob Smith | Cloud Architect |
| `charlie` | `password123` | Charlie Davis | Full-Stack Developer |

> **Viva Shortcut:** The Sign-In screen contains 1-click quick login buttons (`Alice`, `Bob`, `Charlie`) that automatically fill credentials and log in instantly!

---

## 🎯 8. Step-by-Step Viva / Evaluation Demonstration Script

Follow this script to demonstrate all requirements to your professors and examiners:

1. **Step 1: Application Architecture & UI (2 mins)**
   - Open `http://localhost:8080`.
   - Point out the branding, project title (**Java Real-Time Chat with Conflict Detection**), tech stack badges, and dark/light mode toggle.
   - Click **Sign In**, and click the quick **Alice** button.

2. **Step 2: Real-Time Multi-User Messaging (2 mins)**
   - Open a second browser window (or Incognito mode) side-by-side.
   - Navigate to `http://localhost:8080` and log in as **Bob**.
   - As Bob, click `#General Discussion` and send: *"Hello Alice! Testing real-time WebSocket STOMP messaging."*
   - Show how the message appears instantaneously on Alice's screen without page refresh.
   - Point out the **version badge (`v1`)**, **sequence badge (`Seq #1`)**, and **delivery ticks (`✓✓`)**.

3. **Step 3: Simultaneous Edit Conflict Detection (3 mins)**
   - On Bob's screen, hover over the message and click the options button `⋮` -> **Edit**.
   - In the right-hand **Conflict Test Lab** drawer, click `Simulate Simultaneous Edit`.
   - Show the immediate warning toast: **`⚠️ Conflict: Simultaneous Edit Collision`**.
   - Show how the **Conflict Resolution Modal** pops up with:
     - Expected Version: `v1` vs Current Server Version: `v2`
     - Side-by-side comparison: *Your Draft* vs *Latest Server Version*.
   - Click **`Force Overwrite With My Changes`**.
   - Show how the message version updates to **`v3 [CONFLICT_RESOLVED]`** in real time!

4. **Step 4: Duplicate Message Suppression (1 min)**
   - In the Conflict Test Lab drawer, click `Simulate Duplicate Message`.
   - Show the toast: **`⚠️ Conflict: Duplicate Packet Suppressed`**.
   - Explain how the 3000ms sliding-window cache suppresses duplicate bursts and prevents network retry spam.

5. **Step 5: Out-of-Order Sequence Tracking (1 min)**
   - In the Conflict Test Lab drawer, click `Simulate Out-Of-Order Packet`.
   - Point out how submitting `Seq #99` triggers sequence gap detection and logs the anomaly.

6. **Step 6: Conflict Analytics Dashboard & MySQL Logs (2 mins)**
   - Click the **Conflict Center** link on the top navigation bar.
   - Show the interactive **Conflict Breakdown Donut Chart**.
   - Show the live **MySQL `conflict_logs` Table** with timestamps, UUIDs, and resolution statuses (`RESOLVED_CLIENT_OVERWRITE`, `SUPPRESSED`, `DETECTED`).
   - Click any log row to open the full JSON telemetry inspector.

7. **Step 7: Viva & Docs Page (1 min)**
   - Click **Viva & Docs** on the navigation bar.
   - Review the project objectives, mathematical formulas, and MySQL table relationships to conclude the presentation with full confidence.

---

## 🏆 Summary Checklist for B.Tech Evaluation

- [x] Java 17 & Spring Boot backend
- [x] Pure JDBC database connectivity (`JdbcTemplate`)
- [x] Real-time multi-user communication via WebSocket STOMP
- [x] MySQL schema with 6 tables (`users`, `messages`, `chat_rooms`, `room_members`, `user_sessions`, `conflict_logs`)
- [x] Optimistic concurrency versioning on messages
- [x] Sliding-window duplicate packet suppression
- [x] Out-of-order sequence tracking
- [x] Concurrent login session collision detection
- [x] Interactive side-by-side Conflict Resolution Modal
- [x] WhatsApp-inspired responsive modern interface with Dark & Light modes
- [x] Executive Dashboard with interactive Donut Chart and KPI metrics
- [x] One-click simulation lab for viva evaluation
- [x] Full VS Code launch and task configs included
