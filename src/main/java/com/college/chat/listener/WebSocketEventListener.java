package com.college.chat.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class WebSocketEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final AtomicInteger activeSocketCount = new AtomicInteger(0);
    private final Map<String, String> sessionUserMap = new ConcurrentHashMap<>();

    public WebSocketEventListener(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        int count = activeSocketCount.incrementAndGet();
        log.info("New WebSocket client connected. Active connections: {}", count);
        broadcastConnectionCount(count);
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        int count = activeSocketCount.decrementAndGet();
        if (count < 0) activeSocketCount.set(0);

        log.info("WebSocket client disconnected [sessionId={}]. Active connections: {}", sessionId, count);
        broadcastConnectionCount(count);
    }

    private void broadcastConnectionCount(int count) {
        Map<String, Object> payload = Map.of(
            "type", "ONLINE_COUNT_UPDATE",
            "activeConnections", Math.max(count, 1)
        );
        messagingTemplate.convertAndSend("/topic/presence.count", payload);
    }
}
