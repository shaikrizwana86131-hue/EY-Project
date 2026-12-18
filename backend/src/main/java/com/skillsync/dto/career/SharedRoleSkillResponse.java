package com.skillsync.dto.career;

import com.skillsync.dto.skill.ProficiencyLevel;

public record SharedRoleSkillResponse(
        Long skillId,
        String skillName,
        ProficiencyLevel firstRequiredLevel,
        ProficiencyLevel secondRequiredLevel) {
}
