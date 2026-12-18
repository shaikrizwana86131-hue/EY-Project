package com.skillsync.dto.progress;

public record StudentProgressResponse(
        int profileCompletionPercent,
        int skillsTracked,
        int skillsWithAssessmentEvidence,
        int assessmentsCompleted,
        double averageAssessmentScore,
        int activeRoadmaps,
        int milestonesCompleted,
        int totalMilestones,
        int roadmapCompletionPercent) {
}
