# Grace & Kin — PostgreSQL-backed Christian dating app

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · PostgreSQL 16 · Flyway · Thymeleaf.

This version replaces the previous fictional in-memory discovery store and single demo account with database-backed accounts, member profiles, swipes and mutual matches. It is a standalone source project, not a change to the previously hosted browser prototype.

## Quick start

Install JDK 21, Maven 3.9+, and Docker with Compose. In the project directory, configure a strong database password. Do not commit or share it.

**macOS/Linux (Bash)**

```bash
read -rsp "Database password: " DB_PASSWORD
echo
export DB_PASSWORD
docker compose up -d --wait
mvn spring-boot:run
```

**Windows (PowerShell 7)**

```powershell
$env:DB_PASSWORD = Read-Host "Database password" -MaskInput
docker compose up -d --wait
mvn spring-boot:run
```

Open http://localhost:8080/register to create an account. Sign in at http://localhost:8080/login. Select Discover singles, or go to http://localhost:8080/discover. Create a second adult test account in another browser session (use fictitious test data and different email addresses). Enable discovery on both profiles, then like one another to see a real reciprocal match. No demo members are seeded; new profiles start hidden unless the member explicitly opts in.

Alternatively, use an existing PostgreSQL database and set DB_URL (JDBC URL), DB_USERNAME and DB_PASSWORD. Flyway runs the versioned migration on startup; Hibernate validates rather than modifies the schema. The local Compose port is bound to loopback. The named Docker volume preserves data across restarts and normal compose down/up. Do not run compose down -v unless you intend to delete the database. Changing DB_PASSWORD after the volume is initialized does not automatically change the existing PostgreSQL role password.

## Data model

| Table | Purpose |
| --- | --- |
| members | Account email, BCrypt hash, private birth date, public profile details, discovery opt-in |
| swipes | Directed LIKE or PASS, one row per actor/target with a unique constraint |
| matches | Canonical unordered pair of member IDs, unique constraint, timestamp |

Flyway creates foreign keys, self-swipe and canonical-pair check constraints, unique email and match/decision constraints, and indexes. Member IDs are taken from the authenticated principal, never from a client-supplied actor ID. The target ID and direction are validated server-side.

The transactional match service uses pessimistic locks on both member rows in ascending ID order and PostgreSQL READ COMMITTED isolation. Inserting a second reciprocal LIKE creates exactly one canonical match in the same transaction. Repeat requests are idempotent; a conflicting repeated decision is not allowed to overwrite the first. A pass can be reset without deleting likes or matches. Hidden members do not appear in new discovery; hiding a profile pauses swiping, while prior connection summaries remain visible to their participants.

## Routes

| Method | Route | Purpose |
| --- | --- | --- |
| GET/POST | /register | Register an adult account and profile; hash password |
| GET/POST | /login | Email/password authentication |
| GET | /dashboard | Member home |
| GET/POST | /profile | View/edit own profile and discovery visibility |
| GET | /discover | Next visible, unreviewed profile plus own likes and matches |
| POST | /discover/swipe | Store a LIKE or PASS; check reciprocal like |
| POST | /discover/reset-passes | Restore only previously passed profiles |
| POST | /logout | Invalidate session |

The swipe controls support touch and mouse, accessible Like/Pass buttons and keyboard arrows. The forms are CSRF-protected. Profiles without uploaded photos use initials, not fictional photos. The login page retains illustrative artwork.

## Build and test

```bash
mvn test
mvn clean package
java -jar target/grace-kin-0.2.0-SNAPSHOT.jar
```

The integration tests use Testcontainers with a temporary PostgreSQL 16 database; Docker must be running. They exercise schema migration, registration, password hashing, authentication, profile updates, reciprocal likes, simultaneous reciprocal likes, duplicate decisions, reset passes, hidden/self-swipe rejection, CSRF and protected routes. Tests are skipped when Docker is unavailable.

## Security and production work

Passwords are BCrypt-hashed, sessions rotate at sign-in, forms use CSRF protection, and the app sets a restrictive CSP. The account email and full birth date are not included in discovery models. Profile visibility is opt-in; age is calculated from the submitted date of birth. Date of birth and adult confirmation are self-reported, not identity verification. Do not load personal or sensitive information until you have secured the environment. This starter does not implement email verification, password reset, account deletion, blocking/reporting, photo upload, moderation, rate limits, privacy/consent lifecycle or real messaging. For a public service, add these features, strong authentication controls, HTTPS (SESSION_COOKIE_SECURE=true), secure database connections/backups and production secret management. Review dependency updates and security, privacy and data-retention requirements. No claims of production readiness are made.

## Verification

Java source syntax (JDK parser, without dependency resolution), POM, JavaScript syntax and archive were checked in the generation environment. Maven and a running PostgreSQL/Docker service were unavailable, so the complete Spring compile, Flyway migration, PostgreSQL integration tests and browser tests must be executed locally.
