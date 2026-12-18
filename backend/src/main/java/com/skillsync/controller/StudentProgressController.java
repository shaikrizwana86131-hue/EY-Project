package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.progress.PlacementReadinessResponse;
import com.skillsync.dto.progress.StudentProgressResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.StudentProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class StudentProgressController {
    private final StudentProgressService service;

    public StudentProgressController(StudentProgressService service) {
        this.service = service;
    }

    @GetMapping("/progress")
    public ResponseEntity<ApiResponse<StudentProgressResponse>> progress(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student preparation progress.",
                service.getProgress(account.getUsername(), account.getUser().getFullName())));
    }

    @GetMapping("/readiness")
    public ResponseEntity<ApiResponse<PlacementReadinessResponse>> readiness(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Placement readiness estimate.",
                service.getReadiness(account.getUsername(), account.getUser().getFullName())));
    }
}
