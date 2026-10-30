# FitSet 코드 컨벤션 (계층별)

> 스택: Spring Boot 4.1 · Java 25 · base package `com.fitset`
> 아키텍처: Controller → UseCase → (Service) → Repository · Domain 의 단방향 의존.
> 유스케이스가 요구사항 하나의 흐름을, 도메인이 규칙을 가진다. 서비스는 둘 이상의 유스케이스가 함께 지키는 규칙이 생겼을 때만 태어난다.

## 적용 현황

- **2026-10-31 부터 `XxxService` + `dto/` 구조로 옮기는 중이다. `routine` 이 기준 구현이고, 나머지 feature 는 아직 아래 유스케이스 규약(§2·§7)대로다.** 옮기면서 이 문서도 새 구조로 다시 쓴다. 새 모양은 이렇다.
  - feature(하위 패키지) 하나에 `{대상}Service` 하나(`RoutineService`). 공개 메서드가 곧 API 하나씩이고(`getRoutines`·`getRoutine`·`createRoutine`·`updateRoutine`·`deleteRoutine`), 메서드마다 `@Transactional` 을 붙인다. 리포지토리를 직접 주입하고, feature 안에서 반복되던 private 메서드(`exerciseIdsOf`·`getPageRequest`)는 서비스 한 곳에 모인다.
  - 입·출력은 feature 의 `dto/` 에 `{동작}{대상}Request`·`{대상}Response` record 로 둔다. 본문은 Request 로 받고 로그인 사용자·경로 변수·쿼리 파라미터는 서비스 메서드 인자로 따로 받는다(`createRoutine(UUID loginUserId, CreateRoutineRequest request)`·`getRoutines(UUID loginUserId, @Nullable Instant updatedSince, int page, int limit)`). 중첩 record 는 `Inner` 없이 `{내용}Request`·`{내용}Response` 로 짓고 바깥 이름을 붙여 부른다(`CreateRoutineRequest.SetRequest`·`RoutineDetailResponse.ExerciseResponse`·`RoutineListResponse.RoutineResponse`). 접미어가 있어 엔티티(`Exercise`)와 부딪히지 않고, 바깥 이름이 중첩임을 말해 준다. 그래서 최상위 이름은 중첩 이름과 겹치지 않게 상세는 `{대상}DetailResponse`, 목록은 `{대상}ListResponse` 다.
  - **DTO 가 자기 변환을 가진다.** Request → 엔티티는 `request.toRoutine(userId)`, 요청에서 뽑는 조회 키는 `request.exerciseIds()`. 엔티티 → Response 는 Response 의 정적 팩토리다 — 하나에서 바꾸면 `from(routine)`(`CreateRoutineResponse.from`), 여럿을 맞물려 조립하면 `of(routine, exercises)`(`RoutineDetailResponse.of`·`RoutineListResponse.of`). 매퍼 클래스는 두지 않는다.
  - feature 폴더에는 `{대상}Controller`·`{대상}Service` 와 `dto/` 만 둔다 — `controller/`·`mapper/`·`usecase/` 폴더는 없다. 컨트롤러는 서비스 하나를 주입해 위임만 하고 Response 를 그대로 돌려준다. 테스트도 같은 패키지(`com.fitset.api.routine`)에 `{대상}ServiceTest`·`{대상}ApiDocumentTest`·`{대상}ApiIntegrationTest` 로 둔다. 테스트는 서비스 하나에 `{대상}ServiceTest` 하나로, `@Nested` 유저스토리는 그대로 옮긴다.
- 유스케이스 규약으로 남아 있는 feature 는 아래를 따른다(2026-10-25 `routine` 부터 `auth` 까지 feature 별 PR 로 옮긴 것).

## 패키지 구조

**Gradle 멀티모듈이다.** 엔티티·리포지토리와 공통 설정은 `fitset-core` 에, API 는 실행 모듈 `fitset-api`(앱)·`fitset-admin`(관리자 웹)에 둔다. 두 실행 모듈은 서로를 보지 않는다. 패키지 이름은 모듈 경로를 따른다(`fitset-core:domain` → `com.fitset.core.domain`). 모듈 안에서는 feature 로 먼저 나누고, 앱 모듈은 feature 바로 아래에 유스케이스를 둔다.

| 모듈 | 패키지 | 의존 | 담는 것 |
| --- | --- | --- | --- |
| `fitset-core:domain` | `com.fitset.core.domain` | 없음 | 엔티티·리포지토리·예외. 유스케이스는 두지 않는다 |
| `fitset-core:infra` | `com.fitset.core.infra` | domain | 실행 모듈이 골라 켜는 공통 설정(JPA 등록·QueryDSL·JWT·웹·두 앱이 함께 쓰는 설정 값)과 외부 연동(OAuth·FCM·ML 서버·S3·슬랙) |
| `fitset-api` | `com.fitset.api` | domain · infra | 앱이 부르는 컨트롤러·유스케이스·서비스·클라이언트. 실행 jar |
| `fitset-admin` | `com.fitset.admin` | domain · infra | 관리자 웹이 부르는 `/api/v1/admin/**`. 실행 jar |

```
fitset-core/domain/src/main/java/com/fitset/core/domain
├── common/           BaseEntity — 모든 엔티티의 생성·수정 시각
│   ├── exception/
│   │   ├── errorcode/  ErrorCode · ClientErrorCode · ServerErrorCode · InitializationErrorCode
│   │   └── custom/     FitsetErrorResponseException · FitsetClientErrorException · FitsetServerErrorException
│   │                   · FitsetInitializationException
│   └── dto/          ListApiResponse · PaginationResponse · PageQuery
├── routine/          Routine · RoutineExercise · RoutineSet · RoutineRepository
├── workout/          Workout · WorkoutExercise · WorkoutExerciseSet · WorkoutHeartRate · HeartRateBar
│                     · WorkoutRepository · WorkoutHeartRateRepository · WorkoutQueryDslRepository(동적 조건 목록) · WorkoutExerciseSetRepository(최고 기록 세트·회복도용 운동별 세트 수)
├── social/           엔티티가 많아 하위 패키지로 나눈다
│   ├── feed/         Feed · FeedLike · FeedVisibility · FeedCount · FeedLikedEvent · FeedRepository · FeedLikeRepository
│   ├── comment/      FeedComment · FeedCommentLike · CommentLikeCount · CommentCreatedEvent · CommentLikedEvent · 리포지토리
│   ├── follow/       Follow · FollowerCount · FollowedEvent · FollowRepository
│   └── block/        Block · BlockRepository
├── user/             profile/(UserProfile · Gender · Level · WorkoutGoal) · body/(BodyWeightHistory) · option/(UserSetting · UserAvoidedMuscle)
├── exercise/         Exercise · ExerciseMuscle · ExerciseType · Difficulty · Instruction · MuscleRole · ImageType · 리포지토리
│                     · muscle/(MuscleCategory) · equipment/(EquipmentCategory)
├── auth/             account/(SocialUser · RegisteredUser · SocialIdentity · AuthProvider · UserRepository) · token/(RefreshToken · AppleToken · AuthToken)
│                     · consent/(UserConsent · ConsentType) · admin/(AdminAccount · AdminAccessLog)
└── …                 나머지 feature 는 한 폴더에 엔티티와 리포지토리. 등록 설정은 두지 않는다 — 엔티티·JPA 리포지토리는 infra 의 jpa/JpaConfig 가 스캔하고, QueryDSL 리포지토리는 querydsl/QuerydslConfig 가 @Import 한다
                      src/main/resources/db/schema.sql — 현재 스키마 참고 파일

fitset-core/infra/src/main/java/com/fitset/core/infra
├── EnableFitsetConfig · FitsetConfigGroup · FitsetConfig   실행 모듈이 설정 그룹을 고르는 장치
├── jpa/              JpaConfig — domain 패키지의 엔티티·JPA 리포지토리 등록(컴포넌트 스캔 없음)
├── querydsl/         QuerydslConfig — JPAQueryFactory · QueryDSL 리포지토리 @Import
├── jwt/              JwtConfig · JwtProvider · RsaKeyProvider · RefreshTokenGenerator · TokenProperties
│                     · JwtAuthenticationFilter — 토큰을 만들고 읽는 기술(jjwt)과 인증 필터
├── slack/            SlackClientConfig · SlackErrorNotifier · SlackReportNotifier · SlackProperties — 5xx 와 신고 접수를 슬랙으로 알린다
├── web/              WebConfig · GlobalExceptionHandler · ApiError · FieldErrorDetail · RequestLoggingFilter
├── oauth/            OAuthClientConfig · 공급자별 토큰 검증기(XxxTokenVerifier)와 선택(SocialIdentityVerifier) ·
│                     AppleTokenClient · KakaoUnlinkClient — 공급자에게 물어보는 기술(RestClient·jjwt)
├── firebase/         FcmConfig · FcmClient · FirebaseProperties — FCM 으로 푸시를 보내는 기술(firebase-admin)
├── mlmodel/          MlModelClientConfig · MlServerClient · ModelUrlSigner — ml-server 호출과 모델 파일 presigned URL(AWS SDK)
├── media/            MediaStorageConfig · MediaStorage — 썸네일을 미디어 버킷에 올리고 지운다(AWS SDK S3Client)
└── client/           ClientLoggingInterceptor — 외부 호출 RestClient 의 요청 로그

fitset-api/src/main/java/com/fitset/api
├── FitsetApiApplication
├── config/           CoreConfig(@EnableFitsetConfig) · AuthConfig · TestLoginProperties ·
│                     LoginUser · LoginUserArgumentResolver · ReferenceDataEtagFilter · MediaConfig · TestLoginConfig
├── routine/          루틴. 이 규약의 기준 구현
│   ├── GetRoutinesUseCase · GetRoutineUseCase · CreateRoutineUseCase · UpdateRoutineUseCase · DeleteRoutineUseCase
│   ├── controller/   RoutineController
│   │   └── dto/     CreateRoutineRequest · UpdateRoutineRequest
│   └── mapper/       GetRoutinesMapper · GetRoutineMapper · CreateRoutineMapper · UpdateRoutineMapper
├── auth/             인증·탈퇴·동의. 유스케이스가 많아 하위 패키지로 나눈다. 재발급·폐기는 각 유스케이스가 직접
│   ├── login/        로그인·토큰 재발급·로그아웃·테스트 로그인 — AuthController · TestLoginController
│   │                 service/TokenIssueService(토큰 발급 — 로그인·테스트 로그인)
│   ├── withdrawal/   회원 탈퇴 — WithdrawalController
│   └── consent/      동의 조회·변경 — ConsentController
├── user/             유스케이스가 많아 하위 패키지로 나눈다. 하위 패키지마다 feature 와 같은 모양
│   ├── profile/      내 프로필 조회·생성·수정 — ProfileController
│   ├── body/         체중 기록 — BodyWeightController
│   └── option/       기피 근육·설정 — OptionController
├── exercise/         종목·근육·장비(EquipmentCategory·MuscleCategory)를 한 폴더에서 본다. 종목 존재 확인은 리포지토리 default `verifyAllExistByIdIn`
├── workout/          운동 기록. 이 규약의 기준 구현
│   ├── GetWorkoutsUseCase · GetWorkoutUseCase · CreateWorkoutUseCase · UpdateWorkoutUseCase · DeleteWorkoutUseCase
│   ├── controller/   WorkoutController
│   │   └── dto/     CreateWorkoutRequest · UpdateWorkoutRequest
│   └── mapper/       GetWorkoutMapper · CreateWorkoutMapper · UpdateWorkoutMapper
├── social/           운동 기록 공유 피드와 팔로우. 유스케이스가 많아 하위 패키지로 나눈다
│   ├── feed/         피드 목록·사용자별 피드·피드 좋아요 — FeedController
│   │                 service/FeedVisibilityService(공개 범위·차단을 확인한 피드 조회 — comment 도 쓴다)
│   ├── comment/      댓글 작성·삭제·댓글 좋아요 — CommentController
│   ├── follow/       팔로우·팔로워·팔로잉 — FollowController
│   ├── block/        차단 — BlockController
│   └── member/       다른 사용자 프로필·닉네임 검색·추천 — MemberController
│                     service/UserReachabilityService(차단을 확인한 상대 프로필 조회·차단 관계 사용자 목록 — feed·follow·workout 도 쓴다)
├── recovery/         부위별 회복도. 집계는 core 의 workout/WorkoutExerciseSetRepository, 회복 계산은 core 의 recovery/ 값 객체
├── ranking/          사용자 간 볼륨·운동 시간 순위(전체·팔로잉). 집계는 core 의 ranking/XxxRankingQueryDslRepository, 비교 대상 선택은 service/RankingAudienceService
├── notification/     알림. 유스케이스가 많아 하위 패키지로 나눈다
│   ├── inbox/        알림 목록·안 읽은 개수·읽음 — NotificationController
│   ├── push/         푸시 토큰 등록·푸시 발송 — PushTokenController. 푸시 문구는 PushMessage 가 정하고, 보내는 건 core 의 infra/firebase/FcmClient
│   └── event/        social 이 발행한 좋아요·댓글·팔로우 이벤트를 NotifyXxxUseCase 가 받아 알림을 만든다. 컨트롤러 없음
├── report/           피드 글·댓글·사용자 신고. 신고 순간의 내용을 함께 담는다. 1년 뒤 삭제는 fitset-admin 의 스케줄러가 한다.
│                     슬랙 알림은 NotifyReportCreatedUseCase 가 커밋 뒤 core 의 infra/slack/SlackReportNotifier 로 보내되 종류·사유·신고 ID 만 싣는다(대상 id·닉네임·본문은 관리자 웹에서)
└── mlmodel/          앱이 내려받을 운동 인식 모델. 제 테이블 없이 core 의 infra/mlmodel 로 ml-server 에 묻는다

fitset-admin/src/main/java/com/fitset/admin
├── FitsetAdminApplication   @EnableScheduling — 신고 1년 삭제 스케줄러가 여기서만 돈다
├── config/           CoreConfig · AuthConfig(PasswordEncoder) · LoginAdmin · LoginAdminArgumentResolver ·
│                     AdminAuthInterceptor · AdminAccessLogInterceptor · ConsentConfig
├── auth/             관리자 로그인·내 정보(AdminLoginUseCase·AdminGetMeUseCase)
│                     접속기록(AdminAccessLog)은 config/AdminAccessLogInterceptor 가 RecordAdminAccessUseCase 로 남긴다 — 접속 IP 포함, 2년 이상 보관(민감정보 처리 시스템), 지우지 않는다
├── exercise/         종목·근육·장비 조회·수정·썸네일 교체(AdminGetXxxUseCase·AdminUpdateXxxUseCase·AdminUpdateXxxThumbnailUseCase). 업로드는 core 의 infra/media/MediaStorage
├── report/           신고 목록·처리. PurgeExpiredReportsUseCase 가 접수 1년 지난 신고를 매일 지운다
├── social/           최근 피드·댓글 조회와 삭제. 연쇄 삭제는 service/FeedDeletionService(관리자 삭제·신고 처리가 함께 씀)
├── stats/            대시보드 지표(AdminGetDashboardUseCase)
├── user/             사용자 목록·상세(AdminGetUsersUseCase·AdminGetUserUseCase)
└── appconfig/        앱 설정 조회·수정(AdminGetAppConfigUseCase·AdminUpdateAppConfigUseCase)
                      앱 모듈과 같이 feature 바로 아래 유스케이스, 하위 폴더 controller/(dto/) · mapper/ · service/
```

- **domain 은 엔티티·리포지토리를 정의하는 라이브러리만 의존한다**(`spring-data-jpa`·`hibernate-core`·QueryDSL·`spring-security-crypto`). `spring-boot-starter-*` 와 자동 설정·데이터소스는 실행 모듈 몫이고, 엔티티 스캔·리포지토리 등록도 infra 의 `JPA` 그룹이 한다.
- **모듈 사이 의존은 `implementation` 만 쓴다.** `api` 로 라이브러리를 위로 흘리지 않는다. 실행 모듈이 JPA·QueryDSL 을 직접 쓰면 그 모듈이 직접 선언한다. 라이브러리 모듈도 Spring Boot BOM 으로 버전을 맞추고, 컴파일 옵션 `-parameters` 를 붙인다(리포지토리 쿼리의 `:이름` 파라미터가 이 정보로 묶인다).
- **`fitset-core:domain` 에는 엔티티·리포지토리·예외만 둔다. 서비스도 두지 않는다.** 여러 리포지토리를 순서대로 부르는 흐름은 도메인 규칙이 아니라 애플리케이션 흐름이라, 두 실행 모듈이 같은 일을 하더라도 각자 둔다(우발적 중복). 피드·댓글 연쇄 삭제는 앱에서는 `DeleteWorkoutUseCase`·`DeleteCommentUseCase` 가 직접, 관리자에서는 두 유스케이스가 함께 쓰는 `social/service/FeedDeletionService` 가 한다. 연쇄 삭제는 이벤트로 다른 feature 에 미루지 않는다 — 리스너가 없는 실행 모듈에서 조용히 빠지고, `notification` 외래 키 때문에 삭제가 실패한다. 규칙이 엔티티 하나의 값에 달려 있으면 그 엔티티 메서드로 core 에 둔다.
- **공통 설정은 실행 모듈이 골라 켠다.** `fitset-core:infra` 의 설정 클래스는 `@Configuration`·`@Component` 없이 `FitsetConfig` 를 구현하고, 그룹마다 `FitsetConfigGroup` 상수 하나가 된다(`JPA`·`QUERYDSL`·`JWT`·`SLACK`·`WEB`·`OAUTH`·`FIREBASE`·`ML_MODEL`·`MEDIA_STORAGE`). 그룹 설정이 쓰는 빈 클래스도 `@Component` 없이 그 설정이 `@Import` 한다. 실행 모듈은 `@EnableFitsetConfig` 로 필요한 그룹만 고른다(api 는 OAuth·FCM·ML, admin 은 미디어). 컴포넌트 스캔으로 딸려 오는 설정이 없어서, 어떤 설정이 켜졌는지 `config/CoreConfig` 한 곳에서 보인다.
- **외부 기술(SDK·외부 API 호출)은 infra 에 둔다.** 한 실행 모듈만 쓰더라도 그렇다 — 외부 연동은 입출력에 가까운 저수준 세부사항이라 유스케이스와 다른 속도로 바뀐다. SDK 는 infra 의 `implementation` 으로만 선언해 실행 모듈이 SDK 타입을 컴파일 시점에 볼 수 없게 하고, infra 클래스의 공개 메서드는 SDK 타입 대신 우리 타입·문자열만 주고받는다(`FcmClient.send(tokens, title, body, data)`). 사용자에게 보이는 문구처럼 제품 규칙인 것은 실행 모듈에 남긴다(`PushMessage`).
- **feature 를 먼저 나눈다.** 한 기능을 고치려고 최상위 폴더 여럿을 오가지 않게 한다. feature 이름은 API 리소스·에러 코드와 같은 말을 쓰고, core 와 실행 모듈에서 같은 이름을 쓴다(`/routines`·`ROUTINE_*` → `core.domain.routine`·`api.routine`).
- **실행 모듈은 feature 바로 아래에 유스케이스를 둔다.** feature 를 열면 이 API 가 무엇을 하는지(`XxxUseCase` 이름)가 먼저 보인다. 나머지는 하위 폴더다 — `controller/`(본문이 있으면 안에 `dto/`)·`mapper/`·`service/`. core 는 feature 패키지에 엔티티와 리포지토리를 함께 둔다 — `repository/` 폴더를 두지 않는다. 앱 모듈이 보조 클래스(`mapper/`·`service/`)를 폴더로 두는 것과 다른데, core 의 한 패키지는 엔티티 묶음 하나라 리포지토리까지 3~7개 파일이고, 엔티티와 그걸 읽고 쓰는 리포지토리는 같이 바뀐다. 엔티티가 많은 `social`(`feed`·`comment`·`follow`·`block`)·`user`(`profile`·`body`·`option`)·`auth`(`account`·`token`·`consent`·`admin`)는 하위 패키지로 나눈다. `exercise` 는 종목 묶음을 feature 바로 아래에 두고 따로 사는 `muscle`·`equipment` 만 뗀다. 나누는 기준은 앱 모듈의 유스케이스 묶음이 아니라 엔티티 묶음이다 — 앱의 `social/member` 처럼 제 엔티티 없이 읽기만 하는 묶음은 core 에 없고, 앱 `auth/login`·`withdrawal` 이 쓰는 엔티티는 core `auth/account`·`token` 에 있다. 이 문서에서 `domain/` 이라 부르는 계층이 core 의 feature 패키지다. **feature 바로 아래 `dto/` 는 두지 않는다.** 요청 본문 record 는 `controller/dto/` 에, 유스케이스의 입·출력은 하위 record 까지 전부 유스케이스 안 `Input`·`Output` 에 산다(§7).
- **유스케이스가 많아 한눈에 안 들어오는 feature 만 하위 개념으로 나눈다.** 앱 모듈의 `auth`(`login`·`withdrawal`·`consent`)·`user`(`profile`·`body`·`option`)·`social`(`feed`·`comment`·`follow`·`block`·`member`)·`notification`(`inbox`·`push`·`event`)이 그렇다. 하위 패키지는 feature 와 같은 모양(유스케이스 · `controller/` · `mapper/` · `service/`)이고 컨트롤러는 하위 패키지 단위로 둔다(엔드포인트가 없는 `notification/event` 는 컨트롤러가 없다). 공용 자리는 두지 않는다 — 여러 하위 패키지가 쓰는 서비스도 가장 어울리는 하위 패키지의 `service/` 에 두고 나머지가 가져다 쓴다(`social/feed/service/FeedVisibilityService` 를 `comment` 가, `social/member/service/UserReachabilityService` 를 `feed`·`follow` 가). `exercise` 처럼 유스케이스가 적으면 종목·근육·장비를 한 폴더에서 본다. 외부 기술은 feature 의 하위 폴더가 아니라 core 의 `infra/<기술>/` 에 둔다.
- **core 의 feature 패키지에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이다(§4). 같은 값을 담은 record 를 따로 두지 않는다.
- **흐름과 규칙을 다른 자리에 둔다.** 이 API 가 어떤 순서로 무엇을 하는지는 유스케이스 클래스 하나를 열면 전부 보이고, 무엇이 허용·거부되고 값이 어떻게 계산되는지는 엔티티에 몰려 있다. 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)을 계층으로 깔지 않는다 — 규칙 없이 위임만 하는 계층은 고칠 자리를 늘릴 뿐이다.
- **`service/` 는 필요에 의해서만 생긴다.** 둘 이상의 유스케이스가 같은 규칙을 지켜야 할 때 그 규칙 하나를 담는다(§3). 처음부터 만들어 두지 않는다.
- **`component/` 는 두지 않는다.** 둘 이상의 유스케이스가 지키는 규칙은 `service/`, 외부 기술을 감싼 것은 core 의 `infra/<기술>/` 이다. 관리자의 피드·댓글 연쇄 삭제는 `FeedDeletionService.deleteFeed`·`deleteComment` 가 되었다.
- **실행 모듈의 설정 클래스는 `config/` 한 곳에 모은다.** `@Configuration` 도, 인증 리졸버·인터셉터도 여기 있다. `@ConfigurationProperties` record 는 그 값을 쓰는 곳에 둔다 — 한 실행 모듈만 쓰면 그 모듈(`api.config.TestLoginProperties`), 두 실행 모듈이 함께 쓰면 infra(`infra.media.MediaProperties`)하고 domain 에는 두지 않는다. **그 값을 쓰는 빈을 만드는 설정 클래스가 `@EnableConfigurationProperties` 로 직접 등록한다**(`OAuthClientConfig` → `OAuthProperties`, `JwtConfig` → `TokenProperties`, `MediaStorageConfig` → `MediaProperties`). 맞는 설정 클래스가 없으면 등록만 하는 설정 클래스를 둔다(`MediaConfig`). 전체 스캔(`@ConfigurationPropertiesScan`)을 쓰지 않는다 — 새 record 의 등록이 리뷰에서 드러나고, 한 record 를 두 곳에서 등록하지 않는다.
- **core 의 `common` 은 어느 feature 에도 속하지 않는 것만.** 특정 feature 의 예외·DTO 를 여기 두지 않는다.
- **관리자 API 는 `fitset-admin` 에 둔다.** 경로는 `/api/v1/admin/**` 이고, 관리자 토큰(`scope=admin`)이 없으면 `AdminAuthInterceptor` 가 401 로 막는다(로그인 제외). 유스케이스는 `AdminXxxUseCase` 로 이름 짓는다. **앱 모듈의 유스케이스를 가져다 쓰지 않는다** — 같은 조회라도 액터가 다르면 유스케이스를 따로 둔다(§2). 그래서 종목·장비·앱 설정 조회는 앱 쪽(`GetExercisesUseCase` …)과 관리자 쪽(`AdminGetExercisesUseCase` …)이 따로 있고, 한쪽 응답을 바꿔도 다른 쪽은 그대로다. 관리자 영역(인증·신고·사용자 …)마다 컨트롤러를 하나씩 둔다.
- **배포 없이 바꿔야 하는 운영 값은 설정 파일이 아니라 `app_config` 한 행에 둔다**(최소 지원 버전·스토어 링크·안내 문구·가입 동의 화면 버전). 관리자 API·웹으로 바꾸고, 판단은 `AppConfig` 가 한다(`verifyCurrentConsentVersion`). 환경변수로 들어오는 값(DB·JWT 키·미디어 CDN)은 배포가 같은 SSM 값을 넣으므로 각 실행 모듈이 둔다.
- 실행 모듈의 최상위 패키지에는 애플리케이션 클래스와 `config/` 만 둔다.

### 기술 격리

`fitset-core:domain` 은 실행 모듈과 infra 를 볼 수 없어서 엔티티가 유스케이스·설정을 참조하면 컴파일이 막는다. 실행 모듈 안의 계층은 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- **`XxxUseCase`·`XxxService`·`domain/`은 스프링 웹을 참조하지 않는다.** `org.springframework.web..`·`http..` 금지. 유스케이스 `Input` 의 `jakarta.validation` 애너테이션은 웹이 아니라 검증 API 라 허용한다(§7).
- **같은 대상이 jjwt도 참조하지 않는다.** `io.jsonwebtoken..`은 core 의 `infra/jwt/` 와 `infra/oauth/` 안에서만 쓰고, 실행 모듈은 jjwt 를 의존하지 않아 컴파일러가 막는다.
- **`ErrorCode`는 `ErrorType`(에러의 종류)을 갖는다**(`INVALID_INPUT`·`UNAUTHENTICATED`·`FORBIDDEN`·`NOT_FOUND`·`CONFLICT`·`INTERNAL`). `fitset-core:domain` 은 `spring-web` 을 의존하지 않아 HTTP 상태를 모르고, infra 의 `GlobalExceptionHandler` 가 `toHttpStatus` switch 로 HTTP 상태를 정한다. switch 에 `default` 를 두지 않아 `ErrorType` 을 늘리고 매핑을 빠뜨리면 컴파일이 막는다. 다른 진입점(배치 등)이 생기면 그쪽이 제 매핑을 둔다.
- **구현이 하나뿐이면 인터페이스를 두지 않는다.** 인터페이스는 구현이 여럿이라 골라 써야 할 때만 둔다(`OAuthTokenVerifier`는 `supports()`로 공급자별 구현을 고른다). 유스케이스·서비스·클라이언트 모두 구체 클래스다. **테스트는 이유가 되지 않는다** — Mockito는 구체 클래스도 목으로 만든다.
- **생성자는 하나만 둔다.** 생성자가 여럿이면 스프링이 어느 것을 쓸지 몰라 `@Autowired` 명시가 필요해진다. **테스트용 생성자를 따로 만들지 않는다.**
- **`@Configuration`은 외부 라이브러리 객체를 만들거나 프로퍼티 record 를 등록할 때만 둔다**(`OAuthClientConfig`의 `RestClient`, `QuerydslConfig` 의 `JPAQueryFactory`, `MediaConfig` 의 `MediaProperties`).

**참조는 계층 순서로만 흐른다** — `XxxController` → `XxxUseCase` → (`XxxService`) → `XxxRepository`·`XxxDao`·`XxxClient`. 유스케이스는 서비스를 거치지 않고 리포지토리를 바로 볼 수 있다.

| 계층 | 자리 | 이름 | 책임 |
| --- | --- | --- | --- |
| Presentation | `@RestController` | `XxxController` | HTTP ↔ `Input`/`Output` 변환 · 입력 데이터 유효성 검증 |
| UseCase | `@Component` | `{동사}{대상}UseCase` | 요구사항 하나의 흐름 · `Input`/`Output` 소유 · 트랜잭션 경계 |
| Service | `@Service` | `XxxService` | 둘 이상의 유스케이스가 함께 지키는 규칙. 필요할 때만 생긴다 |
| Port | 스프링 데이터 · `@Repository` · 클라이언트 | `XxxRepository` · `XxxDao` · `XxxClient` | 자원 접근 — DB · 외부 공급자 · 토큰 기술 |
| Domain | `@Entity` | `domain/` | 비즈니스 규칙 · 불변식 |

- **유스케이스는 리포지토리·DAO·클라이언트를 직접 주입한다.** 무엇을 읽고 무엇을 쓰는지 `execute()` 안에서 다 보인다. **다른 feature 의 포트도 직접 주입한다** — `exercise`·`user`·`routine`·`workout`·`social` 은 하나의 바운디드 컨텍스트 안 애그리거트다(`GetRoutinesUseCase` → `WorkoutRepository`·`ExerciseRepository`).
- **유스케이스는 유스케이스를 부르지 않는다.** 하나의 유스케이스는 하나의 액터만 책임진다. 사용자가 보는 루틴 조회와 관리자가 보는 루틴 조회는 코드가 비슷해도 변경 이유가 달라 따로 둔다.
- **진짜 중복과 우발적 중복을 가른다.** 코드 텍스트가 같아도 액터나 변경 이유가 다르면 중복이 아니다 — 사용자 조회와 관리자 조회는 각자 둔다. 같은 액터가 같은 이유로 바꾸는 규칙은 서비스로(§3) 뺀다. 입·출력 record 는 모양이 같아도 유스케이스마다 따로 둔다 — 생성과 수정의 종목·세트는 지금 같아도 따로 바뀔 수 있다(§2).
- **서비스는 서비스를 부르지 않는다.** 조합은 유스케이스 한 곳에서만 한다.
- **나를 읽는 feature 의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** notification 은 알림 목록을 조립하려고 social 을 읽으므로, social 이 알림까지 직접 쓰면 둘이 서로를 참조하게 된다. 이벤트 record 는 발행하는 feature 의 `domain/` 에 `XxxEvent` 로 두고, 받는 feature 의 **유스케이스**가 `@EventListener` 로 받는다.
- **컨트롤러가 여러 유스케이스를 주입하는 것은 괜찮다.** 컨트롤러는 들어온 요청을 위임만 하므로 유스케이스끼리 간섭할 일이 없다. 결과를 **합치는** 것은 생성 응답(식별자 → 상세)만 허용한다(§1).

## 포맷

- **파라미터·컴포넌트가 여러 줄이면 닫는 괄호를 내린다.** 메서드·생성자·record 모두 마지막 줄 뒤에 `) {` 를 붙이지 않는다. 항목이 늘거나 줄 때 마지막 줄을 건드리지 않아, 그 변경이 diff 에 섞이지 않는다. 한 줄에 들어가는 시그니처는 그대로 둔다.

```java
public static Exercise create(
        String name,
        String thumbnailKey,
        String videoKey,
        Difficulty difficulty,
        ExerciseType exerciseType,
        UUID equipmentId,
        List<Instruction> instructions
) {
    ...
}
```

```java
public record Input(
        UUID loginUserId,
        UUID routineId
) {
}
```

- **record 컴포넌트는 한 줄에 하나씩 쓴다**(§7 참고). 개수가 적어도 마찬가지다.

---

## 1. Controller

**책임**: HTTP 요청을 유스케이스의 `Input` 으로 바꾸고, `Output` 을 응답으로 돌려준다. 그 이상은 하지 않는다.

- **해야 할 일**
  - 요청 매핑, `@Valid` 로 입력 데이터 유효성 검증, `Input` 조립, 유스케이스의 `execute(Input)` 호출, `Output` 반환.
  - URL·메서드·상태 코드는 [api-conventions.md](./api-conventions.md)를 따른다.
  - **반환 타입은 유스케이스의 `Output` 그대로** 둔다(`GetRoutineUseCase.Output`). 본문이 없으면 `void`. 상태 코드는 애너테이션으로 명시한다.
  - **응답을 봉투로 감싸지 않는다.** 컨트롤러가 반환한 `Output` 이 곧 응답 본문이다. 전건 목록도 페이지 목록도 `Output` 이 `items`(·`hasNext`)를 직접 가진다(§8).
  - **`Input` 은 컨트롤러가 조립한다.** 모든 API 가 `@LoginUser` 를 받아 요청 본문이 그대로 `Input` 이 되지 않기 때문이다. 본문이 없으면 `new GetRoutineUseCase.Input(loginUserId, routineId)` 처럼 바로 만들고, 본문이 있으면 `controller/dto/` 의 `XxxRequest` 가 `toInput(loginUserId, …)` 로 만든다(§7).
  - **파라미터는 목표 타입으로 직접 받는다.** `@RequestParam Instant updatedSince` 면 파싱·형식 오류·필수 누락을 스프링이 처리하고 `GlobalExceptionHandler` 가 400 `INVALID_REQUEST` 로 바꾼다. `String` 으로 받아 유스케이스에서 파싱하지 않는다.
- **하지 말 것**
  - 비즈니스 로직·트랜잭션·서비스·리포지토리 직접 호출. **컨트롤러는 유스케이스만 부른다.**
  - 응답을 `ResponseEntity`로 감싸지 않는다 → 상태 코드는 `@ResponseStatus`가 말한다.
  - 엔티티를 응답에 그대로 노출 금지 → `Output` 으로 바꾼다(변환은 유스케이스나 매퍼가 한다, §2).
- **규칙**
  - **feature 당 컨트롤러 하나.** 유스케이스가 여럿이어도 컨트롤러는 하나다 — 한 feature 는 스웨거 태그도 하나다.
  - 클래스명 `XxxController`, `@RestController`. 경로는 클래스에 묶지 않고 **핸들러마다 전체 경로**를 적는다.
  - 상태 코드는 `@ResponseStatus`로 **모든 핸들러에** 명시한다(조회 200, 생성 201, 본문 없는 성공 204).
  - **핸들러 하나는 유스케이스 하나를 부른다.** 예외는 만든 결과를 그 자리에서 보여 줘야 하는 **생성 응답**뿐이다 — 운동 기록 커밋은 상세를 돌려준다. 이때도 **생성 유스케이스는 식별자만 돌려주고 컨트롤러가 조회 유스케이스로 상세를 만든다.** 그 밖에 생성은 만들어진 리소스 식별자만 돌려준다.
  - **전체 교체(PUT)는 응답 본문을 주지 않는다** → `void` + 204.
  - **스웨거 애너테이션을 달지 않는다.** API 스펙은 문서 테스트(`XxxApiDocumentTest`)가 만든다 — [테스트 컨벤션 §6](test-conventions.md).
  - 예외는 던지기만 하고, 변환은 `@RestControllerAdvice`가 전담한다(try-catch 지양).

```java
@RestController
@RequiredArgsConstructor
public class RoutineController {

    private final GetRoutineUseCase getRoutineUseCase;
    private final CreateRoutineUseCase createRoutineUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines/{routineId}")
    public GetRoutineUseCase.Output getRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        return getRoutineUseCase.execute(new GetRoutineUseCase.Input(loginUserId, routineId));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/routines")
    public CreateRoutineUseCase.Output createRoutine(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateRoutineRequest request
    ) {
        return createRoutineUseCase.execute(request.toInput(loginUserId));
    }
}
```

---

## 2. UseCase

**책임**: 요구사항 하나의 흐름. 기획자와 소통하는 단위("루틴 생성", "루틴 목록 조회")가 곧 클래스 하나다. 포트를 직접 써서 기능을 완성하고, 트랜잭션 경계가 된다.

- **목적**
  - **유스케이스 클래스 하나를 열면 이 API 가 어떤 순서로 무엇을 하는지 전부 보인다.** 멱등 조회 → 사전조건 검증 → 저장이 `execute()` 한 메서드에 줄줄이 적힌다. 입력·출력 모양도 같은 파일에 있다.
  - **모든 기능을 한 클래스에 담지 않는다.** 루틴만 해도 목록·상세·생성·수정·삭제가 있고, 이걸 서비스 하나에 담으면 비대해져 원하는 로직을 찾기 어렵고 테스트도 복잡해진다. 유스케이스마다 클래스를 나눈다.
- **해야 할 일**
  - **리포지토리·DAO·클라이언트를 직접 주입한다.** 다른 feature 의 포트도 그대로 주입한다. 조회 하나를 넘기기만 하는 서비스 메서드를 만들지 않는다.
  - **`Input`·`Output` 을 유스케이스 안에 둔다.** 입력 파라미터는 `Input`, 출력은 `Output` 이라는 이름의 public record 로, 이 유스케이스가 핵심이기 때문에 입·출력도 함께 두어 빠르게 이해하고 바꿀 수 있게 한다.
    - **하위 record 도 유스케이스 안에, 응답 모양 그대로 중첩해 둔다.** 종목 안에 세트가 있으면 `Output.Exercise` 안에 `Output.Exercise.Set` 을 둔다 — 파일을 열면 JSON 구조가 그대로 보인다. 별도 `input/`·`output/` 패키지는 두지 않는다.
    - **이름은 접두어·접미어 없이 내용으로 짓는다**(`Exercise`·`Set`·`Feed`·`Author`). `Input.Exercise`·`Output.Exercise.Set` 처럼 경로가 역할을 말한다. 엔티티와 이름이 같아도 된다 — 중첩 record 의 이름이 엔티티를 가리는 범위는 그 record 를 감싼 record 본문(필드 선언)뿐이라, `execute()` 에서 `Exercise` 는 엔티티, `Output.Exercise` 는 응답이다.
    - **중첩 record 는 import 하지 않고 바깥 이름을 붙여 쓴다**(`Output.Exercise`·`CreateRoutineUseCase.Input.Exercise`). 매퍼는 짝인 유스케이스의 `Input`·`Output` 까지만 import 한다. 그 아래를 import 하면 엔티티 import 와 부딪힌다.
    - **안에서 공통인 조각은 가장 가까운 공통 바깥에 한 번 둔다.** 피드 작성자와 댓글 작성자는 `Output.Feed.Author` 하나를 함께 쓴다 — 감싼 record 의 멤버는 안쪽에서 이름만으로 보인다.
    - **`Input` 은 로그인 사용자 id·경로 변수·본문 필드를 함께 가진다**(`Input(UUID loginUserId, UUID routineId, String name, …)`). `execute(Input input)` 의 인자는 `Input` 하나다.
    - **`Input`·`Output` 은 메서드 없는 순수 DTO 다.** 정적 팩토리(`of`)·변환(`toRoutine`·`addTo`)·계산(`exerciseIds()`)·상수를 두지 않는다. 변환은 아래 두 자리 중 하나가 한다.
    - **값을 옮기기만 하면 한 줄은 `execute()` 가 `new` 로, 여러 줄은 private `toXxx(...)` 가 한다.** 인자가 한 줄에 들어가면 `execute()` 에 둔다(`new FeedComment(input.feedId(), input.loginUserId(), input.content())`·`new Output(profile.getId())`). 인자가 엔티티 하나나 `Input` 의 접근자로 채워지며 여러 줄로 길어지면 그 하나를 받는 private 메서드로 내린다 — `toOutput(profile)`(`GetProfileUseCase`·`GetSettingUseCase`·`GetAppConfigUseCase`), `toProfile(input)`(`CreateProfileUseCase`, 지역 변수로 받아 저장). 인자에 인자 있는 호출·사슬이 끼거나(`latestConsents.isAgreed(ConsentType.TERMS)`·`registeredUser.user().getEmail()`) 하위 record 를 함께 만들 때도 private `toOutput(...)` 이다(`LoginUseCase`·`GetConsentsUseCase`). 인자가 이미 지역 변수들이면(`GetSocialProfileUseCase`·`RefreshTokenUseCase`) 메서드로 빼도 그대로 다시 넘길 뿐이라 `execute()` 에 둔다. `Optional.map` 으로 하나를 옮기는 것도 private 메서드다(`AdminGetUserUseCase.profileOf`).
    - **목록 하나를 그대로 옮기면 private 메서드, 맞물리거나 조립하면 매퍼로 뺀다.** 읽은 목록 하나를 `stream().map(...)` 한 번으로 옮기기만 하면 유스케이스의 private 메서드가 한다(`GetEquipmentsUseCase.toOutput`·`AdminUpdateExerciseUseCase.toInstructions`). 여러 조회 결과를 `toMap` 으로 맞물리거나 `IntStream`·트리·정렬이 필요하면 그 변환은 매퍼가 한다 — 작성자 프로필을 붙이는 목록 응답, 역할별 근육 고르기·설명 순서 정렬, 종목 → 세트 엔티티 트리가 매퍼다. 조회 키를 뽑는 stream(`routines.getContent().stream().map(Routine::getId)`)은 유스케이스의 private 메서드(`routineIdsOf(routines)`)가 한다 — `execute()` 에는 stream 이 남지 않는다. 매퍼가 있으면 그 유스케이스의 변환(생략 값 보정·같은 입력에서 나오는 다른 엔티티)도 매퍼에 모은다(`CreateWorkoutMapper.toWorkout`·`toHeartRate`·`toFeed`).
    - **`Input`·`Output` 은 유스케이스마다 제 것이다. 하위 record 도 공유하지 않는다.** 생성과 수정이 같은 종목·세트를 받아도 각자 `Input.Exercise` 를 둔다. 서비스는 유스케이스의 record 를 받지 않고 값을 받는다(`rankingAudienceService.audienceOf(input.scope(), input.loginUserId())`) — 서비스가 유스케이스 record 를 알면 의존이 거꾸로 흐른다.
  - **매퍼**
    - **유스케이스와 짝으로 그 유스케이스 옆 `mapper/` 에 둔다** — `workout/GetWorkoutUseCase` ↔ `workout/mapper/GetWorkoutMapper`. 매퍼는 그 유스케이스 하나만 쓴다.
    - **`final class` + `private` 생성자 + `public static` 메서드.** 상태도 빈도 없다. 패키지가 갈리고, 테스트 픽스처도 프로덕션과 같은 길로 엔티티를 만들어야 해서 메서드는 `public` 이다.
    - **이름은 결과로 짓는다** — 출력은 `toOutput(...)`(목록만 만들면 `toFeeds(...)`), 입력은 만들 엔티티로 `toRoutine(input)`·`toWorkout(input, userId, clientId)`. 유스케이스 private 메서드로 옮길 때도 같은 이름을 쓴다.
    - 맞물리는 데 필요한 맵·집합(`exerciseById`·`personalRecordSetIds`)은 매퍼 안에서 만든다. 유스케이스는 조회 결과(엔티티·`Slice`·목록)를 그대로 넘긴다.
    - **매퍼 인자에는 리포지토리·클라이언트 호출을 두지 않는다.** 읽은 결과는 전부 지역 변수로 받아 넘긴다 — `List<MuscleCategory> muscles = muscleCategoryRepository.findAll();` 처럼 무엇을 읽었는지 이름을 붙이면 `return GetExercisesMapper.toOutput(exercises, exerciseMuscles, muscles, equipments, mediaProperties)` 한 줄로 흐름이 보인다. 조건부로만 읽는 묶음(피드가 있을 때만 읽는 좋아요·댓글)은 private 메서드 안에서 읽고 그 안에서 매퍼를 부른다(`GetWorkoutUseCase.feedOf`).
  - **트랜잭션 경계다.** 읽기 유스케이스는 `execute()` 에 `@Transactional(readOnly = true)`, 쓰기 유스케이스는 `@Transactional`. 클래스가 아니라 메서드에 붙여 `execute()` 를 읽을 때 경계가 함께 보이게 한다. 서비스·리포지토리에는 두지 않는다.
  - **이벤트 리스너는 진입점이다.** 컨트롤러처럼 유스케이스에 둔다 — `@EventListener public void execute(FeedLikedEvent event)`. 같은 트랜잭션 안에서 처리하면 `@EventListener`, 커밋 뒤에 외부로 내보내면 `@TransactionalEventListener`.
  - **지역 변수는 의존 객체에서 가져온 값에만 둔다.** 리포지토리·서비스·클라이언트 호출 결과(`followRepository.countByFolloweeId(...)`·`rankingAudienceService.audienceOf(...)`)와 그 호출을 품은 private 메서드의 결과(`getTitle(workout)`·`feedOf(feed, workout, loginUserId)`·`latestConsentsOf(userId)`)는 이름 있는 지역 변수로 먼저 받는다. 무엇을 읽었는지가 흐름이기 때문이다. 반면 지역 값만 가공하는 private 메서드(`exerciseIdsOf(input.exercises())`·`getPageRequest(input)`·`monthOf(input.yearMonth())`·`scaled(volume)`)·인자 없는 접근자(`exerciseMuscles.muscleIds()`)·정적 팩토리(`ImageType.fromContentType(...)`·`FeedVisibility.visibleTo(false)`)·`Instant.now()`·`new X(...)`·람다는 호출 인자에 바로 넣는다 — 이미 메서드로 이름을 붙였으니 변수로 한 번 더 이름 붙이지 않는다. 같은 값을 두 번 이상 쓰면(`exerciseIds` 로 근육 둘 읽기·`feedIds` 로 카운트 셋·`pageQuery` 의 `findPage`·`firstRank()`) 지역 변수다.
  - **`execute()` 의 문장은 같은 높이로 적는다.** 처음 보는 사람도 "무엇을 읽고, 무엇을 확인하고, 무엇을 저장하는지" 순서만 읽히게 한다. 세부 구현은 이름을 붙여 private 메서드로 내린다.
    - stream 으로 거르고·바꾸고·모으는 것(`map`·`filter`·`distinct`·`flatMap`·`concat`) → `referencedFeedIdsOf(notifications)`·`exerciseIdsOf(workouts)`·`exerciseIdsOf(input.exercises())`. 이름은 돌려주는 것 + `Of`, 걸러 내는 뜻이 있으면 그 뜻을 이름에 싣는다(`linkedRoutineIdsOf` — 루틴 없이 한 기록은 뺀다).
    - 대상마다 다른 조립(`CreateReportUseCase.reportOnFeed`·`reportOnComment`·`reportOnUser`), 한 묶음의 여러 줄 삭제(`WithdrawUseCase.deleteAllDataOf`·`DeleteWorkoutUseCase.deleteFeed`), `Optional` 사슬·삼항·널 검사로 값 하나를 고르는 것(`GetWorkoutUseCase.bodyWeightAt`·`heartRateVisibleTo`·`weightHiddenFrom`), 조건에 따라 쿼리를 고르는 것(`GetRoutinesUseCase.findRoutines` — `updatedSince` 가 있으면 동기화 쿼리), 값이 있을 때만 하는 검증(`verifyLinkedRoutineExists`), 계산(`rankOf` — 앞선 사람 수 + 1), 조건부로만 읽는 묶음(`GetWorkoutUseCase.feedOf`).
    - **인자는 쓰는 값만 받는다.** `Input` 을 통째로 넘기지 않고 꺼내 넘긴다 — `findRoutines(input.loginUserId(), input.updatedSince(), getPageRequest(input))`·`verifyLinkedRoutineExists(input.routineId())`·`exerciseIdsOf(input.exercises())`. 입력 필드를 거의 다 쓰는 조립(`CreateReportUseCase.reportOnFeed(input)`)만 `Input` 을 받는다.
    - **의미 단위마다 빈 줄로 나눈다.** 대상 읽기·검증 / 딸린 데이터 읽기(하나씩) / 계산·조립 / 저장·부수 효과 / 반환 사이에 빈 줄을 둔다. 두 번 이상 써서 변수로 둔 조회 키는 그 키로 읽는 첫 줄에 붙이고, 같은 단위인데 떨어져 있으면 옮겨 붙인다(`feedIds` 는 좋아요·댓글 수를 세는 줄 바로 위). 조기 종료 `if` 블록 뒤에도 빈 줄을 둔다.
    - private 메서드는 `execute()` 아래에 부르는 순서대로 둔다. 서비스·리포지토리처럼 다른 유스케이스가 부를 자리가 아니라 이 흐름의 문장에 붙인 이름이다.
  - **판단은 이름을 가진 자리에 둔다.** 존재 검증·소유자 검증·멱등 판단은 도메인 메서드(`routine.verifyOwner`·`verifyNotDeleted`)나 공유 규칙 서비스(`feedVisibilityService.getVisibleFeed`)·리포지토리 `default`(`exerciseRepository.verifyAllExistByIdIn`·`refreshTokenRepository.getByTokenValue`)가 이름을 붙여 답한다. 유스케이스에 `orElseThrow`·`if (!exists) throw` 를 두지 않는다. 유스케이스에 남는 분기는 "알림을 끈 사용자면 보내지 않는다" 같은 **흐름의 조기 종료**까지다. 값을 고르는 분기(어느 쿼리로 읽을지, 숨길지)는 private 메서드에 이름을 붙여 둔다.
  - **있으면·없으면 두 갈래로 끝까지 갈리는 판단은 `Optional` 사슬로 적는다.** 재전송(`clientId`)처럼 "이미 만든 게 있으면 그걸 돌려주고, 없으면 새로 만든다"는 `findXxx(...).map(this::toOutputOfCreated).orElseGet(() -> create(input))` 한 문장이다(`CreateRoutineUseCase`·`CreateWorkoutUseCase`). `Optional` 을 지역 변수로 받아 `isPresent()`·`get()` 으로 푸는 것은 두지 않는다. 있을 때의 검증·응답은 `toOutputOfCreated(created)`, 없을 때의 조회 → 검증 → 저장은 `create(input)` 이 맡고, `create` 안은 `execute()` 와 같은 규칙으로 적는다.
- **하지 말 것**
  - 유스케이스가 유스케이스를 부르지 않는다. 합치는 자리는 컨트롤러의 생성 응답뿐이다(§1).
  - 컬렉션 변환을 `execute()` 에 펼치지 않는다 → 응답·엔티티 조립은 private `toXxx` 나 매퍼로, 조회 키 뽑기는 private 메서드로 내린다. 흐름과 매핑이 섞이면 흐름이 안 보인다.
  - **흐름 자체를 private 메서드로 숨기지 않는다.** 조회 → 검증 → 저장의 각 문장은 `execute()` 에 그대로 남는다. 예외는 `Optional` 사슬로 두 갈래가 되는 재전송 판단뿐이고, 그때는 없을 때의 흐름이 `create(input)` 에 그대로 옮겨 간다. void 검증 메서드를 `map` 에 끼우려고 `return routine` 을 덧댄 어댑터도 만들지 않는다.
- **규칙**
  - 클래스명 `{동사}{대상}UseCase`(`CreateRoutineUseCase`·`GetRoutinesUseCase`), 공개 메서드는 **`execute(Input)` 하나**. 받을 것이 없는 조회는 `execute()` 로 두고 `Input` 을 만들지 않는다(`GetExercisesUseCase`). `@Component` + `@RequiredArgsConstructor`.
  - **기능 하나 = 클래스 하나.** 엔드포인트마다, 이벤트마다 유스케이스가 하나씩 있다. 액터가 다르면(사용자·관리자) 같은 조회라도 따로 둔다(`AdminXxxUseCase`).

```java
@Component
@RequiredArgsConstructor
public class CreateRoutineUseCase {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            UUID clientId,
            String name,
            boolean aiGenerated,
            List<Exercise> exercises
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<Set> sets
        ) {

            public record Set(
                    BigDecimal defaultWeight,
                    Integer targetReps,
                    Integer targetDuration
            ) {
            }
        }
    }

    public record Output(
            UUID routineId
    ) {
    }

    @Transactional
    public Output execute(Input input) {
        return routineRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId())
                .map(this::toOutputOfCreated)
                .orElseGet(() -> create(input));
    }

    private Output toOutputOfCreated(Routine created) {
        created.verifyNotDeleted();
        return new Output(created.getId());
    }

    private Output create(Input input) {
        exerciseRepository.verifyAllExistByIdIn(exerciseIdsOf(input.exercises()));
        Routine newRoutine = CreateRoutineMapper.toRoutine(input);

        Routine routine = routineRepository.save(newRoutine);

        return new Output(routine.getId());
    }

    private Set<UUID> exerciseIdsOf(List<Input.Exercise> exercises) {
        return exercises.stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
    }
}
```

```java
public final class CreateRoutineMapper {

    private CreateRoutineMapper() {
    }

    public static Routine toRoutine(Input input) {
        Routine routine = new Routine(input.loginUserId(), input.clientId(), input.name(), input.aiGenerated());
        for (Input.Exercise exercise : input.exercises()) {
            RoutineExercise added = routine.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight(),
                    set.targetReps() == null ? 0 : set.targetReps(),
                    set.targetDuration() == null ? 0 : set.targetDuration()));
        }

        return routine;
    }
}
```

```java
@Transactional(readOnly = true)
public Output execute(Input input) {
    Routine routine = routineRepository.getByIdAndDeletedAtIsNull(input.routineId());
    routine.verifyOwner(input.loginUserId());
    List<Exercise> exercises = exerciseRepository.findAllByIdIn(routine.exerciseIds());

    return GetRoutineMapper.toOutput(routine, exercises);
}
```

---

## 3. Service

**책임**: 둘 이상의 유스케이스가 함께 지키는 규칙. **필요에 의해 태어난다.**

- **언제 만드는가**
  - 유스케이스를 나누면 비슷한 코드가 여럿 생긴다. 그중 **같은 액터가 같은 이유로 바꾸는 진짜 중복**만 서비스로 뺀다. "피드를 찾고, 차단 사이거나 비공개면 볼 수 없다" 는 댓글 작성·댓글 좋아요·피드 좋아요가 똑같이 지키는 공개 범위 규칙이라 `FeedVisibilityService.getVisibleFeed` 가 된다.
  - **이미 이름이 붙은 호출을 차례로 부르기만 하면 서비스가 아니다.** "지우지 않은 루틴을 찾고 소유자를 확인한다" 는 리포지토리 `getByIdAndDeletedAtIsNull` 과 엔티티 `verifyOwner` 두 문장이라, 세 유스케이스가 쓰더라도 각 `execute()` 에 그대로 적는다. 서비스는 그 둘을 잇는 판단(차단 여부를 읽어 공개 범위에 넘기기 등)이 따로 있을 때만 만든다.
  - **있는지만 확인하는 규칙은 서비스가 아니다.** "없으면 `XXX_NOT_FOUND`" 는 리포지토리 `default` 메서드로 둔다 — 조회는 `getXxx`, 존재 확인은 `verifyExistsByXxx`·`verifyAllExistByXxx`(`exerciseRepository.verifyAllExistByIdIn`). 같은 조회가 상황마다 다른 코드를 던지면 이름으로 구분한다 — 상대 사용자는 `userProfileRepository.getByUserId`(`USER_NOT_FOUND`), 로그인 사용자 자신의 프로필은 `getMyProfile`·`verifyMyProfileExists`(`PROFILE_NOT_FOUND`, 온보딩 전). 서비스는 소유자·공개 범위·차단·동의 판처럼 조회에 판단이 붙을 때만 만든다.
  - 유스케이스 하나만 쓰는 규칙은 그 유스케이스에 둔다. 두 번째 호출자가 생길 때 서비스로 올린다.
- **해야 할 일**
  - 규칙 하나를 가진 메서드를 둔다(`verify`·`get`). 엔티티·값을 돌려주고 **`Output` 을 만들지 않는다.**
  - 자기 feature 의 리포지토리·DAO 만 주입한다. 규칙의 주인 feature 에 둔다 — 공개 범위를 확인한 피드 조회는 댓글·좋아요가 쓰더라도 `social` 의 서비스다.
- **하지 말 것**
  - **한 줄 위임을 두지 않는다.** `routineRepository.deleteAllByUserId(userId)` 를 감싸기만 하는 메서드는 서비스가 아니라 간접 참조다. 유스케이스가 리포지토리를 직접 부른다.
  - 서비스가 서비스를 부르지 않는다. 트랜잭션을 걸지 않는다(유스케이스 몫).
  - 응답 조립·흐름 조율을 두지 않는다. 그건 유스케이스다.
- **규칙**
  - **클래스명은 지키는 규칙을 말한다** — `{대상}{목적}Service`(`FeedVisibilityService`·`UserReachabilityService`·`RankingAudienceService`·`FeedDeletionService`). feature 이름만 붙인 `XxxService` 를 두지 않는다 — 성격이 다른 메서드가 같은 클래스에 붙기 쉽다. 목적이 둘이면 서비스도 둘로 나눈다. `@Service` + `@RequiredArgsConstructor`.

```java
@Service
@RequiredArgsConstructor
public class FeedVisibilityService {

    private final FeedRepository feedRepository;
    private final BlockRepository blockRepository;

    public Feed getVisibleFeed(UUID loginUserId, UUID feedId) {
        Feed feed = feedRepository.getById(feedId);
        boolean blocked = blockRepository.existsBetween(loginUserId, feed.getUserId());
        feed.verifyVisibleTo(loginUserId, blocked);

        return feed;
    }
}
```

---

## 4. Domain (JPA 엔티티)

**책임**: 비즈니스 규칙과 불변식(invariant)을 스스로 지킨다.

**엔티티가 곧 도메인 모델이다.** `domain/` 에 `@Entity` 를 두고 `Entity` 접미어를 붙이지 않는다(`Routine`·`Workout`·`UserProfile`). 영속성 애너테이션이 도메인에 붙는 것을 허용한다 — 도메인 엔티티와 영속성 엔티티를 따로 두고 변환하는 비용이 얻는 것보다 크고, 실제로 영속성 기술이 바뀔 가능성은 매우 낮다. 같은 값을 담은 record 를 따로 만들지 않는다.

- **유효성 검사는 둘로 가른다**
  - **입력 데이터 유효성**(비었는가·공백인가·목록이 비었는가)은 시스템 가장 앞단인 컨트롤러 계약(`@NotNull`·`@NotBlank`·`@NotEmpty`)이 거른다(§7). 그 아래 계층은 값이 채워져 있다고 믿고 쓴다.
  - **도메인 정책**(값의 범위·개수 상한·시각의 앞뒤)은 도메인이 지킨다. 루틴의 종목 100개 상한은 `Routine.addExercise` 가, 세트 100개 상한은 `RoutineExercise.addSet` 이, 세트 계획값의 음수 금지는 `RoutineSet` 생성자가, 운동 기간의 앞뒤는 `Workout` 생성자가 본다. 위반은 `FitsetClientErrorException(INVALID_REQUEST)` 로 던진다. 이 정책은 우리 비즈니스에 국한된 것이라 요청 DTO 가 아니라 도메인에 있어야 하고, 엔티티를 코드로 직접 만들어도 같은 규칙을 지난다.
- **해야 할 일**
  - **말이 안 되는 상태를 생성자가 막는다.** 그 검증을 지나지 않은 엔티티는 만들어질 수 없다.
  - **여러 조건을 잇는 정책 검사는 이름 있는 `private static void verifyXxx(...)` 로 뺀다.** 생성자·변경 메서드·정적 팩토리는 첫 줄에서 그것을 부르고 바로 값을 채운다(`Workout.verifyPeriod`·`WorkoutHeartRate.verifyZoneSeconds`). 서로 다른 값의 규칙을 한 조건식에 몰지 않고 값마다 나눈다(`MuscleCategory.update` → `verifyName`·`verifyDescription`·`verifyRecoveryHalfLife`). 이름은 지키는 규칙대로(`verifyNotNegative`·`verifyContentLength`), 메서드는 부르는 메서드 바로 아래에 둔다. 조건 하나짜리(`exercises.size() >= MAX_EXERCISES`)는 그대로 둔다.
  - **소유권·상태 검증을 엔티티가 답한다.** `routine.verifyOwner(loginUserId)`·`routine.verifyNotDeleted()` 로 묻는다. 유스케이스가 `getUserId()` 를 꺼내 비교하지 않는다.
  - **전체 교체는 한 메서드가 맡는다.** `replaceWith(source)` 하나로 값과 자식을 통째로 갈아 끼운다. 호출부가 "비우고 다시 채우는" 순서를 알 필요가 없다.
  - **애그리거트는 연관관계로 묶는다.** 루트에서 `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true)` + `@OrderBy("sortOrder asc")`, 자식은 `@ManyToOne(fetch = LAZY)`. 자식을 더하는 일은 루트의 `addXxx` 가 하고 `sortOrder` 는 `size()` 로 매긴다. **다른 애그리거트는 식별자로 가리킨다**(`RoutineExercise.exerciseId`·`Workout.routineId`).
  - **목록에서 자식을 다시 읽는 자리는 `@BatchSize` 로 묶는다.** 루틴 한 페이지를 펼치면 루틴마다 종목을, 종목마다 세트를 묻게 되므로, 한 번에 떠 오도록 한다.
  - **파생값은 저장하지 않고 계산한다.** 계산이 그 값의 것이면 엔티티에 둔다(`routine.setCount()`·`set.oneRepMax()`). 조회 조건·정렬에 써야 하는 값만 엔티티가 저장할 때 계산해 컬럼에 둔다(세트의 `record_value`) — 쿼리에 계산식을 다시 쓰지 않는다.
  - **저장 형태 그대로 갖는다.** 미디어는 키(`thumbnails/bench.webp`)를 갖고, 기저 주소를 붙이는 일은 `Output` 이 `MediaProperties` 로 한다.
  - 식별자는 UUID 이며 **JPA 가 자동 생성**한다. 랜덤(v4) 대신 **시퀀셜(시간순) UUID**: `@UuidGenerator(style = UuidGenerator.Style.TIME)`.
  - **클래스 이름은 API 리소스 이름을 따른다.** 테이블 이름이 달라도(`workout_template`) 코드는 `Routine` 이다. 테이블·컬럼 이름은 `@Table`·`@Column` 이 안다.
- **하지 말 것**
  - **같은 값의 record 사본을 만들지 않는다.** `NewXxx` 커맨드도 두지 않는다 — 저장 전 값은 `Input` 이 만든 엔티티다(§2).
  - **널검사·방어적 복사·널 보정을 하지 않는다.** 입력 유효성은 컨트롤러 계약이, 생략된 값 채우기는 `Input` 이 이미 맡는다.
  - `@Setter` 전면 개방 금지. 상태 변경은 의미 있는 메서드 하나로 노출한다.
  - `Input`·`Output`·요청 DTO 를 참조하지 않는다. 엔티티는 와이어 포맷을 몰라야 한다.
  - **값객체는 규칙이 빈 값 검사뿐이면 만들지 않는다.** 다만 **열거형으로 표현되는 값은 `String` 대신 열거형으로 받는다**(`AuthProvider`). 계산 규칙과 테스트를 가진 값 객체는 남긴다(`RecoveryWindow`·`RankingWindow`). **정책이 있는데 그 값을 쥔 엔티티가 없으면 값 객체로 만든다**(`WeeklyStreak` — 주간 연속 운동), 여러 엔티티 목록에 걸친 규칙은 일급 컬렉션으로 둔다(`UserConsents` — 동의 항목 구성·필수 검증·변경분, `ExerciseMuscles` — 역할 겹침 검증·종목별 역할별 근육). 리포지토리가 목록을 돌려주는 일급 컬렉션은 `Streamable` 을 구현하고 `valueOf(Streamable)` 을 두어 리포지토리가 바로 돌려주게 한다(`ExerciseMuscleRepository.findByExerciseIdIn`, 집계 수 `FeedCounts`·`FollowerCounts`·`CommentLikeCounts` — 집계에 없는 대상은 `countOf` 가 0). 유스케이스의 private·static 메서드에 정책을 두지 않는다.
- **테스트**
  - 도메인 규칙은 엔티티만 만들어 단위 테스트한다(`RoutineTest` — 종목·세트 상한, 음수 금지, 소유자 검증). 리포지토리도 스프링도 필요 없다.
  - 엔티티 식별자는 영속화 시점에 생기므로 **DB 없이 도는 단위 테스트에서는 비어 있다.** id 로 맞물리는 테스트가 필요하면 픽스처가 리플렉션으로 심는다(`MuscleCategoryFixture.chestEntity(id)`). 목으로 엔티티를 흉내 내지 않는다.

```java
@Entity
@Table(name = "workout_template")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Routine extends BaseEntity {

    private static final int MAX_EXERCISES = 100;

    @OneToMany(mappedBy = "routine", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    @BatchSize(size = 100)
    private final List<RoutineExercise> exercises = new ArrayList<>();

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.ROUTINE_FORBIDDEN);
        }
    }

    public RoutineExercise addExercise(UUID exerciseId) {
        if (exercises.size() >= MAX_EXERCISES) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        RoutineExercise exercise = new RoutineExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }
}
```

---

## 5. Repository · DAO · Client (포트)

**책임**: 외부 자원 접근. DB·캐시·다른 서버와 통신하는 자리다. 그 이상의 로직은 두지 않는다.

리포지토리는 **`JpaRepository<T, UUID>`** 를 상속한다. `findById`·`save`·`saveAll`·`delete` 같은 기본 CRUD 는 상속받은 것을 쓰고 다시 선언하지 않는다. 그 밖의 조회·삭제만 도메인 언어로 선언한다. 테스트도 같은 리포지토리의 `save` 로 데이터를 심는다(테스트 컨벤션 §5).

- **해야 할 일**
  - `JpaRepository<T, UUID>` 를 상속하고, 기본 CRUD 밖의 메서드만 도메인 언어로 선언한다(`findAllByUserIdIn`·`findByIdAndDeletedAtIsNull`).
  - **파생 쿼리로 먼저 쓴다.** 조건·정렬이 이름에 다 들어가면 그대로 둔다(`findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc`). 이름으로 안 되는 조회는 `@Query`(JPQL)로 선언한다.
  - **엔티티로 읽을 수 있으면 읽기 모델을 만들지 않는다.** 루틴 목록은 `Slice<Routine>` 로 읽고 종목 수·세트 수는 엔티티가 센다. 다른 테이블의 집계 하나만 필요하면 그 값만 담는 작은 record 를 그 쿼리가 있는 feature 의 `domain/` 에 둔다(`workout.domain.RoutineLastPerformed`). 응답 모양을 통째로 투영하는 `XxxSummary` 는 두지 않는다.
  - **QueryDSL 은 조건이 요청마다 달라지는 조회에만 쓴다.**
    - 조건이 고정된 집계는 집계하는 엔티티의 리포지토리에 `@Query` 로 두고 `select new` 로 작은 record 에 담는다(`WorkoutRepository.findDailyWorkoutsSince`·`WorkoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween`). record 는 그 값을 쓰는 feature 패키지에 둔다(`stats.DailyWorkout`·`recovery.ExerciseLoad`).
    - 조건이 요청마다 달라지는 조회는 그 feature 패키지의 `XxxQueryDslRepository`(`@Repository`)에 둔다(`WorkoutQueryDslRepository`, 팔로잉 범위가 붙는 랭킹 집계). 조건이 둘뿐이면 파생 쿼리 두 개가 더 읽기 쉽다.
    - 새 `XxxQueryDslRepository` 는 infra `QuerydslConfig` 의 `@Import` 에 더한다. domain 패키지는 컴포넌트 스캔하지 않는다.
  - **Q 타입은 static import 로 소문자 그대로 쓴다**(`workout.userId.eq(userId)`). 대문자 상수로 다시 이름 붙이지 않는다 — 이미 싱글턴이다. 같은 테이블을 한 쿼리에서 두 번 가리킬 때만 별칭을 새로 만든다(`new QWorkoutExerciseSet("rival")`).
  - **QueryDSL 은 OpenFeign 포크(`io.github.openfeign.querydsl`)를 쓴다.** 본가 `com.querydsl` 은 5.1.0(2024)에서 멈췄다. 7.0 에서 `sum()` 이 `sumLong()`·`sumBigDecimal()` 로 갈렸으니 집계는 돌려받을 폭을 이름으로 고른다. Q 클래스는 애너테이션 프로세서가 `build/generated` 에 만들고 커밋하지 않는다.
  - **외부 서버 호출은 `XxxClient`, 캐시는 `XxxCache`** 로 이름 짓고 `client/` 에 둔다. 입·출력은 단일 값·엔티티·record 무엇이든 되지만, 파라미터가 많아지면 `XxxRequest`·`XxxResponse` 로 묶는다. 응답값이 비즈니스 규칙을 갖게 되면 도메인 이름을 붙여 `domain/` 으로 올린다.
- **하지 말 것**
  - 비즈니스 판단(권한·상태) 금지 → Domain·Service 몫.
  - **`Tuple` 을 밖으로 내보내지 않는다.** 조회하는 쪽에서 `Projections.constructor` 로 값 타입에 바로 담는다.
- **규칙**
  - 인터페이스명 `XxxRepository`, DAO 는 `XxxDao`(`@Repository`).
  - 페이지 목록은 **한 건 더 읽어 `hasNext` 를 판단**한다. 스프링 데이터로 읽으면 `Slice<T>` + `Pageable`(`PageQuery.of(page, limit).toPageRequest()`), QueryDSL 로 읽으면 `offset`/`limit + 1`. 정렬은 정렬키와 `id`를 함께 걸어 순서를 고정한다.
  - **PK 한 건 조회는 스프링 데이터 리포지토리로 한다.** QueryDSL 로 다시 쓰지 않는다.
  - **"없으면 `XXX_NOT_FOUND`" 단건 조회는 리포지토리 `default` 메서드 `getXxx` 로 둔다.** `findXxx` 는 `Optional` 을 돌려주고, 같은 조건의 `getXxx` 가 엔티티를 돌려주거나 그 대상의 `NOT_FOUND` 를 던진다(`findByIdAndDeletedAtIsNull` → `getByIdAndDeletedAtIsNull`). 대상마다 에러 코드가 리포지토리 한 곳에서 정해져, 호출하는 곳은 `orElseThrow` 를 반복하지 않는다. 없을 때 `NOT_FOUND` 가 아닌 예외를 던지는 조회도 같다 — 그 코드를 던지는 `getXxx` 를 둔다(로그인 실패 `getByLoginId` → `ADMIN_LOGIN_FAILED`, 토큰 `getByTokenValue` → `AUTH_REFRESH_TOKEN_INVALID`, 내 프로필 `getMyProfile` → `PROFILE_NOT_FOUND`). 존재·부재 확인도 `verifyExistsByXxx`·`verifyMyProfileNotExists` 처럼 `default` 로 둔다. 유스케이스에는 `orElseThrow`·`if (!exists) throw` 가 남지 않는다.

```java
public interface RoutineRepository extends JpaRepository<Routine, UUID> {

    Optional<Routine> findByIdAndDeletedAtIsNull(UUID id);

    default Routine getByIdAndDeletedAtIsNull(UUID id) {
        return findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ROUTINE_NOT_FOUND));
    }

    Optional<Routine> findByUserIdAndClientId(UUID userId, UUID clientId);

    Slice<Routine> findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(UUID userId, Pageable pageable);


    void deleteAllByUserId(UUID userId);
}
```

---

## 6. 예외 처리 · 에러 코드

**원칙**: 모든 도메인/애플리케이션 예외는 `FitsetErrorResponseException` 계열로 통일하고, HTTP 변환은 전역 핸들러가 전담한다. 각 계층에서 try-catch로 응답을 만들지 않는다. **클라이언트 잘못과 서버 잘못은 타입으로 갈라 둔다** — 핸들러가 상태 코드를 다시 해석하지 않고 로그 레벨을 정할 수 있어야 한다.

```
core.domain.common.exception/            fitset-core:domain — 엔티티도 던진다
├── errorcode/
│   ├── ErrorCode (interface)
│   │   ├── ClientErrorCode (enum, 4xx)
│   │   └── ServerErrorCode (enum, 5xx)
│   └── InitializationErrorCode (enum)    HTTP 응답이 아니다 — ErrorCode 를 구현하지 않는다
├── custom/
│   ├── FitsetErrorResponseException (abstract)
│   │   ├── FitsetClientErrorException(ClientErrorCode)  → 핸들러가 warn 로그
│   │   └── FitsetServerErrorException(ServerErrorCode)  → 핸들러가 error 로그 + 스택트레이스
│   └── FitsetInitializationException     기동을 멈춘다 — 핸들러를 거치지 않는다

core.infra.web/                          fitset-core:infra — 실행 모듈이 WEB 그룹으로 켠다
├── GlobalExceptionHandler
└── ApiError · FieldErrorDetail          응답 본문
```

`core.domain.common.exception` 은 **역할별로 하위 폴더를 나눈다.** feature 패키지를 하위 개념으로 나누지 않는 규칙(§구조)과 어긋나 보이지만, 여기 있는 것은 도메인 개념이 아니라 `에러 정의`·`던질 예외`·`HTTP 변환` 이라는 서로 다른 역할이고, 파일이 늘어나는 축도 각각 다르다.

### 6.1 ErrorCode · ClientErrorCode · ServerErrorCode

- 에러의 단일 원천. `code`(enum 이름) · 에러 종류(`ErrorType`) · 기본 메시지를 한 곳에 정의한다.
- 코드는 **`자원_문제`** (UPPER_SNAKE). 자원명은 리소스 네이밍을 그대로 대문자화(리소스 `routines` → `ROUTINE_*`).
- 신규 에러는 **에러 종류에 맞는 enum 쪽에**(서버 오류 `INTERNAL` 은 `ServerErrorCode`) 추가하고, [api-conventions.md](./api-conventions.md)의 에러 코드 작성 규칙을 따른다. 두 enum 에 같은 이름을 두지 않는다 — 응답의 `code` 는 enum 이름이라 겹치면 클라이언트가 구분할 수 없다.

```java
public interface ErrorCode {

    String name();

    ErrorType getType();

    String getMessage();
}

@Getter
@RequiredArgsConstructor
public enum ClientErrorCode implements ErrorCode {

    INVALID_REQUEST(ErrorType.INVALID_INPUT, "요청값이 올바르지 않습니다."),
    UNAUTHORIZED(ErrorType.UNAUTHENTICATED, "인증에 실패했습니다."),
    ROUTINE_NOT_FOUND(ErrorType.NOT_FOUND, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(ErrorType.FORBIDDEN, "해당 루틴에 접근할 수 없습니다.");

    private final ErrorType type;
    private final String message;
}

@Getter
@RequiredArgsConstructor
public enum ServerErrorCode implements ErrorCode {

    INTERNAL_ERROR(ErrorType.INTERNAL, "서버 내부 오류가 발생했습니다.");

    private final ErrorType type;
    private final String message;
}
```

### 6.2 FitsetErrorResponseException 계열

- `FitsetErrorResponseException` 은 **추상 클래스**다. 직접 던지지 않고 `FitsetClientErrorException`·`FitsetServerErrorException` 중 하나를 던진다.
- **Domain·Service·UseCase 가 던지는 것은 대부분 `FitsetClientErrorException`** 이다. 요청이 가리키는 리소스가 없거나, 남의 것이거나, 규칙에 어긋나는 경우다.
- `FitsetServerErrorException` 은 **서버 쪽 책임이라 알림·추적이 필요한 실패**에만 쓴다(외부 연동 실패, 복구 불가능한 내부 상태). 이걸 던지면 스택트레이스가 `error` 로 남는다.
- 잡을 때는 `FitsetErrorResponseException` 으로 잡는다(계열 전체를 뜻한다).

```java
@Getter
public abstract class FitsetErrorResponseException extends RuntimeException {

    private final ErrorCode errorCode;

    protected FitsetErrorResponseException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}

public class FitsetClientErrorException extends FitsetErrorResponseException {

    public FitsetClientErrorException(ClientErrorCode errorCode) {
        super(errorCode);
    }
}
```

### 6.3 전역 예외 핸들러

- `@RestControllerAdvice` 한 곳에서 예외 → 규약(api-conventions §5 오류 응답)의 `error` 포맷으로 변환한다.
- **모든 응답은 로그를 남긴다.** 4xx 는 `warn`(메시지만), 5xx 는 `error`(스택트레이스까지). 로그 없이 나가는 응답이 있으면 장애를 사후에 추적할 수 없다.
- **5xx 는 `SlackErrorNotifier` 로 알린다.** 에러 코드·요청 경로·예외·`trace_id` 를 비동기로 보낸다. 웹훅(`fitset.slack.error-webhook-url`)이 비면 보내지 않는다.
- API 호출은 `RequestLoggingFilter` 가, 외부 공급자 호출은 `ClientLoggingInterceptor` 가 메서드·경로·상태·소요시간을 한 줄씩 남긴다. **요청·응답 본문은 남기지 않는다** — 토큰·이메일·건강정보가 섞여 들어가고 로그는 Datadog(미국)으로 나간다. 핸들러가 다시 남기지 않는다.
- 처리 대상:
  - `FitsetClientErrorException` → 해당 `ClientErrorCode`의 상태·코드로 응답 + `warn`.
  - `FitsetServerErrorException` → 해당 `ServerErrorCode`의 상태·코드로 응답 + `error`.
  - `MethodArgumentNotValidException`(`@Valid` 검증 실패) → `INVALID_REQUEST` + 필드별 `details`.
  - **요청값을 읽다 실패한 예외도 같이 `INVALID_REQUEST`(400)** + `details` 로 답한다. `MethodArgumentTypeMismatchException`(`@PathVariable UUID` 에 UUID 가 아닌 값, `page` 에 숫자가 아닌 값) · `MissingServletRequestParameterException`(필수 파라미터 누락) · `HttpMessageNotReadableException`(본문 JSON 파싱 실패)다. **핸들러를 두지 않으면 클라이언트 잘못이 서버 잘못으로 나간다** — 앞의 것은 `ErrorResponse` 를 구현하지 않아 catch-all 에 걸려 `500` 이 되고, 뒤의 둘은 `400` 이지만 `code` 가 규약에 없는 `BAD_REQUEST` 가 된다.
  - 그 외 미처리 예외 → `INTERNAL_ERROR`(500). 스택트레이스는 로그로만, 응답 본문에 노출 금지.

```java
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(FitsetClientErrorException.class)
    public ResponseEntity<ApiError> handleClientError(FitsetClientErrorException e) {
        return clientError(e.getErrorCode(), List.of(), e);
    }

    @ExceptionHandler(FitsetServerErrorException.class)
    public ResponseEntity<ApiError> handleServerError(FitsetServerErrorException e) {
        return serverError(e.getErrorCode(), e);
    }

    private ResponseEntity<ApiError> clientError(ErrorCode code, List<FieldErrorDetail> details, Exception e) {
        log.warn("[{}] {}", code.name(), e.getMessage());
        return ResponseEntity.status(toHttpStatus(code.getType()))
                .body(new ApiError(code.name(), code.getMessage(), details));
    }

    private ResponseEntity<ApiError> serverError(ErrorCode code, Exception e) {
        log.error("[{}] {}", code.name(), e.getMessage(), e);
        return ResponseEntity.status(toHttpStatus(code.getType()))
                .body(new ApiError(code.name(), code.getMessage(), List.of()));
    }

    private HttpStatus toHttpStatus(ErrorType type) {
        return switch (type) {
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
```

### 6.4 기동 실패 (InitializationErrorCode)

- **설정값이 비면 요청을 받기 전에 기동을 멈춘다.** `@ConfigurationProperties` record 의 compact 생성자에서 검증하고 `FitsetInitializationException` 을 던진다.
- 이건 **HTTP 에러가 아니다.** `InitializationErrorCode` 는 `ErrorCode` 를 구현하지 않고 상태 코드도 없다. `FitsetInitializationException` 도 `FitsetErrorResponseException` 을 상속하지 않는다 — 전역 핸들러가 잡을 일이 없다.
- **선택값은 검증하지 않는다.** `fitset.jwt.private-key`·`key-id`(미주입 시 `RsaKeyProvider` 가 기동 시 키페어 생성) · `fitset.oauth.google.client-id`·`apple.client-ids`(미설정 시 `aud` 검증 생략)가 그렇다. 기본값이 있는 설정을 필수로 막으면 로컬 기동이 깨진다.

```java
@ConfigurationProperties(prefix = "fitset.media")
public record MediaProperties(String baseUrl) {

    public MediaProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new FitsetInitializationException(InitializationErrorCode.MEDIA_BASE_URL_EMPTY);
        }
    }

    public String url(String key) {
        return baseUrl + "/" + key;
    }
}
```

**왜 필요한가.** 검증이 없으면 `base-url` 이 비어도 기동에 성공하고, 종목 API 가 `"null/key"` 를 이미지 URL 로 내보낸다. 에러가 어디에도 남지 않는다. 토큰 만료 기간이 비면 기동은 되고 **첫 로그인에서** `NPE` 로 500 이 난다. 둘 다 배포 직후가 아니라 한참 뒤에 드러난다.

### 6.5 규칙 요약

- 입력 데이터 유효성 실패(`@Valid`)는 `INVALID_REQUEST`(400) + `details`에 필드별 사유. 도메인 정책 위반도 `INVALID_REQUEST`(400) 이지만 `details` 는 비어 있다.
- 존재하지 않는 리소스는 `자원_NOT_FOUND`(404), 권한 위반은 `자원_FORBIDDEN`(403) 또는 공통 `FORBIDDEN`.
- 예외 메시지는 사용자 노출용(한글)으로 간결하게. 민감정보·내부 구현 노출 금지.
- 새 에러 코드 추가 시 정본(api-conventions)과 동기화한다.

---

## 7. Request · Input · Output

**책임**: 바깥과 주고받는 형태. **`Input`·`Output` 은 값만 담는 순수 DTO 다.** 엔티티를 만들고 조회 결과를 옮기는 일은 유스케이스나 매퍼가 한다(§2). 컨트롤러 전용 record 는 둘 사이를 잇는 불가피한 경우에만 둔다.

- **`Input`·`Output`** — 유스케이스 안에 산다(§2). 기본 단위다. 컨트롤러가 `Input` 을 만들어 넘기고 `Output` 을 그대로 응답한다.
- **`XxxRequest`** — 요청 본문이 `Input` 과 다를 때만 `controller/dto/` 에 둔다. 우리 API 는 로그인 사용자 id 와 경로 변수를 본문 밖에서 받으므로 본문이 있는 엔드포인트는 모두 여기 해당한다. 이름은 동작으로 시작한다(`CreateRoutineRequest`·`UpdateRoutineRequest`). `toInput(loginUserId, …)` 하나를 가지고 그 밖의 로직은 없다. 본문의 중첩 구조는 그 유스케이스의 중첩 record(`CreateRoutineUseCase.Input.Exercise`)를 그대로 쓴다 — 지금 둘의 모양이 같고, 갈라지는 요구가 생기면 그 유스케이스만 `controller/dto/` 에 중첩 record 를 둔다. 여러 요청이 품는 본문 조각(`ConsentRequest`)은 각 요청의 `toInput` 이 자기 유스케이스의 record 로 옮긴다.
- **`XxxResponse`** 는 두지 않는다. `Output` 이 응답이다.
- **검증 애너테이션**
  - **입력 데이터 유효성만 건다** — `@NotNull`·`@NotBlank`·`@NotEmpty`, 중첩을 타고 들어가는 `@Valid`. `XxxRequest` 의 최상위 필드와, 그것이 품는 유스케이스 중첩 record(`Input.Exercise`·`Input.Exercise.Set`)에 붙는다.
  - **값 범위·개수 상한(`@Size(max)`·`@PositiveOrZero`)은 걸지 않는다.** 그건 도메인 정책이라 엔티티가 지킨다(§4).
- **`Input` → 엔티티**
  - **유스케이스(하나만 만들거나 목록 하나를 그대로 옮길 때)나 매퍼(트리를 조립할 때)가 만든다.** `new FeedComment(input.feedId(), input.loginUserId(), input.content())` 는 `execute()` 에, 종목 → 세트 트리는 `CreateRoutineMapper.toRoutine(input)` 에. 커맨드 record(`NewXxx`)를 중간에 두지 않는다.
  - **수정도 같은 길로 만든다.** 전체 교체는 `routine.replaceWith(UpdateRoutineMapper.toRoutine(input, userId, clientId))` 로, 만든 것을 엔티티가 받아 갈아 끼운다. 필드 몇 개를 바꾸는 수정은 엔티티 메서드에 값을 넘긴다(`profile.apply(input.nickname(), …)`).
  - **생략된 값의 널 보정은 만드는 자리에서 끝난다.** 요청이 비워 둘 수 있다는 사실이 엔티티까지 넘어가지 않는다.
- **조회 결과 → `Output`**
  - **유스케이스(필드나 목록 하나를 옮길 때)나 매퍼(여러 조회 결과를 맞물릴 때)가 `new` 로 옮긴다.** 맞물리는 데 필요한 맵·집합(`profileByUserId`)은 옮기는 쪽이 자기 필요에 맞게 만든다.
  - **저장 형태를 쓰는 형태로 바꾸는 일도 여기서 한다.** 미디어 키에 기저 주소를 붙이는 일은 옮기는 쪽이 `MediaProperties` 로 한다(`mediaProperties.url(equipment.getThumbnailKey())`).
  - 페이지 응답은 `Output(List<Routine> items, boolean hasNext)` 처럼 `items`·`hasNext` 를 직접 가진다(§8).

```java
public record Output(
        List<Routine> items,
        boolean hasNext
) {

    public record Routine(
            UUID id,
            String name,
            boolean isAiGenerated,
            int exerciseCount,
            int setCount,
            Instant lastPerformedAt,
            Instant updatedAt,
            Instant deletedAt,
            List<Exercise> exercises
    ) {

        public record Exercise(
                UUID exerciseId,
                String exerciseName
        ) {
        }
    }
}
```

- **규칙**
  - 모두 **`record`** 로 정의(불변). `Input`·`Output`·중첩 record 는 `public`. 본문에는 중첩 record 만 두고 메서드·상수는 두지 않는다.
  - **컴포넌트는 한 줄에 하나씩 쓴다.** 개수가 적어도 마찬가지다.
  - **생성 응답은 식별자만 담는다.** 예외는 §1 참고.
  - JSON 키는 camelCase(api-conventions §2). `Output` 의 필드 순서는 응답 스키마와 맞춘다. JSON 키가 `isAiGenerated` 면 `Output` 필드도 `isAiGenerated` 다 — record 는 접두어를 떼지 않는다.

## 8. 응답 형식

- **성공 응답은 봉투가 없다.** Controller 가 반환한 `Output` 이 그대로 본문이 된다. 포맷은 api-conventions §5 정본.
- 오류 응답은 `exception.GlobalExceptionHandler` 가 **`ApiError`**(`code`·`message`·`details`)를 `ResponseEntity` 로 돌려준다. 상태 코드는 `ErrorCode` 가 안다. 4xx 는 `warn`, 5xx 는 `error` 로 로그가 남는다.
- **목록은 유스케이스의 `Output` 이 `items`(페이지면 + `hasNext`)를 직접 가진다.** 어느 쪽이든 아이템 배열 키는 `items`로 통일한다.
- **한 페이지는 조회하는 쪽(리포지토리 · `XxxDao`)이 만든다.** `PageQuery`(page + limit)가 범위를 검증하고 `Pageable` 로 바꾸며, 리포지토리가 한 건 더 읽어 `Slice<T>` 로 돌려준다. 정렬키가 무엇인지는 그 쿼리에만 적힌다.
- **API 버전은 매핑 경로에 직접 적는다**(`@GetMapping("/api/v1/routines")`). 공통 접두어 설정이나 `version` 속성을 두지 않는다 — 경로만 보면 어디로 붙는 엔드포인트인지 알 수 있어야 한다.

```java
public record ApiError(                               // 오류 응답
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}

public record ListApiResponse<T>(List<T> items) {}   // 전건 목록(페이지네이션 없음)

public record Output(                                 // 페이지네이션 목록 — 유스케이스 안
        List<Routine> items,
        boolean hasNext
) {
}
```

---

## 공통 규칙

- **`Input`·`Output`·`Request` 는 record** 로. 검증 애너테이션은 입력 데이터 유효성(비었는가)만 건다. 도메인 정책은 엔티티가 지킨다.
- **엔티티 → `Output` 변환**은 `Output` 의 정적 팩토리(`of`)에 둔다. 엔티티에 응답 직렬화 책임을 주지 않는다. **`Input` → 엔티티 변환**은 `Input` 의 `toXxx()` 에 둔다.
- **예외**는 `FitsetErrorResponseException` 계열로 통일하고, 클라이언트 잘못은 `FitsetClientErrorException`·서버 잘못은 `FitsetServerErrorException` 으로 던진다(상세는 §6).
- **프로덕션 코드에 주석을 달지 않는다.** 설명이 필요하다고 느끼면 이름이나 메서드 분리로 해결할 신호다. 남길 말은 커밋 메시지와 PR 본문에 쓴다. 예외는 테스트 컨벤션이 요구하는 주석이다.
- **프레임워크가 하는 일을 손으로 다시 쓰지 않는다.** 파라미터 타입 변환·필수 검증은 스프링이(§1), PK 조회·페이지 자르기는 스프링 데이터가(§5) 한다. **일어날 수 없는 경우를 막지 않는다** — `@NotEmpty` 로 걸러진 입력에 빈 목록 가드를 또 두지 않는다.
- **null 안전성**: `com.fitset` 전체를 null 아님이 기본으로 보고, null 일 수 있는 값만 JSpecify `@Nullable` 로 표기한다. 빌드(`compileJava`)의 NullAway 가 표기와 다른 역참조·전달을 오류로 막는다.
  - 표기 대상: nullable 컬럼 필드(`Notification.readAt`), 선택 입력(검증 애너테이션 없는 요청 필드·`@RequestParam @Nullable`), 선택 응답 필드(`Output.heartRate`), `.orElse(null)` 로 받는 값과 그 값을 받는 메서드
  - 위치는 수식어 뒤·타입 앞(`private @Nullable Instant readAt`), 중첩 타입은 마지막 이름 앞(`Output.@Nullable Feed`)
  - 선택 쿼리 파라미터는 `@RequestParam(required = false)` 대신 `@RequestParam @Nullable` 로 쓴다
  - 반드시 있는 키를 `toMap` 결과에서 꺼낼 때는 `requireNonNull(map.get(key))` 로 감싼다. 키가 빠질 수 있으면 `@Nullable` 로 받아 분기한다
- **롬복**: `@RequiredArgsConstructor`, `@Getter`는 허용. `@Data`, 전역 `@Setter`는 금지.
- **OSIV 비활성화**: `spring.jpa.open-in-view=false`. 지연 로딩은 트랜잭션(유스케이스 `execute()`) 안에서만 수행한다. 응답에 필요한 데이터는 트랜잭션 안에서 `Output` 으로 조립해 반환한다 — `Output` 은 UUID·문자열·숫자만 담은 record 라 프록시가 트랜잭션 밖으로 새지 않는다.
- **네이밍**: 클래스 PascalCase, 메서드·필드 camelCase, 상수 UPPER_SNAKE, 패키지 소문자.
