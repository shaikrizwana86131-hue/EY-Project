package com.skillsync.dto.learning;

import java.time.LocalDateTime;
import java.util.List;

public record RoadmapMilestoneResponse(
        Long id,
        Long skillId,
        String skillName,
        String title,
        int sequence,
        Integer targetWeeks,
        String status,
        LocalDateTime completedAt,
        List<LearningResourceResponse> resources) {
}
