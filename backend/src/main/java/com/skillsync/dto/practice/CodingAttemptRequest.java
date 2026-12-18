package com.skillsync.dto.practice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CodingAttemptRequest(
        @NotBlank
        @Pattern(regexp = "(?i)^(Java|Python|JavaScript|C\\+\\+)$")
        String language,
        @NotBlank
        @Size(max = 100000)
        String sourceCode,
        @Size(max = 2000)
        String reflection) {
}
