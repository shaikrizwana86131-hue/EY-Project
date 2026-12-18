// Demo content is kept separate from page markup for easy replacement by API responses.
window.SkillSyncData = {
  student: {
    name: 'Aarav Sharma',
    email: 'aarav.sharma@campus.edu',
    college: 'Northstar Institute of Technology',
    department: 'Computer Science & Engineering',
    year: '3rd Year',
    interests: ['Full Stack Development', 'Cloud Computing'],
    skills: { Java: 72, Python: 58, SQL: 66, 'Web Development': 81, Aptitude: 64 }
  },
  roles: [
    { name: 'Java Developer', icon: 'fa-brands fa-java', description: 'Build reliable enterprise applications and backend services using the Java ecosystem.', skills: ['Java', 'Spring Boot', 'SQL', 'REST APIs'], demand: 'High demand' },
    { name: 'Python Developer', icon: 'fa-brands fa-python', description: 'Create scalable services, automation tools and data-driven applications with Python.', skills: ['Python', 'Django', 'SQL', 'Git'], demand: 'High demand' },
    { name: 'Frontend Developer', icon: 'fa-solid fa-display', description: 'Turn thoughtful designs into accessible, responsive and engaging web experiences.', skills: ['HTML/CSS', 'JavaScript', 'React', 'Accessibility'], demand: 'Growing fast' },
    { name: 'Backend Developer', icon: 'fa-solid fa-server', description: 'Design APIs, data models and dependable server-side systems for modern products.', skills: ['Java', 'Node.js', 'Databases', 'APIs'], demand: 'High demand' },
    { name: 'Full Stack Developer', icon: 'fa-solid fa-layer-group', description: 'Work across the product stack, from polished interfaces to robust backend services.', skills: ['JavaScript', 'React', 'Node.js', 'SQL'], demand: 'Popular role' },
    { name: 'Data Analyst', icon: 'fa-solid fa-chart-column', description: 'Translate raw data into clear insights that help teams make better decisions.', skills: ['Python', 'SQL', 'Excel', 'Statistics'], demand: 'Growing fast' },
    { name: 'Machine Learning Engineer', icon: 'fa-solid fa-brain', description: 'Develop and deploy machine learning systems that solve practical problems.', skills: ['Python', 'ML', 'Statistics', 'TensorFlow'], demand: 'Emerging role' }
  ],
  assessments: [
    { title: 'Programming Fundamentals', category: 'Programming', level: 'Intermediate', duration: '25 min', progress: 100, status: 'Completed', icon: 'fa-solid fa-code' },
    { title: 'SQL & Database Concepts', category: 'Database', level: 'Beginner', duration: '20 min', progress: 0, status: 'Not started', icon: 'fa-solid fa-database' },
    { title: 'Web Development Essentials', category: 'Web Development', level: 'Intermediate', duration: '30 min', progress: 45, status: 'In progress', icon: 'fa-solid fa-globe' },
    { title: 'Logical Reasoning', category: 'Aptitude', level: 'Intermediate', duration: '20 min', progress: 0, status: 'Not started', icon: 'fa-solid fa-puzzle-piece' },
    { title: 'Object-Oriented Programming', category: 'Programming', level: 'Advanced', duration: '35 min', progress: 0, status: 'Not started', icon: 'fa-solid fa-cubes' },
    { title: 'Data Structures & Algorithms', category: 'Programming', level: 'Advanced', duration: '40 min', progress: 0, status: 'Not started', icon: 'fa-solid fa-diagram-project' }
  ],
  roleSkills: {
    'Java Developer': { Java: 72, 'Spring Boot': 40, SQL: 66, 'REST APIs': 55, Git: 78 },
    'Python Developer': { Python: 58, Django: 35, SQL: 66, Git: 78, 'Problem solving': 64 },
    'Frontend Developer': { 'HTML/CSS': 81, JavaScript: 68, React: 42, Accessibility: 52, Git: 78 },
    'Backend Developer': { Java: 72, 'REST APIs': 55, SQL: 66, Security: 38, Git: 78 },
    'Full Stack Developer': { 'HTML/CSS': 81, JavaScript: 68, React: 42, 'Node.js': 45, SQL: 66 },
    'Data Analyst': { Python: 58, SQL: 66, Statistics: 48, Excel: 72, Visualization: 42 },
    'Machine Learning Engineer': { Python: 58, Statistics: 48, 'Machine learning': 32, 'Data preparation': 46, Git: 78 }
  }
};
