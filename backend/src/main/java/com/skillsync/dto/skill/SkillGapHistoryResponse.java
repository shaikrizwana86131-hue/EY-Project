package com.skillsync.dto.skill;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SkillGapHistoryResponse(
        Long snapshotId,
        BigDecimal coverageScore,
        BigDecimal changeFromPrevious,
        LocalDateTime analyzedAt) {
}
