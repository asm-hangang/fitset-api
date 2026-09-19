-- FitSet 운동 라이브러리 스키마 (MySQL 8+)
-- Hibernate 엔티티 매핑과 정합.
-- 어느 프로필에서도 부팅 시 실행되지 않는다. local 은 ddl-auto=update 가 스키마를 만들고,
-- prod 는 이 DDL 을 운영 DB 에 직접 적용한 뒤 ddl-auto=validate 로 검증만 한다.
-- 식별자: UUID(BINARY(16)) / 문자열: utf8mb4 (한글) / enum 은 네이티브 ENUM (Hibernate 매핑과 동일).
-- 중복 실행 안전: CREATE TABLE IF NOT EXISTS (이미 있으면 건너뜀).
--
-- 이 파일은 '신규 환경 생성용' 스냅샷이다. CREATE TABLE IF NOT EXISTS 라 이미 존재하는 테이블에는
-- 아무 효과가 없으므로, 기존 배포 DB 의 컬럼 변경은 이 파일이 아니라 DB 에 직접 적용한다.
-- (예전엔 information_schema 로 가드한 ALTER 를 여기에 누적했는데, 적용 후에도 계속 쌓여 읽기 어려워졌다.)
--
-- created_at/updated_at: 전 테이블 공통. 엔티티는 BaseEntity 가 값을 채우므로 DB DEFAULT 는
-- seed.sql 처럼 컬럼을 명시하지 않는 INSERT 를 위한 보루다. ON UPDATE CURRENT_TIMESTAMP 는 쓰지 않는다
-- (Hibernate 가 쓴 updated_at 을 DB 가 덮어써 값이 어긋난다).

SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS social_user (
    id               BINARY(16)   NOT NULL,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    email            VARCHAR(255) NOT NULL,
    created_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_social_user_provider_identity (provider, provider_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_profile (
    id                BINARY(16)     NOT NULL,
    user_id           BINARY(16)     NOT NULL,
    nickname          VARCHAR(255)   NOT NULL,
    profile_image_url VARCHAR(500)   NOT NULL,
    gender            ENUM ('MALE', 'FEMALE') NOT NULL,
    birth_date        DATE           NOT NULL,
    height            DECIMAL(5, 1)  NOT NULL,
    workout_goal      ENUM ('HYPERTROPHY', 'STRENGTH', 'WEIGHT_LOSS', 'ENDURANCE') NOT NULL,
    level             ENUM ('BEGINNER', 'INTERMEDIATE', 'ADVANCED') NOT NULL,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_profile_user (user_id),
    CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS body_weight_history (
    id          BINARY(16)    NOT NULL,
    user_id     BINARY(16)    NOT NULL,
    weight      DECIMAL(5, 2) NOT NULL,
    measured_at DATETIME(6)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_body_weight_history_user FOREIGN KEY (user_id) REFERENCES social_user (id)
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
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS equipment (
    id            BINARY(16)   NOT NULL,
    thumbnail_key VARCHAR(255) NOT NULL,
    name          VARCHAR(255) NOT NULL,
    description   VARCHAR(255) NOT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_equipment_thumbnail_key (thumbnail_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS muscle (
    id            BINARY(16)   NOT NULL,
    thumbnail_key VARCHAR(255) NOT NULL,
    name          VARCHAR(255) NOT NULL,
    description   VARCHAR(255) NOT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_muscle_thumbnail_key (thumbnail_key)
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
    CONSTRAINT fk_user_avoided_muscle_user FOREIGN KEY (user_id) REFERENCES social_user (id),
    CONSTRAINT fk_user_avoided_muscle_muscle FOREIGN KEY (muscle_id) REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS exercise (
    id            BINARY(16) NOT NULL,
    name          VARCHAR(255) NOT NULL,
    thumbnail_key VARCHAR(255) NOT NULL,
    video_key     VARCHAR(255) NOT NULL,
    difficulty    ENUM('ADVANCED', 'BEGINNER', 'INTERMEDIATE') NOT NULL,
    exercise_type ENUM('DURATION', 'REPS_ONLY', 'WEIGHT_AND_REPS') NOT NULL,
    equipment_id  BINARY(16) NOT NULL,
    instructions  JSON NOT NULL,
    created_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_exercise_thumbnail_key (thumbnail_key),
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
    CONSTRAINT fk_exercise_muscle_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_exercise_muscle_muscle   FOREIGN KEY (muscle_id)   REFERENCES muscle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 루틴(운동 템플릿) 계층: workout_template → workout_exercise_template → workout_exercise_set_template.
-- is_ai_generated 은 Hibernate 의 boolean → BIT(1) 매핑과 정합.
CREATE TABLE IF NOT EXISTS workout_template (
    id              BINARY(16)   NOT NULL,
    user_id         BINARY(16)   NOT NULL,
    name            VARCHAR(255) NOT NULL,
    is_ai_generated BIT(1)       NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_template_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise_template (
    id          BINARY(16)  NOT NULL,
    workout_template_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    order_index INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_exercise_template_template FOREIGN KEY (workout_template_id)  REFERENCES workout_template (id),
    CONSTRAINT fk_workout_exercise_template_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise_set_template (
    id                      BINARY(16)   NOT NULL,
    workout_exercise_template_id     BINARY(16)   NOT NULL,
    order_index             INTEGER      NOT NULL,
    default_weight          DECIMAL(6,2) NOT NULL DEFAULT 0,
    target_reps             INTEGER      NOT NULL DEFAULT 0,
    target_duration INTEGER      NOT NULL DEFAULT 0,
    created_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_exercise_set_template_parent FOREIGN KEY (workout_exercise_template_id) REFERENCES workout_exercise_template (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 워크아웃(완료한 운동 기록) 계층: workout_history → workout_exercise_history → workout_exercise_set_history.
-- 세트 weight·reps 는 항상 기록(NOT NULL), duration/rest 는 기본 0.
-- workout_template_id 는 어떤 루틴으로 시작한 운동 기록인지의 참조. 빈 운동이면 NULL.
-- 루틴이 삭제돼도 운동 기록 자체는 남아야 하므로 ON DELETE SET NULL(루틴 없이 한 운동과 같은 상태가 된다).
CREATE TABLE IF NOT EXISTS workout_history (
    id                      BINARY(16)  NOT NULL,
    user_id                 BINARY(16)  NOT NULL,
    workout_template_id              BINARY(16),
    started_at              DATETIME(6) NOT NULL,
    ended_at                DATETIME(6) NOT NULL,
    active_duration         INTEGER     NOT NULL,
    created_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_history_user    FOREIGN KEY (user_id)    REFERENCES social_user (id),
    CONSTRAINT fk_workout_history_template FOREIGN KEY (workout_template_id) REFERENCES workout_template (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise_history (
    id          BINARY(16)  NOT NULL,
    workout_history_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    order_index INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_exercise_history_history  FOREIGN KEY (workout_history_id)  REFERENCES workout_history (id),
    CONSTRAINT fk_workout_exercise_history_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise_set_history (
    id                  BINARY(16)   NOT NULL,
    workout_exercise_history_id BINARY(16)   NOT NULL,
    order_index         INTEGER      NOT NULL,
    weight              DECIMAL(6,2) NOT NULL,
    reps                INTEGER      NOT NULL,
    duration    INTEGER      NOT NULL,
    rest        INTEGER      NOT NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_exercise_set_history_parent FOREIGN KEY (workout_exercise_history_id) REFERENCES workout_exercise_history (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 종목별 개인 최고 기록. (사용자, 종목) 한 행만 둔다.
-- estimated_one_rep_max/reps/duration 은 종목 유형별 비교 기준이라 셋 중 하나만 채운다
-- (WEIGHT_AND_REPS→추정 1RM, REPS_ONLY→횟수, DURATION→시간).
-- one_rep_max(실제 1회로 든 최대 중량)는 최고 기록 세트와 다른 세트에서 나올 수 있어 따로 둔다.
-- 세트가 지워지면 이 행도 믿을 수 없다 — 기록 수정·삭제 때 먼저 지우고 다시 세운다.
CREATE TABLE IF NOT EXISTS workout_personal_record (
    id          BINARY(16)   NOT NULL,
    user_id     BINARY(16)   NOT NULL,
    exercise_id BINARY(16)   NOT NULL,
    workout_exercise_set_history_id BINARY(16) NOT NULL,
    estimated_one_rep_max DECIMAL(6, 2),
    reps        INTEGER,
    duration    INTEGER,
    one_rep_max DECIMAL(6, 2),
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_workout_personal_record (user_id, exercise_id),
    CONSTRAINT fk_workout_personal_record_user     FOREIGN KEY (user_id)     REFERENCES social_user (id),
    CONSTRAINT fk_workout_personal_record_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id),
    CONSTRAINT fk_workout_personal_record_set      FOREIGN KEY (workout_exercise_set_history_id)
        REFERENCES workout_exercise_set_history (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
