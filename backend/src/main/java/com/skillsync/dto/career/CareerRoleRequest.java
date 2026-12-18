package com.skillsync.dto.career;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CareerRoleRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 4000) String description,
        @Size(max = 40) String demandLevel,
        @Size(max = 80) String iconClass,
        @NotNull @Size(min = 1, max = 50) List<@Valid RoleSkillRequest> requiredSkills) {
}
