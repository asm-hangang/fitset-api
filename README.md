# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 단일 모듈** · base package `com.fitset`

---

## 1. 패키지 구조

**단일 모듈이다.** 진입점(`api`·`admin`)은 평평하게, 서비스·엔티티·리포지토리는 `domain/{도메인}/` 에 모으고, 도메인과 무관한 공통은 `global/` 에 둔다.

| 패키지 | 담는 것 |
| --- | --- |
| `com.fitset.api` | 앱이 부르는 `{대상}Controller` 와 `dto/` — 하위 폴더 없이 평평하게 |
| `com.fitset.admin` | 관리자 웹이 부르는 `/api/v1/admin/**` 의 `Admin{대상}Controller` 와 `dto/` — 평평하게 |
| `com.fitset.domain` | 도메인마다 서비스 · 엔티티 · 리포지토리 · 이벤트 · 값 객체 |
| `com.fitset.global` | `config/`(웹·QueryDSL·ETag·요청 로그·테스트 로그인) · `security/`(JWT·인증 리졸버·관리자 인터셉터) · `error/`(에러 코드·예외·전역 핸들러) · `common/`(BaseEntity·페이지 DTO) · `infra/`(OAuth·FCM·ML 서버·미디어 S3·슬랙) |

```
src/main/java/com/fitset
├── FitsetApplication   @EnableAsync · @EnableScheduling — 앱 API 와 관리자 API 가 한 프로세스에서 뜬다
├── api/                RoutineController · WorkoutController · FeedController … 앱 API 진입점 22개
│   └── dto/            CreateRoutineRequest · RoutineDetailResponse … 앱 API 의 요청·응답 record
├── listener/           NotificationEventListener · FeedTimelineEventListener … 이벤트 진입점 11개 — 서비스에 위임만 한다
├── admin/              AdminExerciseController · AdminReportController … 관리자 API 진입점 7개
│   └── dto/            관리자 API 의 요청·응답 record
├── domain/
│   ├── routine/        RoutineService · Routine · RoutineExercise · RoutineSet · RoutineRepository
│   ├── workout/        WorkoutService · Workout · WorkoutExercise · WorkoutExerciseSet · WorkoutHeartRate · 리포지토리 · WorkoutQueryDslRepository
│   ├── exercise/       ExerciseService · AdminExerciseService · Exercise · ExerciseMuscle · 리포지토리 · muscle/(MuscleCategory) · equipment/(EquipmentCategory)
│   ├── auth/           account/(LoginService · TestLoginService · WithdrawalService · SocialUser · UserRepository) · token/(TokenIssueService · RefreshToken · AppleToken)
│   │                   · consent/(ConsentService · UserConsent) · admin/(AdminAuthService · AdminAccessLogService · AdminAccount · AdminAccessLog)
│   ├── user/           AdminUserService · profile/(ProfileService · UserProfile) · body/(BodyWeightService · BodyWeightHistory) · option/(OptionService · UserSetting · UserAvoidedMuscle)
│   ├── social/         AdminContentService · feed/(FeedService · FeedVisibilityService · FeedDeletionService · Feed · FeedLike) · comment/(CommentService · FeedComment · FeedCommentLike)
│   │                   · follow/(FollowService · Follow) · block/(BlockService · Block) · member/(MemberService · UserReachabilityService — 제 엔티티 없이 읽기만)
│   ├── notification/   NotificationService · PushService · NotificationEventService · PushMessage · Notification · PushToken · 리포지토리
│   ├── report/         ReportService · AdminReportService · Report · ReportRepository
│   ├── ranking/        RankingService · RankingAudienceService · XxxRankingQueryDslRepository · 값 객체
│   ├── recovery/       MuscleRecoveryService · 회복 계산 값 객체 — 제 테이블이 없다
│   ├── stats/          AdminDashboardService · 집계 값 객체
│   ├── appconfig/      AppConfigService · AdminAppConfigService · AppConfig · AppConfigRepository
│   └── mlmodel/        MlModelService · Platform — 제 테이블 없이 ml-server 에 묻는다
└── global/
    ├── config/         WebConfig · QuerydslConfig · ReferenceDataEtagFilter · RequestLoggingFilter · TestLoginConfig · TestLoginProperties
    ├── security/       AuthConfig · JwtConfig · JwtProvider · RsaKeyProvider · RefreshTokenGenerator · TokenProperties · JwtAuthenticationFilter
    │                   · LoginUser · LoginUserArgumentResolver · LoginAdmin · LoginAdminArgumentResolver · AdminAuthInterceptor · AdminAccessLogInterceptor
    ├── error/          ErrorCode · ClientErrorCode · ServerErrorCode · InitializationErrorCode · FitsetErrorResponseException 계열 · GlobalExceptionHandler · ApiError · FieldErrorDetail
    ├── common/         BaseEntity · ListApiResponse · PaginationResponse · PageQuery
    └── infra/          oauth/ · firebase/ · mlmodel/ · media/ · slack/ · client/ — 외부 연동과 그 설정
```

**도메인 하나는 `domain/{도메인}/` 한 폴더에 서비스·엔티티·리포지토리가 함께 산다.** 폴더를 열면 `{대상}Service` 의 공개 메서드가 곧 그 도메인의 API 목록이고, 요청·응답 record 는 진입점의 `dto/` 에 있다. 공유 규칙 서비스(`{대상}{목적}Service`)도 같은 폴더에 두고, 따로 `service/` 폴더를 만들지 않는다.

```
api/
├── RoutineController                                                   @RestController  HTTP 진입점 — 서비스 하나에 위임
└── dto/         CreateRoutineRequest · UpdateRoutineRequest                           요청 — toRoutine(userId) · exerciseIds()
                 CreateRoutineResponse · RoutineDetailResponse · RoutineListResponse   응답 — from(routine) · of(routine, exercises)

domain/routine/
├── RoutineService                                                      @Service     getRoutines · getRoutine · createRoutine · updateRoutine · deleteRoutine
│                                                                                    메서드 하나가 API 하나 · 흐름 · 트랜잭션 경계
├── Routine · RoutineExercise · RoutineSet                              @Entity     규칙을 가진 모델
└── RoutineRepository                                                               DB 접근 — 엔티티 옆, repository/ 폴더 없음
```

- **진입점은 평평하다.** `api/`·`admin/` 바로 아래에 컨트롤러가 전부 있고 하위 폴더는 `dto/` 하나다. 컨트롤러는 자기 도메인의 서비스 하나를 주입해 위임만 한다
- **서비스는 도메인 폴더에 둔다.** 액터가 다르면 비슷한 조회라도 서비스를 따로 둔다(`ExerciseService` 와 `AdminExerciseService` 가 `domain/exercise/` 에 나란히). 서비스가 `api.dto`·`admin.dto` 의 `Request`·`Response` 를 쓰는 것은 허용한다
- **계층은 `{대상}Controller` → `{대상}Service` → (`{대상}{목적}Service`) → `repository`(또는 `XxxQueryDslRepository`) 다.** 서비스가 리포지토리·클라이언트를 직접 주입하고, 다른 도메인의 리포지토리도 직접 본다. 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)·유스케이스·매퍼·`component/` 를 두지 않는다
- **서비스의 공개 메서드 하나가 요구사항 하나다.** 메서드마다 `@Transactional` 을 붙인다. 인자는 로그인 사용자·경로 변수·쿼리 파라미터를 각각, 본문은 `Request` 하나로 받고 `Response` 를 돌려준다. 주기 작업도 서비스 메서드다. 이벤트 리스너는 `listener/` 의 `{대상}EventListener` 가 받아 서비스 메서드에 값을 넘긴다. 액터가 다르면 코드가 비슷해도 서비스를 따로 둔다(`MemberService.getUsers` 와 `AdminUserService.getUsers`)
- **도메인 폴더에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이라 `Entity` 접미어를 붙이지 않고, 같은 값을 담은 record 사본도 두지 않는다. 값 범위·개수 규칙은 엔티티 생성자가 막는다
- **DTO 가 자기 변환을 가진다.** 진입점의 `dto/` 에 `{동작}{대상}Request`·`{대상}DetailResponse`·`{대상}ListResponse` 를 두고, 요청은 `toRoutine(userId)`·`exerciseIds()` 로 엔티티와 조회 키를, 응답은 `from(routine)`(하나에서)·`of(routine, exercises)`(여럿을 맞물려) 로 자신을 만든다. 중첩 record 는 `{내용}Request`·`{내용}Response`(`RoutineDetailResponse.ExerciseResponse`). 서비스에는 흐름만 남는다
- **엔티티가 많은 도메인만 하위 패키지로 나눈다.** `auth`(`account`·`token`·`consent`·`admin`)·`user`(`profile`·`body`·`option`)·`social`(`feed`·`comment`·`follow`·`block`·`member`)·`exercise`(`muscle`·`equipment`)가 그렇다. 서비스는 제 엔티티가 사는 하위 패키지에 두고, 하위 패키지를 가로지르는 서비스(`AdminUserService`·`AdminContentService`)는 도메인 바로 아래에 둔다
- **공통 설정과 외부 기술은 `global/` 에 둔다.** 설정 클래스는 `@Configuration` 이고 컴포넌트 스캔으로 켜진다. 설정이 쓰는 빈(`JwtProvider`·`FcmClient`·`MediaStorage` …)은 `@Component` 없이 그 설정이 `@Import` 한다. `global/infra/oauth/` 에 `RestClient`·jjwt, `global/security/` 에 jjwt, `global/infra/firebase/` 에 firebase-admin, `global/infra/mlmodel/`·`global/infra/media/` 에 AWS SDK 가 산다

### 기술 격리

한 모듈이라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- 엔티티는 서비스·설정·`Request`·`Response` 를 참조하지 않는다
- `XxxService`·`dto/`·엔티티는 `org.springframework.web..`·`http..`·`io.jsonwebtoken..` 을 참조하지 않는다
- 외부 SDK(jjwt·firebase-admin·AWS SDK)는 `global/security/`·`global/infra/` 안에서만 import 하고, 공개 메서드는 우리 타입·문자열만 주고받는다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>{대상}Controller"];
    U["Service<br/>@Service<br/>{대상}Service — API 하나 = 메서드 하나 · 트랜잭션 경계"];
    T["DTO<br/>dto/ record<br/>Request.toXxx · Response.from/of"];
    S["공유 규칙 Service<br/>@Service · service/<br/>{대상}{목적}Service"];
    D["Port<br/>XxxRepository · XxxQueryDslRepository · XxxClient"];
    M["Domain<br/>@Entity — 규칙 · 불변식"];
    C --> U;
    C --> T;
    U --> T;
    U --> S;
    U --> D;
    S --> D;
    U --> M;
    T --> M;
    S --> M;
```

| 계층 | 자리 | 하는 일 | 개수 |
| --- | --- | --- | --- |
| Controller | `api/`·`admin/` 바로 아래 · `{대상}Controller` `@RestController` | HTTP ↔ `Request`/`Response`, 입력값 비었는지 검증, 서비스 하나에 위임 | 29 |
| Service | `domain/{도메인}/` · `{대상}Service` `@Service` | 도메인의 API 마다 공개 메서드 하나 — 흐름, 트랜잭션 경계, 이벤트 수신·스케줄 | 31 |
| 공유 규칙 Service | `domain/{도메인}/` · `{대상}{목적}Service` `@Service` | 둘 이상의 API 가 함께 지키는 규칙. 필요할 때만 생긴다 | 5 |
| DTO | `api/dto/`·`admin/dto/` · `{동작}{대상}Request` · `{대상}Response` record | 바깥과 주고받는 형태와 그 변환(`toXxx`·`from`·`of`) | 69 |
| Port | `domain/{도메인}/` · `XxxRepository` · `XxxQueryDslRepository` / `global/infra/` · `XxxClient` | DB·외부 공급자·토큰 기술 | 리포지토리 28 · QueryDSL 3 |

### 무엇이 어디에 사나

| 하는 일 | 자리 |
| --- | --- |
| 말이 안 되는 상태 막기, 값 범위·개수 규칙 | 엔티티 생성자 — `Workout` 의 `verifyPeriod`, `Routine` 의 종목 개수 |
| 비었는지만 검사 | 요청 record 의 `@NotBlank`·`@NotNull` |
| 소유권·상태 검증 | 엔티티 메서드 — `workout.verifyOwner(loginUserId)` |
| 전체 교체 | 엔티티 메서드 — `workout.replaceWith(source)` |
| 요청 → 엔티티 | `Request` 의 `toXxx(...)` — `CreateRoutineRequest.toRoutine(userId)`·`CreateWorkoutRequest.toWorkout(userId, clientId)` |
| 조회 결과 → 응답 (맵·집합 조립 포함) | `Response` 의 정적 팩토리 — 하나에서 `from(routine)`, 여럿을 맞물려 `of(routines, lastPerformed, exercises)` |
| 어떤 순서로 무엇을 읽고 쓰는지 | 서비스 공개 메서드 — 같은 높이의 문장만 |
| 조회 키 뽑기·쿼리 고르기·대상별 조립 같은 세부 | 서비스 private 메서드 — `referencedFeedIdsOf(notifications)`·`findRoutines(...)`·`reportOnFeed(loginUserId, request)`. 요청에서 뽑는 키는 `request.exerciseIds()` |
| 둘 이상의 API 가 지키는 규칙 | 공유 규칙 서비스 — `FeedVisibilityService.getVisibleFeed(loginUserId, feedId)` |
| 없으면 예외인 조회·존재 확인 | 리포지토리 `default` — `getByIdAndDeletedAtIsNull(id)`·`getByTokenValue(token)`·`verifyAllExistByIdIn(ids)` |
| 동적 조건·집계 쿼리 | `XxxQueryDslRepository` — 나머지는 Spring Data 메서드·JPQL |

### 지키는 규칙

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| D[Port];
    U1[Service A] -.->|서로 참조| U2[Service B];
    S1[공유 규칙 Service] -.->|서로 참조| S2[공유 규칙 Service];
    M[domain 엔티티] -.->|역류| IO[Request · Response];
```

- **컨트롤러는 자기 도메인의 서비스 하나만 부른다.** 리포지토리·공유 규칙 서비스를 주입하지 않는다. 두 메서드의 결과를 합치는 것은 생성 응답(식별자 → 상세)뿐이다
- **서비스는 다른 도메인의 서비스를, 공유 규칙 서비스는 서비스를 부르지 않는다.** 조합은 `{대상}Service` 의 메서드 한 곳에서만 한다
- **서비스 메서드엔 판단이 없다.** 허용·거부·계산은 엔티티와 공유 규칙 서비스·리포지토리 `default` 에 있다. 서비스는 흐름·트랜잭션 경계만 가지고, 조립은 DTO 에 맡긴다
- **나를 읽는 도메인의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** social 이 발행한 좋아요·댓글·팔로우 이벤트를 `listener/` 의 `NotificationEventListener` 가 `@EventListener` 로 받아 `NotificationEventService` 에 위임한다
- **엔티티는 `Request`·`Response` 를 모른다.** 와이어 포맷은 서비스와 진입점의 `dto/` 에서 끝난다
- **도메인·서비스·DTO 는 웹·토큰 기술을 모른다.** `org.springframework.web..`·`io.jsonwebtoken..` 참조 금지

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutController"];
    WS["WorkoutService<br/>createWorkout @Transactional · getWorkout @Transactional(readOnly)"];
    WR["WorkoutRepository · WorkoutQueryDslRepository · FeedRepository …"];
    DB[(MySQL)];
    WC -->|POST → createWorkout| WS;
    WC -->|GET → getWorkout| WS;
    WC -. 생성 응답은 id 로 getWorkout .-> WS;
    WS --> WR;
    WR --> DB;
```

운동 기록 생성은 `WorkoutService.createWorkout` 이 식별자만 돌려주고, 컨트롤러가 그 식별자로 같은 서비스의 `getWorkout` 을 불러 상세를 응답한다. 서비스 안에서 쓰기 메서드가 읽기 메서드를 부르지 않는다.

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
src/test/java/com/fitset
├── api/                   인수 — @SpringBootTest + MockMvc, @Nested 없음  {기능}AcceptanceTest · AcceptanceTestSupport
│                          문서 — 서비스 목 + REST Docs                  {대상}ApiDocumentTest · ApiDocumentTestSupport
│   └── dto/               단위 — 요청 계약(Validator)                   XxxRequestTest
├── admin/                 관리자 API — 위와 같은 모양(AcceptanceTestSupport·ApiDocumentTestSupport 를 따로 가진다)
├── domain/<도메인>/        단위 — 엔티티 규칙 · 리포지토리 슬라이스(@DataJpaTest, RepositoryTestSupport)   XxxTest · XxxRepositoryTest
│                          단위 — 리포지토리·공유 규칙 서비스 목 + 서비스   {대상}ServiceTest (API 마다 @Nested "~할 때") · {대상}{목적}ServiceTest
├── fixture/<도메인>/       요청 record·엔티티를 만드는 픽스처               XxxFixture
└── global/                단위 — JWT · 슬랙 · 필터 · OAuth · ML 서버 · 전역 예외 핸들러
```

- 리포지토리 쿼리는 `XxxRepositoryTest`(`@DataJpaTest`·MySQL 컨테이너)가, API 흐름은 인수 테스트가 같은 MySQL 컨테이너로 검증한다

- 서비스마다 `{대상}ServiceTest` 가 하나씩 있고 공개 메서드마다 `@Nested`("~할 때")를 둔다. 클래스·메서드 이름은 영어, 설명은 `@DisplayName` 한글 문장이다. `@Mock` 리포지토리·공유 규칙 서비스 + `@InjectMocks` 서비스로 분기(소유권·중복·조건부 저장)와 `Response` 조립을 검증한다
- `XxxFixture`는 `EntityManager`를 받지 않는다. 엔티티나 요청 record 를 만들어 단위·인수 어느 쪽에서도 쓴다
- 시드는 리포지토리 `save` 로 심는다(`followRepository.save(new Follow(a, b))`). 여러 애그리거트 묶음만 기반 클래스 헬퍼(`saveBenchPress()`·`saveBenchFeed(...)`)로 둔다
- 인수 테스트는 대상 컨트롤러와 같은 패키지에 두고, `AcceptanceTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다. `@Nested` 없이 메서드 하나가 시나리오 하나다
- 실패 분기는 단위 테스트가 덮고, 인수 테스트에는 인증·검증 연결·롤백·여러 API 시나리오처럼 컨텍스트를 띄워야 보이는 실패만 둔다
- 문서 테스트는 `ApiDocumentTestSupport`를 상속해 모든 서비스를 `@MockitoBean` 으로 받고, 통과하면 OpenAPI 스펙을 만든다. `bootJar` 가 스펙을 jar 에 담는다(커밋하지 않음, Swagger UI `/api/swagger-ui.html`)

---

## 4. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | Controller/Service/Port/Domain 규칙, Request·Response DTO, 예외·에러코드 |
| [테스트 컨벤션](docs/test-conventions.md) | 서비스·도메인 단위, 인수·문서 테스트, 영문 식별자·`@DisplayName` 한글, 리포지토리 슬라이스, 픽스처·시드 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 5. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew jacocoTestReport  # 커버리지 (build/reports/jacoco/test/html) — test 가 끝나면 함께 만든다
./gradlew bootRun       # 로컬 실행
./gradlew bootJar       # 실행 가능 jar
```
