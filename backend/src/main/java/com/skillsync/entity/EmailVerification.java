package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name="email_verifications")
@Getter @Setter
public class EmailVerification {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @OneToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="user_id", nullable=false, unique=true)
    private User user;
    @Column(name="otp_hash", nullable=false, length=64)
    private String otpHash;
    @Column(name="expires_at", nullable=false)
    private LocalDateTime expiresAt;
    @Column(name="resend_available_at", nullable=false)
    private LocalDateTime resendAvailableAt;
    @Column(name="attempt_count", nullable=false)
    private int attemptCount;
    @Column(nullable=false, length=20)
    private String status="PENDING";
    @Column(name="used_at")
    private LocalDateTime usedAt;
    @Column(name="created_at", nullable=false, updatable=false)
    private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false)
    private LocalDateTime updatedAt;
    @PrePersist
    public void prePersist() { LocalDateTime now=LocalDateTime.now(); if(createdAt==null) createdAt=now; updatedAt=now; }
    @PreUpdate
    public void preUpdate() { updatedAt=LocalDateTime.now(); }
}
