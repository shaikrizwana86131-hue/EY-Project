package com.skillsync.dto.assessment;

import java.util.List;

public record AssessmentResponse(
        Long id,
        String title,
        String category,
        String difficulty,
        Integer durationMinutes,
        String description,
        Long skillId,
        String skillName,
        List<AssessmentQuestionResponse> questions) {
}
