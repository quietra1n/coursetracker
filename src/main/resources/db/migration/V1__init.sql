-- Схема и демо-пользователи. Пароли — BCrypt (bcrypt cost 10).
CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(50)  NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE course_progress (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users(id),
    course_id     VARCHAR(128) NOT NULL,
    title         VARCHAR(255) NOT NULL,
    done_modules  INTEGER      NOT NULL DEFAULT 0,
    total_modules INTEGER      NOT NULL DEFAULT 0,
    percent       INTEGER      NOT NULL DEFAULT 0,
    status        VARCHAR(32)  NOT NULL DEFAULT 'planned',
    deadline      DATE,
    notes         TEXT,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_progress_user_course UNIQUE (user_id, course_id)
);

CREATE TABLE study_goal (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users(id),
    goal           TEXT         NOT NULL,
    weeks          INTEGER      NOT NULL,
    hours_per_week INTEGER      NOT NULL,
    budget         NUMERIC(12,2),
    priority       VARCHAR(32)  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

INSERT INTO users (email, password_hash, full_name, role) VALUES
    ('demo@example.com', '$2a$10$eJTIHYRO.HPcUnZuVXyZTuNr0MfZmSX/4Ny1aEQBKIpN.lt2t.bLK', 'Демо-пользователь', 'USER'),
    ('student@example.com', '$2a$10$t1vppegBIEqm0MoZxwvhUuhMPOlmO4M7eEFxK/9RSQJT6QHzOvf4S', 'Студент', 'USER');
