package com.skillsync.dto.practice;

public record CodingQuestionResponse(
        Long id,
        String title,
        String topic,
        String difficulty,
        String problemStatement,
        String constraints,
        String starterCode) {
}
