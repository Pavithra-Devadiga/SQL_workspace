# Debrixa SQL Platform — Spring Boot Backend

Java 21 + Spring Boot 3.4 + Spring Data JPA + Spring Security + PostgreSQL + Flyway + in-memory SQLite grading (`sqlite-jdbc`).

## Key Architecture Decisions
- **Strict public/private schema separation:**
  - Public tables: `datasets` (`main_sql` only), `questions` (never contains solutions or hidden SQL).
  - Private grading tables: `dataset_grading` (`hidden_sql`), `question_grading` (`custom_hidden_sql`, `solution_sql`, `hints_json`, `explanation`).
- **No solution or Case 2 leak on public APIs:** `GET /api/questions`, `GET /api/questions/{code}`, `GET /api/datasets`, and `GET /api/questions/{code}/cases` never return `solutionSql` or hidden Case 2 data.
- **Pluggable grading engine (`SqlGradingService`):** Currently implemented by `InMemorySqliteGradingService` (matches `sql.js` dialect with single-statement read-only guard, timeout, and row cap). Can be swapped for an external container/runner later without changing controllers.
- **Guest-friendly:** Guests can browse all public content, run queries locally in `sql.js`, grade via `POST /api/grading/evaluate`, and save progress in `localStorage`. On login/register, `POST /api/progress/migrate` safely and idempotently merges guest data into PostgreSQL.
- **Hidden Admin Authorization:** Single unified login flow (`POST /api/auth/login`). Public registration (`POST /api/auth/register`) always assigns `USER`. Admin role is seeded only from `ADMIN_EMAIL` / `ADMIN_PASSWORD` environment variables with BCrypt (cost 12). JWT cookie contains no role claim; `JwtAuthFilter` reloads the authoritative role from PostgreSQL on every request. All management endpoints live under `/api/manage/**` and require `ROLE_ADMIN`.

## Database Migrations (Flyway)
- `V1__schema.sql` — All tables, constraints, and indexes.
- `V2__seed_content.sql` — 9 topics, 2 datasets (`emp`, `orders` + hidden Case 2 SQL), 5 SQL guides, 3 test presets, and questions `Q-01`..`Q-40`.
- `V3__seed_questions_41_to_120.sql` — Questions `Q-41`..`Q-120`.
- `V4__auth_enhancements.sql` — Nullable email/password for OAuth/Phone users, `password_reset_tokens`, and `phone_otp_codes`.

## Environment Variables
See `.env.example` for the full list:
- `DB_URL` (default `jdbc:postgresql://localhost:5432/debrixa_sql`)
- `DB_USERNAME` (default `postgres`)
- `DB_PASSWORD` (required)
- `JWT_SECRET` (required, minimum 32 bytes)
- `COOKIE_SECURE` (`false` for local HTTP, `true` for HTTPS production)
- `COOKIE_SAME_SITE` (`Lax` default)
- `CORS_ALLOWED_ORIGINS` (comma-separated allowed origins; includes `localhost` and `127.0.0.1` ports `5500`, `3000`, `5173`)
- `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` (optional initial admin seeding)
- Optional **Google Sign-In**: `GOOGLE_CLIENT_ID` (Google Cloud OAuth 2.0 Web Client ID)
- Optional **Forgot Password Email**: `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`, `FRONTEND_URL`, `RESET_TOKEN_MINUTES`
- Optional **Phone OTP (Twilio SMS)**: `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, `TWILIO_FROM_NUMBER`, `OTP_EXPIRY_MINUTES`

## Setup & Verification Commands
1. Create the PostgreSQL database:
   ```sql
   CREATE DATABASE debrixa_sql;
   ```
2. Export env vars (PowerShell example):
   ```powershell
   $env:DB_PASSWORD="your_postgres_password"
   $env:JWT_SECRET="replace-with-a-long-random-secret-key-at-least-32-chars"
   $env:ADMIN_EMAIL="admin@example.com"
   $env:ADMIN_PASSWORD="YourStrongAdminPassword!"
   ```
3. Run unit tests:
   ```powershell
   cd C:\Users\pavit\Downloads\SQL_workspace\backend
   mvn test
   ```
4. Start the backend (Flyway runs automatically on startup and seeds all 120 questions):
   ```powershell
   mvn spring-boot:run
   ```

## REST API Reference

### Auth (`/api/auth`)
| Method | Path | Access | Notes |
|---|---|---|---|
| `GET` | `/api/auth/config` | Public | Returns which providers are enabled (`googleEnabled`, `googleClientId`, `passwordResetEmailEnabled`, `phoneOtpEnabled`). |
| `POST` | `/api/auth/register` | Public | `{ name, email, password }`. Always assigns `USER`. Sets HttpOnly JWT cookie. |
| `POST` | `/api/auth/login` | Public | `{ email, password }`. Unified login. Sets HttpOnly JWT cookie. |
| `POST` | `/api/auth/google` | Public | `{ idToken }`. Verifies Google ID token against `GOOGLE_CLIENT_ID`; returns `503` if unconfigured. |
| `POST` | `/api/auth/forgot-password` | Public | `{ email }`. Emails single-use reset link (SHA-256 hashed in DB); returns `503` if SMTP unconfigured. |
| `POST` | `/api/auth/reset-password` | Public | `{ token, newPassword }`. Validates unexpired unused token and updates BCrypt password. |
| `POST` | `/api/auth/phone/send-otp` | Public | `{ phone }` (E.164). Sends 6-digit OTP via Twilio (60s cooldown, SHA-256 hashed); returns `503` if unconfigured. |
| `POST` | `/api/auth/phone/verify-otp` | Public | `{ phone, code, name? }`. Max 5 attempts, creates/signs in `USER`, sets HttpOnly JWT cookie. |
| `POST` | `/api/auth/logout` | Public | Clears session cookie. |
| `GET` | `/api/auth/me` | Public | Returns `{ id, name, email, phone, authProvider, themePreference, canManage }` or `401`. |

### Public Content (`/api`)
| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/topics` | Ordered list of topics |
| `GET` | `/api/datasets` | Public `mainSql` only |
| `GET` | `/api/datasets/{code}` | Public `mainSql` only |
| `GET` | `/api/questions?topic=&difficulty=&search=` | Published questions, no solutions/hidden SQL |
| `GET` | `/api/questions/{code}` | Single published question |
| `GET` | `/api/questions/{code}/cases` | Case 1 `mainSetupSql` + precomputed `mainExpected` + `hasHiddenCase` boolean |
| `GET` | `/api/questions/{code}/hint?index=1&guestAttempts=0` | Unlocks after 2 submit attempts |
| `GET` | `/api/questions/{code}/solution` | Explicit Solution reveal |
| `GET` | `/api/guides` | Published SQL guides |
| `GET` | `/api/guides/{slug}` | Single SQL guide |
| `GET` | `/api/test-presets` | Active test presets |

### Grading (`/api/grading`)
| Method | Path | Notes |
|---|---|---|
| `POST` | `/api/grading/evaluate` | `{ questionCode, userSql, recordAttempt }`. Runs Case 1 + hidden Case 2 in memory. Updates DB progress when signed in and `recordAttempt=true`. Never returns hidden Case 2 rows. |
| `POST` | `/api/grading/evaluate-test` | `{ title, questionCodes, answers, durationSec, timeSec, autoSubmitted, attemptRef }`. Grades full test server-side; saves attempt & clears active test when signed in. |

### User Progress & Attempts (Authenticated)
| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/progress` | `{ solved, bookmarks, revisions, drafts, notes, attemptsByQ }` |
| `PUT` | `/api/progress/{code}/bookmark` | `{ value }` |
| `PUT` | `/api/progress/{code}/revision` | `{ value }` |
| `PUT` | `/api/progress/{code}/draft` | `{ text }` |
| `PUT` | `/api/progress/{code}/note` | `{ text }` |
| `POST` | `/api/progress/migrate` | Safely merges guest `localStorage` data into PostgreSQL (idempotent) |
| `PUT` | `/api/preferences/theme` | `{ theme: "light" | "dark" }` |
| `GET`/`PUT`/`DELETE` | `/api/active-test` | Pause/resume/discard active timed test |
| `GET` | `/api/attempts` | Completed test summaries |
| `GET` | `/api/attempts/{attemptRef}` | Full attempt review with solutions & explanations |

### Admin Management (`/api/manage/**` — requires `ROLE_ADMIN`)
Full CRUD (`GET`, `POST`, `PUT /{id}`, `DELETE /{id}`) for:
- `/api/manage/topics`
- `/api/manage/datasets` (includes `hiddenSql`)
- `/api/manage/questions` (includes `solutionSql`, `customHiddenSql`, `hints`, `explanation`, `published`; validates `solutionSql` against both Case 1 and Case 2 before saving)
- `/api/manage/guides` (HTML sanitized server-side via OWASP HTML Sanitizer)
- `/api/manage/test-presets`
