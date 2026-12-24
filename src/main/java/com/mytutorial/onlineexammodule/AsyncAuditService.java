package com.mytutorial.onlineexammodule;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncAuditService {

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Async
    public void logExamSubmissionAsync(String username, String examTitle, int score) {
        logEventAsync(username, "STUDENT", "EXAM_SUBMIT",
                "Submitted exam '" + examTitle + "' with score " + score);
    }

    @Async
    public void logEventAsync(String actorUsername, String actorRole, String actionType, String details) {
        try {
            AuditLog log = new AuditLog(actorUsername, actorRole, actionType, details);
            auditLogRepository.save(log);
            System.out.println("[NEXA AUDIT WORKER] [" + actionType + "] " + actorUsername + " (" + actorRole + "): " + details);
        } catch (Exception e) {
            System.err.println("[NEXA AUDIT WORKER ERROR] Failed to persist audit log: " + e.getMessage());
        }
    }
}
