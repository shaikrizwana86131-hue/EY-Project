package com.skillsync.dto.auth;
import jakarta.validation.constraints.*;
public record LoginRequest(@NotBlank @Email @Size(max=180) String email,@NotBlank @Size(max=100) String password){}
