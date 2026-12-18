package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.skill.*;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.SkillService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class SkillController {
    private final SkillService service;

    public SkillController(SkillService service) {
        this.service = service;
    }

    @GetMapping("/skills")
    public ResponseEntity<ApiResponse<List<SkillResponse>>> searchSkills(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(ApiResponse.success("Skill catalog.", service.searchCatalog(search, category)));
    }

    @GetMapping("/profile/skills")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<StudentSkillResponse>>> getMySkills(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student skills.", service.getStudentSkills(account.getUsername(), account.getUser().getFullName())));
    }

    @PutMapping("/profile/skills/{skillId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<StudentSkillResponse>> updateMySkill(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long skillId,
            @Valid @RequestBody StudentSkillRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student skill updated.",
                service.updateStudentSkill(account.getUsername(), account.getUser().getFullName(), skillId, request)));
    }

    @DeleteMapping("/profile/skills/{skillId}")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<Void>> removeMySkill(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long skillId) {
        service.removeStudentSkill(account.getUsername(), account.getUser().getFullName(), skillId);
        return ResponseEntity.ok(ApiResponse.success("Student skill removed."));
    }

    @GetMapping("/profile/skills/{skillId}/history")
    @PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<SkillHistoryResponse>>> getSkillHistory(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long skillId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student skill history.",
                service.getSkillHistory(account.getUsername(), account.getUser().getFullName(), skillId)));
    }

    @PostMapping("/admin/skills")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SkillResponse>> createSkill(@Valid @RequestBody SkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Skill created.", service.createSkill(request)));
    }

    @PutMapping("/admin/skills/{skillId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SkillResponse>> updateSkill(
            @PathVariable Long skillId, @Valid @RequestBody SkillRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Skill updated.", service.updateSkill(skillId, request)));
    }

    @DeleteMapping("/admin/skills/{skillId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivateSkill(@PathVariable Long skillId) {
        service.deactivateSkill(skillId);
        return ResponseEntity.ok(ApiResponse.success("Skill deactivated."));
    }
}
