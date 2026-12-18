package com.skillsync.dto.dashboard;

public record AdminDashboardResponse(
        long students,
        long skills,
        long careerRoles,
        long assessments,
        long learningResources,
        long codingAttempts,
        long interviewSessions) {
}
