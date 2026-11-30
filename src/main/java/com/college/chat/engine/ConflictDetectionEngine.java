package com.college.chat.engine;

import com.college.chat.dto.ConflictAlertDto;
import com.college.chat.dto.ConflictResolveDto;
import com.college.chat.model.ConflictLog;
import com.college.chat.model.ConflictType;
import com.college.chat.model.Message;
import com.college.chat.model.UserSession;
import com.college.chat.repository.ConflictLogRepository;
import com.college.chat.repository.MessageRepository;
import com.college.chat.repository.UserSessionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

/**
 * Core Conflict Detection Engine for Real-Time Multi-User Chat.
 * Implements optimistic concurrency versioning, sequence analysis,
 * sliding-window deduplication, and session collision tracking.
 */
@Service
public class ConflictDetectionEngine {

    private static final Logger log = LoggerFactory.getLogger(ConflictDetectionEngine.class);

    private final MessageRepository messageRepository;
    private final ConflictLogRepository conflictLogRepository;
    private final UserSessionRepository userSessionRepository;
    private final DuplicateDetector duplicateDetector;
    private final SequenceTracker sequenceTracker;

    public ConflictDetectionEngine(MessageRepository messageRepository,
                                  ConflictLogRepository conflictLogRepository,
                                  UserSessionRepository userSessionRepository,
                                  DuplicateDetector duplicateDetector,
                                  SequenceTracker sequenceTracker) {
        this.messageRepository = messageRepository;
        this.conflictLogRepository = conflictLogRepository;
        this.userSessionRepository = userSessionRepository;
        this.duplicateDetector = duplicateDetector;
        this.sequenceTracker = sequenceTracker;
    }

    /**
     * Detects simultaneous edit collisions using optimistic locking version comparison.
     */
    public ConflictResult checkSimultaneousEdit(Long messageId, int baseVersion, String newContent, Long userId) {
        Optional<Message> msgOpt = messageRepository.findById(messageId);
        if (msgOpt.isEmpty()) {
            return ConflictResult.conflict(
                ConflictType.SIMULTANEOUS_DELETE,
                "Message no longer exists.",
                null,
                null
            );
        }

        Message currentMessage = msgOpt.get();

        // 1. Check if message was deleted concurrently
        if (currentMessage.isDeleted()) {
            ConflictLog cLog = new ConflictLog();
            cLog.setConflictUuid("conf-" + UUID.randomUUID().toString().substring(0, 8));
            cLog.setConflictType(ConflictType.SIMULTANEOUS_DELETE.name());
            cLog.setUserId(userId);
            cLog.setMessageId(messageId);
            cLog.setRoomId(currentMessage.getRoomId());
            cLog.setExpectedValue("Message Active (v" + baseVersion + ")");
            cLog.setReceivedValue("Message Status: DELETED");
            cLog.setResolutionStatus("REJECTED");
            cLog.setDetails("Simultaneous Delete Conflict: User attempted to edit a message that has already been deleted by another participant.");
            conflictLogRepository.save(cLog);

            ConflictAlertDto alert = new ConflictAlertDto();
            alert.setConflictId(cLog.getConflictUuid());
            alert.setConflictType(ConflictType.SIMULTANEOUS_DELETE.name());
            alert.setMessageId(messageId);
            alert.setRoomId(currentMessage.getRoomId());
            alert.setExpectedVersion(baseVersion);
            alert.setCurrentVersion(currentMessage.getVersion());
            alert.setServerContent("[Deleted]");
            alert.setClientContent(newContent);
            alert.setMessage("Cannot edit: This message was deleted concurrently by another user.");
            alert.setResolutionStatus("REJECTED");

            return ConflictResult.conflict(ConflictType.SIMULTANEOUS_DELETE, alert.getMessage(), alert, cLog);
        }

        // 2. Check optimistic concurrency version
        if (currentMessage.getVersion() != baseVersion) {
            log.warn("CONFLICT DETECTED: Message id={} currentVersion={} baseVersion={}",
                    messageId, currentMessage.getVersion(), baseVersion);

            ConflictLog cLog = new ConflictLog();
            cLog.setConflictUuid("conf-" + UUID.randomUUID().toString().substring(0, 8));
            cLog.setConflictType(ConflictType.SIMULTANEOUS_EDIT.name());
            cLog.setUserId(userId);
            cLog.setMessageId(messageId);
            cLog.setRoomId(currentMessage.getRoomId());
            cLog.setExpectedValue("Version " + baseVersion);
            cLog.setReceivedValue("Version " + currentMessage.getVersion() + " (Server newer)");
            cLog.setResolutionStatus("DETECTED");
            cLog.setDetails("Simultaneous Edit Conflict: Submitted update was based on stale version " + baseVersion + 
                            ", while database is at version " + currentMessage.getVersion() + ".");
            conflictLogRepository.save(cLog);

            ConflictAlertDto alert = new ConflictAlertDto();
            alert.setConflictId(cLog.getConflictUuid());
            alert.setConflictType(ConflictType.SIMULTANEOUS_EDIT.name());
            alert.setMessageId(messageId);
            alert.setRoomId(currentMessage.getRoomId());
            alert.setExpectedVersion(baseVersion);
            alert.setCurrentVersion(currentMessage.getVersion());
            alert.setServerContent(currentMessage.getContent());
            alert.setClientContent(newContent);
            alert.setMessage("Simultaneous edit conflict detected! The message was updated concurrently by another user. Review changes and choose resolution.");
            alert.setResolutionStatus("DETECTED");

            return ConflictResult.conflict(ConflictType.SIMULTANEOUS_EDIT, alert.getMessage(), alert, cLog);
        }

        return ConflictResult.ok();
    }

    /**
     * Detects duplicate message submission (rapid burst double-click or replay).
     */
    public ConflictResult checkDuplicateMessage(Long senderId, String clientMsgUuid, String content, Long roomId, Long recipientId) {
        boolean dupUuid = duplicateDetector.isDuplicateUuid(clientMsgUuid);
        boolean dupPayload = duplicateDetector.isRapidDuplicatePayload(senderId, roomId, recipientId, content);

        if (dupUuid || dupPayload) {
            String reason = dupUuid ? "Duplicate Message UUID: " + clientMsgUuid 
                                    : "Rapid duplicate payload submission within 3000ms sliding window.";
            log.warn("DUPLICATE MESSAGE DETECTED from sender={}: {}", senderId, reason);

            ConflictLog cLog = new ConflictLog();
            cLog.setConflictUuid("conf-" + UUID.randomUUID().toString().substring(0, 8));
            cLog.setConflictType(ConflictType.DUPLICATE_MESSAGE.name());
            cLog.setUserId(senderId);
            cLog.setRoomId(roomId);
            cLog.setExpectedValue("Unique message packet");
            cLog.setReceivedValue(dupUuid ? "Duplicate UUID" : "Duplicate Hash: " + duplicateDetector.computeHash(content));
            cLog.setResolutionStatus("SUPPRESSED");
            cLog.setDetails(reason);
            conflictLogRepository.save(cLog);

            ConflictAlertDto alert = new ConflictAlertDto();
            alert.setConflictId(cLog.getConflictUuid());
            alert.setConflictType(ConflictType.DUPLICATE_MESSAGE.name());
            alert.setRoomId(roomId);
            alert.setClientContent(content);
            alert.setMessage("Duplicate message detected and suppressed to prevent duplicate chat spam.");
            alert.setResolutionStatus("SUPPRESSED");

            return ConflictResult.conflict(ConflictType.DUPLICATE_MESSAGE, alert.getMessage(), alert, cLog);
        }

        return ConflictResult.ok();
    }

    /**
     * Detects out-of-order sequence packet anomalies.
     */
    public ConflictResult checkOutOfOrder(Long senderId, Long roomId, Long recipientId, int clientSeq) {
        int diff = sequenceTracker.checkSequence(senderId, roomId, recipientId, clientSeq);
        if (diff != 0) {
            int expected = sequenceTracker.getExpectedSequence(senderId, roomId, recipientId);
            String reason = diff > 0 
                ? "Sequence gap detected: Received sequence #" + clientSeq + " (Expected #" + (expected - 1) + "). Packet loss or network reordering occurred."
                : "Sequence regression detected: Received stale sequence #" + clientSeq + " (Current expected #" + expected + ").";

            log.warn("OUT-OF-ORDER SEQUENCE DETECTED: {}", reason);

            ConflictLog cLog = new ConflictLog();
            cLog.setConflictUuid("conf-" + UUID.randomUUID().toString().substring(0, 8));
            cLog.setConflictType(ConflictType.OUT_OF_ORDER_PACKET.name());
            cLog.setUserId(senderId);
            cLog.setRoomId(roomId);
            cLog.setExpectedValue("Seq #" + expected);
            cLog.setReceivedValue("Seq #" + clientSeq);
            cLog.setResolutionStatus("DETECTED");
            cLog.setDetails(reason);
            conflictLogRepository.save(cLog);

            ConflictAlertDto alert = new ConflictAlertDto();
            alert.setConflictId(cLog.getConflictUuid());
            alert.setConflictType(ConflictType.OUT_OF_ORDER_PACKET.name());
            alert.setRoomId(roomId);
            alert.setMessage(reason);
            alert.setResolutionStatus("DETECTED");

            return ConflictResult.conflict(ConflictType.OUT_OF_ORDER_PACKET, reason, alert, cLog);
        }

        return ConflictResult.ok();
    }

    /**
     * Detects duplicate concurrent login session collisions.
     */
    public ConflictResult checkDuplicateSession(Long userId, String sessionToken, String deviceInfo, String ipAddress) {
        Optional<UserSession> activeSessionOpt = userSessionRepository.findActiveByUserId(userId);
        if (activeSessionOpt.isPresent()) {
            UserSession active = activeSessionOpt.get();
            if (!active.getSessionToken().equals(sessionToken)) {
                log.warn("DUPLICATE LOGIN SESSION DETECTED for user={}. Active session: {}, New session: {}",
                        userId, active.getSessionToken(), sessionToken);

                ConflictLog cLog = new ConflictLog();
                cLog.setConflictUuid("conf-" + UUID.randomUUID().toString().substring(0, 8));
                cLog.setConflictType(ConflictType.DUPLICATE_LOGIN_SESSION.name());
                cLog.setUserId(userId);
                cLog.setExpectedValue("Single Active Session: " + active.getDeviceInfo() + " (" + active.getIpAddress() + ")");
                cLog.setReceivedValue("Concurrent Login from: " + deviceInfo + " (" + ipAddress + ")");
                cLog.setResolutionStatus("DETECTED");
                cLog.setDetails("Concurrent session detected: Account logged in from another device/browser.");
                conflictLogRepository.save(cLog);

                ConflictAlertDto alert = new ConflictAlertDto();
                alert.setConflictId(cLog.getConflictUuid());
                alert.setConflictType(ConflictType.DUPLICATE_LOGIN_SESSION.name());
                alert.setMessage("Warning: Another active login session was detected on your account from " + deviceInfo + ".");
                alert.setResolutionStatus("DETECTED");

                return ConflictResult.conflict(ConflictType.DUPLICATE_LOGIN_SESSION, alert.getMessage(), alert, cLog);
            }
        }
        return ConflictResult.ok();
    }

    /**
     * Resolves a detected conflict based on user review choice.
     */
    public Message resolveConflict(ConflictResolveDto resolveDto, Long userId) {
        Optional<Message> msgOpt = messageRepository.findById(resolveDto.getMessageId());
        if (msgOpt.isEmpty()) {
            throw new IllegalArgumentException("Message not found");
        }
        Message current = msgOpt.get();

        if ("OVERWRITE".equalsIgnoreCase(resolveDto.getAction())) {
            // User chooses to force overwrite server with their draft
            int currentVersion = current.getVersion();
            int newVersion = currentVersion + 1;
            String newContent = resolveDto.getResolvedContent() != null ? resolveDto.getResolvedContent() : current.getContent();

            messageRepository.updateContentAndVersion(current.getId(), newContent, currentVersion, newVersion, "CONFLICT_RESOLVED");
            if (resolveDto.getConflictUuid() != null) {
                conflictLogRepository.updateResolutionStatus(resolveDto.getConflictUuid(), "RESOLVED_CLIENT_OVERWRITE", "User reviewed diff and chose to overwrite server version.");
            }
            current.setContent(newContent);
            current.setVersion(newVersion);
            current.setStatus("CONFLICT_RESOLVED");
            return current;
        } else {
            // User chooses to accept the server version
            if (resolveDto.getConflictUuid() != null) {
                conflictLogRepository.updateResolutionStatus(resolveDto.getConflictUuid(), "RESOLVED_ACCEPTED_SERVER", "User accepted latest concurrent server version.");
            }
            return current;
        }
    }
}
