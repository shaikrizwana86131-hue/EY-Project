# SkillSync Backend

SkillSync provides a Java 25 / Spring Boot REST backend for student profiles, skill management,
career-role comparison, skill-gap analysis, personalized roadmaps, resources, assessments, coding
and interview practice, transient resume keyword analysis, and session-based authentication.

## Requirements

- Java 25
- Maven 3.9+ or the included Maven Wrapper (recommended)
- MySQL 8.0

The database configuration is in `src/main/resources/application.yml`.

## Configure MySQL

Create a local database:

```sql
CREATE DATABASE IF NOT EXISTS skillsync_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

In PowerShell, set credentials only for the current terminal session. Replace the example `JAVA_HOME` path with your JDK 25 installation directory:

```powershell
$env:JAVA_HOME = "C:\Path\To\jdk-25"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/skillsync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "your-local-mysql-username"
$env:DB_PASSWORD = "your-local-mysql-password"
```

These `DB_*` names match `.env.example` and `src/main/resources/application.yml`. Do not commit real credentials.
Spring Boot does not load a `.env` file automatically; export these variables in the same terminal that starts the application.

## Configure Gmail

The backend uses Gmail SMTP at `smtp.gmail.com:587`. Set these variables in the same terminal that starts the application:

```powershell
$env:MAIL_USERNAME = "your-gmail-address"
$env:MAIL_PASSWORD = "your-google-app-password"
$env:MAIL_FROM = "your-gmail-address-or-verified-alias"
```

Use a Google App Password, not your regular account password. If SMTP delivery fails, registration returns a service-unavailable error rather than reporting success.

## Run

From the project root, after selecting JDK 25 and setting the database variables above:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

The application starts at `http://localhost:8080`.
REST APIs are served under `/api/`; the root path `/` is not an API endpoint and may return 404.
OpenAPI documentation is available at `/v3/api-docs` and Swagger UI at `/swagger-ui/index.html`
after authenticating.

Flyway automatically creates the schema history and applies migrations from `src/main/resources/db/migration`.

## Main API routes

All routes require an authenticated session unless listed as public authentication routes. Mutating
requests require the CSRF token returned by `/api/auth/csrf`.

| Route | Purpose |
| ----- | ------- |
| `GET /api/profile`, `PUT /api/profile` | View and update student profile, career preferences, and completion percentage |
| `GET /api/skills?search=&category=` | Search the active skill catalog |
| `GET /api/profile/skills` | View the authenticated student's skills |
| `PUT /api/profile/skills/{skillId}` | Set self-reported proficiency |
| `GET /api/profile/skills/{skillId}/history` | View proficiency changes |
| `GET /api/career-roles`, `GET /api/career-roles/{roleId}` | Search and view generic career-role profiles |
| `GET /api/career-roles/compare?firstRoleId=&secondRoleId=` | Compare shared and role-specific skills |
| `GET /api/skill-gap/{roleId}` | Analyze missing, weak, and meeting-level skills with weighted coverage |
| `GET /api/skill-gap/{roleId}/history` | Review previous gap-analysis scores |
| `GET /api/resources?skillId=` | Find active learning resources, optionally filtered by skill |
| `GET /api/roadmaps`, `POST /api/roadmaps` | View or generate a prioritized learning roadmap |
| `PATCH /api/roadmaps/{roadmapId}/milestones/{milestoneId}` | Mark a roadmap milestone complete or pending |
| `GET /api/assessments`, `GET /api/assessments/{assessmentId}` | List assessments and retrieve questions without answer keys |
| `POST /api/assessments/{assessmentId}/submissions` | Submit answers, receive a score, and update assessed proficiency |
| `GET /api/assessments/results` | View the authenticated student's assessment history |
| `GET /api/progress`, `GET /api/readiness` | Review preparation activity and a weighted readiness indicator |
| `GET /api/practice/coding/questions`, `POST /api/practice/coding/questions/{questionId}/attempts` | Browse coding prompts and save a code attempt; code is not executed |
| `GET /api/practice/coding/attempts` | View recent coding submissions without returning saved source code |
| `GET /api/practice/interviews/questions`, `POST /api/practice/interviews/questions/{questionId}/sessions` | Browse interview prompts and record practice answers |
| `GET /api/practice/interviews/sessions` | View recent interview practice sessions |
| `POST /api/resume/analyze` | Match role skills against resume text in memory; resume text is not stored |

Skill proficiency ranks are Beginner (1), Intermediate (2), Advanced (3), and Expert (4).
Assessment scores map to levels at 0–39%, 40–59%, 60–79%, and 80–100%, respectively.
Seeded career-role skill profiles are generic learning baselines, not real company hiring requirements.
Catalog administration routes require an account with the ADMIN role; public registration always
creates STUDENT accounts.

The readiness endpoint is a progress heuristic, not a hiring prediction. Resume analysis performs
case-insensitive skill-keyword matching only and does not verify claims or assess proficiency.
Coding submissions are stored as practice artifacts and are never run by the backend.

## Known limitations

- Real OTP email delivery requires valid Gmail values for the variables above. `.env.example` contains placeholders only, so SMTP delivery was not verified.
- The frontend still uses illustrative local data for some role, assessment, skill-gap, and learning interactions; not all screens are connected to the backend APIs.
- Tests use an isolated H2 test profile. The configured MySQL database was independently checked for connectivity, schema validation, and Flyway migration status.

## Build

```powershell
cd backend
.\mvnw.cmd clean package -DskipTests
```

The packaged JAR is written to `backend\target\skillsync-backend-0.0.1-SNAPSHOT.jar`.

## Troubleshooting

- If `mvn` is not recognized, run `.\mvnw.cmd` from the `backend` directory instead of invoking global Maven.
- If port 8080 is already in use, check whether the backend is already running before starting another instance. Stop only the confirmed SkillSync process if a restart is intended.
- If registration returns a service-unavailable error, verify the Gmail environment variables and sender address; email delivery is not reported as successful when SMTP fails.

## Maven Wrapper

A Maven Wrapper is included in `backend`. On Windows use:

```powershell
cd backend
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```
