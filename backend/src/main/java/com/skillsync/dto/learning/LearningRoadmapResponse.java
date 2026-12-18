package com.skillsync.dto.learning;

import java.time.LocalDateTime;
import java.util.List;

public record LearningRoadmapResponse(
        Long id,
        Long careerRoleId,
        String careerRoleName,
        String title,
        String description,
        String status,
        LocalDateTime createdAt,
        List<RoadmapMilestoneResponse> milestones) {
}
