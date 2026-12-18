ALTER TABLE student_skills
    MODIFY COLUMN self_reported_level INT NULL,
    MODIFY COLUMN assessed_level INT NULL;

ALTER TABLE student_skill_history
    MODIFY COLUMN previous_level INT NULL,
    MODIFY COLUMN new_level INT NOT NULL;
