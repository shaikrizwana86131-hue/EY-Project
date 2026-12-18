package com.skillsync.dto.progress;

import java.math.BigDecimal;

public record PlacementReadinessResponse(
        BigDecimal readinessScore,
        String readinessBand,
        String primaryCareerRole,
        int profileCompletionPercent,
        BigDecimal skillCoverageScore,
        double averageAssessmentScore,
        int roadmapCompletionPercent,
        String interpretation) {
}
