package com.skillsync.dto.dashboard;

import java.time.LocalDateTime;

public record AdminStudentResponse(
        Long id,
        String fullName,
        String email,
        String college,
        String department,
        Integer graduationYear,
        String targetRole,
        LocalDateTime createdAt) {
}
