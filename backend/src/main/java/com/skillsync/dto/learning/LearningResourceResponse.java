package com.skillsync.dto.learning;

public record LearningResourceResponse(
        Long id,
        String title,
        String provider,
        String url,
        String resourceType,
        String difficulty,
        Integer durationMinutes) {
}
