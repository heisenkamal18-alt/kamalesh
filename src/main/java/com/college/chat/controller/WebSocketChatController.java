package com.college.chat.controller;

import com.college.chat.dto.ChatMessageDto;
import com.college.chat.model.Message;
import com.college.chat.service.ChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
public class WebSocketChatController {

    private static final Logger log = LoggerFactory.getLogger(WebSocketChatController.class);

    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketChatController(ChatService chatService, SimpMessagingTemplate messagingTemplate) {
        this.chatService = chatService;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Handles real-time message sending via STOMP endpoint /app/chat.sendMessage
     */
    @MessageMapping("/chat.sendMessage")
    public void handleSendMessage(@Payload ChatMessageDto messageDto) {
        try {
            log.info("Received WebSocket chat message from sender={}", messageDto.getSenderId());
            chatService.sendMessage(messageDto);
        } catch (Exception e) {
            log.error("Error processing WebSocket message: {}", e.getMessage());
            // Error is handled and broadcast to /topic/conflicts if conflict engine caught it
        }
    }

    /**
     * Broadcasts typing events (e.g. "Alice is typing...")
     */
    @MessageMapping("/chat.typing")
    public void handleTypingEvent(@Payload Map<String, Object> payload) {
        Long roomId = payload.get("roomId") != null ? Long.valueOf(payload.get("roomId").toString()) : null;
        Long recipientId = payload.get("recipientId") != null ? Long.valueOf(payload.get("recipientId").toString()) : null;

        if (roomId != null) {
            messagingTemplate.convertAndSend("/topic/room." + roomId + ".typing", payload);
        } else if (recipientId != null) {
            messagingTemplate.convertAndSend("/topic/direct." + recipientId + ".typing", payload);
        }
    }
}
