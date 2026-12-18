package com.skillsync.dto.career;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RoleSkillRequest(
        @NotNull Long skillId,
        @Min(1) @Max(4) int requiredLevel,
        boolean core) {
}
