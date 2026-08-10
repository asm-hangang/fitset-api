-- FitSet 운동 라이브러리 스키마 (MySQL 8+)
-- Hibernate 엔티티 매핑과 정합.
--   - local: ddl-auto=update 가 스키마를 생성하므로 이 스크립트는 실행되지 않는다.
--   - prod : spring.sql.init 이 부팅 시 이 DDL 을 실행(validate 이전)하여 스키마를 생성한다.
-- 식별자: UUID(BINARY(16)) / 문자열: utf8mb4 (한글) / enum 은 네이티브 ENUM (Hibernate 매핑과 동일).
-- 중복 실행 안전: CREATE TABLE IF NOT EXISTS (이미 있으면 건너뜀).

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS users (
    id               BINARY(16)   NOT NULL,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    email            VARCHAR(255),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_provider_identity (provider, provider_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_profile (
    id                BINARY(16)     NOT NULL,
    user_id           BINARY(16)     NOT NULL,
    nickname          VARCHAR(255)   NOT NULL,
    profile_image_url VARCHAR(500)   NOT NULL,
    gender            ENUM ('MALE', 'FEMALE') NOT NULL,
    birth_date        DATE           NOT NULL,
    height_cm         DECIMAL(5, 1)  NOT NULL,
    workout_goal      ENUM ('HYPERTROPHY', 'STRENGTH', 'WEIGHT_LOSS', 'ENDURANCE'),
    level             ENUM ('BEGINNER', 'INTERMEDIATE', 'ADVANCED'),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_profile_user (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS body_weight_log (
    id          BINARY(16)    NOT NULL,
    user_id     BINARY(16)    NOT NULL,
    weight_kg   DECIMAL(5, 2) NOT NULL,
    measured_at DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_body_weight_log_user_measured (user_id, measured_at DESC),
    CONSTRAINT fk_body_weight_log_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS refresh_token (
    id          BINARY(16)   NOT NULL,
    user_id     BINARY(16)   NOT NULL,
    token_value VARCHAR(255) NOT NULL,
    expires_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_refresh_token_user (user_id),
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS equipment (
    id    BINARY(16)   NOT NULL,
    slug  VARCHAR(255) NOT NULL,
    name  VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipment_slug (slug)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS muscle (
    id    BINARY(16)   NOT NULL,
    slug  VARCHAR(255) NOT NULL,
    name  VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_muscle_slug (slug)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- muscle 을 참조하므로 muscle 생성 이후에 둔다.
CREATE TABLE IF NOT EXISTS user_avoided_muscle (
    id        BINARY(16) NOT NULL,
    user_id   BINARY(16) NOT NULL,
    muscle_id BINARY(16) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_avoided_muscle (user_id, muscle_id),
    CONSTRAINT fk_user_avoided_muscle_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_avoided_muscle_muscle FOREIGN KEY (muscle_id) REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercise (
    id           BINARY(16) NOT NULL,
    name         VARCHAR(255) NOT NULL,
    slug         VARCHAR(255) NOT NULL,
    difficulty   ENUM('ADVANCED', 'BEGINNER', 'INTERMEDIATE') NOT NULL,
    exercise_type ENUM('DURATION', 'REPS_ONLY', 'WEIGHT_AND_REPS') NOT NULL,
    equipment_id BINARY(16) NOT NULL,
    instructions JSON NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_exercise_slug (slug),
    KEY idx_exercise_equipment (equipment_id),
    CONSTRAINT fk_exercise_equipment FOREIGN KEY (equipment_id) REFERENCES equipment (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- uk_exercise_muscle: (운동, 근육, 역할) 유일 제약. INSERT IGNORE 로 시드를 멱등하게 재실행하기 위한 자연키.
-- Hibernate validate 는 추가 인덱스/유니크 제약을 검사하지 않으므로 엔티티 매핑과 무관하게 안전하다.
CREATE TABLE IF NOT EXISTS exercise_muscle (
    id          BINARY(16) NOT NULL,
    exercise_id BINARY(16) NOT NULL,
    muscle_id   BINARY(16) NOT NULL,
    role        ENUM('PRIMARY', 'SECONDARY') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_exercise_muscle (exercise_id, muscle_id, role),
    KEY idx_exercise_muscle_muscle (muscle_id),
    CONSTRAINT fk_exercise_muscle_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_exercise_muscle_muscle   FOREIGN KEY (muscle_id)   REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 루틴(운동 템플릿) 계층: routine → routine_exercise → routine_set.
-- is_ai_generated 은 Hibernate 의 boolean → BIT(1) 매핑과 정합. created_at/updated_at 은 엔티티 타임스탬프.
CREATE TABLE IF NOT EXISTS routine (
    id              BINARY(16)   NOT NULL,
    user_id         BINARY(16)   NOT NULL,
    name            VARCHAR(255) NOT NULL,
    is_ai_generated BIT(1)       NOT NULL,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_routine_user (user_id),
    CONSTRAINT fk_routine_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routine_exercise (
    id          BINARY(16) NOT NULL,
    routine_id  BINARY(16) NOT NULL,
    exercise_id BINARY(16) NOT NULL,
    order_index INTEGER    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_routine_exercise_routine (routine_id),
    KEY idx_routine_exercise_exercise (exercise_id),
    CONSTRAINT fk_routine_exercise_routine  FOREIGN KEY (routine_id)  REFERENCES routine (id),
    CONSTRAINT fk_routine_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routine_set (
    id                      BINARY(16)   NOT NULL,
    routine_exercise_id     BINARY(16)   NOT NULL,
    order_index             INTEGER      NOT NULL,
    -- 종목 타입상 안 쓰는 측정값은 0 으로 채운다. 어느 값이 유효한지는 종목 타입을 보고 판단한다.
    default_weight_kg       DECIMAL(6,2) NOT NULL DEFAULT 0,
    target_reps             INTEGER      NOT NULL DEFAULT 0,
    target_duration_seconds INTEGER      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_routine_set_routine_exercise (routine_exercise_id),
    CONSTRAINT fk_routine_set_routine_exercise FOREIGN KEY (routine_exercise_id) REFERENCES routine_exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 워크아웃(완료된 운동 세션) 계층: workout → workout_exercise → workout_set.
-- 세트 weight·reps 는 항상 기록(NOT NULL), duration/rest 는 기본 0.
-- routine_id 는 어떤 루틴으로 시작한 세션인지의 참조. 빈 운동이면 NULL.
-- 루틴이 삭제돼도 세션 기록 자체는 남아야 하므로 ON DELETE SET NULL(루틴 없이 한 운동과 같은 상태가 된다).
CREATE TABLE IF NOT EXISTS workout (
    id                      BINARY(16)  NOT NULL,
    user_id                 BINARY(16)  NOT NULL,
    routine_id              BINARY(16),
    started_at              DATETIME(6) NOT NULL,
    ended_at                DATETIME(6) NOT NULL,
    active_duration_seconds INTEGER     NOT NULL,
    created_at              DATETIME(6) NOT NULL,
    updated_at              DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_workout_user_started (user_id, started_at),
    KEY idx_workout_routine (routine_id),
    CONSTRAINT fk_workout_user    FOREIGN KEY (user_id)    REFERENCES users (id),
    CONSTRAINT fk_workout_routine FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise (
    id          BINARY(16) NOT NULL,
    workout_id  BINARY(16) NOT NULL,
    exercise_id BINARY(16) NOT NULL,
    order_index INTEGER    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_workout_exercise_workout (workout_id),
    KEY idx_workout_exercise_exercise (exercise_id),
    CONSTRAINT fk_workout_exercise_workout  FOREIGN KEY (workout_id)  REFERENCES workout (id),
    CONSTRAINT fk_workout_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_set (
    id                  BINARY(16)   NOT NULL,
    workout_exercise_id BINARY(16)   NOT NULL,
    order_index         INTEGER      NOT NULL,
    weight_kg           DECIMAL(6,2) NOT NULL,
    reps                INTEGER      NOT NULL,
    duration_seconds    INTEGER      NOT NULL,
    rest_seconds        INTEGER      NOT NULL,
    PRIMARY KEY (id),
    KEY idx_workout_set_workout_exercise (workout_exercise_id),
    CONSTRAINT fk_workout_set_workout_exercise FOREIGN KEY (workout_exercise_id) REFERENCES workout_exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 이미 배포된 DB 대상 컬럼 추가.
-- 위 CREATE TABLE 은 IF NOT EXISTS 라 기존 테이블에는 적용되지 않는데, prod 는 ddl-auto=validate 라
-- 컬럼이 없으면 부팅이 실패한다. MySQL 8 에는 ADD COLUMN IF NOT EXISTS 가 없어 information_schema 로 가드한다.
SET @add_workout_routine_id := IF(
    (SELECT COUNT(*) FROM information_schema.columns
      WHERE table_schema = DATABASE() AND table_name = 'workout' AND column_name = 'routine_id') = 0,
    'ALTER TABLE workout
       ADD COLUMN routine_id BINARY(16) AFTER user_id,
       ADD KEY idx_workout_routine (routine_id),
       ADD CONSTRAINT fk_workout_routine FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL',
    'SELECT 1');
PREPARE add_workout_routine_id FROM @add_workout_routine_id;
EXECUTE add_workout_routine_id;
DEALLOCATE PREPARE add_workout_routine_id;

-- routine_set 측정값을 NOT NULL DEFAULT 0 으로 전환.
-- 기존 NULL 은 "이 종목 타입엔 해당 없음"이었고, 이제 그 판단은 종목 타입으로 한다.
-- MODIFY 는 NULL 이 남아 있으면 실패하므로 백필을 먼저 한다. 이미 NOT NULL 이면 0건이라 무해하다.
UPDATE routine_set SET default_weight_kg       = 0 WHERE default_weight_kg       IS NULL;
UPDATE routine_set SET target_reps             = 0 WHERE target_reps             IS NULL;
UPDATE routine_set SET target_duration_seconds = 0 WHERE target_duration_seconds IS NULL;

SET @tighten_routine_set := IF(
    (SELECT COUNT(*) FROM information_schema.columns
      WHERE table_schema = DATABASE() AND table_name = 'routine_set'
        AND column_name IN ('default_weight_kg', 'target_reps', 'target_duration_seconds')
        AND is_nullable = 'YES') > 0,
    'ALTER TABLE routine_set
       MODIFY COLUMN default_weight_kg       DECIMAL(6,2) NOT NULL DEFAULT 0,
       MODIFY COLUMN target_reps             INTEGER      NOT NULL DEFAULT 0,
       MODIFY COLUMN target_duration_seconds INTEGER      NOT NULL DEFAULT 0',
    'SELECT 1');
PREPARE tighten_routine_set FROM @tighten_routine_set;
EXECUTE tighten_routine_set;
DEALLOCATE PREPARE tighten_routine_set;
