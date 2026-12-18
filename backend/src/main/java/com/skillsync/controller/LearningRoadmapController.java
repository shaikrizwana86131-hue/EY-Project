package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.learning.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.LearningRoadmapService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roadmaps")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class LearningRoadmapController {
    private final LearningRoadmapService service;

    public LearningRoadmapController(LearningRoadmapService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LearningRoadmapResponse>>> getMyRoadmaps(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Learning roadmaps.",
                service.getMyRoadmaps(account.getUsername(), account.getUser().getFullName())));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LearningRoadmapResponse>> generate(
            @AuthenticationPrincipal AuthenticatedUser account,
            @Valid @RequestBody RoadmapGenerationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Personalized learning roadmap generated.",
                service.generate(account.getUsername(), account.getUser().getFullName(), request.careerRoleId())));
    }

    @PatchMapping("/{roadmapId}/milestones/{milestoneId}")
    public ResponseEntity<ApiResponse<LearningRoadmapResponse>> updateMilestone(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long roadmapId,
            @PathVariable Long milestoneId,
            @Valid @RequestBody MilestoneCompletionRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Roadmap milestone updated.",
                service.updateMilestone(
                        account.getUsername(),
                        account.getUser().getFullName(),
                        roadmapId,
                        milestoneId,
                        request.completed())));
    }
}
