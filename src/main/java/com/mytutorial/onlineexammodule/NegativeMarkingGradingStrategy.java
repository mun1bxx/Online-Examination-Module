package com.mytutorial.onlineexammodule;

import org.springframework.stereotype.Component;

@Component("negativeMarkingStrategy")
public class NegativeMarkingGradingStrategy implements GradingStrategy {

    // Applies a 0.25 penalty per incorrect answer when calculating percentage
    public double calculateNegativeMarkedPercentage(int correct, int wrong, int totalQuestions) {
        if (totalQuestions <= 0) return 0.0;
        double netScore = Math.max(0.0, correct - (wrong * 0.25));
        return Math.round((netScore * 10000.0) / totalQuestions) / 100.0;
    }

    @Override
    public double calculatePercentage(int score, int totalQuestions) {
        if (totalQuestions <= 0) return 0.0;
        return Math.round(((double) score * 10000.0) / totalQuestions) / 100.0;
    }
}
