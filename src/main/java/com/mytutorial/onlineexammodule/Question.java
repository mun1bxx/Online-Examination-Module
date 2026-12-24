package com.mytutorial.onlineexammodule;

import jakarta.persistence.*;

@Entity
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1500)
    private String content;
    @Column(length = 500)
    private String optionA;
    @Column(length = 500)
    private String optionB;
    @Column(length = 500)
    private String optionC;
    @Column(length = 500)
    private String optionD;
    private String correctAnswer;

    // Enterprise Question Bank metadata
    private String topic = "Core Concepts";
    private String difficulty = "MEDIUM"; // EASY, MEDIUM, HARD
    @Column(columnDefinition = "INT DEFAULT 1")
    private Integer marks = 1;
    @Column(length = 1000)
    private String explanation;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "exam_id")
    private Exam exam;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }
    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }
    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }
    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public String getTopic() { return topic != null && !topic.isBlank() ? topic : "Core Concepts"; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getDifficulty() { return difficulty != null ? difficulty : "MEDIUM"; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public Integer getMarks() { return marks != null ? marks : 1; }
    public void setMarks(Integer marks) { this.marks = marks; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public Exam getExam() { return exam; }
    public void setExam(Exam exam) { this.exam = exam; }

    public String getOptionText(String key) {
        if (key == null) return "Not Answered";
        return switch (key.trim().toUpperCase()) {
            case "A" -> optionA;
            case "B" -> optionB;
            case "C" -> optionC;
            case "D" -> optionD;
            default -> key;
        };
    }
}
