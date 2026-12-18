package com.skillsync.dto.career;

import com.skillsync.dto.skill.ProficiencyLevel;

public record RoleSkillResponse(
        Long skillId,
        String skillName,
        String category,
        ProficiencyLevel requiredLevel,
        boolean core) {
}
