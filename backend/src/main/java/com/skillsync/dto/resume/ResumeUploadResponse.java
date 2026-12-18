package com.skillsync.dto.resume;

import com.skillsync.dto.learning.LearningResourceResponse;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ResumeUploadResponse(
        Long recordId,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        Long careerRoleId,
        String careerRoleName,
        BigDecimal coverageScore,
        List<String> extractedSkills,
        List<String> education,
        List<String> qualifications,
        List<String> projects,
        List<ResumeSkillMatch> matchedSkills,
        List<ResumeSkillMatch> missingSkills,
        List<LearningResourceResponse> recommendedResources,
        String analysisSummary,
        LocalDateTime analyzedAt) {
}
