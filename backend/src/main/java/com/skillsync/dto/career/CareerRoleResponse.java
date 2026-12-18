package com.skillsync.dto.career;

import java.util.List;

public record CareerRoleResponse(
        Long id,
        String name,
        String description,
        String demandLevel,
        List<RoleSkillResponse> requiredSkills) {
}
