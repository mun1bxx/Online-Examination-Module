package com.mytutorial.onlineexammodule;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class AsyncAuditService {

    @Async // Runs asynchronously on a separate background thread worker
    public void logExamSubmissionAsync(String username, String examTitle, int score) {
        try {
            Thread.sleep(500); // Simulate background processing (audit trail / logging)
            System.out.println("[BACKGROUND THREAD WORKER] Successfully processed audit log for candidate: "
                    + username + " | Exam: " + examTitle + " | Score: " + score);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}