package com.skillsync.dto.auth;
import jakarta.validation.constraints.*;
public record OtpRequest(
 @NotBlank @Email @Size(max=180) String email,
 @NotBlank @Pattern(regexp="\\d{6}") String otp){}
