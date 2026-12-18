package com.skillsync.dto.assessment;

public record AssessmentAnswerResult(
        Long questionId,
        AnswerOption selectedOption,
        AnswerOption correctOption,
        boolean correct,
        String explanation) {
}
