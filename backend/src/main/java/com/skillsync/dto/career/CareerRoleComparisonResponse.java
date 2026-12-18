package com.skillsync.dto.career;

import java.util.List;

public record CareerRoleComparisonResponse(
        CareerRoleResponse firstRole,
        CareerRoleResponse secondRole,
        List<SharedRoleSkillResponse> commonSkills,
        List<RoleSkillResponse> firstRoleSpecificSkills,
        List<RoleSkillResponse> secondRoleSpecificSkills) {
}
