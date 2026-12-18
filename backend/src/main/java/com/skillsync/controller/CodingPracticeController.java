package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.practice.CodingAttemptRequest;
import com.skillsync.dto.practice.CodingAttemptResponse;
import com.skillsync.dto.practice.CodingQuestionResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.CodingPracticeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/practice/coding")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class CodingPracticeController {
    private final CodingPracticeService service;

    public CodingPracticeController(CodingPracticeService service) {
        this.service = service;
    }

    @GetMapping("/questions")
    public ResponseEntity<ApiResponse<List<CodingQuestionResponse>>> questions(
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String difficulty) {
        return ResponseEntity.ok(ApiResponse.success("Coding practice questions.", service.getQuestions(topic, difficulty)));
    }

    @PostMapping("/questions/{questionId}/attempts")
    public ResponseEntity<ApiResponse<CodingAttemptResponse>> submit(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long questionId,
            @Valid @RequestBody CodingAttemptRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Code saved for practice review; it was not executed.",
                service.submitAttempt(account.getUsername(), account.getUser().getFullName(), questionId, request)));
    }

    @GetMapping("/attempts")
    public ResponseEntity<ApiResponse<List<CodingAttemptResponse>>> attempts(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Your recent coding practice attempts.",
                service.getAttempts(account.getUsername())));
    }
}
