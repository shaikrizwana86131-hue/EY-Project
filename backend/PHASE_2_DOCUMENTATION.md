# SkillSync Phase 2 Authentication

## Architecture

The authentication module follows a layered structure:

- `controller`: HTTP endpoints and CSRF handling
- `service`: registration, OTP, login, logout and password workflows
- `repository`: Spring Data JPA persistence
- `entity`: database-backed auth data
- `dto/auth`: validated API request and response shapes
- `security`: user details, password encoding and Spring Security configuration
- `exception`: consistent API error responses
- `util`: secure OTP generation and SHA-256 hashing

## Database

Flyway migration `V6__create_auth_tables.sql` creates:

- `users`: local accounts, BCrypt password hashes and account status
- `email_verifications`: hashed email OTP values, expiry, resend time and attempt limits
- `password_reset_tokens`: hashed reset OTP values, verification, expiry and usage status

The tables use a `users.id` foreign key, unique email constraint, timestamps, status constraints and indexes. OTP values are never stored as plaintext.

No authentication fields are added to the existing `Student` entity. Phase 2 does not replace existing Phase 1 entities or tables.

## Registration and verification

1. `POST /api/auth/register` validates the account and password.
2. A BCrypt password hash is saved.
3. The account remains `PENDING` and `emailVerified=false`.
4. A random six-digit OTP is hashed with SHA-256 and saved.
5. The plaintext OTP is sent by mail and is never returned or logged.
6. `POST /api/auth/verify-email` validates expiry and attempts, then activates the account.
7. `POST /api/auth/resend-otp` replaces the hash after the resend cooldown.

## Login and logout

`POST /api/auth/login` authenticates with Spring Security and BCrypt, saves a server-side HTTP session and sets the session cookie.

Unverified or inactive accounts are rejected. Protected endpoints require authentication. Logout invalidates the session and clears `JSESSIONID` and the CSRF cookie.

## Password recovery and change

`POST /api/auth/forgot-password` always returns a generic response. A reset OTP is created only for an active, verified account.

`POST /api/auth/verify-reset-otp` marks the latest reset OTP as verified. `POST /api/auth/reset-password` validates the OTP again, changes the BCrypt hash and invalidates the OTP.

`POST /api/auth/change-password` requires authentication and the current password.

## Public and protected endpoints

Public:

- `POST /api/auth/register`
- `POST /api/auth/verify-email`
- `POST /api/auth/resend-otp`
- `POST /api/auth/login`
- `POST /api/auth/forgot-password`
- `POST /api/auth/verify-reset-otp`
- `POST /api/auth/reset-password`
- `GET /api/auth/csrf`

Authenticated:

- `POST /api/auth/logout`
- `POST /api/auth/change-password`
- `GET /api/auth/me`

## Student platform APIs

The authenticated student APIs provide:

- `GET`/`PUT /api/profile` for profile details, ordered career preferences, and profile completion.
- `GET /api/skills?search=&category=` and `GET`/`PUT`/`DELETE /api/profile/skills/{skillId}` for skill catalog and personal proficiency.
- `GET /api/profile/skills/{skillId}/history` for self-reported and assessment-derived proficiency history.
- `GET /api/career-roles`, `GET /api/career-roles/{roleId}`, and `GET /api/career-roles/compare` for role exploration.
- `GET /api/skill-gap/{roleId}` and `/history` for weighted gap analysis and historical comparison.
- `GET /api/resources`, `GET`/`POST /api/roadmaps`, and milestone `PATCH` operations for learning plans.
- `GET /api/assessments`, `GET /api/assessments/{id}`, `POST /api/assessments/{id}/submissions`, and `GET /api/assessments/results`.
- `GET /api/progress` and `GET /api/readiness` for preparation tracking and a non-predictive progress indicator.
- `/api/practice/coding/*` and `/api/practice/interviews/*` for prompt catalogs and student practice records. Coding submissions are not executed.
- `POST /api/resume/analyze` for transient role-skill keyword matching; submitted resume text is not persisted.

Seeded career-role skill levels are illustrative learning baselines and do not represent any particular employer's hiring criteria. Catalog administration requires an account with the ADMIN role. Public registration cannot create administrators; provision ADMIN accounts through a trusted database administration process.

## CSRF and CORS

Spring Security CSRF protection is enabled. The CSRF token is available through the `XSRF-TOKEN` cookie and must be sent as `X-CSRF-TOKEN` by browser clients.

Allowed frontend origins are configured with `FRONTEND_ORIGINS`. Credentials and cookies are allowed.

Session cookie settings:

- `HttpOnly=true`
- `Secure` from `COOKIE_SECURE`
- `SameSite` from `COOKIE_SAMESITE`
- Session timeout: 30 minutes

Use `COOKIE_SECURE=true` behind HTTPS in production.

## Email environment variables

```text
MAIL_USERNAME=mailer@example.com
MAIL_PASSWORD=app-password
MAIL_FROM=no-reply@skillsync.example
```

Do not commit real credentials.

For Gmail, create an App Password and use that value for `MAIL_PASSWORD`.

## Database and server variables

```text
DB_URL=jdbc:mysql://localhost:3306/skillsync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=root
DB_PASSWORD=local-mysql-password
SERVER_PORT=8080
FRONTEND_ORIGINS=http://localhost:5500,http://127.0.0.1:5500
COOKIE_SECURE=false
COOKIE_SAMESITE=Lax
OTP_EXPIRY_MINUTES=5
OTP_RESEND_COOLDOWN_SECONDS=60
OTP_MAX_ATTEMPTS=5
```

## Run

Set environment variables in PowerShell, then run:
Replace the example `JAVA_HOME` path with your JDK 25 installation directory.

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/skillsync_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-local-mysql-password"
$env:MAIL_USERNAME="mailer@example.com"
$env:MAIL_PASSWORD="app-password"
$env:MAIL_FROM="no-reply@skillsync.example"

$env:JAVA_HOME="C:\Path\To\jdk-25"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"

C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml spring-boot:run
```

## Build and test

```powershell
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml clean compile
C:\Tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml test
```

The test suite uses H2 and mocks the mail sender.

## Postman

1. GET `/api/auth/csrf` with `Cookie`/credential support.
2. Read `XSRF-TOKEN` from the response cookie.
3. Send `X-CSRF-TOKEN` on POST requests.
4. Register:

```json
{
  "fullName": "Student Name",
  "email": "student@campus.edu",
  "password": "Strong1!pass",
  "confirmPassword": "Strong1!pass",
  "phoneNumber": "+919876543210",
  "collegeName": "Campus University",
  "department": "Computer Science",
  "graduationYear": "2027"
}
```

5. Verify the email with the OTP:

```json
{
  "email": "student@campus.edu",
  "otp": "123456"
}
```

6. Login, then call `/api/auth/me`.
7. Call `/api/auth/logout` to invalidate the server session.
