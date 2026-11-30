package com.college.chat.service;

import com.college.chat.dto.DashboardStatsDto;
import com.college.chat.repository.ConflictLogRepository;
import com.college.chat.repository.MessageRepository;
import com.college.chat.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ConflictLogRepository conflictLogRepository;

    public DashboardService(UserRepository userRepository,
                            MessageRepository messageRepository,
                            ConflictLogRepository conflictLogRepository) {
        this.userRepository = userRepository;
        this.messageRepository = messageRepository;
        this.conflictLogRepository = conflictLogRepository;
    }

    public DashboardStatsDto getDashboardStats() {
        DashboardStatsDto stats = new DashboardStatsDto();
        stats.setTotalUsers(userRepository.countAll());
        stats.setActiveUsers(userRepository.countActive());
        stats.setTotalMessages(messageRepository.countAll());
        stats.setTotalConflicts(conflictLogRepository.countAll());
        stats.setConflictsResolved(conflictLogRepository.countResolved());
        stats.setConflictsByType(conflictLogRepository.getConflictCountsByType());
        stats.setRecentConflicts(conflictLogRepository.findAll(8));
        stats.setRecentActivity(messageRepository.findRecentActivity(8));
        return stats;
    }
}
