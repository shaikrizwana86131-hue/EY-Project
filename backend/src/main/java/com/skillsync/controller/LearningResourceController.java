package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.learning.LearningResourceResponse;
import com.skillsync.service.LearningResourceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/resources")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class LearningResourceController {
    private final LearningResourceService service;

    public LearningResourceController(LearningResourceService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LearningResourceResponse>>> getResources(
            @RequestParam(required = false) Long skillId) {
        return ResponseEntity.ok(ApiResponse.success("Learning resources.", service.getResources(skillId)));
    }
}
