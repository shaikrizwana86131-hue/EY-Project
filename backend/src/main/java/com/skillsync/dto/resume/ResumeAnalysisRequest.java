package com.skillsync.dto.resume;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResumeAnalysisRequest(
        @NotNull Long careerRoleId,
        @NotBlank @Size(max = 100000) String resumeText) {
}
