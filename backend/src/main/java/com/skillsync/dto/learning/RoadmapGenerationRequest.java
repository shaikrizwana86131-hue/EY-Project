package com.skillsync.dto.learning;

import jakarta.validation.constraints.NotNull;

public record RoadmapGenerationRequest(@NotNull Long careerRoleId) {
}
