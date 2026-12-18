package com.skillsync.dto.practice;

public record InterviewQuestionResponse(
        Long id,
        String category,
        String prompt,
        Long skillId,
        String skillName,
        Long careerRoleId,
        String careerRoleName) {
}
