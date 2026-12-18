INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Java Learning Path', 'dev.java', 'https://dev.java/learn/', 'Documentation', 'Beginner', 240, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Java'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://dev.java/learn/');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Spring Boot Guides', 'Spring', 'https://spring.io/guides', 'Official guides', 'Intermediate', 180, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Spring Boot'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://spring.io/guides');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'MySQL Reference Manual', 'MySQL', 'https://dev.mysql.com/doc/', 'Documentation', 'Intermediate', 180, TRUE, skill.id
FROM skills skill
WHERE skill.name IN ('SQL', 'MySQL')
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://dev.mysql.com/doc/');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'MDN Learn Web Development', 'MDN', 'https://developer.mozilla.org/en-US/docs/Learn', 'Tutorial', 'Beginner', 240, TRUE, skill.id
FROM skills skill
WHERE skill.name IN ('HTML/CSS', 'JavaScript')
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://developer.mozilla.org/en-US/docs/Learn');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'React Learn', 'React', 'https://react.dev/learn', 'Tutorial', 'Beginner', 180, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'React'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://react.dev/learn');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Python Tutorial', 'Python', 'https://docs.python.org/3/tutorial/', 'Documentation', 'Beginner', 180, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Python'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://docs.python.org/3/tutorial/');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Git Book', 'Git', 'https://git-scm.com/book/en/v2', 'Documentation', 'Beginner', 180, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Git'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://git-scm.com/book/en/v2');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Docker Get Started', 'Docker', 'https://docs.docker.com/get-started/', 'Tutorial', 'Beginner', 120, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Docker'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://docs.docker.com/get-started/');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'AWS Cloud Practitioner Essentials', 'AWS', 'https://aws.amazon.com/training/digital/aws-cloud-practitioner-essentials/', 'Training', 'Beginner', 360, TRUE, skill.id
FROM skills skill
WHERE skill.name IN ('AWS', 'Cloud Computing')
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://aws.amazon.com/training/digital/aws-cloud-practitioner-essentials/');

INSERT INTO learning_resources
    (title, provider, url, resource_type, difficulty, duration_minutes, active, skill_id)
SELECT 'Azure Fundamentals', 'Microsoft Learn', 'https://learn.microsoft.com/en-us/training/paths/azure-fundamentals-describe-cloud-concepts/', 'Training', 'Beginner', 120, TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Azure'
  AND NOT EXISTS (SELECT 1 FROM learning_resources resource WHERE resource.url = 'https://learn.microsoft.com/en-us/training/paths/azure-fundamentals-describe-cloud-concepts/');

INSERT INTO assessments (title, category, difficulty, duration_minutes, description, active, skill_id)
SELECT 'Java Fundamentals Check', 'Technical', 'Beginner', 15,
       'A short knowledge check on Java language fundamentals.',
       TRUE, skill.id
FROM skills skill
WHERE skill.name = 'Java'
  AND NOT EXISTS (SELECT 1 FROM assessments WHERE title = 'Java Fundamentals Check');

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'Which keyword is used to declare a class in Java?',
       'define', 'class', 'struct', 'module', 'B',
       'The class keyword introduces a class declaration.'
FROM assessments assessment
WHERE assessment.title = 'Java Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'Which keyword is used to declare a class in Java?'
  );

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'Which type stores a whole number using 64 bits in Java?',
       'int', 'long', 'short', 'byte', 'B',
       'The long primitive type is a signed 64-bit integer.'
FROM assessments assessment
WHERE assessment.title = 'Java Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'Which type stores a whole number using 64 bits in Java?'
  );

INSERT INTO assessment_questions
    (assessment_id, prompt, option_a, option_b, option_c, option_d, correct_option, explanation)
SELECT assessment.id,
       'Which collection interface represents an ordered sequence that permits duplicate elements?',
       'Set', 'List', 'Map', 'Queue only', 'B',
       'List represents an ordered collection and permits duplicate elements.'
FROM assessments assessment
WHERE assessment.title = 'Java Fundamentals Check'
  AND NOT EXISTS (
      SELECT 1 FROM assessment_questions question
      WHERE question.assessment_id = assessment.id
        AND question.prompt = 'Which collection interface represents an ordered sequence that permits duplicate elements?'
  );
