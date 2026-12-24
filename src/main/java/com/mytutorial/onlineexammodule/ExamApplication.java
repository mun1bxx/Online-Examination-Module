package com.mytutorial.onlineexammodule;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_applications")
public class ExamApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    private LocalDateTime applicationDate = LocalDateTime.now();
    private String status = "APPLIED"; // APPLIED, APPROVED, REJECTED
    private String admitCardCode;
    private String adminNote;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }
    public LocalDateTime getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDateTime applicationDate) { this.applicationDate = applicationDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getAdmitCardCode() {
        return admitCardCode != null && !admitCardCode.isBlank()
                ? admitCardCode
                : "ADM-" + (id != null ? String.format("%05d", id) : "00000");
    }
    public void setAdmitCardCode(String admitCardCode) { this.admitCardCode = admitCardCode; }
    public String getAdminNote() { return adminNote; }
    public void setAdminNote(String adminNote) { this.adminNote = adminNote; }
}
