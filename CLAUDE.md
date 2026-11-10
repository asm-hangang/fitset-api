# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.
스택: Spring Boot 4.1 · Java 25 · JPA · base package `com.fitset`.

## 규약 문서

작업 전 해당 규약을 따른다.

- [API 기본 규약](docs/api-conventions.md) — 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답
- [코드 컨벤션](docs/code-conventions.md) — Controller/Service/Domain/Repository 계층별 규칙, 예외·에러코드, Request·Response DTO, 응답 형식
- [테스트 컨벤션](docs/test-conventions.md) — 단위·인수 테스트 전략, 영문 식별자 + `@DisplayName` 한글 문장, 단위만 `@Nested`("~할 때")
- [Git 컨벤션](docs/git-conventions.md) — 브랜치 전략(develop 작업·main prod)·커밋 메시지·PR 규칙·라벨 체계

## 작업 흐름

작업은 항상 이 순서로 진행한다. 중간을 건너뛰지 않는다.

1. **develop 동기화** — `git switch develop && git pull`. 항상 최신 `develop` 에서 시작한다.
2. **이슈 생성** — 본문은 이슈 템플릿(`.github/issue_template.md`)을 따라 `## 문제` 하나만 쓴다. 변경 방향·구현 세부는 넣지 않는다(그건 PR 이 할 말이다). `type:` 1개 + `in:` 최대 2개 라벨, 어사이니, 프로젝트(`fitset`)를 지정한다.
3. **브랜치 생성** — `{type}/{이슈번호}-{영문 kebab-case}`. 예: `fix/102-equipment-not-found`.
4. **PR 생성** — 제목은 커밋 규칙과 같은 형식(이슈 번호·Jira 키를 제목에 덧붙이지 않는다), 본문은 PR 템플릿. 관련 이슈는 **`Closes #N`** 으로 적어 실제 연결이 걸리게 한다. 어사이니·라벨·프로젝트(`fitset`)를 이슈와 같게 지정한다.
5. **리뷰** — 리뷰어를 지정한다. 리뷰 반영 커밋도 같은 브랜치에 쌓는다.
6. **CI** — PR 의 CI 가 green 인 것을 확인한다. 빨간 상태로 머지하지 않는다.
7. **머지** — Squash and merge. 머지 후 토픽 브랜치는 삭제한다.
8. **dev 배포** — `develop` 머지로 CD(`.github/workflows/cd.yml`)가 돈다. 이미지 하나를 ECR `fitset-api` 저장소에 올리고(태그=커밋 SHA) EKS 클러스터 `fitset` 의 `fitset-dev` 네임스페이스에 `kubectl apply -k deploy/k8s/overlays/dev` 로 배포한 뒤 `fitset-api` 롤아웃을 기다린다(실패 시 자동 롤백). 앱 API 와 관리자 API(`/api/v1/admin/**`)가 같은 jar·같은 파드에서 뜬다. 매니페스트는 `deploy/k8s/`(Kustomize base·overlay)에서만 고친다. 비밀값은 SSM `/fitset/dev/*` 를 ExternalSecret 이 가져온다 — 새 환경변수가 비밀이면 SSM 에 넣고 `overlays/dev/externalsecret.yaml` 에, 아니면 `overlays/dev/patch-deployment.yaml` 에 더한다. 클러스터·공용 구성요소는 `asm-hangang/fitset-platform` 레포에 있다. 배포본은 `https://api-dev.fitset.kro.kr`. Redis(닉네임 선점·홈 피드 타임라인 `timeline:{userId}`·피드 카드/작성자 캐시 `feed-card:v1:*`·`feed-author:v1:*`·좋아요/댓글 수 증감 `feed-reaction:{delta}:*`·랭킹 보드 `ranking:workout-{volume,duration}:*`)는 dev 는 `overlays/dev/redis.yaml` 의 클러스터 안 파드(`REDIS_HOST=redis`), prod 는 ElastiCache `fitset-prod-redis`(`overlays/prod/patch-deployment.yaml` 의 `REDIS_HOST`). 홈 피드 fan-out 큐는 SQS `fitset-{dev,prod}-feed-fan-out`(+`-dlq`, 각 overlay 의 `FEED_FAN_OUT_QUEUE_URL`, 권한은 `fitset-platform` 의 API 역할 정책).
9. **prod 배포** — `develop` → `main` PR 을 일반 머지(merge commit, squash 금지)한 뒤, CD 를 `main` 에서 수동 실행한다(`main` 머지만으로는 배포되지 않는다). 매니페스트는 `deploy/k8s/overlays/prod`(네임스페이스 `fitset-prod`, dev·ml 과 같이 쓰는 `shared` 노드그룹, `api.fitset.kro.kr`), 비밀값은 SSM `/fitset/prod/*`. **스키마가 바뀌는 변경은 배포 전에 해당 환경 DB 에 직접 적용해 둔다** — 부팅 시 스키마 자동 실행은 없고 `ddl-auto: validate` 가 컬럼 불일치를 부팅 실패로 막는다. `src/main/resources/db/schema.sql` 은 현재 스키마를 적어 두는 참고 파일이지 적용 수단이 아니므로 함께 갱신한다.

## 핵심 요약

- 응답은 DTO 그대로(목록은 `items`, 페이지는 `items`+`hasNext`) / 실패는 `code`·`message`·`details`.
- 식별자는 시퀀셜 UUID(`@UuidGenerator` TIME), JSON 키는 camelCase.
- Gradle 단일 모듈, 패키지는 넷. `com.fitset.api`(앱 API 컨트롤러 + `dto/`, 평평하게) · `com.fitset.admin`(`/api/v1/admin/**` 전부 — `controller/`·`service/`·`domain/`(관리자 엔티티)·`repository/`·`dto/`) · `com.fitset.domain.{컨텍스트}`(앱 서비스·엔티티·리포지토리·이벤트가 한 폴더, 바로 아래가 바운디드 컨텍스트 — `exercise`·`training`(`workout`·`routine`·`recovery`)·`social`·`user`·`notification`·`auth`·`ranking`·`report`·`app`(`config`·`mlmodel`)) · `com.fitset.global`(`config`·`security`·`error`·`common`·`infra/{oauth,firebase,analytics,mlmodel,media,slack,sqs,client}`). 설정 클래스는 `@Configuration` 으로 컴포넌트 스캔되고, 설정이 쓰는 빈은 `@Component` 없이 그 설정이 `@Import` 한다. 앱·관리자가 한 jar·한 파드다.
- 계층은 `{대상}Controller` → `{대상}Service` → (`{대상}Reader`·`{대상}Writer`) → `repository`. feature(하위 패키지)마다 서비스 하나를 기본으로 하고(의존이 많은데 공개 메서드끼리 나눠 쓰는 의존이 적으면 쪼갠다 — `FeedService`·`FeedDetailService`·`FeedLikeService`, `LoginService`·`TokenService`), 공개 메서드 하나가 API 하나(`getRoutines`·`createRoutine`·`deleteRoutine`, 관리자는 `Admin{대상}Service`), 메서드마다 `@Transactional`, 리포지토리를 직접 주입한다. 인자는 로그인 사용자·경로 변수·쿼리 파라미터를 각각, 페이지는 컨트롤러가 만든 `PageQuery.of(page, limit)` 하나, 본문은 `Request` 하나로 받고 `Response` 를 돌려준다. 이벤트 리스너·주기 작업도 서비스 메서드(`NotificationEventService.notifyFeedLiked`·`AdminReportService.purgeExpiredReports`). 주기 작업은 `@Scheduled` 대신 `Internal{대상}Controller` 의 `/internal/v1/**`(인증 없음, ALB 가 404)를 k8s CronJob(`deploy/k8s/base/cronjob.yaml`)이 한 번 부른다. 컨트롤러는 자기 서비스 하나를 주입해 위임만 하고, 생성 응답(식별자 → 상세)만 같은 서비스의 두 메서드를 합친다(기록 상세는 권한이 피드 공개 범위를 따라 `FeedDetailService.getWorkout` 이 제공하므로 `WorkoutController` 만 `WorkoutService`·`FeedDetailService` 둘을 주입한다). 서비스는 서비스를 주입하지 않는다. 둘 이상의 서비스가 같이 쓰는 판단 붙은 조회·묶음 쓰기와 다른 컨텍스트 서비스가 쓰는 읽기 조립(`WorkoutDetailReader`)만 재사용 컴포넌트(`@Component`, 읽기 `{대상}Reader`·쓰기 `{대상}Writer`·그 밖은 역할 명사 — `FeedReader.readVisible`·`FeedWriter.delete`·`TokenIssuer`)로 빼고, 쓰는 서비스가 하나면 그 서비스의 private 메서드로 둔다. 이름 붙은 호출을 차례로 부르기만 하면 빼지 않는다(조회 + `verifyOwner` 는 각 메서드에), 없으면 예외인 조회·존재 확인은 리포지토리 `default`(`getXxx`·`verifyExistsByXxx`, `NOT_FOUND` 가 아닌 코드도 — `getByTokenValue`) 로 두고 서비스에 `orElseThrow` 를 남기지 않는다. Reader·Writer 를 모든 서비스 아래 계층으로 깔지 않고, 유스케이스·매퍼도 두지 않는다. 모든 도메인이 이 구조를 따른다(2026-10-31 전환 완료). 컨트롤러는 `api/`·`admin/` 바로 아래에 평평하게, 앱 서비스는 제 엔티티가 사는 `domain/{도메인}/` 에 엔티티·리포지토리와 함께 두고 `service/`·`repository/` 폴더를 만들지 않는다. 예외는 관리자 쪽 `admin/` 과, 파일이 많아 `service/`(서비스·Reader·Writer)·`domain/`(엔티티·값·이벤트)·`repository/` 로 나눈 `social/feed`·`training/workout`·`ranking` 이다(컨트롤러는 그대로 `api/`). 재사용 컴포넌트는 서비스와 같은 폴더에 둔다(`domain/social/feed/service/FeedReader`). 서비스가 `api.dto`·`admin.dto` 의 `Request`·`Response` 를 쓰는 것은 허용한다. 엔티티가 많은 `social`(`feed`·`comment`·`follow`·`block`·`member`)·`user`(`profile`·`body`·`option`)·`auth`(`account`·`token`·`consent`)와 `exercise`(종목은 바로 아래, `muscle`·`equipment` 만 분리)만 하위 패키지로 나눈다. 관리자 서비스(`Admin{대상}Service`)는 도메인 폴더가 아니라 `admin/service/` 에 둔다.
- 컨텍스트 사이 의존은 `BoundedContextArchitectureTest`(ArchUnit)가 막는다. 순환 금지, 트레이닝은 소셜을 모르고(피드 생성·삭제는 `WorkoutRecordedEvent`·`WorkoutDeletedEvent`), 소셜은 알림을 모르고(`FeedDeletingEvent`·`CommentDeletingEvent`), 알림·신고는 트레이닝·카탈로그 대신 `FeedSummaryReader` 를 읽는다. 같은 컨텍스트 안은 리포지토리를 직접 쓴다. 팔로워 수(`user_profile.follower_count`)만 소셜이 직접 갱신한다.
- 탈퇴는 `UserWithdrawnEvent` 를 동기로 발행하고 컨텍스트마다 자기 데이터를 지운다. 순서는 FK 가 정한다(`UserWithdrawnEvent` 의 `*_ORDER`: 알림 → 소셜 → 트레이닝 → 프로필, 마지막에 계정). 새 사용자 FK 테이블은 그 컨텍스트의 탈퇴 리스너에 더한다. 테스트 DB 는 엔티티로 만들어 애그리거트 사이 FK 가 없으므로 이 순서는 일반 테스트로 잡히지 않고, CI 가 `schema.sql` 로 `WithdrawalAcceptanceTest` 를 따로 돌려 잡는다.
- JPA 엔티티가 곧 도메인 모델(`domain/`, `Entity` 접미어 없음). 같은 값의 record 사본 금지.
- DTO 는 진입점(`api`·`admin`)의 `dto/` 에 `{동작}{대상}Request`·`{동작}{대상}Response`(생성)·`{대상}DetailResponse`·`{대상}ListResponse` record 로 두고, 중첩 record 는 `Inner` 없이 `{내용}Request`·`{내용}Response` 로 응답 모양대로 중첩해 바깥 이름을 붙여 부른다(`RoutineDetailResponse.ExerciseResponse`, API 끼리 공유 없음 — 같은 서비스의 두 조회가 같은 모양이면 `ListResponse` 하나는 허용). **DTO 가 자기 변환을 가진다** — `Request.toRoutine(userId)`·`toWorkout(userId, clientId)`·조회 키 `exerciseIds()`, `Response.from(routine)`(하나에서)·`of(routine, exercises, mediaProperties)`(여럿을 맞물려; 맵·private static `toXxx`·`nicknameOf` 는 `of` 안). 서비스에는 `new XxxResponse` 가 없고 흐름만 남는다. 의미는 지역 변수 이름으로 드러낸다 — 의존 객체(리포지토리·재사용 컴포넌트·클라이언트)에서 가져온 값과 stream 으로 뽑은 조회 키는 지역 변수로 받고, 접근자·정적 팩토리·`Instant.now()` 는 호출 인자에 바로 넣는다(두 번 이상 쓰면 변수). 공개 메서드만 읽어도 API 가 보이게 적는다. 한 번만 쓰는 stream·삼항·짧은 분기·삭제 묶음은 공개 메서드에 두고, private 메서드는 두 곳 이상에서 쓰거나(`audienceOf`), 합치면 흐름이 끊기는 독립 단계이거나(`buildFeedCards`), `try/catch` 같은 다른 관심사를 감쌀 때(`prepareTimeline`)만 둔다. 인자는 쓰는 값만 받는다. 재전송 판단은 `findXxx(...).orElse(null)` 로 받아 있으면 조기 반환하고 없을 때의 흐름을 이어 적는다. 검증 애너테이션은 비었는지(`@NotNull`·`@NotBlank`·`@NotEmpty`)만 걸고, 값 범위·개수 상한은 도메인이 `INVALID_REQUEST` 로 막는다.
- null 은 기본 금지, null 일 수 있는 값만 JSpecify `@Nullable`(`private @Nullable Instant readAt`, 중첩 타입은 `WorkoutDetailResponse.@Nullable FeedResponse`). 빌드의 NullAway(`AnnotatedPackages=com.fitset`, main 만)가 오류로 막는다. 선택 쿼리 파라미터는 `@RequestParam @Nullable`, 반드시 있는 `toMap` 키는 `requireNonNull(map.get(key))`.
- 예외는 `FitsetErrorResponseException` 계열(`FitsetClientErrorException`·`FitsetServerErrorException`)로 통일, 변환은 `@RestControllerAdvice`. 4xx 는 warn·5xx 는 error 로그.
- 커밋: `{영문 type}: {한글 설명} (FIT-xx)`. develop 단일 브랜치 + Squash merge.
- 이슈·PR 은 어사이니·라벨(`type:` 1개 + `in:` 최대 2개)·프로젝트(`fitset`)를 항상 지정. 이슈 본문은 `## 문제` 하나만.
- 프로덕션 코드에 주석을 달지 않는다(테스트 컨벤션 주석만 예외).
