package com.skillsync.dto.skill;

import java.time.LocalDateTime;

public record SkillHistoryResponse(
        ProficiencyLevel previousLevel,
        ProficiencyLevel newLevel,
        String source,
        LocalDateTime recordedAt) {
}
