package com.skillsync.dto.auth;
import jakarta.validation.constraints.*;
public record ResetPasswordRequest(
 @NotBlank @Email @Size(max=180) String email,
 @NotBlank @Pattern(regexp="\\d{6}") String otp,
 @NotBlank @Size(min=8,max=100) String newPassword,
 @NotBlank @Size(min=8,max=100) String confirmPassword){}
