INSERT INTO skills (name, category, description)
SELECT 'HTML/CSS', 'Frontend development', 'Accessible document structure and responsive styling.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'HTML/CSS');

INSERT INTO skills (name, category, description)
SELECT 'Data Structures and Algorithms', 'Data structures and algorithms', 'Core data structures, algorithmic reasoning, and complexity.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Data Structures and Algorithms');

INSERT INTO skills (name, category, description)
SELECT 'MySQL', 'Databases', 'Relational database queries, schema design, and transactions.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'MySQL');

INSERT INTO skills (name, category, description)
SELECT 'Cloud Computing', 'Cloud computing', 'Cloud concepts, deployment, and managed services.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Cloud Computing');

INSERT INTO skills (name, category, description)
SELECT 'Linux', 'Software development tools', 'Command-line operations and Linux fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Linux');

INSERT INTO skills (name, category, description)
SELECT 'Docker', 'Software development tools', 'Container fundamentals and repeatable application environments.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Docker');

INSERT INTO skills (name, category, description)
SELECT 'AWS', 'Cloud computing', 'General cloud platform concepts and service fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'AWS');

INSERT INTO skills (name, category, description)
SELECT 'Azure', 'Cloud computing', 'General cloud platform concepts and service fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Azure');

INSERT INTO skills (name, category, description)
SELECT 'Machine Learning', 'AI and machine learning', 'Model training, evaluation, and foundational ML methods.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Machine Learning');

INSERT INTO skills (name, category, description)
SELECT 'Data Visualization', 'Data', 'Communicating data patterns with visual summaries.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Data Visualization');

INSERT INTO skills (name, category, description)
SELECT 'Excel', 'Data', 'Spreadsheet analysis, formulas, and structured reporting.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Excel');

INSERT INTO skills (name, category, description)
SELECT 'Networking', 'Cloud computing', 'Networking fundamentals, protocols, and connectivity.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Networking');

INSERT INTO skills (name, category, description)
SELECT 'Communication', 'Communication', 'Clear written and verbal technical communication.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Communication');

INSERT INTO skills (name, category, description)
SELECT 'Aptitude', 'Aptitude', 'Quantitative and analytical reasoning fundamentals.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Aptitude');

INSERT INTO skills (name, category, description)
SELECT 'Problem Solving', 'Soft skills', 'Structured problem definition and solution development.'
WHERE NOT EXISTS (SELECT 1 FROM skills WHERE name = 'Problem Solving');

INSERT INTO career_roles (name, description, demand_level, icon_class)
SELECT 'Python Developer', 'Illustrative learning profile for building Python applications; not an employer hiring specification.', 'Reference profile', 'fa-brands fa-python'
WHERE NOT EXISTS (SELECT 1 FROM career_roles WHERE name = 'Python Developer');

INSERT INTO career_roles (name, description, demand_level, icon_class)
SELECT 'Backend Developer', 'Illustrative learning profile for backend APIs and services; not an employer hiring specification.', 'Reference profile', 'fa-solid fa-server'
WHERE NOT EXISTS (SELECT 1 FROM career_roles WHERE name = 'Backend Developer');

INSERT INTO career_roles (name, description, demand_level, icon_class)
SELECT 'Software Engineer', 'Illustrative learning profile for software engineering fundamentals; not an employer hiring specification.', 'Reference profile', 'fa-solid fa-code'
WHERE NOT EXISTS (SELECT 1 FROM career_roles WHERE name = 'Software Engineer');

INSERT INTO career_roles (name, description, demand_level, icon_class)
SELECT 'AI/ML Engineer', 'Illustrative learning profile for machine learning foundations; not an employer hiring specification.', 'Reference profile', 'fa-solid fa-brain'
WHERE NOT EXISTS (SELECT 1 FROM career_roles WHERE name = 'AI/ML Engineer');

INSERT INTO career_roles (name, description, demand_level, icon_class)
SELECT 'Cloud Engineer', 'Illustrative learning profile for cloud and infrastructure fundamentals; not an employer hiring specification.', 'Reference profile', 'fa-solid fa-cloud'
WHERE NOT EXISTS (SELECT 1 FROM career_roles WHERE name = 'Cloud Engineer');

INSERT INTO role_skill_requirements (career_role_id, skill_id, required_level, is_core)
SELECT roles.id, skills.id, requirements.required_level, requirements.is_core
FROM (
    SELECT 'Java Developer' AS role_name, 'Java' AS skill_name, 3 AS required_level, TRUE AS is_core
    UNION ALL SELECT 'Java Developer', 'HTML/CSS', 2, TRUE
    UNION ALL SELECT 'Java Developer', 'Spring Boot', 2, TRUE
    UNION ALL SELECT 'Java Developer', 'SQL', 2, TRUE
    UNION ALL SELECT 'Java Developer', 'Data Structures and Algorithms', 3, TRUE
    UNION ALL SELECT 'Java Developer', 'REST APIs', 2, TRUE
    UNION ALL SELECT 'Java Developer', 'Git', 1, FALSE
    UNION ALL SELECT 'Java Developer', 'Aptitude', 2, FALSE
    UNION ALL SELECT 'Python Developer', 'Python', 3, TRUE
    UNION ALL SELECT 'Python Developer', 'SQL', 2, TRUE
    UNION ALL SELECT 'Python Developer', 'Data Structures and Algorithms', 3, TRUE
    UNION ALL SELECT 'Python Developer', 'REST APIs', 2, TRUE
    UNION ALL SELECT 'Python Developer', 'Git', 1, FALSE
    UNION ALL SELECT 'Frontend Developer', 'HTML/CSS', 3, TRUE
    UNION ALL SELECT 'Frontend Developer', 'JavaScript', 3, TRUE
    UNION ALL SELECT 'Frontend Developer', 'React', 2, TRUE
    UNION ALL SELECT 'Frontend Developer', 'Git', 1, FALSE
    UNION ALL SELECT 'Full Stack Developer', 'HTML/CSS', 2, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'JavaScript', 3, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'React', 2, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'Spring Boot', 2, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'SQL', 2, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'REST APIs', 2, TRUE
    UNION ALL SELECT 'Full Stack Developer', 'Git', 1, FALSE
    UNION ALL SELECT 'Full Stack Developer', 'Communication', 1, FALSE
    UNION ALL SELECT 'Backend Developer', 'Java', 3, TRUE
    UNION ALL SELECT 'Backend Developer', 'Spring Boot', 3, TRUE
    UNION ALL SELECT 'Backend Developer', 'SQL', 2, TRUE
    UNION ALL SELECT 'Backend Developer', 'REST APIs', 3, TRUE
    UNION ALL SELECT 'Backend Developer', 'Docker', 1, FALSE
    UNION ALL SELECT 'Software Engineer', 'Data Structures and Algorithms', 3, TRUE
    UNION ALL SELECT 'Software Engineer', 'Java', 2, TRUE
    UNION ALL SELECT 'Software Engineer', 'Python', 2, TRUE
    UNION ALL SELECT 'Software Engineer', 'SQL', 2, TRUE
    UNION ALL SELECT 'Software Engineer', 'Git', 1, FALSE
    UNION ALL SELECT 'Software Engineer', 'Communication', 2, FALSE
    UNION ALL SELECT 'Software Engineer', 'Problem Solving', 2, FALSE
    UNION ALL SELECT 'Data Analyst', 'SQL', 3, TRUE
    UNION ALL SELECT 'Data Analyst', 'Python', 2, TRUE
    UNION ALL SELECT 'Data Analyst', 'Statistics', 2, TRUE
    UNION ALL SELECT 'Data Analyst', 'Excel', 2, TRUE
    UNION ALL SELECT 'Data Analyst', 'Data Visualization', 2, FALSE
    UNION ALL SELECT 'AI/ML Engineer', 'Python', 3, TRUE
    UNION ALL SELECT 'AI/ML Engineer', 'Machine Learning', 2, TRUE
    UNION ALL SELECT 'AI/ML Engineer', 'Statistics', 3, TRUE
    UNION ALL SELECT 'AI/ML Engineer', 'Data Structures and Algorithms', 2, TRUE
    UNION ALL SELECT 'AI/ML Engineer', 'Cloud Computing', 1, FALSE
    UNION ALL SELECT 'Cloud Engineer', 'Cloud Computing', 3, TRUE
    UNION ALL SELECT 'Cloud Engineer', 'Linux', 2, TRUE
    UNION ALL SELECT 'Cloud Engineer', 'Networking', 2, TRUE
    UNION ALL SELECT 'Cloud Engineer', 'Docker', 2, TRUE
    UNION ALL SELECT 'Cloud Engineer', 'AWS', 2, FALSE
    UNION ALL SELECT 'Cloud Engineer', 'Azure', 2, FALSE
) AS requirements
JOIN career_roles roles ON roles.name = requirements.role_name
JOIN skills ON skills.name = requirements.skill_name
WHERE NOT EXISTS (
    SELECT 1 FROM role_skill_requirements existing
    WHERE existing.career_role_id = roles.id AND existing.skill_id = skills.id
);
