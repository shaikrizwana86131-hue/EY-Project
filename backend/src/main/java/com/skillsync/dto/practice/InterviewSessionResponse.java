package com.skillsync.dto.practice;

import java.time.LocalDateTime;

public record InterviewSessionResponse(
        Long id,
        Long questionId,
        String questionPrompt,
        String answer,
        Integer confidenceScore,
        String reflectionNotes,
        LocalDateTime practicedAt) {
}
