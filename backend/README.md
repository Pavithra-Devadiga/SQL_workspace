# Debrixa SQL Platform — Spring Boot Backend

Java 21 + Spring Boot 3.4 + Spring Data JPA + Spring Security + PostgreSQL + Flyway + in-memory SQLite grading (`sqlite-jdbc`).

## Key Architecture Decisions
- **Strict public/private schema separation:**
  - Public tables: `datasets` (`main_sql` only), `questions` (never contains solutions or hidden SQL).
  - Private grading tables: `dataset_grading` (`hidden_sql`), `question_grading` (`custom_hidden_sql`, `solution_sql`, `hints_json`, `explanation`).
- **No solution or Case 2 leak:** `GET /api/questions`, `GET /api/questions/{code}`, `GET /api/datasets`, and `GET /api/questions/{code}/cases` never return `solutionSql` or hidden Case 2 data.
- **Pluggable grading engine (`SqlGradingService`):** Implemented by `InMemorySqliteGradingService` (matches `sql.js` dialect with single-statement read-only guard, timeout, and row cap).
- **Authenticated workspace:** Only `GET /api/public/stats` and non-profile `/api/auth/**` endpoints are public. Practice questions, datasets, guides, assessments, grading, progress, and attempt history require sign-in.
- **Verified password security:** Users signed up via Google cannot call `PUT /api/auth/password` without verifying their email with a 6-digit OTP first. Password-based accounts must provide their current BCrypt password.
- **Hidden Admin Authorization:** Single unified login flow (`POST /api/auth/login`). Public registration (`POST /api/auth/register`) always assigns `USER`. Admin role is seeded only from `ADMIN_EMAIL` / `ADMIN_PASSWORD` environment variables with BCrypt (cost 12). JWT cookie contains no role claim; `JwtAuthFilter` reloads the authoritative role from PostgreSQL on every request. All management endpoints live under `/api/manage/**` and require `ROLE_ADMIN`.

## Database Migrations (Flyway)
- `V1__schema.sql` — All tables, constraints, and indexes.
- `V2__seed_content.sql` — 9 topics, 2 datasets (`emp`, `orders` + hidden Case 2 SQL), 5 SQL guides, 3 test presets, and questions `Q-01`..`Q-40`.
- `V3__seed_questions_41_to_120.sql` — Questions `Q-41`..`Q-120`.
- `V4__auth_enhancements.sql` — Nullable email/password for OAuth users, `password_reset_tokens`, and legacy `phone_otp_codes` table.
- `V5__profile_and_reset_otp.sql` — Nullable `token_hash`, added `code_hash` and `attempts` columns to `password_reset_tokens` for 6-digit email OTP verification.

## Environment Variables
See `.env.example` for the full list:
- `DB_URL` (default `jdbc:postgresql://localhost:5432/debrixa_sql`)
- `DB_USERNAME` (default `postgres`)
- `DB_PASSWORD` (required)
- `JWT_SECRET` (required, minimum 32 bytes)
- `COOKIE_SECURE` (`false` for local HTTP, `true` for HTTPS production)
- `COOKIE_SAME_SITE` (`Lax` recommended locally and when proxied via `vercel.json`)
- `CORS_ALLOWED_ORIGINS` (comma-separated allowed origins; includes `localhost` and `127.0.0.1` ports `5500`, `3000`, `5173`)
- `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` (optional initial admin seeding)
- Optional **Google Sign-In**: `GOOGLE_CLIENT_ID` (Google Cloud OAuth 2.0 Web Client ID)
- Optional **Email OTP / Forgot Password (Deployed / Render Free)**: `BREVO_API_KEY` + `MAIL_FROM` (uses Brevo HTTPS API on port 443 — 300 free emails/day, no domain needed; emails display sender name `Debrixa`). Falls back to SMTP locally (`SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM`, `FRONTEND_URL`, `RESET_TOKEN_MINUTES`).

## Local Development
1. Create the PostgreSQL database:
   ```sql
   CREATE DATABASE debrixa_sql;
   ```
2. Copy `start.ps1.example` to `start.ps1` (git-ignored) and fill in your real values.
3. Run unit tests:
   ```powershell
   mvn test
   ```
4. Start the backend (Flyway runs automatically on startup and seeds all 120 questions):
   ```powershell
   .\start.ps1
   ```

## Hosting (Neon + Render + Vercel)
1. **PostgreSQL (Neon):** Create a project and set `DB_URL=jdbc:postgresql://<host>/<db>?sslmode=require`.
2. **Backend (Render):** Create a Web Service from this repo with Root Directory `backend` and Runtime `Docker` (uses `backend/Dockerfile`, which automatically binds `$PORT`). Set all env vars listed above (`COOKIE_SECURE=true`, `COOKIE_SAME_SITE=Lax`, fixed `JWT_SECRET`, `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`).
3. **Frontend (Vercel):** Replace `https://YOUR-RENDER-BACKEND.onrender.com` in the root `vercel.json` with your real Render URL, push, and import the repo in Vercel. `/api/*` is proxied same-origin to Render so cookies work on Safari/mobile browsers too.
4. **Google OAuth:** Add your live Vercel URL to **Authorized JavaScript origins** in Google Cloud Console.

## REST API Reference

### Public
| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/public/stats` | Non-sensitive aggregate counts (`questionCount`, `topicCount`, `guideCount`, `presetCount`). |

### Auth (`/api/auth`)
| Method | Path | Access | Notes |
|---|---|---|---|
| `GET` | `/api/auth/config` | Public | Returns `{ googleEnabled, googleClientId, passwordResetEmailEnabled }`. |
| `POST` | `/api/auth/register` | Public | `{ name, email, password }`. Always assigns `USER`. Sets HttpOnly JWT cookie. |
| `POST` | `/api/auth/login` | Public | `{ email, password }`. Unified login. Sets HttpOnly JWT cookie. |
| `POST` | `/api/auth/google` | Public | `{ idToken }`. Verifies Google ID token against `GOOGLE_CLIENT_ID`; returns `503` if unconfigured. |
| `POST` | `/api/auth/forgot-password` | Public | `{ email }`. Emails 6-digit OTP + reset link from `Debrixa`; returns `503` if SMTP unconfigured. |
| `POST` | `/api/auth/reset-password` | Public | `{ token, newPassword }`. Validates single-use link token and updates BCrypt password. |
| `POST` | `/api/auth/reset-password-otp` | Public | `{ email, code, newPassword }`. Verifies 6-digit OTP (max 5 attempts) and sets/updates BCrypt password. |
| `PUT` | `/api/auth/profile` | Auth | `{ name }`. Updates user display name. |
| `PUT` | `/api/auth/password` | Auth | `{ currentPassword, newPassword }`. Requires current password (or Email OTP flow if no password is set). |
| `POST` | `/api/auth/logout` | Public | Clears session cookie. |
| `GET` | `/api/auth/me` | Public | Returns `{ id, name, email, authProvider, hasPassword, themePreference, canManage }` or `401`. |

### Content & Grading (Authenticated)
| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/topics` | Ordered list of topics |
| `GET` | `/api/datasets` | Public `mainSql` only |
| `GET` | `/api/datasets/{code}` | Public `mainSql` only |
| `GET` | `/api/questions?topic=&difficulty=&search=` | Published questions, no solutions/hidden SQL |
| `GET` | `/api/questions/{code}` | Single published question |
| `GET` | `/api/questions/{code}/cases` | Case 1 `mainSetupSql` + precomputed `mainExpected` + `hasHiddenCase` boolean |
| `GET` | `/api/questions/{code}/hint?index=1` | Unlocks after 2 submit attempts |
| `GET` | `/api/questions/{code}/solution` | Explicit Solution reveal |
| `GET` | `/api/guides` | Published SQL guides |
| `GET` | `/api/guides/{slug}` | Single SQL guide |
| `GET` | `/api/test-presets` | Active test presets |
| `POST` | `/api/grading/evaluate` | `{ questionCode, userSql, recordAttempt }`. Runs Case 1 + hidden Case 2 in memory. Never returns hidden Case 2 rows. |
| `POST` | `/api/grading/evaluate-test` | `{ title, questionCodes, answers, durationSec, timeSec, autoSubmitted, attemptRef }`. Grades full test server-side & saves attempt. |

### User Progress & Attempts (Authenticated)
| Method | Path | Notes |
|---|---|---|
| `GET` | `/api/progress` | `{ solved, bookmarks, revisions, drafts, notes, attemptsByQ }` |
| `PUT` | `/api/progress/{code}/bookmark` | `{ value }` |
| `PUT` | `/api/progress/{code}/revision` | `{ value }` |
| `PUT` | `/api/progress/{code}/draft` | `{ text }` |
| `PUT` | `/api/progress/{code}/note` | `{ text }` |
| `POST` | `/api/progress/migrate` | Safely merges guest `localStorage` data into PostgreSQL (idempotent) |
| `PUT` | `/api/preferences/theme` | `{ theme: "light" \| "dark" }` |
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
