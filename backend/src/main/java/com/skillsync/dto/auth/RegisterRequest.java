package com.skillsync.dto.auth;
import jakarta.validation.constraints.*;
public record RegisterRequest(
 @NotBlank @Size(max=120) String fullName,
 @NotBlank @Email @Size(max=180) String email,
 @NotBlank @Size(min=8,max=100) String password,
 @NotBlank @Size(min=8,max=100) String confirmPassword,
 @Size(max=30) String phoneNumber,
 @Size(max=180) String collegeName,
 @Size(max=120) String department,
 @Size(max=20) String graduationYear){}
