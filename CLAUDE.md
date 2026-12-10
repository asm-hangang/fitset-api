# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.
스택: Spring Boot 4.1 · Java 25 · JPA · base package `com.fitset`.

## 규약 문서

작업 전 해당 규약을 따른다.

- [API 기본 규약](docs/api-conventions.md) — 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답
- [코드 컨벤션](docs/code-conventions.md) — Controller/Facade/Service/Domain/Repository 계층별 규칙, 예외·에러코드, Request·Response DTO, 응답 형식
- [테스트 컨벤션](docs/test-conventions.md) — 단위·인수 테스트 전략, 영문 식별자 + `@DisplayName` 한글 문장, 단위만 `@Nested`("~할 때")
- [Git 컨벤션](docs/git-conventions.md) — 브랜치 전략(develop 작업·main prod)·커밋 메시지·PR 규칙·라벨 체계
- [결정 기록](docs/decisions/README.md) — 규칙이 왜 이렇게 됐는지와 버린 안. 규칙을 바꾸기 전에 읽는다

## 작업 흐름

작업은 항상 이 순서로 진행한다. 중간을 건너뛰지 않는다.

1. **develop 동기화** — `git switch develop && git pull`. 항상 최신 `develop` 에서 시작한다.
2. **이슈 생성** — 본문은 이슈 템플릿(`.github/issue_template.md`)을 따라 `## 문제` 하나만 쓴다. 변경 방향·구현 세부는 넣지 않는다(그건 PR 이 할 말이다). `type:` 1개 + `in:` 최대 2개 라벨, 어사이니, 프로젝트(`fitset`)를 지정한다.
3. **브랜치 생성** — `{type}/{이슈번호}-{영문 kebab-case}`. 예: `fix/102-equipment-not-found`.
4. **PR 생성** — 제목은 커밋 규칙과 같은 형식(이슈 번호·Jira 키를 제목에 덧붙이지 않는다), 본문은 PR 템플릿. 관련 이슈는 **`Closes #N`** 으로 적어 실제 연결이 걸리게 한다. 어사이니·라벨·프로젝트(`fitset`)를 이슈와 같게 지정한다.
5. **리뷰** — 리뷰어를 지정한다. 리뷰 반영 커밋도 같은 브랜치에 쌓는다.
6. **CI** — PR 의 CI 가 green 인 것을 확인한다. 빨간 상태로 머지하지 않는다.
7. **머지** — Squash and merge. 머지 후 토픽 브랜치는 삭제한다.
8. **dev 배포** — `develop` 머지로 CD(`.github/workflows/cd.yml`)가 돈다. dev 도 prod 와 같은 서버(EC2 한 대, docker compose)에 `api-dev` 컨테이너로 뜬다(2026-11-25 이전). CD 는 arm64 이미지를 ECR `fitset-api` 에 올리고(태그=커밋 SHA) 이미지 태그(SSM `/fitset/dev/deploy/api-tag`)를 바꾼 뒤 서버의 배포 스크립트를 실행한다 — 새 컨테이너가 헬스체크를 통과해야 옛 컨테이너가 내려가고, 뜨지 못하면 옛 버전이 그대로 받는다. 앱 API 와 관리자 API(`/api/v1/admin/**`)가 같은 jar·같은 컨테이너에서 뜬다. 환경변수·nginx·크론은 `asm-hangang/fitset-platform` 의 `ec2/compose/` 에서 고친다. 비밀값은 SSM `/fitset/dev/*` 에 넣고 `ec2/compose/up.sh`·`docker-compose.yml` 에 더한다. dev DB 는 prod 와 같은 MySQL 컨테이너의 `fitset_dev` 데이터베이스다. 배포본은 `https://api-dev.fitset.kro.kr`. Redis(닉네임 선점·홈 피드 타임라인 `timeline:{userId}`·피드 카드/작성자 캐시 `feed-card:v1:*`·`feed-author:v1:*`·좋아요/댓글 수 `feed-reaction:*`·랭킹 보드 `ranking:workout-{volume,duration}:*`)는 dev 는 prod 와 같은 Redis 컨테이너의 1번 DB(`SPRING_DATA_REDIS_DATABASE=1`), prod 는 같은 EC2 의 Redis 컨테이너(`fitset-platform` `ec2/compose/docker-compose.yml`). 홈 피드 fan-out 큐는 SQS `fitset-{dev,prod}-feed-fan-out`(+`-dlq`, `fitset-platform` 의 `ec2/compose/versions.env`, 권한은 `ec2/terraform`).
9. **prod 배포** — `develop` → `main` PR 을 일반 머지(merge commit, squash 금지)한 뒤, CD 를 `main` 에서 수동 실행한다(`main` 머지만으로는 배포되지 않는다). prod 는 EC2 한 대(docker compose, arm64, `api.fitset.kro.kr`)다(2026-11-25 이전). CD 는 arm64 이미지를 ECR 에 올리고 이미지 태그(SSM `/fitset/prod/deploy/api-tag`)를 바꾼 뒤 서버의 배포 스크립트를 실행한다 — 새 컨테이너가 헬스체크를 통과해야 옛 컨테이너가 내려가므로 끊기지 않고, 뜨지 못하면 옛 버전이 그대로 받는다. 환경변수·nginx·크론·Redis(같은 서버의 컨테이너)는 `asm-hangang/fitset-platform` 의 `ec2/compose/` 에서 고친다. 비밀값은 SSM `/fitset/prod/*`. 계정·서버 식별자는 이 저장소에 적지 않고 `fitset-platform` 문서에 둔다. **스키마가 바뀌는 변경은 배포 전에 해당 환경 DB 에 직접 적용해 둔다** — 부팅 시 스키마 자동 실행은 없고 `ddl-auto: validate` 가 컬럼 불일치를 부팅 실패로 막는다. `src/main/resources/db/schema.sql` 은 현재 스키마를 적어 두는 참고 파일이지 적용 수단이 아니므로 함께 갱신한다.

## 핵심 요약

- 응답은 DTO 그대로(목록은 `items`, 페이지는 `items`+`hasNext`) / 실패는 `code`·`message`·`details`.
- 식별자는 시퀀셜 UUID(`@UuidGenerator` TIME), JSON 키는 camelCase.
- Gradle 단일 모듈, 최상위 패키지는 셋이고 그 아래는 도메인 한 단계 + 계층 폴더다(하위 도메인을 두지 않는다). `com.fitset.core.{도메인}`(앱 API — 바운디드 컨텍스트 `exercise`·`training`·`social`·`user`·`notification`·`auth`·`ranking`·`report`·`app`) · `com.fitset.admin.{도메인}`(`/api/v1/admin/**` 전부 — `auth`·`user`·`exercise`·`social`·`report`·`app`·`metrics`) · `com.fitset.global`(`config`·`security/{token,web}`·`exception/{code,handler}`·`common`·`infra/{media,firebase,slack,client}` — 여러 도메인이 함께 쓰는 외부 연동만). 도메인 아래 계층 폴더는 `controller/`·`facade/`(선택적, 외부 I/O 와 DB 트랜잭션을 분리할 때만)·`service/`(`@Service` 만)·`dto/`·`listener/`·`domain/`(엔티티·enum·값 객체)·`repository/`(JPA·QueryDSL·Redis)·`event/`·`infra/`(그 도메인만 쓰는 외부 연동과 그 설정 — 소셜 로그인은 `core/auth/infra/`, 푸시는 `core/notification/infra/`) 이고 클래스 이름의 접미어로 정한다(`LayerArchitectureTest` 가 이름·위치·주입 규칙을 검사한다). 컨트롤러·파사드·리스너·DTO 는 주 도메인에 둔다(`NotificationEventListener` → `core/notification/listener/`, `InternalReportController` → `admin/report/controller/`). 설정 클래스는 `@Configuration` 으로 컴포넌트 스캔되고, 설정이 쓰는 빈은 `@Component` 없이 그 설정이 `@Import` 한다. 앱·관리자가 한 jar·한 컨테이너다.
- 계층은 **3계층 + 외부 I/O 분리용 선택적 파사드**다(`{대상}Controller` → (`{대상}Facade` →) `{대상}Service` → `repository`).
  - 기능은 `Controller`/`EventListener` → `Service` → `Repository` 3계층으로 두고, 교차 도메인 조합만을 위해 파사드를 만들지 않는다(`ExerciseController` → `ExerciseService`, `RoutineController` → `RoutineService`).
  - **서비스는 필요한 도메인의 리포지토리를 직접 주입한다.** 다른 도메인의 데이터가 필요하면 그 도메인의 리포지토리를 주입해 서비스 안에서 조합한다(`RoutineService` → `ExerciseRepository`, `MemberService` → `UserProfileRepository`·`WorkoutRepository`, `AdminUserService` → `core` 리포지토리 여럿). 컨텍스트 사이 의존 방향만 `BoundedContextArchitectureTest` 가 강제한다.
  - **파사드는 Redis·외부 HTTP(OAuth·Apple·Kakao·FCM) 호출과 DB 트랜잭션을 분리해야 할 때만 둔다**(`AccountFacade`, `ProfileFacade`, `FeedFacade`, `PushFacade`, `WorkoutFacade` 의 상세 조회 — 2026-12-10 강인화 결정). 외부 I/O 가 섞여도 DB 쪽이 트랜잭션이 필요 없는 읽기 쿼리뿐이면 파사드 없이 서비스가 직접 조합하고 그 메서드에는 `@Transactional` 을 두지 않는다(`RankingService` — Redis 보드와 집계 쿼리). 파사드는 서비스만 주입하고(리포지토리·컨트롤러·다른 파사드 주입 금지, `LayerArchitectureTest` 가 검사한다), 외부 I/O 가 섞인 파사드 메서드는 `@Transactional` 을 두지 않아 외부 I/O 중 DB 커넥션을 점유하지 않는다. 파사드가 있는 컨트롤러의 나머지 API 는 파사드가 서비스에 그대로 위임한다.
  - feature 마다 서비스는 하나이고(API·이벤트·주기 작업을 호출 경로로 나누지 않아 `{대상}EventService` 를 두지 않는다. 한 도메인에 feature 가 여럿이면 그 도메인의 `service/` 에 나란히 둔다 — 소셜의 `FeedService`·`FeedLikeService`·`FeedTimelineService`·`FeedCardService`·`FeedAuthorService`·`FeedReactionCountService` …, 알림의 `NotificationService`·`PushService`. dev 프로필에서만 뜨는 테스트 로그인도 feature 하나라 `TestLoginService` 로 둔다), DB 를 쓰는 메서드마다 `@Transactional`(Redis·외부 호출만 하는 메서드는 없음), 리포지토리를 직접 주입한다.
  - 인자는 로그인 사용자·경로 변수·쿼리 파라미터를 각각, 페이지는 컨트롤러가 만든 `PageQuery.of(page, limit)` 하나, 본문은 `Request` 하나로 받고 `Response` 를 돌려준다.
  - 이벤트 리스너는 서비스 메서드가 아니라 위임하는 서비스·파사드가 있는 도메인의 `listener/` 에 `{대상}EventListener`(`@Component`)로 둔다. 리스너는 리포지토리를 주입하지 않는다(ArchUnit 이 막는다). 리스너는 컨트롤러 같은 진입점이라 `@EventListener`·`@TransactionalEventListener`·`@Async`·`@Order` 만 달고 이벤트에서 값을 꺼내 제 서비스 또는 파사드 메서드 하나에 위임한다(`NotificationEventListener.notifyFeedLiked(FeedLikedEvent)` → `NotificationService.notifyFeedLiked(feed, likerId)`, `FeedRemovalEventListener.deleteAllOf(UserWithdrawnEvent)` → `FeedService.deleteAllOf(userId)`). 서비스·파사드는 이벤트 record 가 아니라 값을 받는다.
  - 주기 작업은 서비스 또는 파사드 메서드다(`AdminReportService.purgeExpiredReports`, `RankingService.rebuildBoards`). 주기 작업은 `@Scheduled` 대신 `Internal{대상}Controller` 의 `/internal/v1/**`(인증 없음, 밖에서 오는 요청은 nginx 가 404)를 서버의 cron(`fitset-platform` 의 `ec2/compose/crontab`)이 컨테이너 안에서 한 번 부른다.
  - 컨트롤러는 자기 서비스 또는 파사드 하나를 주입해 위임만 하고, 생성 응답(식별자 → 상세)만 같은 서비스·파사드의 두 메서드를 합친다(`WorkoutController.createWorkout` → `WorkoutFacade.createWorkout`·`getWorkout`).
  - 서비스는 다른 서비스나 파사드를 주입하지 않고, `service/` 아래에는 `@Service`(`*Service`)만 둔다 — Reader·Remover·`TokenIssuer` 같은 `@Component` 보조 계층을 두지 않는다(`LayerArchitectureTest` 가 막는다). 연쇄 삭제(`FeedService`, `CommentService`)와 토큰 발급(`TokenService`)은 도메인 서비스가 직접 맡고, 같은 절차가 필요한 다른 서비스(`AdminContentService` 의 연쇄 삭제, `TestLoginService` 의 토큰 발급)는 리포지토리로 같은 순서를 직접 적는다. 다른 컨텍스트의 일이 끝나 콘텐츠를 지워야 하면 리포지토리를 주입해 순서를 복사하지 않고 이벤트를 발행해 소유 서비스가 지우게 한다(신고 해결 — `AdminReportService` 가 `FeedReportResolvedEvent`·`CommentReportResolvedEvent` 를 발행하고 `FeedService.deleteReportedFeed`·`CommentService.deleteReportedComment` 가 지운다, 2026-12-10 강인화 결정).
  - 없으면 예외인 조회·존재·차단 확인은 리포지토리 `default`(`getXxx`·`verifyExistsByXxx`·`blockRepository.verifyNotBlockedBetween`, `NOT_FOUND` 가 아닌 코드도 — `getByTokenValue`) 로 두고 서비스에 `orElseThrow` 를 남기지 않는다. 유스케이스·매퍼도 두지 않는다.
  - 서비스·파사드가 같은 도메인 `dto/` 의 `Request`·`Response` 를 쓰는 것은 허용한다. 관리자 쪽도 같은 규칙을 따른다 — `admin/{도메인}/service/` 가 필요한 `admin`·`core` 리포지토리를 직접 주입해 조합한다. `core` 는 `admin` 을 참조하지 않고, `global` 은 `core`·`admin` 을 모른다(관리자 접속기록 인터셉터만 예외, ArchUnit 이 막는다).
- 컨텍스트 사이 의존은 `BoundedContextArchitectureTest`(ArchUnit)가 `com.fitset.core.{컨텍스트}` 단위로 막는다. 진입점인 `controller`·`facade`·`dto` 에서 나가는 의존은 검사하지 않는다(`WorkoutFacade` → 소셜·프로필·종목 서비스, `CreateWorkoutRequest` → `FeedVisibility`). 순환 금지, 트레이닝 서비스·도메인은 소셜을 모르고(피드 생성·삭제는 `WorkoutRecordedEvent`·`WorkoutDeletedEvent`), 소셜 서비스·도메인은 알림을 모른다(`FeedDeletingEvent`·`CommentDeletingEvent`).
- 탈퇴는 `UserWithdrawnEvent` 를 동기로 발행하고 컨텍스트마다 자기 데이터를 지운다. 순서는 FK 가 정한다(`UserWithdrawnEvent` 의 `*_ORDER`: 알림 → 소셜 → 트레이닝 → 프로필, 마지막에 계정). 새 사용자 FK 테이블은 그 컨텍스트의 서비스·파사드의 탈퇴 메서드(`{대상}Service.deleteAllOf`, 푸시 토큰은 `PushFacade.deletePushTokens`)에 더하고, 순서(`@Order`)는 리스너(`{대상}EventListener.deleteAllOf`)가 가진다. 테스트 DB 는 엔티티로 만들어 애그리거트 사이 FK 가 없으므로 이 순서는 일반 테스트로 잡히지 않고, CI 가 `schema.sql` 로 `WithdrawalAcceptanceTest` 를 따로 돌려 잡는다.
- JPA 엔티티가 곧 도메인 모델(`domain/`, `Entity` 접미어 없음). 같은 값의 record 사본 금지.
- DTO 는 그 DTO 를 쓰는 서비스·파사드가 있는 도메인의 `dto/` 에 `{동작}{대상}Request`·`{동작}{대상}Response`(생성)·`{대상}DetailResponse`·`{대상}ListResponse` record 로 두고, 중첩 record 는 `Inner` 없이 `{내용}Request`·`{내용}Response` 로 응답 모양대로 중첩해 바깥 이름을 붙여 부른다(`RoutineDetailResponse.ExerciseResponse`, API 끼리 공유 없음 — 같은 서비스·파사드의 두 조회가 같은 모양이면 `ListResponse` 하나는 허용). **DTO 가 자기 변환을 가진다** — `Request.toRoutine(userId)`·`toWorkout(userId, clientId)`·조회 키 `exerciseIds()`, `Response.from(routine)`(하나에서)·`of(routine, exercises, mediaProperties)`(여럿을 맞물려; 맵·private static `toXxx`·`nicknameOf` 는 `of` 안). 서비스·파사드에는 `new XxxResponse` 가 없고 흐름만 남는다. 의미는 지역 변수 이름으로 드러내고, **public 메서드의 추상화 수준을 높게 유지한다** — 스트림 가공·키 추출·하위 조합 절차는 이름 있는 private 헬퍼로 분리해 공개 메서드만 읽어도 API 흐름이 한눈에 보이게 적는다. 인자는 쓰는 값만 받는다. 재전송 판단은 `findXxx(...).orElse(null)` 로 받아 있으면 조기 반환하고 없을 때의 흐름을 이어 적는다. 검증 애너테이션은 비었는지(`@NotNull`·`@NotBlank`·`@NotEmpty`)만 걸고, 값 범위·개수 상한은 도메인이 `INVALID_REQUEST` 로 막는다.
- null 은 기본 금지, null 일 수 있는 값만 JSpecify `@Nullable`(`private @Nullable Instant readAt`, 중첩 타입은 `WorkoutDetailResponse.@Nullable FeedResponse`). 빌드의 NullAway(`AnnotatedPackages=com.fitset`, main 만)가 오류로 막는다. 선택 쿼리 파라미터는 `@RequestParam @Nullable`, 반드시 있는 `toMap` 키는 `requireNonNull(map.get(key))`.
- 예외는 `FitsetErrorResponseException` 계열(`FitsetClientErrorException`·`FitsetServerErrorException`)로 통일, 변환은 `@RestControllerAdvice`. 기동 실패는 `FitsetInitializationException`(`InitializationErrorCode`). 4xx 는 warn·5xx 는 error 로그.
- 커밋: `{영문 type}: {한글 설명} (FIT-xx)`. develop 단일 브랜치 + Squash merge.
- 이슈·PR 은 어사이니·라벨(`type:` 1개 + `in:` 최대 2개)·프로젝트(`fitset`)를 항상 지정. 이슈 본문은 `## 문제` 하나만.
- 프로덕션 코드에 주석을 달지 않는다(테스트 컨벤션 주석만 예외).
