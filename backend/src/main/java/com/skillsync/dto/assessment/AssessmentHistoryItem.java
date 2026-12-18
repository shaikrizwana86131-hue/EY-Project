package com.skillsync.dto.assessment;

import java.time.LocalDateTime;

public record AssessmentHistoryItem(
        Long resultId,
        Long assessmentId,
        String assessmentTitle,
        int scorePercent,
        int correctAnswers,
        int totalQuestions,
        LocalDateTime submittedAt) {
}
