package com.skillsync.dto.profile;

import java.math.BigDecimal;
import java.util.List;

public record ProfileResponse(
        Long studentId,
        String fullName,
        String email,
        String phoneNumber,
        String college,
        String degree,
        String department,
        Integer graduationYear,
        BigDecimal cgpa,
        String careerObjective,
        List<String> technicalInterests,
        String linkedinUrl,
        String githubUrl,
        String portfolioUrl,
        String profilePhotoUrl,
        List<CareerPreferenceResponse> preferredRoles,
        int profileCompletionPercent) {
}
