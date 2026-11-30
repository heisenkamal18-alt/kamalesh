package com.college.chat.engine;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance sliding-window duplicate message detector.
 * Identifies duplicate client UUIDs and rapid identical payload submissions.
 */
@Component
public class DuplicateDetector {

    // Threshold in milliseconds for identical message deduplication
    private static final long DUP_WINDOW_MS = 3000;

    // Cache of recent message UUIDs -> timestamp
    private final Map<String, Long> processedUuids = new ConcurrentHashMap<>();

    // Cache of senderId + ":" + payloadHash -> timestamp
    private final Map<String, Long> recentPayloads = new ConcurrentHashMap<>();

    public boolean isDuplicateUuid(String clientMsgUuid) {
        if (clientMsgUuid == null || clientMsgUuid.isBlank()) return false;
        long now = System.currentTimeMillis();
        cleanOldEntries(processedUuids, 600_000); // 10 min window

        Long previous = processedUuids.putIfAbsent(clientMsgUuid, now);
        return previous != null;
    }

    public boolean isRapidDuplicatePayload(Long senderId, Long roomId, Long recipientId, String content) {
        if (content == null || content.isBlank()) return false;
        long now = System.currentTimeMillis();
        cleanOldEntries(recentPayloads, DUP_WINDOW_MS * 2);

        String target = roomId != null ? "room:" + roomId : "user:" + recipientId;
        String hashKey = senderId + ":" + target + ":" + computeHash(content.trim());

        Long lastSent = recentPayloads.get(hashKey);
        if (lastSent != null && (now - lastSent) < DUP_WINDOW_MS) {
            return true; // Duplicate detected within sliding window
        }

        recentPayloads.put(hashKey, now);
        return false;
    }

    public String computeHash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(text.hashCode());
        }
    }

    private void cleanOldEntries(Map<String, Long> cache, long maxAgeMs) {
        long now = System.currentTimeMillis();
        if (cache.size() > 2000) {
            cache.entrySet().removeIf(entry -> (now - entry.getValue()) > maxAgeMs);
        }
    }
}
