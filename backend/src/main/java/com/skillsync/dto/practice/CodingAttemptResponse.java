package com.skillsync.dto.practice;

import java.time.LocalDateTime;

public record CodingAttemptResponse(
        Long id,
        Long questionId,
        String questionTitle,
        String language,
        String status,
        String reflection,
        LocalDateTime submittedAt) {
}
