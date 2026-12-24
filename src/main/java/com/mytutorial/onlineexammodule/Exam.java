package com.mytutorial.onlineexammodule;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "exams")
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    @Column(length = 1000)
    private String description;
    private int timeLimitMinutes;

    private String examType = "UNIVERSITY_EXAM"; // UNIVERSITY_EXAM, ENTRY_TEST, CERTIFICATION, PRACTICE_MOCK
    private String institutionName;
    private LocalDateTime testDate;

    // Enterprise Assessment Configuration
    private String category = "Computer Science";
    private String difficulty = "MEDIUM"; // EASY, MEDIUM, HARD
    @Column(columnDefinition = "INT DEFAULT 50")
    private Integer passingPercentage = 50;
    @Column(columnDefinition = "BIT DEFAULT 0")
    private Boolean negativeMarking = false;
    @Column(columnDefinition = "BIT DEFAULT 1")
    private Boolean proctoringEnabled = true;
    @Column(columnDefinition = "BIT DEFAULT 1")
    private Boolean shuffleQuestions = true;
    @Column(columnDefinition = "INT DEFAULT 5")
    private Integer maxAttempts = 5;
    @Column(length = 1500)
    private String instructions;

    @Column(nullable = false, columnDefinition = "BIT DEFAULT 1")
    private boolean active = true;

    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Question> questions = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(int timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public String getExamType() { return examType; }
    public void setExamType(String examType) { this.examType = examType; }
    public String getInstitutionName() { return institutionName; }
    public void setInstitutionName(String institutionName) { this.institutionName = institutionName; }
    public LocalDateTime getTestDate() { return testDate; }
    public void setTestDate(LocalDateTime testDate) { this.testDate = testDate; }
    public String getCategory() { return category != null ? category : "General"; }
    public void setCategory(String category) { this.category = category; }
    public String getDifficulty() { return difficulty != null ? difficulty : "MEDIUM"; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public Integer getPassingPercentage() { return passingPercentage != null ? passingPercentage : 50; }
    public void setPassingPercentage(Integer passingPercentage) { this.passingPercentage = passingPercentage; }
    public Boolean getNegativeMarking() { return negativeMarking != null ? negativeMarking : false; }
    public void setNegativeMarking(Boolean negativeMarking) { this.negativeMarking = negativeMarking; }
    public Boolean getProctoringEnabled() { return proctoringEnabled != null ? proctoringEnabled : true; }
    public void setProctoringEnabled(Boolean proctoringEnabled) { this.proctoringEnabled = proctoringEnabled; }
    public Boolean getShuffleQuestions() { return shuffleQuestions != null ? shuffleQuestions : true; }
    public void setShuffleQuestions(Boolean shuffleQuestions) { this.shuffleQuestions = shuffleQuestions; }
    public Integer getMaxAttempts() { return maxAttempts != null ? maxAttempts : 5; }
    public void setMaxAttempts(Integer maxAttempts) { this.maxAttempts = maxAttempts; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<Question> getQuestions() { return questions; }
    public void setQuestions(List<Question> questions) { this.questions = questions; }
}
