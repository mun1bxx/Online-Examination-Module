package com.mytutorial.onlineexammodule;

public interface GradingStrategy {
    double calculatePercentage(int score, int totalQuestions);
}