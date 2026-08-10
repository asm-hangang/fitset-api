-- FitSet 운동 라이브러리 스키마 (MySQL 8+)
-- Hibernate 엔티티 매핑과 정합.
--   - local: ddl-auto=update 가 스키마를 생성하므로 이 스크립트는 실행되지 않는다.
--   - prod : spring.sql.init 이 부팅 시 이 DDL 을 실행(validate 이전)하여 스키마를 생성한다.
-- 식별자: UUID(BINARY(16)) / 문자열: utf8mb4 (한글) / enum 은 네이티브 ENUM (Hibernate 매핑과 동일).
-- 중복 실행 안전: CREATE TABLE IF NOT EXISTS (이미 있으면 건너뜀).
--
-- 이 파일은 '신규 환경 생성용' 스냅샷이다. CREATE TABLE IF NOT EXISTS 라 이미 존재하는 테이블에는
-- 아무 효과가 없으므로, 기존 배포 DB 의 컬럼 변경은 이 파일이 아니라 DB 에 직접 적용한다.
-- (예전엔 information_schema 로 가드한 ALTER 를 여기에 누적했는데, 적용 후에도 계속 쌓여 읽기 어려워졌다.)
--
-- created_at/updated_at: 전 테이블 공통. 엔티티는 BaseTimeEntity 가 값을 채우므로 DB DEFAULT 는
-- seed.sql 처럼 컬럼을 명시하지 않는 INSERT 를 위한 보루다. ON UPDATE CURRENT_TIMESTAMP 는 쓰지 않는다
-- (Hibernate 가 쓴 updated_at 을 DB 가 덮어써 값이 어긋난다).

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS users (
    id               BINARY(16)   NOT NULL,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    email            VARCHAR(255),
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_profile_user (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS body_weight_log (
    id          BINARY(16)    NOT NULL,
    user_id     BINARY(16)    NOT NULL,
    weight_kg   DECIMAL(5, 2) NOT NULL,
    measured_at DATETIME(6)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_body_weight_log_user_measured (user_id, measured_at DESC),
    CONSTRAINT fk_body_weight_log_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS refresh_token (
    id          BINARY(16)   NOT NULL,
    user_id     BINARY(16)   NOT NULL,
    token_value VARCHAR(255) NOT NULL,
    expires_at  DATETIME(6)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_refresh_token_user (user_id),
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS equipment (
    id         BINARY(16)   NOT NULL,
    slug       VARCHAR(255) NOT NULL,
    name       VARCHAR(255) NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipment_slug (slug)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS muscle (
    id         BINARY(16)   NOT NULL,
    slug       VARCHAR(255) NOT NULL,
    name       VARCHAR(255) NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_muscle_slug (slug)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- muscle 을 참조하므로 muscle 생성 이후에 둔다.
CREATE TABLE IF NOT EXISTS user_avoided_muscle (
    id         BINARY(16)  NOT NULL,
    user_id    BINARY(16)  NOT NULL,
    muscle_id  BINARY(16)  NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_avoided_muscle (user_id, muscle_id),
    CONSTRAINT fk_user_avoided_muscle_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_user_avoided_muscle_muscle FOREIGN KEY (muscle_id) REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercise (
    id            BINARY(16) NOT NULL,
    name          VARCHAR(255) NOT NULL,
    slug          VARCHAR(255) NOT NULL,
    difficulty    ENUM('ADVANCED', 'BEGINNER', 'INTERMEDIATE') NOT NULL,
    exercise_type ENUM('DURATION', 'REPS_ONLY', 'WEIGHT_AND_REPS') NOT NULL,
    equipment_id  BINARY(16) NOT NULL,
    instructions  JSON NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_exercise_muscle (exercise_id, muscle_id, role),
    KEY idx_exercise_muscle_muscle (muscle_id),
    CONSTRAINT fk_exercise_muscle_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_exercise_muscle_muscle   FOREIGN KEY (muscle_id)   REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 루틴(운동 템플릿) 계층: routine → routine_exercise → routine_set.
-- is_ai_generated 은 Hibernate 의 boolean → BIT(1) 매핑과 정합.
CREATE TABLE IF NOT EXISTS routine (
    id              BINARY(16)   NOT NULL,
    user_id         BINARY(16)   NOT NULL,
    name            VARCHAR(255) NOT NULL,
    is_ai_generated BIT(1)       NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_routine_user (user_id),
    CONSTRAINT fk_routine_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routine_exercise (
    id          BINARY(16)  NOT NULL,
    routine_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    order_index INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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
    default_weight_kg       DECIMAL(6,2) NOT NULL DEFAULT 0,
    target_reps             INTEGER      NOT NULL DEFAULT 0,
    target_duration_seconds INTEGER      NOT NULL DEFAULT 0,
    created_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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
    created_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_workout_user_started (user_id, started_at),
    KEY idx_workout_routine (routine_id),
    CONSTRAINT fk_workout_user    FOREIGN KEY (user_id)    REFERENCES users (id),
    CONSTRAINT fk_workout_routine FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise (
    id          BINARY(16)  NOT NULL,
    workout_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    order_index INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_workout_set_workout_exercise (workout_exercise_id),
    CONSTRAINT fk_workout_set_workout_exercise FOREIGN KEY (workout_exercise_id) REFERENCES workout_exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
