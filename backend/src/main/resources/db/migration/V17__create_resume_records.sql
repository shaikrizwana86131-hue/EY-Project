CREATE TABLE resume_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    career_role_id BIGINT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(120) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    extracted_text MEDIUMTEXT NULL,
    extracted_skills_json TEXT NULL,
    education_json TEXT NULL,
    qualifications_json TEXT NULL,
    projects_json TEXT NULL,
    matched_skills_json TEXT NULL,
    missing_skills_json TEXT NULL,
    coverage_score DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    analysis_summary TEXT NULL,
    analyzed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_resume_record_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_resume_record_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE INDEX idx_resume_records_student_date ON resume_records(student_id, analyzed_at);
