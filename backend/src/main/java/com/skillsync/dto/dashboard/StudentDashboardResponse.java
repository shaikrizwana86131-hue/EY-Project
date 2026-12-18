package com.skillsync.dto.dashboard;

import com.skillsync.dto.profile.ProfileResponse;
import com.skillsync.dto.progress.PlacementReadinessResponse;
import com.skillsync.dto.progress.StudentProgressResponse;

public record StudentDashboardResponse(
        ProfileResponse profile,
        StudentProgressResponse progress,
        PlacementReadinessResponse readiness) {
}
