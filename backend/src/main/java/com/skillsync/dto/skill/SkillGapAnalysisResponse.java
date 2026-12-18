package com.skillsync.dto.skill;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SkillGapAnalysisResponse(
        Long snapshotId,
        Long careerRoleId,
        String careerRoleName,
        BigDecimal coverageScore,
        BigDecimal gapPercent,
        LocalDateTime analyzedAt,
        List<SkillGapItemResponse> missingSkills,
        List<SkillGapItemResponse> skillsToImprove,
        List<SkillGapItemResponse> skillsMeetingRequirement) {
}
