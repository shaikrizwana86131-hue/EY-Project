package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.assessment.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assessments")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class AssessmentController {
    private final AssessmentService service;

    public AssessmentController(AssessmentService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AssessmentResponse>>> list() {
        return ResponseEntity.ok(ApiResponse.success("Available assessments.", service.listActive()));
    }

    @GetMapping("/{assessmentId}")
    public ResponseEntity<ApiResponse<AssessmentResponse>> get(@PathVariable Long assessmentId) {
        return ResponseEntity.ok(ApiResponse.success("Assessment questions.", service.getActive(assessmentId)));
    }

    @PostMapping("/{assessmentId}/submissions")
    public ResponseEntity<ApiResponse<AssessmentSubmissionResponse>> submit(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long assessmentId,
            @Valid @RequestBody AssessmentSubmissionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Assessment submitted.",
                service.submit(account.getUsername(), account.getUser().getFullName(), assessmentId, request)));
    }

    @GetMapping("/results")
    public ResponseEntity<ApiResponse<List<AssessmentHistoryItem>>> history(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Assessment history.",
                service.history(account.getUsername(), account.getUser().getFullName())));
    }
}
