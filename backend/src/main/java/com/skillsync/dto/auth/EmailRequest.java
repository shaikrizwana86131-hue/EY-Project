package com.skillsync.dto.auth;
import jakarta.validation.constraints.*;
public record EmailRequest(@NotBlank @Email @Size(max=180) String email){}
