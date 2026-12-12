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

-- 관리자 계정. 앱 사용자(social_user)와 섞이지 않게 따로 두고, 계정은 DB 에 직접 넣는다(가입 API 없음).
-- password_hash: BCrypt 해시.
-- failed_login_count·locked_until: 연속 5번 틀리면 30분 동안 잠근다. last_login_at: 마지막으로 로그인에 성공한 시각.
CREATE TABLE IF NOT EXISTS admin_account (
    id                 BINARY(16)   NOT NULL,
    login_id           VARCHAR(50)  NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,
    name               VARCHAR(50)  NOT NULL,
    failed_login_count INT          NOT NULL DEFAULT 0,
    locked_until       DATETIME(6)  NULL,
    last_login_at      DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_account_login_id (login_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS admin_access_log (
    id         BINARY(16)   NOT NULL,
    admin_id   BINARY(16)   NOT NULL,
    method     VARCHAR(10)  NOT NULL,
    uri        VARCHAR(500) NOT NULL,
    status     INT          NOT NULL,
    ip_address VARCHAR(45)  NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_admin_access_log_admin_created (admin_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 앱 설정 한 행. 관리자 API 로만 바꾸고(배포 없이), 행이 없으면 최소 버전 0.0.0·동의 화면 버전 2026-10-23 으로 본다.
-- consent_version: 가입 동의 화면(이용약관·처리방침) 버전. 앱이 보낸 동의 버전이 이와 다르면 409, 이 버전으로 동의한 기록이 없으면 다시 동의해야 한다.
CREATE TABLE IF NOT EXISTS app_config (
    id                  BINARY(16)   NOT NULL,
    android_min_version VARCHAR(20)  NOT NULL,
    ios_min_version     VARCHAR(20)  NOT NULL,
    android_store_url   VARCHAR(500),
    ios_store_url       VARCHAR(500),
    update_message      VARCHAR(200) NOT NULL,
    consent_version     VARCHAR(20)  NOT NULL,
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- follower_count: 팔로워 수. 팔로우·언팔로우·차단·탈퇴 때 follow 와 같은 트랜잭션에서 함께 고치고, 하루 한 번 follow 집계로 보정한다.
-- idx_user_profile_follower_count: 추천 사용자를 팔로워 많은 순(같으면 user_id 순)으로 읽는다.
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
    follower_count    BIGINT         NOT NULL DEFAULT 0,
    created_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_profile_user (user_id),
    UNIQUE KEY uk_user_profile_nickname (nickname),
    KEY idx_user_profile_follower_count (follower_count DESC, user_id),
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

-- 사용자당 한 행. 없으면 조회는 기본값(알림 모두 켬, 휴식 90초)을 주고, 수정이 처음 만든다.
-- like_notification_enabled: 피드 좋아요·댓글 좋아요 푸시 알림을 함께 켜고 끈다.
-- comment_notification_enabled: 댓글 푸시 알림. follow_notification_enabled: 팔로우 푸시 알림.
-- default_rest: 기본 휴식 시간(초).
CREATE TABLE IF NOT EXISTS user_setting (
    id                            BINARY(16)  NOT NULL,
    user_id                       BINARY(16)  NOT NULL,
    rest_end_notification_enabled BIT(1)      NOT NULL,
    like_notification_enabled     BIT(1)      NOT NULL,
    comment_notification_enabled  BIT(1)      NOT NULL,
    follow_notification_enabled   BIT(1)      NOT NULL,
    default_rest                  INTEGER     NOT NULL,
    created_at                    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at                    DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_setting_user (user_id),
    CONSTRAINT fk_user_setting_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 가입 동의 이력. 행을 고치지 않고 바뀐 항목만 추가한다 — 항목별 최신 행이 현재 상태다.
-- type: AGE_OVER_14·TERMS·SENSITIVE_HEALTH 는 필수, ANALYTICS 는 선택. version: 동의한 동의 화면 버전(fitset.consent.version).
-- idx_user_consent_user_type_created_at: 항목별 최신 행과 현재 버전 동의 여부를 찾는다.
CREATE TABLE IF NOT EXISTS user_consent (
    id         BINARY(16)   NOT NULL,
    user_id    BINARY(16)   NOT NULL,
    type       ENUM('AGE_OVER_14', 'ANALYTICS', 'SENSITIVE_HEALTH', 'TERMS') NOT NULL,
    agreed     BIT(1)       NOT NULL,
    version    VARCHAR(20)  NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_user_consent_user_type_created_at (user_id, type, created_at),
    CONSTRAINT fk_user_consent_user FOREIGN KEY (user_id) REFERENCES social_user (id)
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

-- Apple 로그인 사용자의 Apple refresh token. 로그인 때 authorization code 를 교환해 두고, 탈퇴 때 revoke 에 쓴다(심사 지침 5.1.1(v)).
CREATE TABLE IF NOT EXISTS apple_token (
    id            BINARY(16)   NOT NULL,
    user_id       BINARY(16)   NOT NULL,
    refresh_token VARCHAR(512) NOT NULL,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_apple_token_user (user_id),
    CONSTRAINT fk_apple_token_user FOREIGN KEY (user_id) REFERENCES social_user (id)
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
    id                       BINARY(16)   NOT NULL,
    thumbnail_key            VARCHAR(255) NOT NULL,
    name                     VARCHAR(255) NOT NULL,
    description              VARCHAR(255) NOT NULL,
    recovery_half_life_hours INTEGER      NOT NULL DEFAULT 24,
    created_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at               DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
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

-- follower_id 가 followee_id 를 팔로우한다.
-- uk_follow: 한 사람을 한 번만 팔로우한다. 서비스가 중복을 거르지만 동시 요청의 보루이자 팔로잉 목록 조회용.
-- idx_follow_followee_created_at: 팔로워 목록을 최근 팔로우한 순으로 읽는다.
CREATE TABLE IF NOT EXISTS follow (
    id          BINARY(16)  NOT NULL,
    follower_id BINARY(16)  NOT NULL,
    followee_id BINARY(16)  NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_follow (follower_id, followee_id),
    KEY idx_follow_followee_created_at (followee_id, created_at),
    CONSTRAINT fk_follow_follower FOREIGN KEY (follower_id) REFERENCES social_user (id),
    CONSTRAINT fk_follow_followee FOREIGN KEY (followee_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- blocker_id 가 blocked_id 를 차단한다. 차단은 한쪽이 걸지만 양쪽 모두 서로를 볼 수 없다.
-- uk_user_block: 한 사람을 한 번만 차단한다. 차단 목록을 최근 차단한 순으로 읽는 데도 쓴다.
-- idx_user_block_blocked: 나를 차단한 사람을 찾는다.
CREATE TABLE IF NOT EXISTS user_block (
    id         BINARY(16)  NOT NULL,
    blocker_id BINARY(16)  NOT NULL,
    blocked_id BINARY(16)  NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_block (blocker_id, blocked_id),
    KEY idx_user_block_blocked (blocked_id),
    CONSTRAINT fk_user_block_blocker FOREIGN KEY (blocker_id) REFERENCES social_user (id),
    CONSTRAINT fk_user_block_blocked FOREIGN KEY (blocked_id) REFERENCES social_user (id)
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

-- 루틴(운동 템플릿) 계층: routine → routine_exercise → routine_set.
-- is_ai_generated 은 Hibernate 의 boolean → BIT(1) 매핑과 정합.
-- deleted_at: 지우면 행과 하위 종목·세트를 남기고 시각만 적는다(다른 기기 동기화·어드민 조회용). 조회는 deleted_at IS NULL 로 거른다.
-- client_id: 앱이 만든 식별자. 재전송된 생성 요청을 (user_id, client_id) 로 알아보고 처음 만든 것을 돌려준다. 지운 행도 제약에 남는다.
CREATE TABLE IF NOT EXISTS routine (
    id              BINARY(16)   NOT NULL,
    user_id         BINARY(16)   NOT NULL,
    client_id       BINARY(16)   NOT NULL,
    name            VARCHAR(255) NOT NULL,
    is_ai_generated BIT(1)       NOT NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    deleted_at      DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_routine_client (user_id, client_id),
    KEY idx_routine_user_updated (user_id, updated_at, id),
    CONSTRAINT fk_routine_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routine_exercise (
    id          BINARY(16)  NOT NULL,
    routine_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    sort_order  INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_routine_exercise_routine FOREIGN KEY (routine_id)  REFERENCES routine (id),
    CONSTRAINT fk_routine_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS routine_set (
    id                      BINARY(16)   NOT NULL,
    routine_exercise_id     BINARY(16)   NOT NULL,
    sort_order              INTEGER      NOT NULL,
    default_weight          DECIMAL(6,2) NOT NULL DEFAULT 0,
    target_reps             INTEGER      NOT NULL DEFAULT 0,
    target_duration_seconds INTEGER      NOT NULL DEFAULT 0,
    created_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_routine_set_parent FOREIGN KEY (routine_exercise_id) REFERENCES routine_exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 워크아웃(완료한 운동 기록) 계층: workout → workout_exercise → workout_set.
-- 세트 weight·reps·duration은 종목에 따라 비워 둔다. rest 기본값은 0이다.
-- routine_id 는 어떤 루틴으로 시작한 운동 기록인지의 참조. 빈 운동이면 NULL.
-- 루틴이 삭제돼도 운동 기록 자체는 남아야 하므로 ON DELETE SET NULL(루틴 없이 한 운동과 같은 상태가 된다).
--   루틴은 deleted_at 으로 지우므로 FK 가 돌지 않는다. 루틴을 지울 때 애플리케이션이 routine_id 를 NULL 로 비운다.
-- deleted_at: 지우면 행과 하위 종목·세트를 남기고 시각만 적는다(다른 기기 동기화·어드민 조회용). 조회는 deleted_at IS NULL 로 거른다.
-- client_id: 앱이 만든 식별자. 재전송된 생성 요청을 (user_id, client_id) 로 알아보고 처음 만든 것을 돌려준다. 지운 행도 제약에 남는다.
-- total_volume: 세트 중량×횟수의 합. 기록을 저장·수정할 때 세트에서 다시 센다. 볼륨 랭킹이 세트 행을 읽지 않게 둔다.
-- idx_workout_started_at: 랭킹은 사용자로 먼저 좁히지 못하고 기간으로만 걸러 전 사용자를 접는다. 그 범위 스캔용.
--   볼륨 랭킹이 테이블 행을 읽지 않도록 user_id·total_volume·deleted_at 까지 담는다.
CREATE TABLE IF NOT EXISTS workout (
    id                      BINARY(16)  NOT NULL,
    user_id                 BINARY(16)  NOT NULL,
    client_id               BINARY(16)  NOT NULL,
    routine_id              BINARY(16),
    started_at              DATETIME(6) NOT NULL,
    ended_at                DATETIME(6) NOT NULL,
    active_duration_seconds         INTEGER     NOT NULL,
    total_volume            DECIMAL(15,2) NOT NULL DEFAULT 0,
    created_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at              DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    deleted_at              DATETIME(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_workout_client (user_id, client_id),
    KEY idx_workout_user_timeline (user_id, deleted_at, started_at, id),
    KEY idx_workout_user_updated (user_id, updated_at, id),
    KEY idx_workout_started_at (started_at, user_id, total_volume, deleted_at),
    CONSTRAINT fk_workout_user    FOREIGN KEY (user_id)    REFERENCES social_user (id),
    CONSTRAINT fk_workout_routine FOREIGN KEY (routine_id) REFERENCES routine (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS workout_exercise (
    id          BINARY(16)  NOT NULL,
    workout_id  BINARY(16)  NOT NULL,
    exercise_id BINARY(16)  NOT NULL,
    sort_order  INTEGER     NOT NULL,
    created_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_workout_exercise_workout  FOREIGN KEY (workout_id)  REFERENCES workout (id),
    CONSTRAINT fk_workout_exercise_exercise FOREIGN KEY (exercise_id) REFERENCES exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- user_id/exercise_id 는 상위 테이블에서 내려온 값이다. 개인 최고 기록 후보를 먼저 좁힌다. 운동 삭제 여부와 달성 시점은 상위 운동을 조인해 확인한다.
-- record_value 는 종목 유형대로 최고 기록을 비교할 값이다(중량·횟수=Epley 1RM, 맨몸=reps, 시간=duration). 0 이하이거나 없으면 NULL.
--   세트를 저장할 때 엔티티가 계산해 넣는다. 종목 유형은 바꾸지 않으므로 다시 계산할 일이 없다.
-- weight/reps/duration 은 그 종목에 해당하는 것만 채운다. 비워 둔 것과 0 을 기록한 것은 다르다.
CREATE TABLE IF NOT EXISTS workout_set (
    id                  BINARY(16)   NOT NULL,
    workout_exercise_id BINARY(16)   NOT NULL,
    user_id             BINARY(16)   NOT NULL,
    exercise_id         BINARY(16)   NOT NULL,
    sort_order          INTEGER      NOT NULL,
    weight              DECIMAL(6,2),
    reps                INTEGER,
    duration_seconds    INTEGER,
    rest_seconds        INTEGER      NOT NULL,
    record_value DECIMAL(10,2),
    created_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at          DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_workout_set_record (user_id, exercise_id, record_value),
    CONSTRAINT fk_workout_set_parent FOREIGN KEY (workout_exercise_id) REFERENCES workout_exercise (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 피드 계층: feed → feed_comment → feed_comment_like / feed_like.
-- feed 는 운동 기록을 저장할 때 함께 만들어진다. 제목·시작 시각·지속 시간·총 중량·최고 중량·종목 수·세트 수·근육은
-- 복사하지 않고 workout_id 로 기록을 읽어 응답을 만든다. 기록이 바뀌면 피드도 바뀌고, 기록을 지우면 피드도 지운다.
-- visibility: PUBLIC(공개)·PRIVATE(나만). hide_weight 면 작성자 말고는 중량을 받지 않는다.
-- 워치가 잰 심박 요약. 건강 민감정보라 기록이 소프트 삭제돼도 이 행은 바로 지운다.
-- user_id 는 회원 탈퇴 때 한 번에 지우려고 함께 둔다.
CREATE TABLE IF NOT EXISTS workout_heart_rate (
    workout_id   BINARY(16)  NOT NULL,
    user_id      BINARY(16)  NOT NULL,
    average_bpm  INTEGER     NOT NULL,
    max_bpm      INTEGER     NOT NULL,
    bars         JSON        NOT NULL,
    zone_seconds JSON        NOT NULL,
    created_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (workout_id),
    KEY idx_workout_heart_rate_user (user_id),
    CONSTRAINT fk_workout_heart_rate_workout FOREIGN KEY (workout_id) REFERENCES workout (id),
    CONSTRAINT fk_workout_heart_rate_user    FOREIGN KEY (user_id)    REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- uk_feed_workout: 한 기록에는 피드가 하나뿐이다.
-- idx_feed_user_created_visibility: 홈 피드는 나와 팔로잉을 작성자로 먼저 좁혀 최신순으로 읽는다. 사용자 피드 목록도 같은 인덱스.
--   visibility 까지 담아 홈 피드는 이 인덱스만으로 한 페이지의 id 를 고르고, 고른 id 만 행을 읽는다.
--   팔로잉이 많으면 후보가 수만 개라 후보마다 행을 읽으면 그만큼 느려진다.
--   created_at 단독 인덱스는 두지 않는다. 있으면 옵티마이저가 LIMIT 를 보고 홈 피드를 그 인덱스 역순 스캔으로 풀어,
--   팔로잉의 글이 오래됐으면 맞는 글이 나올 때까지 피드 전체를 읽는다. 관리자 피드 목록(전체 최신순)은 정렬을 감수한다.
-- like_count·comment_count: 좋아요·댓글 수. 요청마다 COUNT 하지 않도록 둔다(카운터 write-back).
--   좋아요·댓글 행은 그대로 바로 저장하고, 커밋 뒤 Redis 의 수(feed-reaction:count:{feedId}, 없으면 이 컬럼 값에서 시작)를 올리고 내린다.
--   CronJob 이 1분마다 수가 바뀐 피드의 Redis 값으로 이 컬럼을 덮어쓴다. 덮어쓰기라 같은 반영을 두 번 해도 값이 같다.
--   읽을 때는 Redis 의 수, 없으면 이 컬럼. 요청마다 이 행을 고치지 않으니 인기 피드에 좋아요가 몰려도 행 잠금을 기다리지 않는다.
--   JPA 는 이 두 컬럼을 쓰지 않는다(insertable·updatable false) — 반영·보정 쿼리만 고친다.
--   하루 한 번 반응이 있던 피드(feed-reaction:touched)를 원본(feed_like·feed_comment)으로 다시 세어 맞춘다.
CREATE TABLE IF NOT EXISTS feed (
    id          BINARY(16)   NOT NULL,
    user_id     BINARY(16)   NOT NULL,
    workout_id  BINARY(16)   NOT NULL,
    title       VARCHAR(200) NOT NULL DEFAULT '',
    content     VARCHAR(500),
    visibility  VARCHAR(20)  NOT NULL,
    hide_weight BIT(1)       NOT NULL,
    hide_heart_rate BIT(1)   NOT NULL DEFAULT b'1',
    like_count  BIGINT       NOT NULL DEFAULT 0,
    comment_count BIGINT     NOT NULL DEFAULT 0,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feed_workout (workout_id),
    KEY idx_feed_user_created_visibility (user_id, created_at, visibility),
    CONSTRAINT fk_feed_user   FOREIGN KEY (user_id)    REFERENCES social_user (id),
    CONSTRAINT fk_feed_workout FOREIGN KEY (workout_id) REFERENCES workout (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS feed_comment (
    id         BINARY(16)   NOT NULL,
    feed_id    BINARY(16)   NOT NULL,
    user_id    BINARY(16)   NOT NULL,
    content    VARCHAR(500) NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_feed_comment_feed (feed_id),
    CONSTRAINT fk_feed_comment_feed FOREIGN KEY (feed_id) REFERENCES feed (id),
    CONSTRAINT fk_feed_comment_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- uk_feed_comment_like: 한 사용자는 한 댓글에 좋아요를 한 번만 남긴다. 서비스가 중복을 거르지만 동시 요청의 보루다.
-- feed_id 는 피드 상세에서 댓글 좋아요를 한 번에 세고, 피드를 지울 때 한 번에 지우려고 함께 둔다.
CREATE TABLE IF NOT EXISTS feed_comment_like (
    id         BINARY(16)  NOT NULL,
    feed_id    BINARY(16)  NOT NULL,
    comment_id BINARY(16)  NOT NULL,
    user_id    BINARY(16)  NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feed_comment_like (comment_id, user_id),
    KEY idx_feed_comment_like_feed (feed_id),
    CONSTRAINT fk_feed_comment_like_feed    FOREIGN KEY (feed_id)    REFERENCES feed (id),
    CONSTRAINT fk_feed_comment_like_comment FOREIGN KEY (comment_id) REFERENCES feed_comment (id),
    CONSTRAINT fk_feed_comment_like_user    FOREIGN KEY (user_id)    REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- uk_feed_like: 한 사용자는 한 피드에 좋아요를 한 번만 남긴다. 서비스가 중복을 거르지만 동시 요청의 보루다.
CREATE TABLE IF NOT EXISTS feed_like (
    id         BINARY(16)  NOT NULL,
    feed_id    BINARY(16)  NOT NULL,
    user_id    BINARY(16)  NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feed_like (feed_id, user_id),
    CONSTRAINT fk_feed_like_feed FOREIGN KEY (feed_id) REFERENCES feed (id),
    CONSTRAINT fk_feed_like_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- feed_fan_out_outbox: 새 피드를 팔로워 타임라인에 넣을 일. 피드와 같은 트랜잭션에 넣어, 커밋되면 이 일도 반드시 남는다.
--   커밋 뒤 큐(SQS)로 보낸 다음 지우고(보내기에 실패하면 남김), 그 사이 파드가 죽어 남은 행은 CronJob 이 1분마다 다시 보낸다.
--   잠그지 않고 고른다 — 두 번 보내도 타임라인 넣기는 같은 피드·같은 점수라 결과가 같다.
--   idx_feed_fan_out_outbox_created_at: 10초 넘게 남은 행을 오래된 순으로 고른다.
CREATE TABLE IF NOT EXISTS feed_fan_out_outbox (
    id         BINARY(16)  NOT NULL,
    feed_id    BINARY(16)  NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_feed_fan_out_outbox_feed (feed_id),
    KEY idx_feed_fan_out_outbox_created_at (created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 기기마다 FCM 토큰 한 행. 한 사용자는 기기 수만큼 가진다.
-- uk_push_token: 한 기기의 토큰은 한 사용자에게만 붙는다. 다른 사용자로 로그인하면 그 사용자로 옮긴다.
CREATE TABLE IF NOT EXISTS push_token (
    id         BINARY(16)   NOT NULL,
    user_id    BINARY(16)   NOT NULL,
    token      VARCHAR(512) NOT NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_push_token (token),
    KEY idx_push_token_user (user_id),
    CONSTRAINT fk_push_token_user FOREIGN KEY (user_id) REFERENCES social_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- recipient_id 가 받는 사람, actor_id 가 반응한 사람. 문장은 저장하지 않고 type 으로 클라이언트가 만든다.
-- feed_id·comment_id 는 type 에 따라 비어 있다(FOLLOW 는 둘 다, FEED_LIKE 는 comment_id). 피드·댓글을 지우면 알림도 지운다.
-- read_at: 읽은 시각. NULL 이면 안 읽음.
-- idx_notification_recipient_created_at: 내 알림을 최신순으로 읽는다.
CREATE TABLE IF NOT EXISTS notification (
    id           BINARY(16)                                              NOT NULL,
    recipient_id BINARY(16)                                              NOT NULL,
    actor_id     BINARY(16)                                              NOT NULL,
    type         ENUM ('FEED_LIKE', 'COMMENT', 'COMMENT_LIKE', 'FOLLOW') NOT NULL,
    feed_id      BINARY(16),
    comment_id   BINARY(16),
    read_at      DATETIME(6),
    created_at   DATETIME(6)                                             NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)                                             NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_notification_recipient_created_at (recipient_id, created_at),
    CONSTRAINT fk_notification_recipient FOREIGN KEY (recipient_id) REFERENCES social_user (id),
    CONSTRAINT fk_notification_actor     FOREIGN KEY (actor_id)     REFERENCES social_user (id),
    CONSTRAINT fk_notification_feed      FOREIGN KEY (feed_id)      REFERENCES feed (id),
    CONSTRAINT fk_notification_comment   FOREIGN KEY (comment_id)   REFERENCES feed_comment (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- 사용자가 피드 글·댓글·사용자를 신고한다. 대상이 지워지거나 작성자가 탈퇴해도 운영자가 확인할 수 있게
-- 신고 순간의 작성자·닉네임·제목·본문을 함께 담고, 그래서 대상·사용자에 외래 키를 걸지 않는다.
-- uk_report: 한 사람은 한 대상을 한 번만 신고한다. 서비스가 중복을 거르지만 동시 요청의 보루다.
-- handled_by·handled_at·handle_memo: 조치·기각한 관리자(admin_account.id)·시각·메모. 접수 상태면 비어 있다.
CREATE TABLE IF NOT EXISTS report (
    id              BINARY(16)   NOT NULL,
    reporter_id     BINARY(16)   NOT NULL,
    target_type     ENUM('COMMENT', 'FEED', 'USER') NOT NULL,
    target_id       BINARY(16)   NOT NULL,
    target_user_id  BINARY(16)   NOT NULL,
    target_nickname VARCHAR(255) NOT NULL,
    target_title    VARCHAR(255) NULL,
    target_content  VARCHAR(500) NULL,
    reason          ENUM('ABUSE', 'HATE', 'OTHER', 'SEXUAL', 'SPAM') NOT NULL,
    detail          VARCHAR(500) NULL,
    status          ENUM('DISMISSED', 'RECEIVED', 'RESOLVED') NOT NULL,
    handled_by      BINARY(16)   NULL,
    handled_at      DATETIME(6)  NULL,
    handle_memo     VARCHAR(500) NULL,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_report (reporter_id, target_type, target_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- fitset-ai가 새 테이블로 전환될 때까지 기존 조회 계약을 유지한다.
CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_history AS
SELECT id, user_id, started_at, ended_at, active_duration_seconds AS active_duration, deleted_at
FROM workout;

CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_exercise_history AS
SELECT id, workout_id AS workout_history_id, exercise_id, sort_order
FROM workout_exercise;

CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER VIEW workout_exercise_set_history AS
SELECT id, workout_exercise_id AS workout_exercise_history_id, sort_order,
       duration_seconds AS duration, rest_seconds AS rest, weight, reps
FROM workout_set;
