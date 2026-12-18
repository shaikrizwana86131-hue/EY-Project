package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.career.*;
import com.skillsync.service.CareerRoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/career-roles")
public class CareerRoleController {
    private final CareerRoleService service;

    public CareerRoleController(CareerRoleService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CareerRoleResponse>>> search(
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.success("Career role catalog.", service.search(search)));
    }

    @GetMapping("/{roleId}")
    public ResponseEntity<ApiResponse<CareerRoleResponse>> get(@PathVariable Long roleId) {
        return ResponseEntity.ok(ApiResponse.success("Career role details.", service.get(roleId)));
    }

    @GetMapping("/compare")
    public ResponseEntity<ApiResponse<CareerRoleComparisonResponse>> compare(
            @RequestParam Long firstRoleId,
            @RequestParam Long secondRoleId) {
        return ResponseEntity.ok(ApiResponse.success(
                "Career role comparison.", service.compare(firstRoleId, secondRoleId)));
    }

    @PostMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CareerRoleResponse>> create(@Valid @RequestBody CareerRoleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Career role created.", service.create(request)));
    }

    @PutMapping("/admin/{roleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CareerRoleResponse>> update(
            @PathVariable Long roleId, @Valid @RequestBody CareerRoleRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Career role updated.", service.update(roleId, request)));
    }

    @DeleteMapping("/admin/{roleId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deactivate(@PathVariable Long roleId) {
        service.deactivate(roleId);
        return ResponseEntity.ok(ApiResponse.success("Career role deactivated."));
    }
}
