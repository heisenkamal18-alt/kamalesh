package com.college.chat.dto;

import com.college.chat.model.ConflictLog;
import com.college.chat.model.Message;

import java.util.List;
import java.util.Map;

public class DashboardStatsDto {
    private long totalUsers;
    private long activeUsers;
    private long totalMessages;
    private long totalConflicts;
    private long conflictsResolved;
    private Map<String, Integer> conflictsByType;
    private List<ConflictLog> recentConflicts;
    private List<Message> recentActivity;

    public DashboardStatsDto() {}

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getActiveUsers() { return activeUsers; }
    public void setActiveUsers(long activeUsers) { this.activeUsers = activeUsers; }

    public long getTotalMessages() { return totalMessages; }
    public void setTotalMessages(long totalMessages) { this.totalMessages = totalMessages; }

    public long getTotalConflicts() { return totalConflicts; }
    public void setTotalConflicts(long totalConflicts) { this.totalConflicts = totalConflicts; }

    public long getConflictsResolved() { return conflictsResolved; }
    public void setConflictsResolved(long conflictsResolved) { this.conflictsResolved = conflictsResolved; }

    public Map<String, Integer> getConflictsByType() { return conflictsByType; }
    public void setConflictsByType(Map<String, Integer> conflictsByType) { this.conflictsByType = conflictsByType; }

    public List<ConflictLog> getRecentConflicts() { return recentConflicts; }
    public void setRecentConflicts(List<ConflictLog> recentConflicts) { this.recentConflicts = recentConflicts; }

    public List<Message> getRecentActivity() { return recentActivity; }
    public void setRecentActivity(List<Message> recentActivity) { this.recentActivity = recentActivity; }
}
