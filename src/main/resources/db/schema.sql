-- FitSet 운동 라이브러리 스키마 (MySQL 8+)
-- Hibernate 엔티티 매핑과 정합.
--   - local: ddl-auto=update 가 스키마를 생성하므로 이 스크립트는 실행되지 않는다.
--   - prod : spring.sql.init 이 부팅 시 이 DDL 을 실행(validate 이전)하여 스키마를 생성한다.
-- 식별자: UUID(BINARY(16)) / 문자열: utf8mb4 (한글) / enum 은 네이티브 ENUM (Hibernate 매핑과 동일).
-- 중복 실행 안전: CREATE TABLE IF NOT EXISTS (이미 있으면 건너뜀).

SET NAMES utf8mb4;

-- 사용자 식별. 소셜 (provider, provider_user_id) 복합 유니크 — 최초 로그인 시 자동 가입.
CREATE TABLE IF NOT EXISTS users (
    id               BINARY(16)   NOT NULL,
    provider         VARCHAR(20)  NOT NULL,
    provider_user_id VARCHAR(255) NOT NULL,
    email            VARCHAR(255),
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_provider_identity (provider, provider_user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 리프레시 토큰. 사용자당 1개(단일 기기) — 새 로그인/재발급 시 회전(교체), 로그아웃 시 삭제.
CREATE TABLE IF NOT EXISTS refresh_token (
    id          BINARY(16)   NOT NULL,
    user_id     BINARY(16)   NOT NULL,
    token_value VARCHAR(512) NOT NULL,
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
