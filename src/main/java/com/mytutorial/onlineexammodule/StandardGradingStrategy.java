package com.mytutorial.onlineexammodule;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class StandardGradingStrategy implements GradingStrategy {
    @Override
    public double calculatePercentage(int score, int totalQuestions) {
        if (totalQuestions <= 0) return 0.0;
        return Math.round(((double) score * 10000.0) / totalQuestions) / 100.0;
    }
}
