package com.college.chat.service;

import com.college.chat.dto.ChatMessageDto;
import com.college.chat.dto.ConflictAlertDto;
import com.college.chat.dto.ConflictResolveDto;
import com.college.chat.dto.EditMessageDto;
import com.college.chat.engine.ConflictDetectionEngine;
import com.college.chat.engine.ConflictResult;
import com.college.chat.model.ConflictLog;
import com.college.chat.model.Message;
import com.college.chat.repository.ConflictLogRepository;
import com.college.chat.repository.MessageRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConflictService {

    private final ConflictLogRepository conflictLogRepository;
    private final ConflictDetectionEngine conflictEngine;
    private final MessageRepository messageRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public ConflictService(ConflictLogRepository conflictLogRepository,
                           ConflictDetectionEngine conflictEngine,
                           MessageRepository messageRepository,
                           SimpMessagingTemplate messagingTemplate) {
        this.conflictLogRepository = conflictLogRepository;
        this.conflictEngine = conflictEngine;
        this.messageRepository = messageRepository;
        this.messagingTemplate = messagingTemplate;
    }

    public List<ConflictLog> getAllConflicts(int limit) {
        return conflictLogRepository.findAll(limit > 0 ? limit : 100);
    }

    public Optional<ConflictLog> getConflictByUuid(String uuid) {
        return conflictLogRepository.findByUuid(uuid);
    }

    public Message resolveConflict(ConflictResolveDto dto, Long userId) {
        Message msg = conflictEngine.resolveConflict(dto, userId);
        // Broadcast resolved message over WebSocket
        if (msg.getRoomId() != null) {
            messagingTemplate.convertAndSend("/topic/room." + msg.getRoomId(), msg);
        } else if (msg.getRecipientId() != null) {
            messagingTemplate.convertAndSend("/topic/direct." + msg.getRecipientId(), msg);
            messagingTemplate.convertAndSend("/topic/direct." + msg.getSenderId(), msg);
        }
        return msg;
    }

    // =========================================================================
    // SIMULATION LAB SUITE (Interactive Viva Demo Controls)
    // =========================================================================

    /**
     * Simulates a simultaneous edit conflict by sending an edit with an artificially stale version.
     */
    public ConflictAlertDto simulateSimultaneousEdit(Long messageId, Long userId) {
        Optional<Message> msgOpt = messageRepository.findById(messageId != null ? messageId : 1L);
        if (msgOpt.isEmpty()) {
            throw new IllegalArgumentException("No message available to simulate edit conflict.");
        }
        Message msg = msgOpt.get();

        // Intentionally pass a stale base version (e.g. currentVersion - 1 or mismatch)
        int staleVersion = msg.getVersion() > 1 ? msg.getVersion() - 1 : 0;
        String simulatedDraft = msg.getContent() + " [Concurrent Edit Attempt by User " + userId + "]";

        ConflictResult res = conflictEngine.checkSimultaneousEdit(msg.getId(), staleVersion, simulatedDraft, userId);
        if (res.hasConflict()) {
            messagingTemplate.convertAndSend("/topic/conflicts", res.getAlertDto());
            return res.getAlertDto();
        }
        return null;
    }

    /**
     * Simulates a duplicate message collision within the sliding window.
     */
    public ConflictAlertDto simulateDuplicateMessage(Long senderId, Long roomId) {
        Long targetRoom = roomId != null ? roomId : 1L;
        String content = "Test packet for rapid duplicate collision detection at " + System.currentTimeMillis();

        // First send registers the payload
        conflictEngine.checkDuplicateMessage(senderId, "sim-dup-" + System.currentTimeMillis(), content, targetRoom, null);

        // Immediate second send with same payload triggers conflict!
        ConflictResult res = conflictEngine.checkDuplicateMessage(senderId, "sim-dup-" + (System.currentTimeMillis() + 1), content, targetRoom, null);
        if (res.hasConflict()) {
            messagingTemplate.convertAndSend("/topic/conflicts", res.getAlertDto());
            return res.getAlertDto();
        }
        return null;
    }

    /**
     * Simulates an out-of-order sequence packet arrival.
     */
    public ConflictAlertDto simulateOutOfOrder(Long senderId, Long roomId) {
        Long targetRoom = roomId != null ? roomId : 1L;
        // Submit an intentionally high sequence gap (e.g. #99)
        int artificialSeq = 99;

        ConflictResult res = conflictEngine.checkOutOfOrder(senderId, targetRoom, null, artificialSeq);
        if (res.hasConflict()) {
            messagingTemplate.convertAndSend("/topic/conflicts", res.getAlertDto());
            return res.getAlertDto();
        }
        return null;
    }

    /**
     * Simulates concurrent duplicate login session conflict.
     */
    public ConflictAlertDto simulateDuplicateSession(Long userId) {
        ConflictResult res = conflictEngine.checkDuplicateSession(
            userId, 
            "tok-simulated-" + UUID.randomUUID().toString(),
            "Secondary Browser (Firefox / Linux)", 
            "192.168.1.150"
        );
        if (res.hasConflict()) {
            messagingTemplate.convertAndSend("/topic/conflicts", res.getAlertDto());
            return res.getAlertDto();
        }
        return null;
    }
}
