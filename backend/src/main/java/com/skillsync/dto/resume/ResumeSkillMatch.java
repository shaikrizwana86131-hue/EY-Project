package com.skillsync.dto.resume;

public record ResumeSkillMatch(
        Long skillId,
        String skillName,
        String category,
        Integer requiredProficiency,
        boolean core) {
}
