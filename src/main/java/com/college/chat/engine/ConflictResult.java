package com.college.chat.engine;

import com.college.chat.dto.ConflictAlertDto;
import com.college.chat.model.ConflictLog;
import com.college.chat.model.ConflictType;

public class ConflictResult {
    private boolean conflict;
    private ConflictType conflictType;
    private String message;
    private ConflictAlertDto alertDto;
    private ConflictLog conflictLog;

    public ConflictResult(boolean conflict) {
        this.conflict = conflict;
    }

    public static ConflictResult ok() {
        return new ConflictResult(false);
    }

    public static ConflictResult conflict(ConflictType type, String message, ConflictAlertDto alert, ConflictLog log) {
        ConflictResult res = new ConflictResult(true);
        res.conflictType = type;
        res.message = message;
        res.alertDto = alert;
        res.conflictLog = log;
        return res;
    }

    public boolean hasConflict() { return conflict; }
    public boolean isConflict() { return conflict; }
    public void setConflict(boolean conflict) { this.conflict = conflict; }

    public ConflictType getConflictType() { return conflictType; }
    public void setConflictType(ConflictType conflictType) { this.conflictType = conflictType; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public ConflictAlertDto getAlertDto() { return alertDto; }
    public void setAlertDto(ConflictAlertDto alertDto) { this.alertDto = alertDto; }

    public ConflictLog getConflictLog() { return conflictLog; }
    public void setConflictLog(ConflictLog conflictLog) { this.conflictLog = conflictLog; }
}
