package com.college.chat.service;

import com.college.chat.dto.ChatMessageDto;
import com.college.chat.dto.EditMessageDto;
import com.college.chat.engine.ConflictDetectionEngine;
import com.college.chat.engine.ConflictResult;
import com.college.chat.model.ChatRoom;
import com.college.chat.model.Message;
import com.college.chat.model.User;
import com.college.chat.repository.ChatRoomRepository;
import com.college.chat.repository.MessageRepository;
import com.college.chat.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final MessageRepository messageRepository;
    private final ChatRoomRepository chatRoomRepository;
    private final UserRepository userRepository;
    private final ConflictDetectionEngine conflictEngine;
    private final SimpMessagingTemplate messagingTemplate;

    public ChatService(MessageRepository messageRepository,
                       ChatRoomRepository chatRoomRepository,
                       UserRepository userRepository,
                       ConflictDetectionEngine conflictEngine,
                       SimpMessagingTemplate messagingTemplate) {
        this.messageRepository = messageRepository;
        this.chatRoomRepository = chatRoomRepository;
        this.userRepository = userRepository;
        this.conflictEngine = conflictEngine;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Sends a new message with duplicate & out-of-order conflict checks.
     */
    public Message sendMessage(ChatMessageDto dto) {
        // Step 1: Duplicate Message Check
        ConflictResult dupResult = conflictEngine.checkDuplicateMessage(
            dto.getSenderId(), dto.getMessageUuid(), dto.getContent(), dto.getRoomId(), dto.getRecipientId()
        );

        if (dupResult.hasConflict()) {
            // Broadcast conflict notification to sender
            messagingTemplate.convertAndSend("/topic/conflicts", dupResult.getAlertDto());
            throw new IllegalStateException("Message rejected by Conflict Detection Engine: " + dupResult.getMessage());
        }

        // Step 2: Out-of-Order Sequence Check
        ConflictResult seqResult = conflictEngine.checkOutOfOrder(
            dto.getSenderId(), dto.getRoomId(), dto.getRecipientId(), dto.getClientSeq()
        );

        if (seqResult.hasConflict()) {
            // Broadcast telemetry alert for out-of-order sequence anomaly
            messagingTemplate.convertAndSend("/topic/conflicts", seqResult.getAlertDto());
        }

        // Step 3: Populate and save message
        Message msg = new Message();
        msg.setMessageUuid(dto.getMessageUuid() != null ? dto.getMessageUuid() : "msg-" + UUID.randomUUID().toString());
        msg.setSenderId(dto.getSenderId());
        msg.setRecipientId(dto.getRecipientId());
        msg.setRoomId(dto.getRoomId());
        msg.setContent(dto.getContent().trim());
        msg.setVersion(1);
        msg.setClientSeq(dto.getClientSeq() > 0 ? dto.getClientSeq() : 1);
        msg.setServerSeq(messageRepository.getNextServerSeq());
        msg.setStatus("SENT");
        msg.setDeleted(false);

        // Fetch sender details for real-time payload
        Optional<User> senderOpt = userRepository.findById(dto.getSenderId());
        if (senderOpt.isPresent()) {
            msg.setSenderName(senderOpt.get().getDisplayName());
            msg.setSenderAvatar(senderOpt.get().getAvatarUrl());
        }

        Message saved = messageRepository.save(msg);

        // Step 4: Broadcast real-time message via WebSocket
        if (saved.getRoomId() != null) {
            messagingTemplate.convertAndSend("/topic/room." + saved.getRoomId(), saved);
        } else if (saved.getRecipientId() != null) {
            messagingTemplate.convertAndSend("/topic/direct." + saved.getRecipientId(), saved);
            messagingTemplate.convertAndSend("/topic/direct." + saved.getSenderId(), saved);
        }

        return saved;
    }

    /**
     * Edits a message with optimistic locking simultaneous edit detection.
     */
    public Message editMessage(EditMessageDto dto, Long userId) {
        // Run Conflict Detection
        ConflictResult editResult = conflictEngine.checkSimultaneousEdit(
            dto.getMessageId(), dto.getBaseVersion(), dto.getNewContent(), userId
        );

        if (editResult.hasConflict()) {
            // Send conflict alert over WebSocket and throw exception containing alert payload
            messagingTemplate.convertAndSend("/topic/conflicts", editResult.getAlertDto());
            throw new ConcurrencyConflictException("Simultaneous Edit Conflict", editResult.getAlertDto());
        }

        // Perform safe update
        Optional<Message> msgOpt = messageRepository.findById(dto.getMessageId());
        if (msgOpt.isEmpty()) throw new IllegalArgumentException("Message not found.");

        Message current = msgOpt.get();
        int newVersion = current.getVersion() + 1;
        messageRepository.updateContentAndVersion(current.getId(), dto.getNewContent().trim(), current.getVersion(), newVersion, "EDITED");

        current.setContent(dto.getNewContent().trim());
        current.setVersion(newVersion);
        current.setStatus("EDITED");

        // Broadcast edited message to room or peers
        if (current.getRoomId() != null) {
            messagingTemplate.convertAndSend("/topic/room." + current.getRoomId(), current);
        } else if (current.getRecipientId() != null) {
            messagingTemplate.convertAndSend("/topic/direct." + current.getRecipientId(), current);
            messagingTemplate.convertAndSend("/topic/direct." + current.getSenderId(), current);
        }

        return current;
    }

    /**
     * Soft deletes a message.
     */
    public Message deleteMessage(Long messageId, Long userId) {
        Optional<Message> msgOpt = messageRepository.findById(messageId);
        if (msgOpt.isEmpty()) throw new IllegalArgumentException("Message not found.");

        Message msg = msgOpt.get();
        if (!msg.getSenderId().equals(userId)) {
            throw new IllegalArgumentException("You can only delete your own messages.");
        }

        messageRepository.softDelete(messageId, msg.getVersion());
        msg.setDeleted(true);
        msg.setContent("This message was deleted");
        msg.setStatus("DELETED");
        msg.setVersion(msg.getVersion() + 1);

        if (msg.getRoomId() != null) {
            messagingTemplate.convertAndSend("/topic/room." + msg.getRoomId(), msg);
        } else if (msg.getRecipientId() != null) {
            messagingTemplate.convertAndSend("/topic/direct." + msg.getRecipientId(), msg);
            messagingTemplate.convertAndSend("/topic/direct." + msg.getSenderId(), msg);
        }

        return msg;
    }

    public List<Message> getRoomHistory(Long roomId, int limit) {
        return messageRepository.getRoomMessages(roomId, limit > 0 ? limit : 100);
    }

    public List<Message> getDirectHistory(Long user1, Long user2, int limit) {
        return messageRepository.getDirectMessages(user1, user2, limit > 0 ? limit : 100);
    }

    public List<Message> searchMessages(String query, Long roomId, Long userId) {
        return messageRepository.searchMessages(query, roomId, userId);
    }

    public List<ChatRoom> getAllRooms() {
        return chatRoomRepository.findAll();
    }

    public ChatRoom createRoom(String name, String description, Long creatorId, boolean isPrivate) {
        ChatRoom room = new ChatRoom();
        room.setRoomUuid("room-" + UUID.randomUUID().toString().substring(0, 8));
        room.setName(name.trim());
        room.setDescription(description != null ? description.trim() : "");
        room.setCreatedBy(creatorId);
        room.setPrivate(isPrivate);
        return chatRoomRepository.save(room);
    }

    public void joinRoom(Long roomId, Long userId) {
        chatRoomRepository.addMember(roomId, userId, "MEMBER");
    }

    public static class ConcurrencyConflictException extends RuntimeException {
        private final com.college.chat.dto.ConflictAlertDto alert;

        public ConcurrencyConflictException(String message, com.college.chat.dto.ConflictAlertDto alert) {
            super(message);
            this.alert = alert;
        }

        public com.college.chat.dto.ConflictAlertDto getAlert() {
            return alert;
        }
    }
}
