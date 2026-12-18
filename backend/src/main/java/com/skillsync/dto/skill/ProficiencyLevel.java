package com.skillsync.dto.skill;

public enum ProficiencyLevel {
    BEGINNER(1),
    INTERMEDIATE(2),
    ADVANCED(3),
    EXPERT(4);

    private final int rank;

    ProficiencyLevel(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public static ProficiencyLevel fromRank(Integer rank) {
        if (rank == null || rank == 0) {
            return null;
        }
        for (ProficiencyLevel level : values()) {
            if (level.rank == rank) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unsupported proficiency level: " + rank);
    }

    public static ProficiencyLevel fromAssessmentPercent(int scorePercent) {
        if (scorePercent < 0 || scorePercent > 100) {
            throw new IllegalArgumentException("Assessment score must be between 0 and 100.");
        }
        if (scorePercent < 40) {
            return BEGINNER;
        }
        if (scorePercent < 60) {
            return INTERMEDIATE;
        }
        if (scorePercent < 80) {
            return ADVANCED;
        }
        return EXPERT;
    }
}
