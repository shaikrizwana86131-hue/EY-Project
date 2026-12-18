package com.skillsync.dto.skill;

import com.skillsync.dto.learning.LearningResourceResponse;

import java.util.List;

public record SkillGapItemResponse(
        Long skillId,
        String skillName,
        String category,
        ProficiencyLevel currentLevel,
        ProficiencyLevel requiredLevel,
        SkillGapStatus status,
        boolean core,
        int priority,
        String recommendation,
        List<LearningResourceResponse> resources) {
}
