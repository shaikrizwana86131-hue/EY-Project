package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.resume.ResumeAnalysisRequest;
import com.skillsync.dto.resume.ResumeAnalysisResponse;
import com.skillsync.dto.resume.ResumeUploadResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.ResumeAnalysisService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resume")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class ResumeAnalysisController {
    private final ResumeAnalysisService service;

    public ResumeAnalysisController(ResumeAnalysisService service) {
        this.service = service;
    }

    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse<ResumeAnalysisResponse>> analyze(
            @Valid @RequestBody ResumeAnalysisRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Resume keyword analysis complete.", service.analyze(request)));
    }

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<ResumeUploadResponse>> upload(
            @AuthenticationPrincipal AuthenticatedUser account,
            @RequestParam(value = "careerRoleId", required = false) Long careerRoleId,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(ApiResponse.success(
                "Resume uploaded and analyzed successfully.",
                service.uploadAndAnalyze(account.getUsername(), account.getUser().getFullName(), careerRoleId, file)));
    }

    @GetMapping("/records")
    public ResponseEntity<ApiResponse<List<ResumeUploadResponse>>> records(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Saved resume analysis records.",
                service.getMyRecords(account.getUsername(), account.getUser().getFullName())));
    }

    @GetMapping("/records/{recordId}")
    public ResponseEntity<ApiResponse<ResumeUploadResponse>> record(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long recordId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Resume analysis record.",
                service.getRecord(account.getUsername(), account.getUser().getFullName(), recordId)));
    }
}
