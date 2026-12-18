INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Problem Solving with Algorithms and Data Structures', 'OpenDSA',
       'https://opendsa-server.cs.vt.edu/ODSA/Books/Everything/html/',
       'Interactive textbook', 'Beginner', 240, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Data Structures and Algorithms'
  AND NOT EXISTS (
      SELECT 1 FROM learning_resources resource
      WHERE resource.url = 'https://opendsa-server.cs.vt.edu/ODSA/Books/Everything/html/'
  );

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Statistics', 'OpenStax', 'https://openstax.org/details/books/introductory-statistics-2e',
       'Open textbook', 'Beginner', 240, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Statistics'
  AND NOT EXISTS (
      SELECT 1 FROM learning_resources resource
      WHERE resource.url = 'https://openstax.org/details/books/introductory-statistics-2e'
  );

INSERT INTO assessments (title, category, difficulty, duration_minutes, description, active, skill_id)
SELECT 'Aptitude Fundamentals Check', 'Aptitude', 'Beginner', 15,
       'A short practice assessment covering numerical reasoning.',
       TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Aptitude'
  AND NOT EXISTS (SELECT 1 FROM assessments WHERE title = 'Aptitude Fundamentals Check');

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'If a number is doubled and then increased by 3, the result is 11. What is the number?',
       '3', '4', '5', '7', 'B',
       'Subtract 3 from 11 and divide the result by 2.'
FROM assessments assessment
WHERE assessment.title = 'Aptitude Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'If a number is doubled and then increased by 3, the result is 11. What is the number?'
  );

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'Which fraction is equivalent to 0.25?',
       '1/2', '1/3', '1/4', '3/4', 'C',
       '0.25 is one quarter, or 1 divided by 4.'
FROM assessments assessment
WHERE assessment.title = 'Aptitude Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'Which fraction is equivalent to 0.25?'
  );

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'Complete the pattern: 3, 6, 12, 24, ...',
       '30', '36', '42', '48', 'D',
       'Each term is twice the previous term.'
FROM assessments assessment
WHERE assessment.title = 'Aptitude Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'Complete the pattern: 3, 6, 12, 24, ...'
  );
