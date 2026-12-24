package com.mytutorial.onlineexammodule;

import java.time.LocalDateTime;

public class ExamFactory {

    // Centralizes instantiation of regular university exams, entry tests, certifications, and practice mocks
    public static Exam createExam(String examType, String title, String description, int timeLimitMinutes,
                                  String institutionName, LocalDateTime testDate) {
        return createExam(examType, title, description, timeLimitMinutes, institutionName, testDate,
                "Computer Science", "MEDIUM", 50, false, true, true, 5, null);
    }

    public static Exam createExam(String examType, String title, String description, int timeLimitMinutes,
                                  String institutionName, LocalDateTime testDate, String category,
                                  String difficulty, int passingPercentage, boolean negativeMarking,
                                  boolean proctoringEnabled, boolean shuffleQuestions, int maxAttempts,
                                  String instructions) {
        Exam exam = new Exam();
        exam.setTitle(title);
        exam.setDescription(description);
        exam.setTimeLimitMinutes(Math.max(5, timeLimitMinutes));
        exam.setCategory(category != null && !category.isBlank() ? category : "Computer Science");
        exam.setDifficulty(difficulty != null && !difficulty.isBlank() ? difficulty.toUpperCase() : "MEDIUM");
        exam.setPassingPercentage(Math.max(1, Math.min(100, passingPercentage)));
        exam.setNegativeMarking(negativeMarking);
        exam.setProctoringEnabled(proctoringEnabled);
        exam.setShuffleQuestions(shuffleQuestions);
        exam.setMaxAttempts(Math.max(1, maxAttempts));
        exam.setActive(true);

        String normalizedType = (examType != null) ? examType.toUpperCase() : "UNIVERSITY_EXAM";
        switch (normalizedType) {
            case "ENTRY_TEST" -> {
                exam.setExamType("ENTRY_TEST");
                exam.setInstitutionName(institutionName != null && !institutionName.isBlank() ? institutionName : "Partner University");
                exam.setTestDate(testDate);
                exam.setInstructions(instructions != null && !instructions.isBlank()
                        ? instructions
                        : "Ensure a stable internet connection. Do not switch browser tabs during this proctored admission test.");
            }
            case "CERTIFICATION" -> {
                exam.setExamType("CERTIFICATION");
                exam.setInstitutionName(institutionName != null && !institutionName.isBlank() ? institutionName : "NexaAssess Academy");
                exam.setTestDate(testDate);
                exam.setPassingPercentage(Math.max(70, passingPercentage));
                exam.setInstructions(instructions != null && !instructions.isBlank()
                        ? instructions
                        : "Professional certification exam. Minimum 70% required to earn a verified credential.");
            }
            case "PRACTICE_MOCK" -> {
                exam.setExamType("PRACTICE_MOCK");
                exam.setInstitutionName("NexaAssess Practice Lab");
                exam.setProctoringEnabled(false);
                exam.setNegativeMarking(false);
                exam.setMaxAttempts(99);
                exam.setInstructions(instructions != null && !instructions.isBlank()
                        ? instructions
                        : "Ungraded practice assessment with instant explanations after submission.");
            }
            default -> {
                exam.setExamType("UNIVERSITY_EXAM");
                exam.setInstitutionName(institutionName);
                exam.setTestDate(testDate);
                exam.setInstructions(instructions != null && !instructions.isBlank()
                        ? instructions
                        : "Read every question carefully before answering. The assessment auto-submits when the timer expires.");
            }
        }
        return exam;
    }
}
