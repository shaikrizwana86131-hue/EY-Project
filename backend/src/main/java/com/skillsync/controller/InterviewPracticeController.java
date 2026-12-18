package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.practice.InterviewQuestionResponse;
import com.skillsync.dto.practice.InterviewSessionRequest;
import com.skillsync.dto.practice.InterviewSessionResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.InterviewPracticeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/practice/interviews")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class InterviewPracticeController {
    private final InterviewPracticeService service;

    public InterviewPracticeController(InterviewPracticeService service) {
        this.service = service;
    }

    @GetMapping("/questions")
    public ResponseEntity<ApiResponse<List<InterviewQuestionResponse>>> questions(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long roleId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Interview practice questions.", service.getQuestions(category, roleId)));
    }

    @PostMapping("/questions/{questionId}/sessions")
    public ResponseEntity<ApiResponse<InterviewSessionResponse>> submit(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long questionId,
            @Valid @RequestBody InterviewSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Interview practice session recorded.",
                service.submitSession(account.getUsername(), account.getUser().getFullName(), questionId, request)));
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<InterviewSessionResponse>>> sessions(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Your recent interview practice sessions.",
                service.getSessions(account.getUsername())));
    }
}
