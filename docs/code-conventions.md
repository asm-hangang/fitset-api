# FitSet 코드 컨벤션 (계층별)

> 스택: Spring Boot 4.1 · Java 25 · base package `com.fitset`
> 아키텍처: Controller → Service → Repository · Domain 의 단방향 의존.
> 서비스가 도메인 하나의 흐름을, 엔티티가 규칙을 가진다. 입·출력은 진입점(`api`·`admin`)의 `dto/` 에 `Request`·`Response` 로 두고, DTO 가 자기 변환을 가진다.

## 적용 현황

- **2026-11-24 패키지마다 서비스를 하나만 둔다**(강인화 결정). 도메인 서비스 34개를 25개로 줄였다. `{대상}EventService` 7개는 이벤트로 불린다는 것 말고 따로 둘 이유가 없어 제 서비스에 합쳤고(`FeedTimelineEventService` 만 `FeedTimelineService` 로 이름을 바꿔 남겼다), 서비스가 더 필요한 feature 는 서비스를 늘리지 않고 하위 패키지를 만든다 — `feed/detail`·`feed/timeline`·`feed/reaction`·`notification/push`(§2).
- **2026-11-24 이벤트 리스너를 서비스에서 떼어 `{대상}EventListener` 로 옮겼다**(강인화 결정). 리스너 26개가 서비스 12개의 메서드였는데, 이벤트 애너테이션·`@Async`·`@Order` 는 최상위 `com.fitset.listener` 의 리스너 11개가 갖고 서비스는 값을 받는 일반 메서드만 남는다(§2).
- **2026-11-24 서비스 아래 재사용 컴포넌트(`{대상}Reader`·`{대상}Writer`)를 없앴다**(강인화 결정). 조회·삭제 묶음은 쓰는 서비스마다 직접 적고, 책임 분리는 필요가 드러난 부분만 나중에 한다(§3). 2026-11-25 피드 조회만 예외로 `HomeTimelineReader`·`FeedCardReader`·`FeedAuthorReader`·`FeedReactionCountReader` 를 다시 두었다(강인화 결정). 이에 따라 ArchUnit 의 "알림과 신고는 트레이닝·카탈로그를 직접 읽지 않는다" 규칙도 지웠다가, 2026-11-25 `FeedSummaryReader` 를 다시 두면서 함께 되살렸다.
- **2026-10-31 앱·관리자 전부 `{대상}Service` + `dto/` 구조다.** 같은 날 Gradle 멀티모듈(`fitset-core:domain`·`fitset-core:infra`·`fitset-api`·`fitset-admin`)을 단일 모듈(`api`·`admin`·`domain`·`global`)로 합쳤다. 2026-10-25 에 옮겼던 유스케이스 구조(`XxxUseCase` 의 `Input`·`Output`·`execute()`, `controller/`·`mapper/` 하위 폴더)는 응집도가 낮아 — 흐름 한 줄에 유스케이스 클래스·`Input`·`Output`·매퍼·`Request` 다섯 파일이 걸렸다 — 이 구조로 바꿨다. 기준 구현은 `routine`(앱)·`appconfig`(관리자)다.

## 패키지 구조

**Gradle 단일 모듈이다.** 앱 진입점(`api`)은 평평하게, 앱 서비스·엔티티·리포지토리는 `domain/{도메인}/` 에, 관리자 쪽은 `admin/` 한 곳에 계층별 폴더로, 도메인과 무관한 공통은 `global/` 에 둔다. 앱 API 와 관리자 API 는 한 jar·한 프로세스에서 뜬다.

| 패키지 | 담는 것 |
| --- | --- |
| `com.fitset.api` | 앱이 부르는 `{대상}Controller` 와 `dto/`. 하위 폴더 없이 평평하게 |
| `com.fitset.admin` | 관리자 웹이 부르는 `/api/v1/admin/**` 전부. `controller/`(`Admin{대상}Controller`)·`service/`(`Admin{대상}Service`)·`domain/`(관리자 계정·접속기록 엔티티)·`repository/`·`dto/` |
| `com.fitset.domain` | 도메인마다 앱 서비스·엔티티·리포지토리·이벤트·값 객체 |
| `com.fitset.listener` | 이벤트가 부르는 `{대상}EventListener`. 하위 폴더 없이 평평하게 |
| `com.fitset.global` | `config/`·`security/`·`error/`·`common/`·`infra/` — 설정, 인증, 예외, 공통 DTO, 외부 연동 |

```
src/main/java/com/fitset
├── FitsetApplication   @EnableAsync · @EnableResilientMethods
├── api/              앱 API 진입점. 컨트롤러 25개가 평평하게
│   ├── RoutineController · WorkoutController · AuthController · TokenController · TestLoginController(dev 프로필) · ProfileController · BodyWeightController · OptionController
│   │   · ExerciseController · FeedController · FeedLikeController · CommentController · FollowController · BlockController · MemberController · NotificationController
│   │   · PushTokenController · ReportController · AppConfigController · MlModelController · MuscleRecoveryController · RankingController · ConsentController · WithdrawalController
│   │   · InternalReportController · InternalFeedController · InternalFeedTimelineController(서버의 cron 이 부르는 /internal/v1/**)
│   └── dto/          CreateRoutineRequest · UpdateRoutineRequest · CreateRoutineResponse · RoutineDetailResponse · RoutineListResponse
│                     · CreateWorkoutRequest(toWorkout·toHeartRate·toShare) · WorkoutDetailResponse … 앱 API 의 요청·응답 record 50개
├── listener/         이벤트 진입점. 리스너 11개가 평평하게 — 애너테이션만 갖고 제 서비스에 위임한다
│                     NotificationEventListener · PushEventListener · WorkoutEventListener · ProfileEventListener · MemberEventListener · RankingBoardEventListener · ReportEventListener
│                     · FeedCacheEventListener · FeedTimelineEventListener · FeedWorkoutEventListener · FeedReactionCountEventListener
├── admin/            관리자 API 전부. 계층별 폴더로 묶는다
│   ├── controller/   AdminAuthController · AdminAccessLogController · AdminExerciseController · AdminReportController · AdminContentController · AdminDashboardController · AdminMetricsController · AdminAppMetricsController · AdminUserController · AdminAppConfigController
│   ├── service/      AdminAuthService(관리자 로그인·내 정보) · AdminAccessLogService(접속기록 남기기·기간별 조회 — IP 포함, 2년 이상 보관) · AdminExerciseService(조회·수정·썸네일 교체) · AdminReportService(목록·처리, purgeExpiredReports 가 접수 1년 지난 신고를 매일 삭제)
│   │                 · AdminContentService(최근 피드·댓글, 댓글을 모은 피드 상세 조회와 삭제) · AdminUserService(사용자 목록·상세) · AdminDashboardService · AdminMetricsService(기간별 운동·사용자·소셜 지표) · AdminAppMetricsService(BigQuery 앱 이용 지표) · AdminAppConfigService(조회·수정)
│   ├── domain/       AdminAccount · AdminAccessLog · DailyMetrics · DailyCount(s) · DailyWorkout · MetricsPeriod(기간·지난 기간) · WorkoutTotal · ExerciseStat(s) · WorkoutTimeSlot · WorkoutDurationCount·WorkoutDurationRange · ProviderCount · ProfileSegment(s) · SignupFunnel · UserWorkoutStat · VisibilityCount — 관리자만 쓰는 엔티티·지표
│   ├── repository/   AdminAccountRepository · AdminAccessLogRepository · AdminStatsRepository(가입·운동·세트·종목·소셜 집계)
│   └── dto/          관리자 API 의 요청·응답 record — 앱 쪽과 이름이 같아도(ExerciseListResponse) 따로 둔다
├── domain/
│   ├── training/     기록 컨텍스트. 소셜을 모른다
│   │   ├── routine/  RoutineService · Routine · RoutineExercise · RoutineSet · RoutineRepository — 이 규약의 기준 구현
│   │   ├── workout/  WorkoutService(기록 API·탈퇴 정리) · Workout · WorkoutExercise · WorkoutExerciseSet · WorkoutHeartRate · HeartRateBar · WeeklyStreak · WorkoutMonth · RoutineLastPerformed
│   │   │             · WorkoutShare · WorkoutRecordedEvent · WorkoutUpdatedEvent · WorkoutDeletedEvent · WorkoutChangedEvent
│   │   │             · WorkoutRepository · WorkoutHeartRateRepository · WorkoutQueryDslRepository(동적 조건 목록) · WorkoutExerciseSetRepository(최고 기록 세트·회복도용 운동별 세트 수)
│   │   └── recovery/ MuscleRecoveryService · MuscleRecovery · MuscleFatigue · RecoveryCapacity · RecoveryWindow · HalfLife · ExerciseLoad
│   ├── exercise/     ExerciseService(종목·근육·장비를 하나에서) · Exercise · ExerciseMuscle · ExerciseMuscles · ExerciseType · Difficulty · Instruction · MuscleRole · ImageType · MuscleCategory · EquipmentCategory · 리포지토리
│   ├── auth/         엔티티가 많아 하위 패키지로 나눈다
│   │   ├── account/  AccountService(로그인·탈퇴) · TestLoginService(dev 프로필에서만 뜨는 빈이라 따로 둔다) · SocialUser · RegisteredUser · SocialIdentity · AuthProvider · UserRepository
│   │   ├── token/    TokenService(토큰 재발급·로그아웃) · TokenIssuer(토큰 발급 — 로그인·테스트 로그인이 함께 쓴다) · RefreshToken · AppleToken · AuthToken · 리포지토리
│   │   └── consent/  ConsentService · UserConsent · UserConsents · ConsentType · UserConsentRepository
│   ├── user/
│   │   ├── profile/  ProfileService(프로필 생성 커밋 뒤 SlackSignupNotifier 로 가입 알림) · UserProfile · Nickname · Gender · Level · WorkoutGoal · UserProfileRepository · NicknameReservationRedisRepository(Redis 선점)
│   │   ├── body/     BodyWeightService · BodyWeightHistory · BodyWeightHistoryRepository
│   │   └── option/   OptionService · UserSetting · UserAvoidedMuscle · 리포지토리
│   ├── social/
│   │   ├── feed/     FeedService(목록·기록 이벤트로 피드 생성과 연쇄 삭제·커밋 뒤 카드와 작성자 캐시 무효화) · FeedCardReader·FeedAuthorReader(카드·작성자를 캐시에서 읽고 없으면 DB 로 만들어 채운다) · FeedRemover(피드와 딸린 댓글·좋아요를 정해진 순서로 지운다) · detail/WorkoutDetailService(기록 상세 — 기록·종목·심박·최고 기록까지 조립) · FeedSummary(알림 목록이 쓰는 피드 요약)
│   │   │             · Feed · FeedVisibility · FeedSharing · FeedCount · FeedCounts · FeedCreatedEvent · FeedChangedEvent · FeedRepository
│   │   │             · like/(FeedLikeService(좋아요·좋아요 취소) · FeedLike · FeedLikeRepository · FeedLikedEvent)
│   │   │             · FeedCard·FeedWorkoutCard·FeedAuthor(보는 사람과 무관한 카드·작성자 캐시 사본) · FeedCardRedisRepository·FeedAuthorRedisRepository(Redis JSON, 키에 v1 — 모양을 바꾸면 버전을 올린다)
│   │   │             · timeline/(FeedTimelineService(새 피드를 팔로워 타임라인에 넣는 fan-out on write — 아웃박스 → SQS → 소비) · FeedFanOutOutbox·FeedFanOutOutboxRepository(피드와 같은 트랜잭션의 fan-out 할 일)
│   │   │               · FeedTimelineRedisRepository(Redis 홈 타임라인) · TimelineEntry)
│   │   │             · reaction/(FeedReactionCountService(좋아요·댓글 수 write-back: 읽기 = Redis 의 수(없으면 컬럼), 1분 반영·하루 보정)
│   │   │               · FeedReactionCountRedisRepository(Redis 의 수·반영 대상) · FeedReactionCount(s) · FeedReaction
│   │   │               · FeedReactionChangedEvent · FeedReactionCountsFlushedEvent)
│   │   ├── comment/  CommentService · FeedComment · FeedCommentLike · CommentLikeCount · CommentLikeCounts · CommentCreatedEvent · CommentLikedEvent · 리포지토리
│   │   ├── follow/   FollowService(팔로우·언팔로우 때 user_profile.follower_count 를 같은 트랜잭션에서 증감, 하루 한 번 보정) · Follow · FollowedEvent · UnfollowedEvent(언팔로우·차단 — 홈 타임라인 초기화) · FollowRepository
│   │   ├── block/    BlockService · Block · BlockRepository
│   │   └── member/   MemberService(다른 사용자 프로필·닉네임 검색·추천). 제 엔티티 없음
│   ├── notification/ NotificationService(목록·안 읽은 개수·읽음·social 이벤트 → 알림) · Notification · NotificationType · NotificationRepository
│   │                 · push/(PushService(토큰 등록·발송·삭제) · PushMessage(푸시 문구) · PushToken · PushTokenRepository)
│   ├── report/       ReportService(신고 — 커밋 뒤 SlackReportNotifier 로 종류·사유·신고 ID 만) · Report · ReportReason · ReportStatus · ReportTargetType · ReportRepository
│   ├── ranking/      RankingService(랭킹 조회, Redis 랭킹 보드: 기록이 바뀐 사용자만 커밋 뒤 반영·5분마다 재구축) · WorkoutVolumeRankingQueryDslRepository · WorkoutDurationRankingQueryDslRepository · RankingPeriod · RankingScope · RankingWindow · UserVolume · UserDuration
│   │                 · RankingBoardRedisRepository(지금 주·달 ZSET, 없거나 장애면 DB 집계) · RankingBoard · RankingEntry · RankingStanding
│   ├── recovery/     MuscleRecoveryService · MuscleRecovery · MuscleFatigue · ExerciseLoad · HalfLife · RecoveryCapacity · RecoveryWindow — 집계는 workout/WorkoutExerciseSetRepository
│   ├── stats/        DailyMetric · DailyMetrics · DailySignup · DailyWorkout · MetricsPeriod
│   └── app/          앱이 실행할 때 서버에서 받아 가는 운영 정보
│       ├── config/   AppConfigService · AppConfig · AppConfigRepository
│       └── mlmodel/  MlModelService — 제 테이블 없이 global/infra/mlmodel 로 ML 서버가 S3 에 쓴 배포 정보 파일을 읽는다
│                     src/main/resources/db/schema.sql — 현재 스키마 참고 파일
└── global/
    ├── config/       WebConfig(GlobalExceptionHandler·RequestLoggingFilter·SlackClientConfig @Import) · QuerydslConfig(JPAQueryFactory · QueryDSL 리포지토리 @Import)
    │                 · ReferenceDataEtagFilter · RequestLoggingFilter · TestLoginConfig · TestLoginProperties
    ├── security/     AuthConfig(인증 리졸버 등록 · 관리자 인터셉터 등록 · PasswordEncoder) · JwtConfig · JwtProvider · RsaKeyProvider · RefreshTokenGenerator · TokenProperties · JwtAuthenticationFilter
    │                 · LoginUser · LoginUserArgumentResolver · LoginAdmin · LoginAdminArgumentResolver · AdminAuthInterceptor · AdminAccessLogInterceptor
    ├── error/        ErrorCode · ErrorType · ClientErrorCode · ServerErrorCode · InitializationErrorCode
    │                 · FitsetErrorResponseException · FitsetClientErrorException · FitsetServerErrorException · FitsetInitializationException · GlobalExceptionHandler · ApiError · FieldErrorDetail
    ├── common/       BaseEntity · ListApiResponse · PaginationResponse · PageQuery
    └── infra/        외부 연동과 그 설정
        ├── oauth/    OAuthClientConfig · 공급자별 토큰 검증기(XxxTokenVerifier)와 선택(OAuthTokenVerifiers) · AppleTokenClient · KakaoUnlinkClient · OAuthProperties — RestClient·jjwt
        ├── firebase/ FcmConfig · FcmClient · FirebaseProperties — firebase-admin
        ├── analytics/ AnalyticsClientConfig · AppAnalyticsClient · AppUsage · AnalyticsProperties — Firebase Analytics·Crashlytics 를 BigQuery REST 로 읽는다(FCM 서비스 계정 키, google-auth)
        ├── mlmodel/  MlModelClientConfig · ModelManifestClient · ModelUrlSigner · LatestModels · Platform · MlModelProperties — 배포 정보 파일 읽기(S3Client)와 presigned URL(AWS SDK)
        ├── media/    MediaStorageConfig · MediaStorage · MediaProperties — 썸네일을 미디어 버킷에 올리고 지운다(AWS SDK S3Client)
        ├── slack/    SlackClientConfig · SlackErrorNotifier · SlackReportNotifier · SlackSignupNotifier · SlackProperties — 5xx·신고 접수·신규 가입을 슬랙으로
        ├── sqs/      FeedFanOutQueueConfig · FeedFanOutQueue(보내기) · FeedFanOutListener(@SqsListener 받기) · FeedFanOutQueueProperties — 홈 피드 fan-out 작업 큐(Spring Cloud AWS SQS)
        └── client/   ClientLoggingInterceptor — 외부 호출 RestClient 의 요청 로그
```

- **도메인을 먼저 나눈다.** 한 기능을 고치려고 최상위 폴더 여럿을 오가지 않게 한다. 도메인 이름은 API 리소스·에러 코드와 같은 말을 쓴다(`/routines`·`ROUTINE_*` → `domain.training.routine`).
- **앱 진입점은 평평하다.** `api/` 바로 아래에 컨트롤러가 전부 있고 하위 폴더는 `dto/` 하나다. `controller/`·`mapper/`·`usecase/` 폴더는 두지 않는다.
- **관리자 쪽은 `admin/` 한 곳에 묶는다.** 관리자 컨트롤러·서비스·관리자 전용 엔티티·리포지토리·DTO 를 `admin/` 아래 `controller/`·`service/`·`domain/`·`repository/`·`dto/` 로 둔다. 관리자 기능 하나를 볼 때 도메인 폴더를 오가지 않고, 도메인 폴더에는 앱 API 의 서비스만 남는다. 관리자 서비스는 앱 쪽 엔티티·리포지토리(`domain/`)를 직접 주입하고, `domain/` 은 `admin/` 을 참조하지 않는다. `admin/` 밖에서 관리자 서비스를 부르는 곳은 CronJob 진입점(`InternalReportController` → `AdminReportService.purgeExpiredReports`)과 접속기록 인터셉터(`AdminAccessLogInterceptor` → `AdminAccessLogService`)뿐이다. 컨트롤러는 자기 도메인의 서비스 하나를 주입해 위임만 한다.
- **앱 서비스는 제 엔티티가 사는 도메인 폴더에 둔다.** 폴더를 열면 `{대상}Service`·엔티티·리포지토리가 함께 보인다 — 서비스의 공개 메서드 이름(`getRoutines`·`createRoutine` …)이 곧 이 도메인의 API 목록이다. `service/`·`repository/` 폴더를 두지 않는다. 파일이 많은 도메인(`social/feed`·`training/workout`·`ranking`)도 계층 폴더로 나누지 않는다 — 클래스 이름의 접미어(`Service`·`Repository`)가 계층을 알려 준다. 컨트롤러는 `api/` 에 있다. 하위 패키지는 서비스와 그 기능의 엔티티·리포지토리·이벤트를 함께 가진다 — `feed/like` 는 좋아요와 그 이벤트를, `feed/timeline` 은 fan-out 아웃박스와 Redis 타임라인을, `feed/reaction` 은 반응 수 증감·반영 기록을 가진다. `feed/detail` 은 엔티티 없이 기록 상세 조회(`WorkoutDetailService`)만 가진다. 본체(`feed/`)와 하위 패키지는 서로 참조해도 된다(`FeedService` 가 아웃박스를 쓰고 타임라인을 읽는다). 서비스가 없는 카드·작성자 캐시는 그것을 쓰는 `FeedService` 옆 `feed/` 에 둔다. 한 폴더는 엔티티 묶음 하나이고, 엔티티와 그걸 읽고 쓰는 서비스·리포지토리는 같이 바뀐다. 서비스가 `api.dto`·`admin.dto` 의 `Request`·`Response` 를 import 하는 것은 허용한다 — DTO 가 자기 변환을 가지므로 서비스에는 흐름만 남는다.
- **엔티티가 많은 도메인만 하위 패키지로 나눈다.** `social`(`feed`·`comment`·`follow`·`block`·`member`)·`user`(`profile`·`body`·`option`)·`auth`(`account`·`token`·`consent`)가 그렇다. `exercise` 는 종목·근육·장비를 하위 패키지 없이 한 폴더에 둔다(서비스가 `ExerciseService` 하나다). 나누는 기준은 엔티티 묶음이다 — `social/member` 처럼 제 엔티티 없이 읽기만 하는 서비스는 제 하위 패키지를 갖는다. 관리자 서비스는 여러 하위 패키지를 가로질러도 `admin/service/` 에 둔다.
- **액터가 다르면 서비스를 따로 둔다.** 여러 리포지토리를 순서대로 부르는 흐름은 도메인 규칙이 아니라 애플리케이션 흐름이라, 앱과 관리자가 같은 일을 하더라도 각자 둔다(우발적 중복). 종목·장비·앱 설정 조회는 앱 쪽(`ExerciseService.getExercises` …)과 관리자 쪽(`AdminExerciseService.getExercises` …)이 따로 있고 `dto/` 도 각자라, 한쪽 응답을 바꿔도 다른 쪽은 그대로다. 같은 순서를 지켜야 하는 연쇄 삭제만은 예외로 `FeedRemover`·`CommentRemover` 한 곳에 두고 앱·관리자 서비스가 함께 쓴다(§3). 연쇄 삭제는 이벤트로 다른 도메인에 미루지 않는다 — `notification` 외래 키 때문에 삭제가 실패한다. 규칙이 엔티티 하나의 값에 달려 있으면 그 엔티티 메서드로 둔다.
- **도메인 폴더에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이다(§4). 같은 값을 담은 record 를 따로 두지 않는다.
- **흐름과 규칙을 다른 자리에 둔다.** 이 API 가 어떤 순서로 무엇을 하는지는 서비스 메서드 하나를 읽으면 전부 보이고, 무엇이 허용·거부되고 값이 어떻게 계산되는지는 엔티티에 몰려 있다. 구현 역할(`XxxReader`·`XxxWriter`·`XxxManager`·`XxxValidator`)을 서비스 아래 계층으로 두지 않는다 — 규칙 없이 위임만 하는 계층은 고칠 자리를 늘릴 뿐이다. 예외는 피드 조회의 Reader 넷, 연쇄 삭제의 Remover 둘, 피드 요약의 `FeedSummaryReader` 다(§3). 둘 이상의 서비스가 같이 쓰는 조각도 우선 각 서비스에 적는다(§3).
- **재사용 컴포넌트를 두지 않는다.** 둘 이상의 서비스가 같은 판단·같은 묶음을 쓰더라도 각 서비스에 적고, 책임 분리는 필요가 드러난 부분만 나중에 한다(§3). `component/` 폴더는 두지 않는다 — 외부 기술을 감싼 것은 `global/infra/<기술>/` 이다.
- **공통 설정은 `global/` 에 두고 컴포넌트 스캔으로 켠다.** 설정 클래스는 `@Configuration(proxyBeanMethods = false)` 이고(`JwtConfig`·`OAuthClientConfig`·`FcmConfig`·`MlModelClientConfig`·`MediaStorageConfig`·`SlackClientConfig`·`QuerydslConfig`·`WebConfig`), 그 설정이 쓰는 빈 클래스는 `@Component` 없이 설정이 `@Import` 한다. 엔티티·JPA 리포지토리는 `FitsetApplication` 이 `com.fitset` 전체를 스캔해 등록한다.
- **외부 기술(SDK·외부 API 호출)은 `global/infra/<기술>/` 에 둔다.** 외부 연동은 입출력에 가까운 저수준 세부사항이라 서비스와 다른 속도로 바뀐다. infra 클래스의 공개 메서드는 SDK 타입 대신 우리 타입·문자열만 주고받는다(`FcmClient.send(tokens, title, body, data)`). 사용자에게 보이는 문구처럼 제품 규칙인 것은 도메인에 남긴다(`domain/notification/PushMessage`).
- **인증·인가 장치는 `global/security/` 에 모은다.** 토큰 기술(jjwt)·`JwtAuthenticationFilter`·로그인 사용자 리졸버(`LoginUser`)·관리자 리졸버(`LoginAdmin`)·관리자 인터셉터가 여기 있고, `AuthConfig` 하나가 리졸버·인터셉터·`PasswordEncoder` 를 등록한다.
- **`@ConfigurationProperties` record 는 그 값을 쓰는 설정 클래스가 `@EnableConfigurationProperties` 로 직접 등록한다**(`OAuthClientConfig` → `OAuthProperties`, `JwtConfig` → `TokenProperties`, `MediaStorageConfig` → `MediaProperties`, `TestLoginConfig` → `TestLoginProperties`). 전체 스캔(`@ConfigurationPropertiesScan`)을 쓰지 않는다 — 새 record 의 등록이 리뷰에서 드러나고, 한 record 를 두 곳에서 등록하지 않는다.
- **`global/common` 은 어느 도메인에도 속하지 않는 것만.** 특정 도메인의 예외·DTO 를 여기 두지 않는다.
- **관리자 API 는 `admin/` 진입점과 `Admin{대상}Service` 다.** 경로는 `/api/v1/admin/**` 이고, 관리자 토큰(`scope=admin`)이 없으면 `AdminAuthInterceptor` 가 401 로 막는다(로그인 제외). **앱 서비스를 가져다 쓰지 않는다** — 같은 조회라도 액터가 다르면 따로 둔다(§2). 관리자 영역(인증·신고·사용자 …)마다 컨트롤러·서비스를 하나씩 둔다.
- **배포 없이 바꿔야 하는 운영 값은 설정 파일이 아니라 `app_config` 한 행에 둔다**(최소 지원 버전·스토어 링크·안내 문구·가입 동의 화면 버전). 관리자 API·웹으로 바꾸고, 판단은 `AppConfig` 가 한다(`verifyCurrentConsentVersion`). 환경변수로 들어오는 값(DB·JWT 키·미디어 CDN)은 배포가 SSM 값을 넣는다.
- 최상위 패키지 `com.fitset` 에는 애플리케이션 클래스만 둔다.

### 기술 격리

한 모듈·한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- **엔티티는 서비스·설정·`Request`·`Response` 를 참조하지 않는다.** 와이어 포맷은 서비스와 진입점의 `dto/` 에서 끝난다.
- **`XxxService`·`dto/`·엔티티는 스프링 웹을 참조하지 않는다.** `org.springframework.web..`·`http..` 금지. `Request` 의 `jakarta.validation` 애너테이션은 웹이 아니라 검증 API 라 허용한다(§7).
- **같은 대상이 jjwt·외부 SDK 도 참조하지 않는다.** `io.jsonwebtoken..` 은 `global/security/` 와 `global/infra/oauth/` 안에서만, firebase-admin·AWS SDK 는 `global/infra/` 안에서만 import 한다.
- **`ErrorCode`는 `ErrorType`(에러의 종류)을 갖는다**(`INVALID_INPUT`·`UNAUTHENTICATED`·`FORBIDDEN`·`NOT_FOUND`·`CONFLICT`·`INTERNAL`). 엔티티·서비스는 HTTP 상태를 모르고, `global/error/GlobalExceptionHandler` 가 `toHttpStatus` switch 로 HTTP 상태를 정한다. switch 에 `default` 를 두지 않아 `ErrorType` 을 늘리고 매핑을 빠뜨리면 컴파일이 막는다. 다른 진입점(배치 등)이 생기면 그쪽이 제 매핑을 둔다.
- **구현이 하나뿐이면 인터페이스를 두지 않는다.** 인터페이스는 구현이 여럿이라 골라 써야 할 때만 둔다(`OAuthTokenVerifier`는 `supports()`로 공급자별 구현을 고른다). 서비스·클라이언트 모두 구체 클래스다. **테스트는 이유가 되지 않는다** — Mockito는 구체 클래스도 목으로 만든다.
- **생성자는 하나만 둔다.** 생성자가 여럿이면 스프링이 어느 것을 쓸지 몰라 `@Autowired` 명시가 필요해진다. **테스트용 생성자를 따로 만들지 않는다.**
- **`@Configuration`은 외부 라이브러리 객체를 만들거나 프로퍼티 record 를 등록할 때만 둔다**(`OAuthClientConfig`의 `RestClient`, `QuerydslConfig` 의 `JPAQueryFactory`, `TestLoginConfig` 의 `TestLoginProperties`).

**참조는 계층 순서로만 흐른다** — `XxxController` → `XxxService` → `XxxRepository`·`XxxDao`·`XxxClient`. 서비스는 리포지토리를 바로 본다.

| 계층 | 자리 | 이름 | 책임 |
| --- | --- | --- | --- |
| Presentation | `@RestController` | `{대상}Controller` | HTTP ↔ `Request`/`Response` · 입력 데이터 유효성 검증 · 서비스 위임 |
| Service | `@Service` | `{대상}Service` | feature 의 API 하나가 메서드 하나. 흐름 · 트랜잭션 경계 |
| DTO | `dto/` record | `{동작}{대상}Request` · `{대상}Response` | 바깥과 주고받는 형태와 그 변환(`toXxx`·`from`·`of`) |
| Repository · Client | 스프링 데이터 · `@Repository` · 클라이언트 | `XxxRepository` · `XxxDao` · `XxxClient` | 자원 접근 — DB · 외부 공급자 · 토큰 기술 |
| Domain | `@Entity` | `domain/` | 비즈니스 규칙 · 불변식 |

- **서비스는 리포지토리·DAO·클라이언트를 직접 주입한다.** 무엇을 읽고 무엇을 쓰는지 메서드 안에서 다 보인다. **다른 feature 의 포트도 직접 주입한다** — `exercise`·`user`·`routine`·`workout`·`social` 은 하나의 바운디드 컨텍스트 안 애그리거트다(`RoutineService` → `WorkoutRepository`·`ExerciseRepository`).
- **서비스는 서비스를 주입하지 않는다.** 같은 feature 든 다른 feature 든 마찬가지다. 하나의 서비스 메서드는 하나의 액터만 책임진다. 나눠 쓸 것이 생겨도 우선 각 서비스에 적는다(§3). 사용자가 보는 루틴 조회와 관리자가 보는 루틴 조회는 코드가 비슷해도 변경 이유가 달라 따로 둔다.
- **진짜 중복과 우발적 중복을 가른다.** 코드 텍스트가 같아도 액터나 변경 이유가 다르면 중복이 아니다 — 사용자 조회와 관리자 조회는 각자 둔다. 같은 액터가 같은 이유로 바꾸는 규칙은 엔티티 메서드·리포지토리 `default`·값의 정적 팩토리에 둔다(§3). 요청·응답 record 는 모양이 같아도 API 마다 따로 둔다 — 생성과 수정의 종목·세트는 지금 같아도 따로 바뀔 수 있다(§7). 단 같은 서비스 안에서 같은 모양을 같은 이유로 돌려주는 조회는 Response 를 함께 쓴다(`FeedService.getFeeds`·`getUserFeeds` 의 `FeedListResponse`, `MemberService.getUsers`·`getRecommendedUsers` 의 `UserListResponse`).
- **나를 읽는 feature 의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** notification 은 알림 목록을 조립하려고 social 을 읽으므로, social 이 알림까지 직접 쓰면 둘이 서로를 참조하게 된다. 이벤트 record 는 발행하는 feature 의 폴더에 `XxxEvent` 로 두고, 받는 feature 의 **리스너**(`{대상}EventListener`)가 받아 제 서비스에 위임한다(`NotificationEventListener` → `NotificationService`).
- **컨트롤러는 서비스 하나만 주입한다.** 결과를 **합치는** 것은 생성 응답(식별자 → 상세)만 허용하고, 그때도 같은 서비스의 두 메서드를 차례로 부른다(§1).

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
public record CreateRoutineResponse(
        UUID routineId
) {
}
```

- **record 컴포넌트는 한 줄에 하나씩 쓴다**(§7 참고). 개수가 적어도 마찬가지다.

---

## 1. Controller

**책임**: HTTP 요청을 서비스 메서드 호출로 바꾸고, `Response` 를 응답으로 돌려준다. 그 이상은 하지 않는다.

- **해야 할 일**
  - 요청 매핑, `@Valid` 로 입력 데이터 유효성 검증, 서비스 메서드 호출, `Response` 반환.
  - URL·메서드·상태 코드는 [api-conventions.md](./api-conventions.md)를 따른다.
  - **반환 타입은 서비스가 돌려준 `Response` 그대로** 둔다(`RoutineDetailResponse`). 본문이 없으면 `void`. 상태 코드는 애너테이션으로 명시한다.
  - **응답을 봉투로 감싸지 않는다.** 컨트롤러가 반환한 `Response` 가 곧 응답 본문이다. 전건 목록도 페이지 목록도 `Response` 가 `items`(·`hasNext`)를 직접 가진다(§8).
  - **서비스 인자는 받은 그대로 넘긴다.** 로그인 사용자·경로 변수·쿼리 파라미터는 각각 인자로, 본문은 `Request` 통째로 — `routineService.createRoutine(loginUserId, request)`·`routineService.getRoutines(loginUserId, updatedSince, PageQuery.of(page, limit))`. 컨트롤러에서 record 를 조립하거나 풀지 않는다. 예외는 페이지 쿼리 파라미터 둘로, `PageQuery.of(page, limit)` 로 묶어 넘긴다 — 범위 검증이 요청 앞단 한 곳에서 일어나고 서비스마다 같은 변환을 두지 않는다. 멀티파트는 파일에서 꺼낸 값만 넘긴다(`updateExerciseThumbnail(exerciseId, file.getContentType(), file.getBytes())`).
  - **파라미터는 목표 타입으로 직접 받는다.** `@RequestParam Instant updatedSince` 면 파싱·형식 오류·필수 누락을 스프링이 처리하고 `GlobalExceptionHandler` 가 400 `INVALID_REQUEST` 로 바꾼다. `String` 으로 받아 서비스에서 파싱하지 않는다.
- **하지 말 것**
  - 비즈니스 로직·트랜잭션·리포지토리 직접 호출. **컨트롤러는 자기 feature 의 서비스만 부른다.**
  - 응답을 `ResponseEntity`로 감싸지 않는다 → 상태 코드는 `@ResponseStatus`가 말한다.
  - 엔티티를 응답에 그대로 노출 금지 → `Response` 로 바꾼다(변환은 `Response` 의 정적 팩토리가 한다, §7).
- **규칙**
  - **feature 당 컨트롤러 하나, 서비스 하나.** API 가 여럿이어도 컨트롤러는 하나다 — 한 feature 는 스웨거 태그도 하나다.
  - 클래스명 `{대상}Controller`, `@RestController`. 경로는 클래스에 묶지 않고 **핸들러마다 전체 경로**를 적는다.
  - 상태 코드는 `@ResponseStatus`로 **모든 핸들러에** 명시한다(조회 200, 생성 201, 본문 없는 성공 204).
  - **핸들러 하나는 서비스 메서드 하나를 부른다.** 예외는 만든 결과를 그 자리에서 보여 줘야 하는 **생성 응답**뿐이다 — 운동 기록 커밋은 상세를 돌려준다. 이때도 **생성 메서드는 식별자만 돌려주고 컨트롤러가 조회 메서드로 상세를 만든다**(`WorkoutController.createWorkout` → `createWorkout` 의 id 로 `getWorkout`). 그 밖에 생성은 만들어진 리소스 식별자만 돌려준다.
  - **전체 교체(PUT)는 응답 본문을 주지 않는다** → `void` + 204.
  - **재전송 충돌 재시도는 컨트롤러에 건다.** `clientId` 유니크 제약에 걸린 `DataIntegrityViolationException` 은 `@Retryable(maxRetries = 1)` 로 한 번 더 부르면 멱등 조회가 받는다 — 트랜잭션 밖이어야 해서 서비스가 아니라 컨트롤러다.
  - **스웨거 애너테이션을 달지 않는다.** API 스펙은 문서 테스트(`XxxApiDocumentTest`)가 만든다 — [테스트 컨벤션 §6](test-conventions.md).
  - 예외는 던지기만 하고, 변환은 `@RestControllerAdvice`가 전담한다(try-catch 지양).

```java
@RestController
@RequiredArgsConstructor
public class RoutineController {

    private final RoutineService routineService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/routines/{routineId}")
    public RoutineDetailResponse getRoutine(
            @LoginUser UUID loginUserId,
            @PathVariable UUID routineId
    ) {
        return routineService.getRoutine(loginUserId, routineId);
    }

    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/routines")
    public CreateRoutineResponse createRoutine(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateRoutineRequest request
    ) {
        return routineService.createRoutine(loginUserId, request);
    }
}
```

---

## 2. Service

**책임**: feature 하나의 흐름. 기획자와 소통하는 단위("루틴 생성", "루틴 목록 조회")가 곧 공개 메서드 하나다. 포트를 직접 써서 기능을 완성하고, 메서드가 트랜잭션 경계가 된다.

- **목적**
  - **서비스 클래스 하나를 열면 이 도메인의 API 가 전부 보이고, 메서드 하나를 읽으면 그 API 가 어떤 순서로 무엇을 하는지 전부 보인다.** 멱등 조회 → 사전조건 검증 → 저장이 메서드 하나에 줄줄이 적힌다. 입·출력은 진입점의 `dto/` 에 있다.
  - **feature 의 흐름이 한 클래스에 모인다.** 루틴의 목록·상세·생성·수정·삭제가 `RoutineService` 한 파일에서 읽힌다. 비대해지면 feature 를 하위 패키지로 나눈다(패키지 구조) — 메서드를 다른 계층으로 흩지 않는다.
- **해야 할 일**
  - **리포지토리·DAO·클라이언트를 직접 주입한다.** 다른 feature 의 포트도 그대로 주입한다. 조회 하나를 넘기기만 하는 컴포넌트 메서드를 만들지 않는다.
  - **인자는 로그인 사용자 id·경로 변수·쿼리 파라미터를 각각, 본문은 `Request` 하나로 받는다.** `createRoutine(UUID loginUserId, CreateRoutineRequest request)`·`updateRoutine(UUID loginUserId, UUID routineId, UpdateRoutineRequest request)`·`getRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageQuery pageQuery)`. 인자를 묶는 record 를 따로 만들지 않는다 — 본문이 없는 API 의 입력은 두세 개뿐이고, 본문은 이미 `Request` 다. 페이지는 `PageQuery` 하나로 받아 `pageQuery.toPageRequest()` 로 리포지토리에 넘긴다.
  - **`Response` 를 돌려준다.** 응답이 없는 API 는 `void`. 생성은 `{동작}{대상}Response`(식별자만), 상세는 `{대상}DetailResponse`, 목록은 `{대상}ListResponse`(§7).
  - **변환은 DTO 가 한다.** 요청 → 엔티티는 `request.toRoutine(loginUserId)`, 요청에서 뽑는 조회 키는 `request.exerciseIds()`, 조회 결과 → 응답은 `RoutineDetailResponse.of(routine, exercises)`·`CreateRoutineResponse.from(routine)`(§7). 서비스에는 `new XxxResponse(...)` 가 남지 않는다. 그래서 서비스에는 흐름과 조회 키 가공만 남는다.
  - **트랜잭션 경계다.** 읽기 메서드는 `@Transactional(readOnly = true)`, 쓰기 메서드는 `@Transactional`. 클래스가 아니라 메서드에 붙여 메서드를 읽을 때 경계가 함께 보이게 한다. 리포지토리에는 두지 않는다.
  - **이벤트 리스너는 `{대상}EventListener` 에 두고 서비스에 위임한다.** 리스너는 컨트롤러처럼 프레임워크가 부르는 진입점이다 — `@Component` + `@RequiredArgsConstructor`, 컨트롤러가 `api/` 에 모이듯 최상위 `com.fitset.listener` 에 평평하게 둔다. 폴더 하나를 열면 어떤 이벤트가 언제·어떤 순서로 처리되는지(탈퇴 `@Order` 포함) 전부 보인다. 리스너는 리포지토리를 주입하지 않는다 — `BoundedContextArchitectureTest.listenersDelegateToServices` 가 막는다. SQS 메시지를 받는 `FeedFanOutListener` 는 큐 설정이 `@Import` 하는 infra 구성요소라 `global/infra/sqs/` 에 그대로 둔다.
    - **리스너가 갖는 것**: 언제·어떤 순서로 불리는지다. 같은 트랜잭션 안에서 처리하면 `@EventListener`, 커밋 뒤에 외부로 내보내면 `@TransactionalEventListener`(롤백 뒤는 `phase = AFTER_ROLLBACK`), 요청 스레드를 붙잡지 않으려면 `@Async`, 탈퇴 순서는 `@Order(UserWithdrawnEvent.*_ORDER)`. 메서드 하나가 이벤트에서 값을 꺼내 서비스 메서드 하나를 부른다 — 분기·조회·저장을 두지 않는다.
    - **서비스가 갖는 것**: 흐름과 `@Transactional`. 이벤트 record 가 아니라 값을 받는다 — `NotificationService.notifyFeedLiked(Feed feed, UUID likerId)`·`PushService.sendPushNotification(Notification notification)`·`FeedReactionCountService.addDelta(feedId, reaction, delta)`. 그래서 `FollowedEvent`·`UnfollowedEvent` 두 리스너가 `FeedTimelineService.resetFollowerTimeline(followerId)` 하나를 부른다. 서비스에는 이벤트 애너테이션을 달지 않는다.
    - 리스너 하나는 서비스 하나에 대응한다(`PushEventListener` → `PushService`, `FeedReactionCountEventListener` → `FeedReactionCountService`). 서비스 하나를 두 리스너가 부르는 것은 받는 이벤트의 출처가 달라 리스너를 나눠 둔 경우다(`FeedWorkoutEventListener`·`FeedCacheEventListener` → `FeedService`).
    - `@Async`·`@Transactional(REQUIRES_NEW)` 가 함께 걸리던 메서드는 `@Async` 를 리스너에, `@Transactional` 을 서비스에 둔다 — 리스너가 다른 빈의 메서드를 부르므로 두 프록시가 모두 적용된다.
  - **주기 작업은 서비스 메서드다**(`AdminReportService.purgeExpiredReports` — 서버의 cron 이 부르는 내부 API).
  - **주기 작업은 `@Scheduled` 로 돌리지 않는다.** 컨테이너마다 따로 돌아, 배포 중 새 컨테이너와 옛 컨테이너가 함께 떠 있는 동안 중복 실행되기 때문이다. 서비스 메서드를 `Internal{대상}Controller` 의 `/internal/v1/**`(인증 없음, 밖에서 오는 요청은 nginx 가 404 로 막음)로 열고, 서버의 cron(`fitset-platform` 의 `ec2/compose/crontab`)이 컨테이너 안에서 curl 로 한 번 부른다. 응답은 `204`.
  - **의미는 지역 변수 이름으로 드러낸다.** 리포지토리·클라이언트 호출 결과(`followRepository.countByFolloweeId(...)`·`feedRepository.getById(...)`)와 stream 으로 뽑은 조회 키(`routineIds`·`exerciseIds`)는 이름 있는 지역 변수로 받는다. 무엇을 읽었는지가 흐름이기 때문이다. 인자 없는 접근자(`request.exerciseIds()`·`exerciseMuscles.muscleIds()`)·`pageQuery.toPageRequest()`·정적 팩토리(`ImageType.fromContentType(...)`·`FeedVisibility.visibleTo(false)`)·`Instant.now()`·`new X(...)`·람다는 호출 인자에 바로 넣는다. 같은 값을 두 번 이상 쓰면(`exerciseIds` 로 근육 둘 읽기·`feedIds` 로 카운트 셋) 지역 변수다.
  - **공개 메서드만 읽어도 API 가 보이게 적는다.** 한 번만 쓰는 stream·삼항·짧은 분기·여러 줄 삭제 묶음은 공개 메서드에 그대로 둔다(`NotificationService.getNotifications`·`RoutineService.getRoutines`·`MemberService.deleteAllOf`). 따라 내려가도 새로 알게 되는 것이 없는 private 메서드는 만들지 않는다.
    - **private 메서드는 이럴 때만 둔다.** 두 곳 이상에서 쓸 때(`WorkoutService.verifyLinkedRoutineExists`·`RankingService.audienceOf`), 합치면 중첩이 깊어지거나 흐름이 끊기는 독립 단계일 때(`FeedCardReader.buildFeedCards`·`ReportService.reportOnFeed`·`RankingService.volumeStandingOf`), `try/catch`·재시도처럼 다른 관심사를 감쌀 때(`HomeTimelineReader.prepareTimeline`·`FeedReactionCountService.reconcileLocked`). 분기가 있다는 것만으로 빼지 않는다. 요청에서 뽑는 키는 `Request` 의 메서드다(`request.exerciseIds()`).
    - **인자는 쓰는 값만 받는다.** `Request` 를 통째로 넘기지 않고 꺼내 넘긴다 — `verifyLinkedRoutineExists(request.routineId())`. 입력 필드를 거의 다 쓰는 조립(`ReportService.reportOnFeed(loginUserId, request)`)만 `Request` 를 받는다.
    - **의미 단위마다 빈 줄로 나눈다.** 대상 읽기·검증 / 딸린 데이터 읽기(하나씩) / 계산·조립 / 저장·부수 효과 / 반환 사이에 빈 줄을 둔다. 두 번 이상 써서 변수로 둔 조회 키는 그 키로 읽는 첫 줄에 붙이고, 같은 단위인데 떨어져 있으면 옮겨 붙인다(`feedIds` 는 좋아요·댓글 수를 세는 줄 바로 위). 조기 종료 `if` 블록 뒤에도 빈 줄을 둔다.
    - **private 메서드는 공개 메서드들 아래에 부르는 순서대로 둔다.** 여러 공개 메서드가 함께 쓰는 것(`audienceOf`)은 처음 부르는 자리 기준이다. 공개 메서드 사이에 private 메서드를 끼우지 않는다 — 위에서 아래로 읽으면 API 목록이 먼저, 그다음 세부가 온다.
  - **판단은 이름을 가진 자리에 둔다.** 존재 검증·소유자 검증·멱등 판단은 도메인 메서드(`routine.verifyOwner`·`verifyNotDeleted`·`feed.verifyVisibleTo`)나 리포지토리 `default`(`blockRepository.verifyNotBlockedBetween`·`exerciseRepository.verifyAllExistByIdIn`·`refreshTokenRepository.getByTokenValue`)가 이름을 붙여 답한다. 서비스에 `orElseThrow`·`if (!exists) throw` 를 두지 않는다. 서비스에 남는 분기는 "알림을 끈 사용자면 보내지 않는다" 같은 **흐름의 조기 종료**와 값을 고르는 짧은 분기(어느 쿼리로 읽을지, 숨길지)다.
  - **재전송 판단은 `orElse(null)` 과 조기 반환으로 적는다.** 재전송(`clientId`)처럼 "이미 만든 게 있으면 그걸 돌려주고, 없으면 새로 만든다"는 `Routine created = routineRepository.findByUserIdAndClientId(...).orElse(null)` 로 받아 있으면 바로 돌려주고, 없을 때의 조회 → 검증 → 저장은 그 아래에 이어 적는다(`RoutineService.createRoutine`·`WorkoutService.createWorkout`). `Optional` 을 지역 변수로 받아 `isPresent()`·`get()` 으로 푸는 것은 두지 않는다.
  - **없을 수 있는 하나는 `orElse(null)` 로 받아 `@Nullable` 지역 변수에 둔다**(`AdminUserService.getUser` 의 `profile`). 응답에서 어떻게 보일지는 `Response.of` 가 정한다.
- **하지 말 것**
  - **다른 feature 의 서비스를 부르지 않는다.** 같은 서비스 안에서도 공개 메서드가 공개 메서드를 부르지 않는다 — 합치는 자리는 컨트롤러의 생성 응답뿐이다(§1). 같은 흐름 조각은 private 메서드로 나눠 쓴다.
  - 응답·엔티티 조립을 공개 메서드에 펼치지 않는다 → 응답 조립은 `Response.of`, 엔티티 조립은 `Request.toXxx`, 요청에서 뽑는 키는 `Request` 메서드로 둔다.
  - **흐름 자체를 private 메서드로 숨기지 않는다.** 조회 → 검증 → 저장의 각 문장은 공개 메서드에 그대로 남는다. void 검증 메서드를 `map` 에 끼우려고 `return routine` 을 덧댄 어댑터도 만들지 않는다.
  - 유스케이스·`Input`·`Output`·매퍼를 두지 않는다. 흐름은 서비스 메서드, 변환은 DTO 다.
- **규칙**
  - 클래스명 `{대상}Service`(`RoutineService`·`WorkoutService`, 관리자는 `Admin{대상}Service`), `@Service` + `@RequiredArgsConstructor`. 
  - **패키지마다 서비스는 하나다.** API 로 불리든 이벤트·주기 작업으로 불리든 그 feature 의 흐름은 한 서비스에 둔다 — 호출 경로로 서비스를 나누지 않는다(`{대상}EventService` 를 두지 않는다). 서비스가 하나 더 필요하면 서비스를 늘리지 않고 하위 패키지를 만들어 feature 를 나눈다 — 피드는 `feed`(`FeedService`)·`feed/like`(`FeedLikeService`)·`feed/timeline`(`FeedTimelineService`)·`feed/reaction`(`FeedReactionCountService`)·`feed/detail`(`WorkoutDetailService`), 알림은 `notification`(`NotificationService`)·`notification/push`(`PushService`). 하위 패키지는 그 기능의 엔티티·리포지토리·이벤트까지 함께 둔다 — `feed/like` 는 `FeedLike`·`FeedLikeRepository`·`FeedLikedEvent`, `feed/timeline` 은 `FeedFanOutOutbox`·`FeedTimelineRedisRepository`·`TimelineEntry`, `feed/reaction` 은 `FeedReaction`·`FeedReactionCount(s)`·`FeedReactionCountRedisRepository`, `notification/push` 는 푸시만 쓰는 `PushToken`·`PushTokenRepository`·`PushMessage` 까지 함께 둔다. 컨트롤러는 URL 단위로 나눠 둬도 된다 — 여러 컨트롤러가 서비스 하나를 주입한다(`AuthController`·`WithdrawalController` → `AccountService`). 예외는 프로필에 따라 뜨는 빈(`TestLoginService`, `@Profile("dev")`)과 계층별로 모은 `admin/service/` 다.
  - **공개 메서드 하나 = API 하나.** 이름은 동작으로 — 조회 `get{대상}`·`get{대상}s`, 생성 `create{대상}`, 전체 교체 `update{대상}`, 삭제 `delete{대상}`, 그 밖은 동사로(`likeFeed`·`follow`·`readAllNotifications`·`registerPushToken`). 액터가 다르면(사용자·관리자) 같은 조회라도 따로 둔다(`AdminExerciseService.getExercises`).

```java
@Service
@RequiredArgsConstructor
public class RoutineService {

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;

    @Transactional(readOnly = true)
    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(routineId);
        routine.verifyOwner(loginUserId);

        List<Exercise> exercises = exerciseRepository.findAllByIdIn(routine.exerciseIds());

        return RoutineDetailResponse.of(routine, exercises);
    }

    @Transactional
    public CreateRoutineResponse createRoutine(UUID loginUserId, CreateRoutineRequest request) {
        Routine created = routineRepository.findByUserIdAndClientId(loginUserId, request.clientId()).orElse(null);
        if (created != null) {
            created.verifyNotDeleted();
            return CreateRoutineResponse.from(created);
        }

        exerciseRepository.verifyAllExistByIdIn(request.exerciseIds());
        Routine routine = routineRepository.save(request.toRoutine(loginUserId));

        return CreateRoutineResponse.from(routine);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(routineId);
        routine.verifyOwner(loginUserId);

        routine.delete();
        List<Workout> workouts = workoutRepository.findAllByRoutineId(routineId);
        workouts.forEach(Workout::unlinkRoutine);
    }
}
```

---

## 3. 서비스 아래에 계층을 두지 않는다

**서비스가 리포지토리·클라이언트를 직접 써서 흐름을 끝낸다.** `{대상}Reader`·`{대상}Writer` 같은 구현 계층을 서비스 아래에 두지 않는다(2026-11-24 강인화 결정 — `FeedReader`·`FeedReactionCountReader`·`FeedSummaryReader`·`UserReachabilityReader`·`WorkoutDetailReader`·`FeedWriter`·`CommentWriter` 를 지우고 쓰던 서비스로 옮겼다). 예외는 피드 조회다(2026-11-25 강인화 결정) — `FeedService` 에 타임라인 선택(Redis·재구축·DB)과 캐시 조회 절차가 쌓여 흐름이 가려졌으므로 `HomeTimelineReader`·`FeedCardReader`·`FeedAuthorReader`·`FeedReactionCountReader` 를 `@Component` 로 두고, `FeedService`·`WorkoutDetailService` 에는 순서만 남긴다. Reader 는 `@Transactional` 을 달지 않고 호출한 서비스의 트랜잭션에 참여하며, 서비스를 주입하지 않는다. 캐시 무효화는 리스너가 `FeedService.invalidateCards`·`invalidateAuthor` 로 부르고 서비스가 Reader 에 넘긴다.

- **여러 서비스가 같은 조각을 쓰더라도 우선 각 서비스에 적는다.**
  - 이름 붙은 호출 몇 줄이면 공개 메서드에 그대로 둔다 — "피드를 찾고, 차단 사이거나 비공개면 볼 수 없다" 는 `feedRepository.getById` · `blockRepository.existsBetween` · `feed.verifyVisibleTo` 세 문장으로 `FeedLikeService.likeFeed`·`CommentService.createComment`·`likeComment` 에 각각 있다.
  - 한 서비스 안에서 두 번 이상 쓰거나 흐름이 끊기는 독립 단계면 그 서비스의 private 메서드로 둔다(§2) — `WorkoutDetailService.workoutDetailOf`·`RankingService.audienceOf`.
  - **피드 요약(제목)은 `FeedSummaryReader` 로 읽는다**(2026-11-25 강인화 결정). 피드 제목은 기록의 주동근으로 만들므로 기록 → 종목 → 근육을 차례로 읽어야 한다. 알림 목록(`NotificationService`)·푸시(`PushService`)·신고(`ReportService`)가 이 조회를 각자 적느라 기록·근육 리포지토리 셋을 주입했는데, 이제 피드를 넘겨 `read(feed)`·`readAll(feeds)` 로 요약을 받는다. 피드가 있는지(없으면 `FEED_NOT_FOUND` 인지, 건너뛰는지)는 전과 같이 부르는 서비스가 정한다. 덕분에 알림·신고 컨텍스트는 트레이닝·카탈로그를 모르고, ArchUnit 이 이를 막는다.
  - **연쇄 삭제는 Remover 한 곳에 둔다**(2026-11-25 강인화 결정). 피드는 삭제 예고 이벤트 → 댓글 좋아요 → 댓글 → 좋아요 → 피드 → 카드 캐시 무효화 이벤트 순서이고 `FeedRemover.remove(feed)` 에 있다 — `FeedService.deleteFeed`·`AdminContentService.deleteFeed`·`AdminReportService.updateReport` 가 부른다. 댓글은 댓글 좋아요 → 삭제 예고 이벤트 → 댓글 → 댓글 수 감소 이벤트 순서이고 `CommentRemover.remove(comment)` 에 있다 — `CommentService.deleteComment`·`AdminContentService.deleteComment`·`AdminReportService.updateReport` 가 부른다. 전에는 세 서비스가 같은 순서를 각자 적어, 딸린 테이블이 늘 때 한 곳만 고치면 외래 키 오류가 났다. 누가 지울 수 있는지(소유권·관리자·신고 처리)는 Remover 가 아니라 부르는 서비스가 확인한다. Remover 는 `@Component` 이고 `@Transactional` 없이 호출한 서비스의 트랜잭션에 참여한다.
- **책임 분리는 필요가 드러난 부분만 나중에 한다.** 반복이 실제로 고칠 자리를 놓치게 만들거나 서비스가 읽기 어려울 만큼 커졌을 때 그 부분만 떼어 낸다. 처음부터 계층을 만들어 두지 않는다.
- **판단은 서비스가 아니라 이름을 가진 자리에 둔다.** 엔티티 하나의 값에 달린 규칙은 엔티티 메서드(`feed.verifyVisibleTo`·`block.counterpartOf`), "있으면·없으면 예외" 는 리포지토리 `default` 다 — 조회는 `getXxx`, 존재 확인은 `verifyExistsByXxx`·`verifyAllExistByXxx`, 차단으로 닿을 수 없는 사용자 목록은 `blockRepository.findUnreachableUserIds`(내가 차단했든 당했든 상대 id — `MemberService`·`FollowService`·`WorkoutDetailService` 가 목록에서 뺄 때 쓴다), 차단 관계 확인은 `blockRepository.verifyNotBlockedBetween`(`USER_NOT_FOUND`). 같은 조회가 상황마다 다른 코드를 던지면 이름으로 구분한다 — 상대 사용자는 `userProfileRepository.getByUserId`(`USER_NOT_FOUND`), 로그인 사용자 자신의 프로필은 `getMyProfile`·`verifyMyProfileExists`(`PROFILE_NOT_FOUND`, 온보딩 전).
- **여러 엔티티를 맞물려 값을 만드는 조립은 그 값의 정적 팩토리가 한다**(`FeedSummary.listOf(feeds, workouts, exerciseMuscles, muscles)`·`FeedReactionCounts.of(cached, persisted)`). 서비스는 읽어 온 것을 넘기기만 한다.
- **남은 `@Component` 는 `TokenIssuer` 하나다.** 로그인·테스트 로그인이 함께 쓰는 토큰 발급이다. 새 컴포넌트를 이 모양으로 늘리지 않는다.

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
  - **소유권·상태 검증을 엔티티가 답한다.** `routine.verifyOwner(loginUserId)`·`routine.verifyNotDeleted()` 로 묻는다. 서비스가 `getUserId()` 를 꺼내 비교하지 않는다.
  - **전체 교체는 한 메서드가 맡는다.** `replaceWith(source)` 하나로 값과 자식을 통째로 갈아 끼운다. 호출부가 "비우고 다시 채우는" 순서를 알 필요가 없다.
  - **애그리거트는 연관관계로 묶는다.** 루트에서 `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true)` + `@OrderBy("sortOrder asc")`, 자식은 `@ManyToOne(fetch = LAZY)`. 자식을 더하는 일은 루트의 `addXxx` 가 하고 `sortOrder` 는 `size()` 로 매긴다. **다른 애그리거트는 식별자로 가리킨다**(`RoutineExercise.exerciseId`·`Workout.routineId`).
  - **목록에서 자식을 다시 읽는 자리는 `@BatchSize` 로 묶는다.** 루틴 한 페이지를 펼치면 루틴마다 종목을, 종목마다 세트를 묻게 되므로, 한 번에 떠 오도록 한다.
  - **파생값은 저장하지 않고 계산한다.** 계산이 그 값의 것이면 엔티티에 둔다(`routine.setCount()`·`set.oneRepMax()`). 조회 조건·정렬에 써야 하는 값만 엔티티가 저장할 때 계산해 컬럼에 둔다(세트의 `record_value`) — 쿼리에 계산식을 다시 쓰지 않는다.
  - **저장 형태 그대로 갖는다.** 미디어는 키(`thumbnails/bench.webp`)를 갖고, 기저 주소를 붙이는 일은 `Response` 가 `MediaProperties` 로 한다.
  - 식별자는 UUID 이며 **JPA 가 자동 생성**한다. 랜덤(v4) 대신 **시퀀셜(시간순) UUID**: `@UuidGenerator(style = UuidGenerator.Style.TIME)`.
  - **클래스 이름은 API 리소스 이름을 따른다.** 테이블 이름이 달라도(`workout_template`) 코드는 `Routine` 이다. 테이블·컬럼 이름은 `@Table`·`@Column` 이 안다.
- **하지 말 것**
  - **같은 값의 record 사본을 만들지 않는다.** `NewXxx` 커맨드도 두지 않는다 — 저장 전 값은 `Request` 가 만든 엔티티다(§7).
  - **널검사·방어적 복사·널 보정을 하지 않는다.** 입력 유효성은 컨트롤러 계약이, 생략된 값 채우기는 `Request.toXxx` 가 이미 맡는다.
  - `@Setter` 전면 개방 금지. 상태 변경은 의미 있는 메서드 하나로 노출한다.
  - `Request`·`Response` 를 참조하지 않는다. 엔티티는 와이어 포맷을 몰라야 한다.
  - **값객체는 규칙이 빈 값 검사뿐이면 만들지 않는다.** 다만 **열거형으로 표현되는 값은 `String` 대신 열거형으로 받는다**(`AuthProvider`). 계산 규칙과 테스트를 가진 값 객체는 남긴다(`RecoveryWindow`·`RankingWindow`). **정책이 있는데 그 값을 쥔 엔티티가 없으면 값 객체로 만든다**(`WeeklyStreak` — 주간 연속 운동), 여러 엔티티 목록에 걸친 규칙은 일급 컬렉션으로 둔다(`UserConsents` — 동의 항목 구성·필수 검증·변경분, `ExerciseMuscles` — 역할 겹침 검증·종목별 역할별 근육). 리포지토리가 목록을 돌려주는 일급 컬렉션은 `Streamable` 을 구현하고 `valueOf(Streamable)` 을 두어 리포지토리가 바로 돌려주게 한다(`ExerciseMuscleRepository.findByExerciseIdIn`, 집계 수 `FeedCounts`·`FollowerCounts`·`CommentLikeCounts` — 집계에 없는 대상은 `countOf` 가 0). 서비스의 private·static 메서드에 정책을 두지 않는다.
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
    - 조건이 고정된 집계는 집계하는 엔티티의 리포지토리에 `@Query` 로 두고 `select new` 로 작은 record 에 담는다(`WorkoutRepository.findDailyWorkoutsSince`·`WorkoutExerciseSetRepository.findExerciseLoadsByUserIdAndEndedAtBetween`). record 는 그 값을 쓰는 도메인 패키지에 둔다(`stats.DailyWorkout`·`recovery.ExerciseLoad`).
    - 조건이 요청마다 달라지는 조회는 그 도메인 패키지의 `XxxQueryDslRepository`(`@Repository`)에 둔다(`WorkoutQueryDslRepository`, 팔로잉 범위가 붙는 랭킹 집계). 조건이 둘뿐이면 파생 쿼리 두 개가 더 읽기 쉽다.
    - 새 `XxxQueryDslRepository` 는 infra `QuerydslConfig` 의 `@Import` 에 더한다. domain 패키지는 컴포넌트 스캔하지 않는다.
  - **Q 타입은 static import 로 소문자 그대로 쓴다**(`workout.userId.eq(userId)`). 대문자 상수로 다시 이름 붙이지 않는다 — 이미 싱글턴이다. 같은 테이블을 한 쿼리에서 두 번 가리킬 때만 별칭을 새로 만든다(`new QWorkoutExerciseSet("rival")`).
  - **QueryDSL 은 OpenFeign 포크(`io.github.openfeign.querydsl`)를 쓴다.** 본가 `com.querydsl` 은 5.1.0(2024)에서 멈췄다. 7.0 에서 `sum()` 이 `sumLong()`·`sumBigDecimal()` 로 갈렸으니 집계는 돌려받을 폭을 이름으로 고른다. Q 클래스는 애너테이션 프로세서가 `build/generated` 에 만들고 커밋하지 않는다.
  - **외부 서버 호출은 `XxxClient`, 캐시는 `XxxCache`** 로 이름 짓고 `client/` 에 둔다. 입·출력은 단일 값·엔티티·record 무엇이든 되지만, 파라미터가 많아지면 `XxxRequest`·`XxxResponse` 로 묶는다. 응답값이 비즈니스 규칙을 갖게 되면 도메인 이름을 붙여 `domain/` 으로 올린다.
- **하지 말 것**
  - 비즈니스 판단(권한·상태) 금지 → Domain·Service 몫.
  - **`Tuple` 을 밖으로 내보내지 않는다.** 조회하는 쪽에서 `Projections.constructor` 로 값 타입에 바로 담는다.
- **규칙**
  - 인터페이스명 `XxxRepository`, DAO 는 `XxxDao`(`@Repository`).
  - **Redis 를 쓰는 저장소는 `XxxRedisRepository`**(`FeedCardRedisRepository`·`FeedTimelineRedisRepository`·`RankingBoardRedisRepository`·`NicknameReservationRedisRepository`). JPA 리포지토리와 이름만으로 갈린다 — 트랜잭션에 묶이지 않고, 휘발하거나 장애일 수 있어 부르는 쪽에 대체 경로가 필요한지 이름에서 보인다.
  - 페이지 목록은 **한 건 더 읽어 `hasNext` 를 판단**한다. 스프링 데이터로 읽으면 `Slice<T>` + `Pageable`(`pageQuery.toPageRequest()`), QueryDSL 로 읽으면 `offset`/`limit + 1`. 정렬은 정렬키와 `id`를 함께 걸어 순서를 고정한다.
  - **PK 한 건 조회는 스프링 데이터 리포지토리로 한다.** QueryDSL 로 다시 쓰지 않는다.
  - **"없으면 `XXX_NOT_FOUND`" 단건 조회는 리포지토리 `default` 메서드 `getXxx` 로 둔다.** `findXxx` 는 `Optional` 을 돌려주고, 같은 조건의 `getXxx` 가 엔티티를 돌려주거나 그 대상의 `NOT_FOUND` 를 던진다(`findByIdAndDeletedAtIsNull` → `getByIdAndDeletedAtIsNull`). 대상마다 에러 코드가 리포지토리 한 곳에서 정해져, 호출하는 곳은 `orElseThrow` 를 반복하지 않는다. 없을 때 `NOT_FOUND` 가 아닌 예외를 던지는 조회도 같다 — 그 코드를 던지는 `getXxx` 를 둔다(로그인 실패 `getByLoginId` → `ADMIN_LOGIN_FAILED`, 토큰 `getByTokenValue` → `AUTH_REFRESH_TOKEN_INVALID`, 내 프로필 `getMyProfile` → `PROFILE_NOT_FOUND`). 존재·부재 확인도 `verifyExistsByXxx`·`verifyMyProfileNotExists` 처럼 `default` 로 둔다. 서비스에는 `orElseThrow`·`if (!exists) throw` 가 남지 않는다.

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
global/error/                            엔티티도 던진다
├── ErrorCode (interface)
│   ├── ClientErrorCode (enum, 4xx)
│   └── ServerErrorCode (enum, 5xx)
├── InitializationErrorCode (enum)        HTTP 응답이 아니다 — ErrorCode 를 구현하지 않는다
├── FitsetErrorResponseException (abstract)
│   ├── FitsetClientErrorException(ClientErrorCode)  → 핸들러가 warn 로그
│   └── FitsetServerErrorException(ServerErrorCode)  → 핸들러가 error 로그 + 스택트레이스
├── FitsetInitializationException         기동을 멈춘다 — 핸들러를 거치지 않는다
├── GlobalExceptionHandler                @RestControllerAdvice — HTTP 변환
└── ApiError · FieldErrorDetail           응답 본문
```

`global/error` 는 `에러 정의`·`던질 예외`·`HTTP 변환` 이라는 서로 다른 역할을 한 폴더에 평평하게 둔다. 도메인 개념이 아니라 전부 "오류" 라는 한 관심사라서다.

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
- **Domain·Service 가 던지는 것은 대부분 `FitsetClientErrorException`** 이다. 요청이 가리키는 리소스가 없거나, 남의 것이거나, 규칙에 어긋나는 경우다.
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

## 7. Request · Response (`dto/`)

**책임**: 바깥과 주고받는 형태와 그 변환. **DTO 가 자기 변환을 가진다** — 요청은 엔티티를 만들고(`toXxx`), 응답은 조회 결과에서 자신을 만든다(`from`·`of`). 서비스는 흐름만 남는다(§2).

- **자리와 이름**
  - feature(하위 패키지)의 `dto/` 에 둔다. 요청은 `{동작}{대상}Request`(`CreateRoutineRequest`·`UpdateRoutineRequest`·`UpdateAvoidedMusclesRequest`), 응답은 생성 `{동작}{대상}Response`(`CreateRoutineResponse`), 상세 `{대상}DetailResponse`, 목록 `{대상}ListResponse`, 그 밖은 `{대상}Response`(`AppConfigResponse`·`UserSettingResponse`).
  - **중첩 record 는 `{내용}Request`·`{내용}Response` 로 짓고 응답 모양대로 중첩한다**(`CreateRoutineRequest.ExerciseRequest`·`SetRequest`, `RoutineDetailResponse.ExerciseResponse`·`SetResponse`, `WorkoutDetailResponse.FeedResponse.AuthorResponse`). `Inner` 접두어는 쓰지 않는다 — 접미어가 엔티티(`Exercise`)와의 충돌을 막고, 바깥 이름이 중첩임을 말한다. 그래서 최상위는 중첩과 겹치지 않게 `Detail`·`List` 가 붙는다.
  - **중첩 record 는 import 하지 않고 바깥 이름을 붙여 쓴다**(`RoutineDetailResponse.ExerciseResponse`). 테스트도 같다.
  - **API 마다 제 것이다. 중첩 record 도 공유하지 않는다.** 생성과 수정이 같은 종목·세트를 받아도 각자 `ExerciseRequest` 를 둔다. 예외는 같은 서비스의 두 조회가 같은 모양을 같은 이유로 돌려줄 때 하나의 `ListResponse` 를 쓰는 것(`FeedListResponse`·`UserListResponse`)뿐이다.
- **검증 애너테이션**
  - **입력 데이터 유효성만 건다** — `@NotNull`·`@NotBlank`·`@NotEmpty`, 중첩을 타고 들어가는 `@Valid`. `Request` 의 최상위 필드와 중첩 record 에 붙는다.
  - **값 범위·개수 상한(`@Size(max)`·`@PositiveOrZero`)은 걸지 않는다.** 그건 도메인 정책이라 엔티티가 지킨다(§4).
- **`Request` → 엔티티**
  - **`Request` 의 `toXxx(...)` 가 만든다.** 서비스가 가진 값(로그인 사용자 id·`clientId`)은 인자로 받는다 — `request.toRoutine(loginUserId)`·`request.toWorkout(userId, clientId)`·`request.toReport(reporterId, targetUser, title, content)`. 종목 → 세트 트리도 여기서 루트의 `addXxx(...)` 로 조립한다. 커맨드 record(`NewXxx`)를 중간에 두지 않는다.
  - **같은 요청에서 나오는 다른 엔티티도 각각 `toXxx` 다**(`CreateWorkoutRequest.toWorkout`·`toHeartRate`·`toShare`).
  - **요청에서 뽑는 조회 키·보정 값도 `Request` 의 메서드다**(`exerciseIds()`·`distinctMuscleIds()`·`targetMuscleIds()`·`toInstructions()`). 서비스는 `request.exerciseIds()` 로 부른다.
  - **수정도 같은 길로 만든다.** 전체 교체는 `routine.replaceWith(request.toRoutine(routine.getUserId(), routine.getClientId()))` 로, 만든 것을 엔티티가 받아 갈아 끼운다. 필드 몇 개를 바꾸는 수정은 엔티티 메서드에 값을 넘긴다(`profile.apply(request.toNickname(), …)`).
  - **생략된 값의 널 보정은 만드는 자리에서 끝난다.** 요청이 비워 둘 수 있다는 사실이 엔티티까지 넘어가지 않는다(`set.defaultWeight() == null ? BigDecimal.ZERO : set.defaultWeight()` 는 `toRoutine` 안).
- **조회 결과 → `Response`**
  - **`Response` 의 정적 팩토리가 만든다.** 하나에서 바꾸면 `from(routine)`(`CreateRoutineResponse.from`·`AppConfigResponse.from`), 여럿을 맞물려 조립하면 `of(routine, exercises)`(`RoutineDetailResponse.of`·`RoutineListResponse.of(routines, lastPerformed, exercises)`). 인자는 서비스가 읽은 결과(엔티티·`Slice`·목록·값)와 설정(`MediaProperties`)이다 — 리포지토리를 받지 않는다.
  - **맞물리는 데 필요한 맵·집합(`exerciseById`·`profileByUserId`)은 `of` 안에서 만든다.** 항목 하나를 옮기는 조각은 private static `toXxx(...)` 로 내린다(`toRoutine(routine, lastPerformedAt, exerciseById)`·`toMuscles(muscleIds, muscleById)`). 없을 수 있는 짝은 `nicknameOf(profileByUserId, userId)` 처럼 `@Nullable` 을 돌려주는 private static 으로.
  - **중첩 record 가 제 변환을 가질 수 있다**(`WorkoutDetailResponse.AuthorResponse.from(profile)`·`UserDetailResponse.ProfileResponse.from(profile)`). 바깥 `of` 가 그걸 부른다.
  - **저장 형태를 쓰는 형태로 바꾸는 일도 여기서 한다.** 미디어 키에 기저 주소를 붙이는 일은 `of(..., mediaProperties)` 가 한다(`mediaProperties.url(equipment.getThumbnailKey())`).
  - 상수가 필요하면 `Response` 안에 둔다(`TokenResponse.TOKEN_TYPE`, 생성자 오버로드로 채운다). 없는 값을 나타내는 팩토리는 이름으로 말한다(`MyWorkoutVolumeRankResponse.unranked(participantCount)`).
  - 페이지 응답은 `{대상}ListResponse(List<XxxResponse> items, boolean hasNext)` 처럼 `items`·`hasNext` 를 직접 가진다(§8).

```java
public record RoutineListResponse(
        List<RoutineResponse> items,
        boolean hasNext
) {

    public record RoutineResponse(
            UUID id,
            String name,
            boolean isAiGenerated,
            int exerciseCount,
            int setCount,
            @Nullable Instant lastPerformedAt,
            Instant updatedAt,
            @Nullable Instant deletedAt,
            List<ExerciseResponse> exercises
    ) {
    }

    public record ExerciseResponse(
            UUID exerciseId,
            String exerciseName
    ) {
    }

    public static RoutineListResponse of(
            Slice<Routine> routines,
            List<RoutineLastPerformed> lastPerformed,
            List<Exercise> exercises
    ) {
        Map<UUID, Instant> lastPerformedAtByRoutineId = lastPerformed.stream()
                .collect(toMap(RoutineLastPerformed::routineId, RoutineLastPerformed::lastPerformedAt));
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return new RoutineListResponse(
                routines.getContent().stream()
                        .map(routine ->
                                toRoutine(routine, lastPerformedAtByRoutineId.get(routine.getId()), exerciseById))
                        .toList(),
                routines.hasNext());
    }

    private static RoutineResponse toRoutine(
            Routine routine,
            @Nullable Instant lastPerformedAt,
            Map<UUID, Exercise> exerciseById
    ) {
        ...
    }
}
```

- **규칙**
  - 모두 **`record`** 로 정의(불변). `Request`·`Response`·중첩 record 는 `public`. 본문에는 중첩 record 와 변환(`toXxx`·`from`·`of`·조회 키)만 두고, 계산·정책은 두지 않는다 — 그건 엔티티·값 객체다(§4).
  - **컴포넌트는 한 줄에 하나씩 쓴다.** 개수가 적어도 마찬가지다.
  - **생성 응답은 식별자만 담는다.** 예외는 §1 참고.
  - JSON 키는 camelCase(api-conventions §2). `Response` 의 필드 순서는 응답 스키마와 맞춘다. JSON 키가 `isAiGenerated` 면 `Response` 필드도 `isAiGenerated` 다 — record 는 접두어를 떼지 않는다.

## 8. 응답 형식

- **성공 응답은 봉투가 없다.** Controller 가 반환한 `Response` 가 그대로 본문이 된다. 포맷은 api-conventions §5 정본.
- 오류 응답은 `exception.GlobalExceptionHandler` 가 **`ApiError`**(`code`·`message`·`details`)를 `ResponseEntity` 로 돌려준다. 상태 코드는 `ErrorCode` 가 안다. 4xx 는 `warn`, 5xx 는 `error` 로 로그가 남는다.
- **목록은 `{대상}ListResponse` 가 `items`(페이지면 + `hasNext`)를 직접 가진다.** 어느 쪽이든 아이템 배열 키는 `items`로 통일한다.
- **한 페이지는 조회하는 쪽(리포지토리 · `XxxDao`)이 만든다.** 컨트롤러가 만든 `PageQuery`(page + limit)가 범위를 검증하고 서비스가 `Pageable` 로 바꿔 넘기며, 리포지토리가 한 건 더 읽어 `Slice<T>` 로 돌려준다. 정렬키가 무엇인지는 그 쿼리에만 적힌다.
- **API 버전은 매핑 경로에 직접 적는다**(`@GetMapping("/api/v1/routines")`). 공통 접두어 설정이나 `version` 속성을 두지 않는다 — 경로만 보면 어디로 붙는 엔드포인트인지 알 수 있어야 한다.

```java
public record ApiError(                               // 오류 응답
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}

public record ListApiResponse<T>(List<T> items) {}   // 전건 목록(페이지네이션 없음)

public record RoutineListResponse(                    // 페이지네이션 목록 — feature 의 dto/
        List<RoutineResponse> items,
        boolean hasNext
) {
}
```

---

## 공통 규칙

- **`Request`·`Response` 는 record** 로. 검증 애너테이션은 입력 데이터 유효성(비었는가)만 건다. 도메인 정책은 엔티티가 지킨다.
- **엔티티 → `Response` 변환**은 `Response` 의 정적 팩토리(`from`·`of`)에 둔다. 엔티티에 응답 직렬화 책임을 주지 않는다. **`Request` → 엔티티 변환**은 `Request` 의 `toXxx(...)` 에 둔다(§7).
- **예외**는 `FitsetErrorResponseException` 계열로 통일하고, 클라이언트 잘못은 `FitsetClientErrorException`·서버 잘못은 `FitsetServerErrorException` 으로 던진다(상세는 §6).
- **프로덕션 코드에 주석을 달지 않는다.** 설명이 필요하다고 느끼면 이름이나 메서드 분리로 해결할 신호다. 남길 말은 커밋 메시지와 PR 본문에 쓴다. 예외는 테스트 컨벤션이 요구하는 주석이다.
- **프레임워크가 하는 일을 손으로 다시 쓰지 않는다.** 파라미터 타입 변환·필수 검증은 스프링이(§1), PK 조회·페이지 자르기는 스프링 데이터가(§5) 한다. **일어날 수 없는 경우를 막지 않는다** — `@NotEmpty` 로 걸러진 입력에 빈 목록 가드를 또 두지 않는다.
- **null 안전성**: `com.fitset` 전체를 null 아님이 기본으로 보고, null 일 수 있는 값만 JSpecify `@Nullable` 로 표기한다. 빌드(`compileJava`)의 NullAway 가 표기와 다른 역참조·전달을 오류로 막는다.
  - 표기 대상: nullable 컬럼 필드(`Notification.readAt`), 선택 입력(검증 애너테이션 없는 요청 필드·`@RequestParam @Nullable`), 선택 응답 필드(`WorkoutDetailResponse.heartRate`), `.orElse(null)` 로 받는 값과 그 값을 받는 메서드
  - 위치는 수식어 뒤·타입 앞(`private @Nullable Instant readAt`), 중첩 타입은 마지막 이름 앞(`WorkoutDetailResponse.@Nullable FeedResponse`)
  - 선택 쿼리 파라미터는 `@RequestParam(required = false)` 대신 `@RequestParam @Nullable` 로 쓴다
  - 반드시 있는 키를 `toMap` 결과에서 꺼낼 때는 `requireNonNull(map.get(key))` 로 감싼다. 키가 빠질 수 있으면 `@Nullable` 로 받아 분기한다
- **롬복**: `@RequiredArgsConstructor`, `@Getter`는 허용. `@Data`, 전역 `@Setter`는 금지.
- **OSIV 비활성화**: `spring.jpa.open-in-view=false`. 지연 로딩은 트랜잭션(서비스 메서드) 안에서만 수행한다. 응답에 필요한 데이터는 트랜잭션 안에서 `Response` 로 조립해 반환한다 — `Response` 는 UUID·문자열·숫자만 담은 record 라 프록시가 트랜잭션 밖으로 새지 않는다.
- **네이밍**: 클래스 PascalCase, 메서드·필드 camelCase, 상수 UPPER_SNAKE, 패키지 소문자.
