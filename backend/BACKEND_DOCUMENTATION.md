# SkillSync Backend Documentation

## Architecture

SkillSync is a layered Spring Boot 3.5 application targeting Java 25.

- `controller`: REST endpoints and HTTP validation
- `service`: authentication, profile, career, assessment, roadmap, and analytics logic
- `repository`: Spring Data JPA persistence
- `entity`: Hibernate ORM entities
- `dto`: request and response contracts
- `security`: session authentication, BCrypt, CORS, CSRF, and role authorization
- `exception`: consistent JSON errors
- `resources/db/migration`: Flyway schema migrations

The frontend is a Bootstrap static application in the workspace root. It uses `js/api.js` for session-cookie Fetch calls to `http://localhost:8080/api`.

## Database

Database: `skillsync_db`

Set credentials through environment variables:

```text
DB_URL=jdbc:mysql://localhost:3306/skillsync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=<password>
```

Flyway migrations create and seed the schema. The main tables include:

- `users`, `students`, `email_verifications`, `password_reset_tokens`
- `skills`, `student_skills`, `student_skill_history`
- `career_roles`, `role_skill_requirements`, `student_career_preferences`
- `skill_gap_snapshots`, `skill_gap_snapshot_items`
- `assessments`, `assessment_questions`, `assessment_results`
- `learning_resources`, `learning_roadmaps`, `roadmap_milestones`
- `coding_questions`, `coding_practice_attempts`
- `interview_questions`, `interview_practice_sessions`
- `notifications`

For an existing database, Flyway V14-V16 align entity and database numeric types. Migration V6 checksum mismatches in an existing schema history must be repaired with Flyway repair or by restoring the applied checksum; never edit an applied migration.

Hibernate uses `ddl-auto: validate`; schema changes must be added through Flyway.

## Authentication

- BCrypt password hashes
- SHA-256 hashed OTP values
- HTTP session authentication
- HttpOnly `JSESSIONID`
- CSRF protection through `XSRF-TOKEN` and `X-CSRF-TOKEN`
- `STUDENT` and `ADMIN` roles

Public auth routes: register, verify-email, resend-otp, login, forgot-password, reset-password, and CSRF.
Protected routes require an authenticated session.

## API Groups

- `/api/auth/**`
- `/api/students/**`, `/api/profiles/**`, `/api/profile/**`
- `/api/skills/**`, `/api/admin/skills/**`
- `/api/career-roles/**`
- `/api/skill-gap/**`
- `/api/roadmaps/**`, `/api/resources/**`
- `/api/assessments/**`
- `/api/resume/**`
- `/api/practice/coding/**`, `/api/practice/interviews/**`
- `/api/progress`, `/api/readiness`
- `/api/dashboard`, `/api/dashboard/admin`, `/api/admin/students`
- `/api/notifications/**`

Swagger is available at `/swagger-ui/index.html` after starting the application.

## Resume Analysis

The resume module accepts either:

- JSON text at `POST /api/resume/analyze`
- Multipart PDF at `POST /api/resume/upload`

PDF text extraction uses Apache PDFBox. PDFs are analyzed in memory, limited to 10 MB and 100,000 characters, and are not persistently stored.

## Readiness Indicator

Placement readiness is an application-defined progress indicator based on the student's available profile, skill-gap, assessment, roadmap, coding, and interview data. It is not a placement prediction or hiring guarantee.

## Run

Set Java 25 and MySQL variables, then run:

```powershell
$env:JAVA_HOME="C:\Users\Rizwana\AppData\Local\jdks\jdk-25-runtime\jdk-25.0.2"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
$env:DB_URL="jdbc:mysql://localhost:3306/skillsync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="<password>"

cd C:\Users\Rizwana\Downloads\EY-Project\backend
.\mvnw.cmd spring-boot:run
```

The Maven Wrapper downloads Maven 3.9.15 when needed.

## Build and Test

```powershell
.\mvnw.cmd clean compile
.\mvnw.cmd clean test-compile
.\mvnw.cmd test
```

Tests use H2 with an isolated test profile. Existing unit and integration tests cover authentication, profile, skill, skill-gap, assessment, coding, resume, and readiness services.

## Frontend Integration

Static files should be served through an HTTP server rather than opened directly with `file://`.

The frontend sends credentials with Fetch and reads the CSRF cookie for state-changing requests. Login, registration, OTP verification, password recovery, dashboard loading, logout, and resume upload use the backend APIs.

## Troubleshooting

- **mvn not recognized**: use `.\mvnw.cmd`; Maven does not need to be globally installed.
- **MySQL connection refused**: verify MySQL 8, database `skillsync_db`, credentials, port, and `DB_URL`.
- **CSRF rejected**: call `/api/auth/csrf` and send `X-CSRF-TOKEN` from the `XSRF-TOKEN` cookie.
- **CORS rejected**: configure `FRONTEND_ORIGINS` for the frontend origin.
- **Flyway checksum or migration error**: never edit an applied migration; add a new ordered migration instead.
- **Java warning from Lombok or Mockito**: deprecation warnings may appear on Java 25 but do not fail the build.
