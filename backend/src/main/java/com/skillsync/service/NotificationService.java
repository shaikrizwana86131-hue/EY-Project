package com.skillsync.service;

import com.skillsync.dto.notification.NotificationResponse;
import com.skillsync.entity.Notification;
import com.skillsync.entity.Student;
import com.skillsync.exception.SkillSyncException;
import com.skillsync.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final StudentProfileService profiles;

    public NotificationService(NotificationRepository notifications, StudentProfileService profiles) {
        this.notifications = notifications;
        this.profiles = profiles;
    }

    @Transactional
    public List<NotificationResponse> list(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return notifications.findTop50ByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void markRead(String email, String accountName, Long notificationId) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        Notification notification = notifications.findById(notificationId)
                .orElseThrow(() -> new SkillSyncException("Notification was not found.", HttpStatus.NOT_FOUND));
        if (!notification.getStudent().getId().equals(student.getId())) {
            throw new SkillSyncException("Notification was not found.", HttpStatus.NOT_FOUND);
        }
        notification.setRead(true);
        notifications.save(notification);
    }

    @Transactional
    public long unreadCount(String email, String accountName) {
        Student student = profiles.findOrCreateStudent(email, accountName);
        return notifications.countByStudentIdAndReadFalse(student.getId());
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(), notification.getTitle(), notification.getMessage(),
                notification.getType(), notification.isRead(), notification.getCreatedAt());
    }
}
