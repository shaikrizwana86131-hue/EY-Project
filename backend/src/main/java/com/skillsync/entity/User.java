package com.skillsync.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter @Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name="full_name", nullable=false, length=120)
    private String fullName;
    @Column(nullable=false, unique=true, length=180)
    private String email;
    @Column(name="password_hash", nullable=false, length=255)
    private String passwordHash;
    @Column(name="phone_number", length=30)
    private String phoneNumber;
    @Column(name="college_name", length=180)
    private String collegeName;
    @Column(length=120)
    private String department;
    @Column(name="graduation_year", length=20)
    private String graduationYear;
    @Column(name="account_status", nullable=false, length=20)
    private String accountStatus = "PENDING";
    @Column(name="email_verified", nullable=false)
    private boolean emailVerified;
    @Column(name="user_role", nullable=false, length=20)
    private String role = "STUDENT";
    @Column(name="failed_login_attempts", nullable=false)
    private Integer failedLoginAttempts = 0;
    @Column(name="locked_until")
    private LocalDateTime lockedUntil;
    @Column(name="created_at", nullable=false, updatable=false)
    private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false)
    private LocalDateTime updatedAt;
    @PrePersist
    public void prePersist() { LocalDateTime now=LocalDateTime.now(); if(createdAt==null) createdAt=now; updatedAt=now; }
    @PreUpdate
    public void preUpdate() { updatedAt=LocalDateTime.now(); }
}
