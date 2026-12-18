ALTER TABLE role_skill_requirements
    MODIFY COLUMN required_level INT NOT NULL;

ALTER TABLE student_skills
    MODIFY COLUMN current_level INT NOT NULL DEFAULT 0;

ALTER TABLE assessment_results
    MODIFY COLUMN score_percent INT NOT NULL;
