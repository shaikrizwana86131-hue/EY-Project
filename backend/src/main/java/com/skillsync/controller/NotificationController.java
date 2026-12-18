package com.skillsync.controller;

import com.skillsync.dto.ApiResponse;
import com.skillsync.dto.notification.NotificationResponse;
import com.skillsync.security.AuthenticatedUser;
import com.skillsync.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("hasAnyRole('STUDENT', 'ADMIN')")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> list(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success("Notifications.",
                service.list(account.getUsername(), account.getUser().getFullName())));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Long>> unreadCount(
            @AuthenticationPrincipal AuthenticatedUser account) {
        return ResponseEntity.ok(ApiResponse.success("Unread notification count.",
                service.unreadCount(account.getUsername(), account.getUser().getFullName())));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<ApiResponse<Void>> markRead(
            @AuthenticationPrincipal AuthenticatedUser account,
            @PathVariable Long notificationId) {
        service.markRead(account.getUsername(), account.getUser().getFullName(), notificationId);
        return ResponseEntity.ok(ApiResponse.success("Notification marked as read."));
    }
}
