CREATE TABLE role_skill_requirements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    career_role_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    required_level TINYINT UNSIGNED NOT NULL,
    is_core BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_role_skill_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id),
    CONSTRAINT fk_role_skill_skill FOREIGN KEY (skill_id) REFERENCES skills(id),
    CONSTRAINT uq_role_skill UNIQUE (career_role_id, skill_id)
) ENGINE=InnoDB;

CREATE TABLE student_skills (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    skill_id BIGINT NOT NULL,
    current_level TINYINT UNSIGNED NOT NULL DEFAULT 0,
    assessment_count INT NOT NULL DEFAULT 0,
    last_assessed_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_student_skill_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_student_skill_skill FOREIGN KEY (skill_id) REFERENCES skills(id),
    CONSTRAINT uq_student_skill UNIQUE (student_id, skill_id)
) ENGINE=InnoDB;

CREATE TABLE assessments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    category VARCHAR(80),
    difficulty VARCHAR(40),
    duration_minutes INT,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE assessment_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assessment_id BIGINT NOT NULL,
    prompt TEXT NOT NULL,
    option_a VARCHAR(500) NOT NULL,
    option_b VARCHAR(500) NOT NULL,
    option_c VARCHAR(500) NOT NULL,
    option_d VARCHAR(500) NOT NULL,
    correct_option CHAR(1) NOT NULL,
    explanation TEXT,
    CONSTRAINT fk_question_assessment FOREIGN KEY (assessment_id) REFERENCES assessments(id),
    CONSTRAINT chk_correct_option CHECK (correct_option IN ('A', 'B', 'C', 'D'))
) ENGINE=InnoDB;

CREATE TABLE assessment_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    assessment_id BIGINT NOT NULL,
    score_percent TINYINT UNSIGNED NOT NULL,
    correct_answers INT NOT NULL,
    total_questions INT NOT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_result_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_result_assessment FOREIGN KEY (assessment_id) REFERENCES assessments(id)
) ENGINE=InnoDB;

CREATE TABLE learning_resources (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    provider VARCHAR(120),
    url VARCHAR(1000) NOT NULL,
    resource_type VARCHAR(50),
    difficulty VARCHAR(40),
    duration_minutes INT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE learning_roadmaps (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    career_role_id BIGINT,
    title VARCHAR(180) NOT NULL,
    description TEXT,
    status VARCHAR(40) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_roadmap_student FOREIGN KEY (student_id) REFERENCES students(id),
    CONSTRAINT fk_roadmap_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id)
) ENGINE=InnoDB;

CREATE TABLE roadmap_milestones (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    roadmap_id BIGINT NOT NULL,
    skill_id BIGINT,
    title VARCHAR(180) NOT NULL,
    sequence_number INT NOT NULL,
    target_weeks INT,
    completion_status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
    completed_at TIMESTAMP NULL,
    CONSTRAINT fk_milestone_roadmap FOREIGN KEY (roadmap_id) REFERENCES learning_roadmaps(id),
    CONSTRAINT fk_milestone_skill FOREIGN KEY (skill_id) REFERENCES skills(id)
) ENGINE=InnoDB;
