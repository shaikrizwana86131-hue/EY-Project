CREATE TABLE coding_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(180) NOT NULL,
    topic VARCHAR(80) NOT NULL,
    difficulty VARCHAR(40) NOT NULL,
    problem_statement TEXT NOT NULL,
    constraints_text TEXT NULL,
    starter_code TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE coding_practice_attempts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    language VARCHAR(40) NOT NULL,
    source_code MEDIUMTEXT NOT NULL,
    reflection TEXT NULL,
    submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_coding_attempt_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_coding_attempt_question FOREIGN KEY (question_id) REFERENCES coding_questions(id)
) ENGINE=InnoDB;

CREATE INDEX idx_coding_attempt_student_date ON coding_practice_attempts(student_id, submitted_at);

CREATE TABLE interview_questions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(60) NOT NULL,
    prompt TEXT NOT NULL,
    skill_id BIGINT NULL,
    career_role_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_interview_question_skill FOREIGN KEY (skill_id) REFERENCES skills(id),
    CONSTRAINT fk_interview_question_role FOREIGN KEY (career_role_id) REFERENCES career_roles(id)
) ENGINE=InnoDB;

CREATE TABLE interview_practice_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    answer_text TEXT NOT NULL,
    confidence_score INT NOT NULL,
    reflection_notes TEXT NULL,
    practiced_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_interview_confidence CHECK (confidence_score BETWEEN 1 AND 5),
    CONSTRAINT fk_interview_session_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_interview_session_question FOREIGN KEY (question_id) REFERENCES interview_questions(id)
) ENGINE=InnoDB;

INSERT INTO coding_questions
    (title, topic, difficulty, problem_statement, constraints_text, starter_code, active)
SELECT 'Pair Sum', 'Arrays', 'Beginner',
       'Given an integer array and a target value, return the indices of two different elements whose values add to the target. Assume exactly one valid pair exists.',
       'Return two distinct zero-based indices. Do not reuse the same array element.',
       'class Solution {\n    public int[] pairSum(int[] values, int target) {\n        // implement\n        return new int[0];\n    }\n}',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM coding_questions WHERE title = 'Pair Sum');

INSERT INTO coding_questions
    (title, topic, difficulty, problem_statement, constraints_text, starter_code, active)
SELECT 'Reverse a String', 'Strings', 'Beginner',
       'Return a new string containing the input characters in reverse order.',
       'The input may be empty. Preserve every character exactly once.',
       'class Solution {\n    public String reverse(String value) {\n        // implement\n        return value;\n    }\n}',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM coding_questions WHERE title = 'Reverse a String');

INSERT INTO coding_questions
    (title, topic, difficulty, problem_statement, constraints_text, starter_code, active)
SELECT 'Longest Increasing Run', 'Arrays', 'Intermediate',
       'Return the length of the longest contiguous strictly increasing run in an integer array.',
       'Return 0 for an empty array and 1 for a one-element array.',
       'class Solution {\n    public int longestIncreasingRun(int[] values) {\n        // implement\n        return 0;\n    }\n}',
       TRUE
WHERE NOT EXISTS (SELECT 1 FROM coding_questions WHERE title = 'Longest Increasing Run');

INSERT INTO interview_questions (category, prompt, active)
SELECT 'BEHAVIORAL', 'Describe a technical project you contributed to, the decisions you made, and what you learned.', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM interview_questions
    WHERE prompt = 'Describe a technical project you contributed to, the decisions you made, and what you learned.'
);

INSERT INTO interview_questions (category, prompt, active)
SELECT 'BEHAVIORAL', 'Tell me about a time you received critical feedback and how you acted on it.', TRUE
WHERE NOT EXISTS (
    SELECT 1 FROM interview_questions
    WHERE prompt = 'Tell me about a time you received critical feedback and how you acted on it.'
);

INSERT INTO interview_questions (category, prompt, skill_id, active)
SELECT 'TECHNICAL', 'Explain how you would investigate a REST endpoint that is slower than expected.', skill.id, TRUE
FROM skills skill
WHERE skill.name = 'REST APIs'
  AND NOT EXISTS (
      SELECT 1 FROM interview_questions
      WHERE prompt = 'Explain how you would investigate a REST endpoint that is slower than expected.'
  );

INSERT INTO interview_questions (category, prompt, skill_id, career_role_id, active)
SELECT 'TECHNICAL', 'Describe how you would make a database-backed application handle concurrent updates safely.',
       skill.id, role.id, TRUE
FROM skills skill
JOIN career_roles role ON role.name = 'Backend Developer'
WHERE skill.name = 'SQL'
  AND NOT EXISTS (
      SELECT 1 FROM interview_questions
      WHERE prompt = 'Describe how you would make a database-backed application handle concurrent updates safely.'
  );
