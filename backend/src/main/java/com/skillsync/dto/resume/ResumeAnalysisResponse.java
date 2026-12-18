package com.skillsync.dto.resume;

import java.math.BigDecimal;
import java.util.List;

public record ResumeAnalysisResponse(
        Long careerRoleId,
        String careerRoleName,
        BigDecimal skillKeywordCoveragePercent,
        List<ResumeSkillMatch> matchedSkills,
        List<ResumeSkillMatch> missingSkills,
        String disclaimer) {
}
