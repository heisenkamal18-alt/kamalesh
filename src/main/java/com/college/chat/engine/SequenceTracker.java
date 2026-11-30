package com.college.chat.engine;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Tracks conversation sequence numbers to detect out-of-order message delivery,
 * network packet drops, and sequence anomalies.
 */
@Component
public class SequenceTracker {

    // Key format: senderId -> conversationKey -> AtomicInteger (expected sequence)
    private final Map<String, AtomicInteger> expectedSequences = new ConcurrentHashMap<>();

    private String buildKey(Long senderId, Long roomId, Long recipientId) {
        if (roomId != null) {
            return "user:" + senderId + ":room:" + roomId;
        } else if (recipientId != null) {
            long min = Math.min(senderId, recipientId);
            long max = Math.max(senderId, recipientId);
            return "direct:" + min + ":" + max + ":sender:" + senderId;
        }
        return "user:" + senderId + ":global";
    }

    /**
     * Checks if client sequence matches expected sequence.
     * Returns:
     *  0: Exact match (in-order)
     * >0: Packet gap (client sequence jumped ahead, packets were dropped or arrived out of order)
     * <0: Stale packet (client sequence is older than expected, duplicate or delayed transit)
     */
    public int checkSequence(Long senderId, Long roomId, Long recipientId, int clientSeq) {
        if (clientSeq <= 0) return 0; // Client did not supply sequence, ignore
        String key = buildKey(senderId, roomId, recipientId);
        AtomicInteger expected = expectedSequences.computeIfAbsent(key, k -> new AtomicInteger(1));
        
        int currentExpected = expected.get();
        if (clientSeq == currentExpected) {
            // Normal sequential progression
            expected.incrementAndGet();
            return 0;
        } else if (clientSeq > currentExpected) {
            // Sequence gap!
            int gap = clientSeq - currentExpected;
            // Advance tracker to recover
            expected.set(clientSeq + 1);
            return gap;
        } else {
            // Stale or duplicate sequence
            return clientSeq - currentExpected;
        }
    }

    public int getExpectedSequence(Long senderId, Long roomId, Long recipientId) {
        String key = buildKey(senderId, roomId, recipientId);
        return expectedSequences.computeIfAbsent(key, k -> new AtomicInteger(1)).get();
    }

    public void resetSequence(Long senderId, Long roomId, Long recipientId) {
        String key = buildKey(senderId, roomId, recipientId);
        expectedSequences.put(key, new AtomicInteger(1));
    }
}
