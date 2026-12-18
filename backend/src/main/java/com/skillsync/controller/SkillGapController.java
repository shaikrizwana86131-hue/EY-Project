package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.skill.SkillGapAnalysisResponse;
import com.skillsync.dto.skill.SkillGapHistoryResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.SkillGapService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/skill-gap")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class SkillGapController {
    private final SkillGapService service;

    public SkillGapController(SkillGapService service) {
        this.service = service;
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<ApiResponse<SkillGapAnalysisResponse>> analyze(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long roleId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Skill gap analysis.",
                service.analyze(account.getUsername(), account.getUser().getFullName(), roleId)));
    }

    @GetMapping("/{roleId}/history")
    public ResponseEntity<ApiResponse<List<SkillGapHistoryResponse>>> history(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long roleId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Skill gap analysis history.",
                service.history(account.getUsername(), account.getUser().getFullName(), roleId)));
    }
}
