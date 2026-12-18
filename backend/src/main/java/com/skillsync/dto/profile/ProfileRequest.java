package com.skillsync.dto.profile;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record ProfileRequest(
        @NotBlank @Size(max = 120) String fullName,
        @Size(max = 30) String phoneNumber,
        @Size(max = 180) String college,
        @Size(max = 120) String degree,
        @Size(max = 120) String department,
        @Min(2000) @Max(2100) Integer graduationYear,
        @DecimalMin("0.00") @DecimalMax("10.00") BigDecimal cgpa,
        @Size(max = 2000) String careerObjective,
        @Size(max = 30) List<@NotBlank @Size(max = 60) String> technicalInterests,
        @Pattern(regexp = "^$|https?://.+") @Size(max = 500) String linkedinUrl,
        @Pattern(regexp = "^$|https?://.+") @Size(max = 500) String githubUrl,
        @Pattern(regexp = "^$|https?://.+") @Size(max = 500) String portfolioUrl,
        @Pattern(regexp = "^$|https?://.+") @Size(max = 1000) String profilePhotoUrl,
        @Size(max = 10) List<@NotNull Long> preferredRoleIds) {
}
