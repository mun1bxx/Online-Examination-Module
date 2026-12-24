package com.mytutorial.onlineexammodule;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    private int score;
    private int totalQuestions;
    private double percentage;
    private LocalDateTime attemptTime = LocalDateTime.now();

    // Enterprise Analytics & Integrity Fields
    private Boolean passed;
    private String grade;
    private Integer timeTakenSeconds = 0;
    private Integer tabSwitchCount = 0;
    private String status = "COMPLETED"; // COMPLETED, FLAGGED, REMARKED
    @Column(length = 4000)
    private String answersData; // Encoded as qId=ans;qId=ans for post-exam review
    @Column(length = 500)
    private String adminRemarks;
    private String verificationCode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
    public int getTotalQuestions() { return totalQuestions; }
    public void setTotalQuestions(int totalQuestions) { this.totalQuestions = totalQuestions; }
    public double getPercentage() { return percentage; }
    public void setPercentage(double percentage) { this.percentage = percentage; }
    public LocalDateTime getAttemptTime() { return attemptTime; }
    public void setAttemptTime(LocalDateTime attemptTime) { this.attemptTime = attemptTime; }
    public Boolean getPassed() { return passed != null ? passed : percentage >= 50.0; }
    public void setPassed(Boolean passed) { this.passed = passed; }
    public String getGrade() {
        if (grade != null && !grade.isBlank()) return grade;
        if (percentage >= 90) return "A+";
        if (percentage >= 80) return "A";
        if (percentage >= 70) return "B+";
        if (percentage >= 60) return "B";
        if (percentage >= 50) return "C";
        return "F";
    }
    public void setGrade(String grade) { this.grade = grade; }
    public Integer getTimeTakenSeconds() { return timeTakenSeconds != null ? timeTakenSeconds : 0; }
    public void setTimeTakenSeconds(Integer timeTakenSeconds) { this.timeTakenSeconds = timeTakenSeconds; }
    public Integer getTabSwitchCount() { return tabSwitchCount != null ? tabSwitchCount : 0; }
    public void setTabSwitchCount(Integer tabSwitchCount) { this.tabSwitchCount = tabSwitchCount; }
    public String getStatus() { return status != null ? status : "COMPLETED"; }
    public void setStatus(String status) { this.status = status; }
    public String getAnswersData() { return answersData; }
    public void setAnswersData(String answersData) { this.answersData = answersData; }
    public String getAdminRemarks() { return adminRemarks; }
    public void setAdminRemarks(String adminRemarks) { this.adminRemarks = adminRemarks; }
    public String getVerificationCode() {
        return verificationCode != null && !verificationCode.isBlank()
                ? verificationCode
                : "NXA-" + (id != null ? String.format("%06d", id) : "000000");
    }
    public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }

    public String getFormattedDuration() {
        int secs = getTimeTakenSeconds();
        if (secs <= 0) return "N/A";
        int mins = secs / 60;
        int rem = secs % 60;
        return mins + "m " + rem + "s";
    }
}
