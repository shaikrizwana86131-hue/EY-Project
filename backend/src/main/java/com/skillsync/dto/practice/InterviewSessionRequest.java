package com.skillsync.dto.practice;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record InterviewSessionRequest(
        @NotBlank
        @Size(max = 10000)
        String answer,
        @Min(1)
        @Max(5)
        Integer confidenceScore,
        @Size(max = 2000)
        String reflectionNotes) {
}
