package com.mytutorial.onlineexammodule;

import java.time.LocalDateTime;

public class ExamFactory {

    // Centralizes instantiation of regular university exams vs entry tests
    public static Exam createExam(String examType, String title, String description, int timeLimitMinutes, String institutionName, LocalDateTime testDate) {
        Exam exam = new Exam();
        exam.setTitle(title);
        exam.setDescription(description);
        exam.setTimeLimitMinutes(timeLimitMinutes);
        exam.setExamType(examType);

        if ("ENTRY_TEST".equalsIgnoreCase(examType)) {
            exam.setInstitutionName(institutionName);
            exam.setTestDate(testDate);
        } else {
            exam.setExamType("UNIVERSITY_EXAM");
        }
        return exam;
    }
}