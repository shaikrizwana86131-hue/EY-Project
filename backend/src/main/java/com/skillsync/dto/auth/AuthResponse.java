package com.skillsync.dto.auth;

public record AuthResponse(Long id, String fullName, String email, boolean emailVerified, String role) {
    public AuthResponse(Long id, String fullName, String email, boolean emailVerified) {
        this(id, fullName, email, emailVerified, "STUDENT");
    }
}
