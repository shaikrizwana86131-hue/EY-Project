package com.skillsync.dto.assessment;

import com.skillsync.dto.skill.ProficiencyLevel;

import java.time.LocalDateTime;
import java.util.List;

public record AssessmentSubmissionResponse(
        Long resultId,
        Long assessmentId,
        String assessmentTitle,
        int scorePercent,
        int correctAnswers,
        int totalQuestions,
        ProficiencyLevel assessedLevel,
        LocalDateTime submittedAt,
        List<AssessmentAnswerResult> answers) {
}
