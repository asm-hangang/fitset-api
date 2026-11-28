# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱 FitSet 의 백엔드 API 서버.

앱이 부르는 API(`/api/v1/**`)와 관리자 웹이 부르는 API(`/api/v1/admin/**`)가 한 프로세스에서 뜬다.

| 영역 | 하는 일 |
| --- | --- |
| 계정 | 카카오·구글·애플 소셜 로그인, 토큰 재발급·로그아웃, 가입 동의, 탈퇴 |
| 종목 카탈로그 | 종목·근육·장비 조회 |
| 트레이닝 | 루틴, 운동 기록(종목·세트·심박), 근육 회복도 |
| 소셜 | 기록을 공유한 피드, 좋아요·댓글, 팔로우·차단, 사용자 검색·추천 |
| 랭킹 | 주·월 운동 볼륨·운동 시간 랭킹(전체·팔로잉) |
| 알림 | 알림 목록, FCM 푸시 |
| 신고 | 피드·댓글·사용자 신고 |
| 관리자 | 종목 관리, 신고 처리, 콘텐츠·사용자 조회, 지표 대시보드, 앱 설정 |

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| 언어·프레임워크 | Java 25 · Spring Boot 4.1 (Spring MVC) |
| 영속성 | Spring Data JPA · QueryDSL(OpenFeign 포크 7.0) · MySQL 8.4 |
| 캐시·랭킹·타임라인 | Redis (Lettuce) |
| 작업 큐 | AWS SQS (Spring Cloud AWS) — 홈 피드 fan-out |
| 외부 연동 | 카카오·구글·애플 OAuth, FCM, S3, 슬랙 웹훅 |
| 정적 분석 | Error Prone · NullAway(JSpecify `@Nullable`) · ArchUnit |
| 테스트·문서 | JUnit 5 · Mockito · Testcontainers(MySQL·Redis) · Spring REST Docs → OpenAPI 3 · JaCoCo |

## 로컬 실행

### 필요한 것

| 대상 | 용도 | 비고 |
| --- | --- | --- |
| JDK 25 | 빌드·실행 | Gradle 툴체인(Amazon Corretto)이 없으면 내려받는다 |
| MySQL 8.4 | 주 저장소 | `localhost:3306` 의 `fitset` 데이터베이스 |
| Redis | 닉네임 선점, 홈 타임라인, 피드 캐시, 랭킹 보드 | `localhost:6379` |
| Docker | 테스트 | Testcontainers 가 MySQL·Redis 컨테이너를 띄운다 |

아래는 값이 없어도 로컬에서 뜬다. 비어 있으면 그 기능만 생략된다.

- JWT 서명 키 — 없으면 기동할 때 키페어를 만든다.
- SQS 큐 주소(`FEED_FAN_OUT_QUEUE_URL`) — 없으면 큐 없이 같은 프로세스에서 타임라인에 넣는다.
- FCM 서비스 계정, 슬랙 웹훅 — 없으면 푸시·알림을 보내지 않는다.
- 구글·애플 클라이언트 id — 없으면 토큰의 `aud` 검증을 생략한다.

AWS 자격 증명은 운동 인식 모델 URL 발급과 관리자 썸네일 업로드에서만 쓴다.

### 설정

프로필 기본값은 `local` 이다(`SPRING_PROFILES_ACTIVE`). 로컬 설정은 `src/main/resources/application-local.yaml` 에 있고, 템플릿은 `application-local.yaml.example` 이다. DB 접속 정보는 `DB_URL`·`DB_USERNAME`·`DB_PASSWORD` 환경변수로 바꿀 수 있다.

`local` 프로필은 스키마를 엔티티에서 만들고(`ddl-auto: update`) 기동할 때 종목·근육·장비 시드(`db/seed.sql`)를 넣는다. dev·prod 는 스키마를 자동으로 바꾸지 않고 `ddl-auto: validate` 로 확인만 한다. `db/schema.sql` 은 현재 스키마를 적어 둔 참고 파일이다.

### 명령

```bash
./gradlew bootRun           # 로컬 실행 (http://localhost:8080)
./gradlew test              # 전체 테스트 — Docker 가 켜져 있어야 한다
./gradlew jacocoTestReport  # 커버리지 (build/reports/jacoco/test/html) — test 가 끝나면 함께 만든다
./gradlew bootJar           # 실행 가능 jar — 테스트와 OpenAPI 스펙 생성을 포함한다
```

로그인은 카카오·구글·애플이 발급한 토큰을 검증하므로, 로컬에서 인증이 필요한 API 를 부르려면 실제 공급자 토큰이 있어야 한다.

API 스펙은 문서 테스트가 만든다. `bootJar` 가 `build/api-spec/openapi3.yaml` 을 jar 에 담고, 그 jar 를 실행하면 Swagger UI(`/api/swagger-ui.html`)가 이 스펙을 보여 준다.

## 아키텍처

### 패키지 구조

Gradle 단일 모듈이고 최상위 패키지는 다섯이다.

| 패키지 | 담는 것 |
| --- | --- |
| `com.fitset.api` | 앱이 부르는 `{대상}Controller` 와 `dto/`(요청·응답 record). 하위 폴더 없이 평평하게 |
| `com.fitset.listener` | 이벤트가 부르는 `{대상}EventListener`. 애너테이션만 갖고 제 서비스에 위임한다 |
| `com.fitset.admin` | 관리자 API 전부 — `controller/`·`service/`·`domain/`·`repository/`·`dto/` |
| `com.fitset.domain` | 바운디드 컨텍스트마다 서비스·엔티티·리포지토리·이벤트·값 객체 |
| `com.fitset.global` | `config/`·`security/`·`error/`·`common/`·`event/`·`infra/` — 설정, 인증, 예외, 공통 타입, 외부 연동 |

```
src/main/java/com/fitset
├── FitsetApplication
├── api/                  RoutineController · WorkoutController · FeedController …
│   └── dto/              CreateRoutineRequest · RoutineDetailResponse …
├── listener/             NotificationEventListener · FeedTimelineEventListener …
├── admin/
│   ├── controller/       AdminExerciseController · AdminReportController …
│   ├── service/          AdminExerciseService · AdminReportService …
│   ├── domain/           AdminAccount · AdminAccessLog · 지표 값 객체
│   ├── repository/       AdminAccountRepository · AdminAccessLogRepository · AdminStatsRepository
│   └── dto/
├── domain/
│   ├── exercise/         종목 카탈로그 — ExerciseService · Exercise · MuscleCategory · EquipmentCategory
│   ├── training/         workout/ · routine/ · recovery/
│   ├── social/           feed/(like/ · timeline/ · reaction/ · detail/) · comment/ · follow/ · block/ · member/
│   ├── user/             profile/ · body/ · option/
│   ├── notification/     알림 · push/
│   ├── auth/             account/ · token/ · consent/
│   ├── ranking/          랭킹 조회 · Redis 랭킹 보드
│   ├── report/           신고
│   └── app/              config/(앱 설정) · mlmodel/(운동 인식 모델 배포 정보)
└── global/
    ├── config/           WebConfig · QuerydslConfig · 필터
    ├── security/         JWT · 로그인 사용자 리졸버 · 관리자 인터셉터
    ├── error/            ErrorCode · 예외 계열 · GlobalExceptionHandler
    ├── common/           BaseEntity · PageQuery · 공통 응답
    ├── event/            UserWithdrawnEvent · UserLoggedOutEvent
    └── infra/            oauth/ · firebase/ · analytics/ · mlmodel/ · media/ · slack/ · sqs/ · client/
```

앱 쪽은 한 기능의 서비스·엔티티·리포지토리가 한 폴더에 함께 있다. `service/`·`repository/` 같은 계층 폴더를 두지 않는다 — 클래스 이름의 접미어가 계층을 알려 준다. 관리자 쪽만 `admin/` 한 곳에 계층별 폴더로 묶었다.

```
api/
├── RoutineController          HTTP 진입점 — 서비스 하나에 위임
└── dto/                       CreateRoutineRequest(toRoutine · exerciseIds) · RoutineDetailResponse(of) …

domain/training/routine/
├── RoutineService             getRoutines · getRoutine · createRoutine · updateRoutine · deleteRoutine
├── Routine · RoutineExercise · RoutineSet      규칙을 가진 엔티티
└── RoutineRepository          엔티티 옆에 둔다
```

### 계층과 규칙

```mermaid
graph LR;
    C["Controller<br/>{대상}Controller"];
    L["EventListener<br/>{대상}EventListener"];
    S["Service<br/>{대상}Service — 공개 메서드 하나 = API 하나 · 트랜잭션 경계"];
    T["DTO<br/>Request.toXxx · Response.from/of"];
    R["Repository · Client<br/>XxxRepository · XxxQueryDslRepository · XxxRedisRepository · XxxClient"];
    E["Entity<br/>규칙 · 불변식"];
    C --> S;
    C --> T;
    L --> S;
    S --> T;
    S --> R;
    S --> E;
    T --> E;
```

| 계층 | 자리 | 하는 일 |
| --- | --- | --- |
| Controller | `api/`·`admin/controller/` | HTTP ↔ `Request`/`Response`, 입력이 비었는지 검증, 서비스에 위임 |
| EventListener | `listener/` | 이벤트를 언제·어떤 순서로 받을지(`@EventListener`·`@TransactionalEventListener`·`@Async`·`@Order`)만 정하고 서비스 메서드 하나에 위임 |
| Service | `domain/{컨텍스트}/`·`admin/service/` | API 마다 공개 메서드 하나 — 흐름과 트랜잭션 경계 |
| DTO | `api/dto/`·`admin/dto/` | 바깥과 주고받는 형태와 그 변환(`toXxx`·`from`·`of`) |
| Repository · Client | `domain/{컨텍스트}/`·`global/infra/` | DB·Redis·외부 공급자 접근 |
| Entity | `domain/{컨텍스트}/` | 값 범위·소유권·상태 규칙. JPA 엔티티가 곧 도메인 모델이다 |

- **서비스 메서드 하나를 읽으면 그 API 의 흐름이 전부 보인다.** 서비스가 리포지토리를 직접 주입하고, 조회 → 검증 → 저장이 메서드 하나에 적힌다.
- **판단은 이름을 가진 자리에 둔다.** 허용·거부·계산은 엔티티 메서드(`routine.verifyOwner`)와 리포지토리 `default` 메서드(`getByIdAndDeletedAtIsNull`)에 있고, 서비스에는 `orElseThrow` 가 남지 않는다.
- **서비스는 서비스를 주입하지 않는다.** 여러 서비스가 같은 조각을 쓰더라도 우선 각 서비스에 적는다. 예외는 피드 조회의 Reader(`HomeTimelineReader`·`FeedCardReader`·`FeedAuthorReader`·`FeedReactionCountReader`·`FeedSummaryReader`)와 연쇄 삭제의 Remover(`FeedRemover`·`CommentRemover`)다.
- **컨트롤러는 자기 서비스에 위임만 한다.** 결과를 합치는 것은 생성 응답(식별자 → 상세)뿐이다.
- **null 은 기본 금지다.** null 일 수 있는 값만 `@Nullable` 로 표기하고, 빌드의 NullAway 가 어긋난 역참조를 오류로 막는다.

### 바운디드 컨텍스트와 의존 방향

`domain` 바로 아래 폴더가 바운디드 컨텍스트다. 컨텍스트 사이 참조는 아래 방향으로만 흐른다.

```mermaid
graph LR;
    auth --> user;
    auth --> app;
    notification --> social;
    notification --> user;
    report --> social;
    report --> user;
    ranking --> social;
    ranking --> user;
    social --> training;
    social --> exercise;
    social --> user;
    training --> exercise;
    training --> user;
    user --> exercise;
```

이 방향은 `BoundedContextArchitectureTest`(ArchUnit)가 빌드에서 강제한다.

| 규칙 | 뜻 |
| --- | --- |
| 컨텍스트 사이에 순환 의존이 없다 | 두 컨텍스트가 서로를 참조하지 않는다 |
| 카탈로그(`exercise`)는 다른 컨텍스트를 모른다 | 종목 데이터는 가장 아래에 있다 |
| 프로필(`user`)은 카탈로그 말고 다른 컨텍스트를 모른다 | |
| 트레이닝은 소셜과 그 위 컨텍스트를 모른다 | 기록을 저장하는 코드는 피드가 있는지 모른다 |
| 소셜은 알림을 모른다 | 좋아요·댓글 코드는 알림이 있는지 모른다 |
| 계정(`auth`)은 소셜·트레이닝·알림을 모른다 | 탈퇴가 다른 컨텍스트의 데이터를 직접 지우지 않는다 |
| 알림과 신고는 트레이닝·카탈로그를 직접 읽지 않는다 | 피드 제목은 소셜의 `FeedSummaryReader` 로 읽는다 |
| 이벤트 리스너는 리포지토리를 직접 쓰지 않는다 | 리스너는 서비스에 위임만 한다 |

같은 컨텍스트 안에서는 서비스가 다른 기능의 리포지토리를 직접 쓴다.

### 이벤트로 이어지는 흐름

아래쪽 컨텍스트는 위쪽 컨텍스트를 참조할 수 없으므로, 위쪽이 해야 할 일은 이벤트로 알린다. 이벤트 record 는 발행하는 쪽 폴더에 있고, 받는 쪽은 `listener/` 의 `{대상}EventListener` 가 받아 제 서비스에 위임한다. `listener/` 폴더 하나를 열면 어떤 이벤트가 언제 처리되는지 전부 보인다.

리스너의 애너테이션이 처리 시점을 정한다.

| 애너테이션 | 처리 시점 | 쓰는 곳 |
| --- | --- | --- |
| `@EventListener` | 발행한 트랜잭션 안에서 바로 | 함께 성공하거나 함께 실패해야 하는 것 — 피드 생성·삭제, 알림 저장, 탈퇴 정리 |
| `@TransactionalEventListener` | 커밋 뒤 | 되돌릴 수 없는 외부 반영 — 캐시 무효화, Redis 반응 수, 타임라인 초기화, 슬랙 알림 |
| `@Async` + `@TransactionalEventListener` | 커밋 뒤, 다른 스레드에서 | 요청을 붙잡지 않아도 되는 것 — 타임라인 fan-out, 푸시 발송, 랭킹 보드 반영 |

운동 기록 하나를 저장하면 다음이 이어진다.

```mermaid
graph TD;
    W["WorkoutService.createWorkout"];
    W -->|"WorkoutRecordedEvent — 같은 트랜잭션"| F["FeedService.createFeed<br/>피드와 fan-out 아웃박스 저장"];
    W -->|"WorkoutChangedEvent — 커밋 뒤 · 비동기"| R["RankingService.updateBoards<br/>이 사용자의 랭킹 보드 점수 갱신"];
    F -->|"FeedCreatedEvent — 커밋 뒤 · 비동기"| T["FeedTimelineService.relayFanOut<br/>팔로워 타임라인에 넣기"];
```

탈퇴는 `AccountService.withdraw` 가 `UserWithdrawnEvent` 를 발행하고, 컨텍스트마다 제 데이터를 같은 트랜잭션에서 지운다. 지우는 순서는 외래 키가 정하므로 리스너의 `@Order` 로 고정한다(알림 → 소셜 → 트레이닝 → 프로필, 마지막에 계정). 테스트 DB 는 엔티티로 만들어 컨텍스트 사이 외래 키가 없으므로, CI 가 `db/schema.sql` 로 만든 스키마에서 `WithdrawalAcceptanceTest` 를 한 번 더 돌려 이 순서를 확인한다.

### 피드 조회 구조

홈 피드는 조회가 쓰기보다 훨씬 잦고, 한 화면을 만들려면 피드·기록·종목 근육·작성자·좋아요 수·댓글 수가 모두 필요하다. 조회 때마다 이것을 전부 조인하지 않도록 네 가지를 미리 만들어 둔다. 모두 Redis 에 두고, **Redis 가 비었거나 닿지 않으면 DB 로 같은 답을 만든다.**

**홈 타임라인 — fan-out on write.** 피드가 생기면 그 피드 id 를 작성자와 팔로워 각자의 타임라인(Redis ZSET `timeline:{userId}`, 최신 100개)에 넣어 둔다. 조회는 내 타임라인에서 id 한 페이지를 읽는 것으로 끝난다.

```mermaid
graph LR;
    A["FeedService.createFeed<br/>피드 + 아웃박스 행을 한 트랜잭션으로 저장"];
    B["FeedTimelineService.relayFanOut<br/>커밋 뒤 SQS 로 보내고 아웃박스 행 삭제"];
    Q[("SQS")];
    C["FeedFanOutListener → FeedTimelineService.fanOut<br/>팔로워 타임라인에 id 추가"];
    D["relayLeftFanOuts<br/>10초 넘게 남은 아웃박스 행을 다시 보낸다"];
    A --> B --> Q --> C;
    D --> Q;
```

- 피드 저장과 "팔로워에게 퍼뜨려야 한다"는 기록(`FeedFanOutOutbox`)을 한 트랜잭션에 넣는다. 커밋 직후 프로세스가 죽어도 아웃박스 행이 남고, 주기 작업 `relayLeftFanOuts` 가 다시 보낸다.
- 팔로워 수만큼 걸리는 쓰기는 요청 스레드가 아니라 SQS 소비 쪽에서 한다. 큐 주소가 없는 환경(로컬·테스트)에서는 같은 프로세스에서 바로 넣는다.
- 타임라인이 없거나 일부만 채워진 사용자는 조회할 때 DB 에서 최신 100개를 읽어 다시 만든다(`HomeTimelineReader`). 100개를 넘는 페이지와 Redis 장애 때는 DB 쿼리로 조회한다.
- 팔로우·언팔로우·차단을 하면 그 사용자의 타임라인을 지워 다음 조회 때 다시 만들게 한다.

**피드 카드·작성자 캐시.** 타임라인에는 id 만 있으므로, 카드 내용(제목·운동 요약·근육)과 작성자(닉네임·프로필 이미지)는 보는 사람과 무관한 모양으로 캐시한다(`feed-card:v1:*`·`feed-author:v1:*`, 하루 보관). `FeedCardReader`·`FeedAuthorReader` 가 캐시에서 읽고 없는 것만 DB 로 만들어 채운다. 기록·피드·프로필이 바뀌면 커밋 뒤 해당 키를 무효화한다. 공개 범위와 무게 숨김처럼 보는 사람에 따라 달라지는 것은 캐시에 넣지 않고 응답을 만들 때 적용한다.

**좋아요·댓글 수 write-back.** 좋아요·댓글이 생길 때마다 `feed` 행의 수를 고치면 인기 있는 피드 한 행에 쓰기가 몰린다. 그래서 수는 Redis 에서 먼저 증감하고(`feed-reaction:count:*`), 1분마다 바뀐 피드의 수만 DB 컬럼에 반영한다(`FeedReactionCountService.flushReactionCounts`). 조회는 Redis 의 수를 읽고 없으면 컬럼을 읽는다. 증감이 유실되더라도 하루 한 번 좋아요·댓글 행을 다시 세어 컬럼을 맞춘다(`reconcileReactionCounts`).

**랭킹 보드.** 주·월 랭킹은 기간 안의 모든 세트를 집계해야 한다. 지금 주·달의 보드를 Redis ZSET 으로 두고, 기록이 바뀐 사용자의 점수만 커밋 뒤 갱신한다(`RankingService.updateBoards`). 5분마다 DB 집계로 보드를 통째로 다시 만들어 어긋남을 바로잡는다(`rebuildBoards`). 보드가 없거나 Redis 가 닿지 않으면 QueryDSL 집계 쿼리로 응답한다.

### 주기 작업

주기 작업은 `@Scheduled` 로 돌리지 않는다. 배포 중에는 새 컨테이너와 옛 컨테이너가 함께 떠 있어 같은 작업이 두 번 돈다. 대신 서비스 메서드를 `Internal{대상}Controller` 의 `/internal/v1/**`(인증 없음)로 열고, 서버의 cron 이 컨테이너 안에서 한 번 부른다. 밖에서 오는 `/internal`·`/actuator` 요청은 앞단 nginx 가 404 로 막는다.

| 경로 | 하는 일 | 운영 주기 |
| --- | --- | --- |
| `POST /internal/v1/feed-fan-out-relays` | 남은 fan-out 아웃박스 다시 보내기 | 1분 |
| `POST /internal/v1/feed-reaction-count-flushes` | 좋아요·댓글 수를 DB 에 반영 | 1분 |
| `PUT /internal/v1/ranking-boards` | 랭킹 보드 재구축 | 5분 |
| `PUT /internal/v1/feed-reaction-counts` | 좋아요·댓글 수 다시 세어 보정 | 하루 |
| `PUT /internal/v1/follower-counts` | 팔로워 수 보정 | 하루 |
| `DELETE /internal/v1/expired-reports` | 접수 1년이 지난 신고 삭제 | 하루 |

## 설계 선택과 그 대가

구조를 정하면서 얻은 것과 치른 것을 함께 적는다.

**서비스가 `api.dto` 의 `Request`·`Response` 를 직접 쓰고, DTO 가 자기 변환을 가진다.**
서비스는 `Request` 를 받아 `Response` 를 돌려주고, 요청 → 엔티티(`request.toRoutine(userId)`)와 조회 결과 → 응답(`RoutineDetailResponse.of(routine, exercises)`)은 DTO 가 한다. 얻는 것은 두 가지다. 서비스 공개 메서드에 흐름만 남아 메서드 하나로 API 를 읽을 수 있고, 매퍼·커맨드 객체 같은 중간 계층이 없어 필드 하나를 더할 때 고칠 파일이 적다. 대가는 `domain` 의 서비스가 `api.dto` 를 참조하고 `api.dto` 가 다시 `domain` 의 엔티티를 참조해, 두 패키지가 서로를 안다는 점이다. 서비스를 HTTP 가 아닌 진입점에서 다시 쓰려면 그 DTO 를 함께 가져가야 하고, 응답 모양이 바뀌면 서비스 테스트도 바뀐다. 엔티티만은 `Request`·`Response` 를 참조하지 않게 지킨다. 2026-10-25 에 유스케이스·`Input`·`Output`·매퍼로 나눈 구조를 써 보았으나 흐름 한 줄에 파일 다섯 개가 걸려 지금 구조로 돌아왔다.

**JPA 엔티티가 곧 도메인 모델이다.**
도메인 모델과 영속성 엔티티를 따로 두고 변환하지 않는다. 변환 코드와 같은 값을 담은 사본이 없는 대신, 도메인 규칙이 JPA 애너테이션·지연 로딩과 같은 클래스에 산다.

**서비스는 서비스를 주입하지 않고, 재사용 계층을 미리 만들지 않는다.**
같은 조회 몇 줄이 여러 서비스에 반복되는 것을 받아들인다. 대신 API 하나를 고칠 때 다른 API 가 함께 바뀌지 않는다. 반복이 실제로 문제를 일으킨 곳만 떼어 냈다 — 같은 삭제 순서를 세 서비스가 각자 적어 외래 키 오류가 났던 연쇄 삭제(`FeedRemover`·`CommentRemover`)와, 타임라인·캐시 절차가 서비스의 흐름을 가리던 피드 조회(Reader)다.

**컨텍스트 사이를 이벤트로 잇는다.**
트레이닝이 소셜을, 소셜이 알림을 모르게 되어 의존이 한 방향으로 유지된다. 대가는 "기록을 저장하면 무슨 일이 일어나는가"가 `WorkoutService` 한 파일에서 보이지 않는다는 점이다. 리스너를 `listener/` 한 폴더에 모으고 리스너에는 위임만 두어, 이벤트를 따라가는 길을 한 곳으로 줄였다.

**Redis 를 주 저장소가 아니라 다시 만들 수 있는 사본으로 쓴다.**
타임라인·카드 캐시·반응 수·랭킹 보드는 모두 DB 에서 다시 만들 수 있고, Redis 장애 때는 DB 로 응답한다. 대가는 같은 조회에 경로가 둘씩 있다는 점과, 반응 수·랭킹이 짧은 시간 동안 DB 와 다를 수 있다는 점이다. 주기 작업이 이 차이를 바로잡는다.

**단일 모듈이다.**
2026-10-31 에 Gradle 멀티모듈을 한 모듈로 합쳤다. 빌드가 단순하고 기능 하나를 고치려고 모듈을 오가지 않는다. 대신 모듈 경계가 막아 주던 의존을 컴파일러가 막지 않으므로, 컨텍스트 사이 의존은 ArchUnit 테스트가 대신 막는다.

## 테스트

테스트는 대상 클래스와 같은 패키지에 둔다. 종류는 클래스 이름이 말한다.

```
src/test/java/com/fitset
├── BoundedContextArchitectureTest   컨텍스트 의존 규칙(ArchUnit)
├── api/                    인수 — @SpringBootTest + MockMvc           {기능}AcceptanceTest
│   │                       문서 — 서비스 목 + REST Docs               {대상}ApiDocumentTest
│   └── dto/                요청 계약(Validator)                       XxxRequestTest
├── admin/                  관리자 — controller/(인수·문서) · service/ · domain/ · repository/ · dto/
├── domain/<컨텍스트>/       엔티티·값 객체 단위                         XxxTest
│                           서비스 단위 — 리포지토리 목                 {대상}ServiceTest
│                           리포지토리 슬라이스 — @DataJpaTest          XxxRepositoryTest
│                           Redis 저장소 — Redis 컨테이너               XxxRedisRepositoryTest
├── fixture/<도메인>/        요청 record·엔티티를 만드는 픽스처           XxxFixture
└── global/                 설정 · 인증 · 예외 핸들러 · 외부 연동 단위
```

- 로직은 스프링을 띄우지 않는 단위 테스트로 두껍게, 흐름은 인수 테스트로 얇게 검증한다. 실패 분기는 단위 테스트가 덮고, 인수 테스트에는 인증·검증 연결·롤백·여러 API 시나리오처럼 컨텍스트를 띄워야 보이는 것만 둔다.
- DB 를 쓰는 테스트는 운영과 같은 MySQL 8.4 컨테이너에서 돈다. 내장 DB 로 바꾸지 않는다.
- 문서 테스트는 응답 필드를 적어 둔 목록과 실제 응답을 대조한다. 어긋나면 실패하므로 API 스펙이 코드와 달라질 수 없다.
- 클래스·메서드 이름은 영어, 설명은 `@DisplayName` 한글 문장이다.

## 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | Controller·Service·Domain·Repository 계층별 규칙, Request·Response DTO, 예외·에러 코드 |
| [테스트 컨벤션](docs/test-conventions.md) | 단위·인수·문서 테스트, 리포지토리 슬라이스, 픽스처·시드 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙·라벨 |
| [ERD](docs/erd.dbml) | 테이블 구조(DBML) |
