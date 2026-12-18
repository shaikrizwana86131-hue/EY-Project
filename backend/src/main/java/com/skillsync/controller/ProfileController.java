package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.profile.ProfileRequest;
import com.skillsync.dto.profile.ProfileResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.StudentProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class ProfileController {
    private final StudentProfileService profiles;

    public ProfileController(StudentProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfile(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student profile.", profiles.getProfile(account.getUsername(), account.getUser().getFullName())));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ProfileResponse>> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser account,
            @Valid @RequestBody ProfileRequest request) {
        return ResponseEntity.ok(ApiResponse.success(
                "Student profile updated.",
                profiles.updateProfile(account.getUsername(), account.getUser().getFullName(), request)));
    }
}
