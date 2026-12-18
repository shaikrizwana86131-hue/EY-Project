ALTER TABLE users
    ADD COLUMN user_role VARCHAR(20) NOT NULL DEFAULT 'STUDENT',
    ADD COLUMN failed_login_attempts INT NOT NULL DEFAULT 0,
    ADD COLUMN locked_until TIMESTAMP NULL;

ALTER TABLE students
    ADD COLUMN phone_number VARCHAR(30) NULL,
    ADD COLUMN degree VARCHAR(120) NULL,
    ADD COLUMN graduation_year SMALLINT NULL,
    ADD COLUMN cgpa DECIMAL(4, 2) NULL,
    ADD COLUMN career_objective TEXT NULL,
    ADD COLUMN technical_interests TEXT NULL,
    ADD COLUMN linkedin_url VARCHAR(500) NULL,
    ADD COLUMN github_url VARCHAR(500) NULL,
    ADD COLUMN portfolio_url VARCHAR(500) NULL,
    ADD COLUMN profile_photo_url VARCHAR(1000) NULL;

ALTER TABLE skills
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE career_roles
    ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE student_skills
    ADD COLUMN self_reported_level TINYINT UNSIGNED NULL,
    ADD COLUMN assessed_level TINYINT UNSIGNED NULL;

ALTER TABLE assessments
    ADD COLUMN skill_id BIGINT NULL,
    ADD CONSTRAINT fk_assessment_skill FOREIGN KEY (skill_id) REFERENCES skills(id);

ALTER TABLE learning_resources
    ADD COLUMN skill_id BIGINT NULL,
    ADD CONSTRAINT fk_learning_resource_skill FOREIGN KEY (skill_id) REFERENCES skills(id);

CREATE TABLE student_career_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    career_role_id BIGINT NOT NULL,
    priority_order INT NOT NULL,
    CONSTRAINT fk_student_preference_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_student_preference_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id),
    CONSTRAINT uq_student_preference_role UNIQUE (student_id, career_role_id),
    CONSTRAINT uq_student_preference_priority UNIQUE (student_id, priority_order)
) ENGINE=InnoDB;

CREATE TABLE student_skill_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_skill_id BIGINT NOT NULL,
    previous_level TINYINT UNSIGNED NULL,
    new_level TINYINT UNSIGNED NOT NULL,
    level_source VARCHAR(30) NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_skill_history_student_skill FOREIGN KEY (student_skill_id) REFERENCES student_skills(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE skill_gap_snapshots (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    career_role_id BIGINT NOT NULL,
    coverage_score DECIMAL(5, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_gap_snapshot_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_gap_snapshot_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id)
) ENGINE=InnoDB;

CREATE TABLE skill_gap_snapshot_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    snapshot_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    required_level TINYINT UNSIGNED NOT NULL,
    current_level TINYINT UNSIGNED NOT NULL,
    gap_status VARCHAR(20) NOT NULL,
    priority_order INT NOT NULL,
    CONSTRAINT fk_gap_item_snapshot FOREIGN KEY (snapshot_id) REFERENCES skill_gap_snapshots(id) ON DELETE CASCADE,
    CONSTRAINT fk_gap_item_skill FOREIGN KEY (skill_id) REFERENCES skills(id)
) ENGINE=InnoDB;
