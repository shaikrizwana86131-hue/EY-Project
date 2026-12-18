package com.skillsync.dto.assessment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AssessmentSubmissionRequest(
        @NotNull @Size(min = 1, max = 200) List<@Valid AssessmentAnswerRequest> answers) {
}
