package com.mytutorial.onlineexammodule;

import org.springframework.stereotype.Component;

@Component
public class StandardGradingStrategy implements GradingStrategy {
    @Override
    public double calculatePercentage(int score, int totalQuestions) {
        if (totalQuestions <= 0) return 0.0;
        return ((double) score * 100.0) / totalQuestions;
    }
}