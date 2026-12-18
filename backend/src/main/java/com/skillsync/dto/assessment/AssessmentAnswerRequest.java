package com.skillsync.dto.assessment;

import jakarta.validation.constraints.NotNull;

public record AssessmentAnswerRequest(
        @NotNull Long questionId,
        @NotNull AnswerOption selectedOption) {
}
