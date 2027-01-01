-- Debrixa SQL Platform — Initial Schema
-- Public content tables are strictly separated from private grading tables.

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    theme_preference VARCHAR(10) NOT NULL DEFAULT 'light' CHECK (theme_preference IN ('light', 'dark')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE topics (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    display_order INT NOT NULL DEFAULT 0
);

-- Public dataset information (Case 1 setup SQL only, safe for sql.js preview)
CREATE TABLE datasets (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(60) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT,
    main_sql TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Private dataset grading information (Case 2 hidden SQL, NEVER exposed publicly)
CREATE TABLE dataset_grading (
    dataset_id BIGINT PRIMARY KEY REFERENCES datasets(id) ON DELETE CASCADE,
    hidden_sql TEXT
);

-- Public question information (NEVER contains solutions or hidden datasets)
CREATE TABLE questions (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    topic_id BIGINT NOT NULL REFERENCES topics(id),
    difficulty VARCHAR(20) NOT NULL CHECK (difficulty IN ('Easy', 'Medium', 'Hard')),
    dataset_id BIGINT REFERENCES datasets(id) ON DELETE SET NULL,
    custom_setup_sql TEXT,
    statement TEXT NOT NULL,
    understand TEXT,
    order_matters BOOLEAN NOT NULL DEFAULT FALSE,
    check_column_names BOOLEAN NOT NULL DEFAULT FALSE,
    numeric_tolerance DOUBLE PRECISION NOT NULL DEFAULT 0,
    is_published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_questions_topic_id ON questions(topic_id);
CREATE INDEX idx_questions_difficulty ON questions(difficulty);
CREATE INDEX idx_questions_published ON questions(is_published);

-- Private question grading information (solutions, hidden SQL, hints, explanation)
CREATE TABLE question_grading (
    question_id BIGINT PRIMARY KEY REFERENCES questions(id) ON DELETE CASCADE,
    custom_hidden_sql TEXT,
    solution_sql TEXT NOT NULL,
    hints_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    explanation TEXT
);

CREATE TABLE guides (
    id BIGSERIAL PRIMARY KEY,
    slug VARCHAR(80) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    reading_time VARCHAR(40) NOT NULL,
    body_html TEXT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    is_published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE test_presets (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(150) NOT NULL,
    difficulty VARCHAR(20) NOT NULL CHECK (difficulty IN ('Easy', 'Medium', 'Hard')),
    question_count INT NOT NULL CHECK (question_count >= 1 AND question_count <= 100),
    duration_minutes INT NOT NULL CHECK (duration_minutes >= 1 AND duration_minutes <= 300),
    description TEXT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Authenticated user per-question progress
CREATE TABLE user_question_progress (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    solved BOOLEAN NOT NULL DEFAULT FALSE,
    bookmarked BOOLEAN NOT NULL DEFAULT FALSE,
    in_revision BOOLEAN NOT NULL DEFAULT FALSE,
    attempt_count INT NOT NULL DEFAULT 0,
    draft_sql TEXT,
    personal_note TEXT,
    solved_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, question_id)
);

CREATE INDEX idx_uqp_user_id ON user_question_progress(user_id);

-- Active pause/resume timed test per user
CREATE TABLE active_tests (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    attempt_ref VARCHAR(60) NOT NULL,
    title VARCHAR(150) NOT NULL,
    question_codes_json JSONB NOT NULL,
    duration_sec INT NOT NULL,
    started_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    current_index INT NOT NULL DEFAULT 0,
    answers_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    flags_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Completed timed test attempts
CREATE TABLE test_attempts (
    id BIGSERIAL PRIMARY KEY,
    attempt_ref VARCHAR(60) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    score INT NOT NULL,
    total_questions INT NOT NULL,
    points_earned INT NOT NULL,
    total_points INT NOT NULL,
    pct INT NOT NULL,
    time_sec INT NOT NULL,
    duration_min INT NOT NULL,
    auto_submitted BOOLEAN NOT NULL DEFAULT FALSE,
    question_codes_json JSONB NOT NULL,
    topic_stats_json JSONB NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_test_attempts_user_id ON test_attempts(user_id, submitted_at DESC);

CREATE TABLE test_attempt_details (
    id BIGSERIAL PRIMARY KEY,
    attempt_id BIGINT NOT NULL REFERENCES test_attempts(id) ON DELETE CASCADE,
    question_code VARCHAR(40) NOT NULL,
    title VARCHAR(200) NOT NULL,
    topic VARCHAR(80) NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    points INT NOT NULL,
    earned INT NOT NULL,
    user_sql TEXT,
    solution_sql TEXT NOT NULL,
    passed BOOLEAN NOT NULL,
    result_code VARCHAR(40),
    reason TEXT,
    explanation TEXT
);

CREATE INDEX idx_test_attempt_details_attempt_id ON test_attempt_details(attempt_id);
