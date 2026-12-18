package com.skillsync.dto.skill;

import jakarta.validation.constraints.NotNull;

public record StudentSkillRequest(@NotNull ProficiencyLevel selfReportedLevel) {
}
