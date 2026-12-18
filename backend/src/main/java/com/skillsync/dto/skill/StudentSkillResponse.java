package com.skillsync.dto.skill;

import java.time.LocalDateTime;

public record StudentSkillResponse(
        Long skillId,
        String skillName,
        String category,
        ProficiencyLevel selfReportedLevel,
        ProficiencyLevel assessedLevel,
        ProficiencyLevel effectiveLevel,
        LocalDateTime lastAssessedAt) {
}
