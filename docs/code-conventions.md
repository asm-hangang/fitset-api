# FitSet 코드 컨벤션 (계층별)

> 스택: Spring Boot 4.1 · Java 25 · base package `com.fitset`
> 아키텍처: Controller → Service → 구현 역할 → Domain / Repository 의 단방향 의존.
> 각 계층은 아래 책임만 지고, 바깥 계층으로 의존하지 않는다.

## 패키지 구조

**단일 모듈이다.** feature 로 먼저 나누고, 그 안을 계층 폴더로 나눈다. 폴더와 클래스 이름이 같은 계층을 가리킨다.

```
src/main/java/com/fitset
├── _config/          전역 설정 — QuerydslConfig · AuthConfig ·
│                     JwtAuthenticationFilter · LoginUser · LoginUserArgumentResolver ·
│                     LoginAdmin · LoginAdminArgumentResolver · AdminAuthInterceptor ·
│                     RequestLoggingFilter · ClientLoggingInterceptor ·
│                     OAuthClientConfig · SlackClientConfig · MediaConfig · FcmConfig · MlModelClientConfig
├── _common/          feature 가 아닌 것들
│   ├── exception/    ApiError · FieldErrorDetail
│   │   ├── errorcode/  ErrorCode · ClientErrorCode · ServerErrorCode · InitializationErrorCode
│   │   ├── custom/     FitsetErrorResponseException · FitsetClientErrorException · FitsetServerErrorException
│   │   │               · FitsetInitializationException
│   │   └── handler/    GlobalExceptionHandler
│   ├── notifier/     SlackErrorNotifier · SlackProperties — 5xx 를 슬랙 에러 채널로 알린다
│   ├── domain/       BaseEntity — 모든 엔티티의 생성·수정 시각
│   └── dto/          ListApiResponse · PaginationResponse · PageQuery
├── auth/             controller/ · service/ · repository/ + domain/ · dto/
│   ├── client/       공급자에게 물어보는 기술 — RestClient
│   ├── jwt/          토큰을 만들고 읽는 기술 — jjwt
│   └── component/    규칙을 가진 협력자 — AuthTokenManager · SocialIdentityVerifier …
├── user/             프로필·체중 기록·기피 근육·설정을 한 폴더에서 본다
├── exercise/         종목·근육·장비를 한 폴더에서 본다. MediaProperties 는 domain/ 에 있다
├── workout/          운동 기록. 조회가 무거워 service/ 안에서 쿼리·커맨드를 가른다
├── workouttemplate/  루틴
├── social/           운동 기록 공유 피드와 팔로우. 피드·댓글·좋아요·팔로우·차단을 한 폴더에서 본다
│                     피드는 목록 조회가 무거워 FeedQueryService(읽기)·FeedService(쓰기)로 가른다
│   └── component/    여러 서비스가 함께 쓰는 규칙 — FeedDeleter(피드·댓글 연쇄 삭제)
├── stats/            service/ · dao/ + domain/ — 관리자 대시보드 지표. 컨트롤러·DTO 는 admin/ 에
│                     기간으로 접어 읽는 집계. 제 테이블이 없어 domain/ 에 엔티티가 없다
├── recovery/         부위별 회복도. stats 와 같은 모양이지만 지금 시각으로 접는다
├── ranking/          사용자 간 볼륨·운동 시간 순위(전체·팔로잉). stats 와 같은 모양
├── notification/     푸시 토큰·알림 목록·푸시 발송. 알림은 social 이 발행한 좋아요·댓글·팔로우 이벤트를 받아 만든다
│   └── client/       FCM 으로 푸시를 보내는 기술 — firebase-admin
├── report/           피드 글·댓글·사용자 신고. 신고 순간의 내용을 함께 담는다
│   └── client/       신고를 운영자 슬랙 채널로 알리는 기술 — RestClient
├── mlmodel/          앱이 내려받을 운동 인식 모델. 제 테이블 없이 ml-server 에 묻는다
│   └── client/       ml-server 호출(RestClient)과 모델 파일 presigned URL 발급(AWS SDK S3Presigner)
└── admin/            관리자 대시보드가 부르는 API 의 입구. controller/ · dto/ 만 둔다
                      서비스·엔티티·리포지토리는 각 feature 에 있다(관리자 계정은 auth, 신고 처리는 report)
```

- **feature 를 먼저 나눈다.** 한 기능을 고치려고 최상위 폴더 여럿을 오가지 않게 한다.
- **feature 안은 계층 폴더로 나눈다** — `controller/`·`service/`·`repository/`(또는 `dao/`), 그리고 `domain/`·`dto/`.
- **feature 안을 하위 개념으로 더 나누지 않는다.** `exercise` 는 종목·근육·장비를, `user` 는 프로필·체중 기록·기피 근육·설정을 한 폴더에서 본다. 예외는 **외부 기술을 격리하는 폴더**(`auth` 의 `client/`·`jwt/`, `notification`·`report`·`mlmodel` 의 `client/`)로, 계층이 아니라 기술을 담는 것이 목적이라 이유가 다르다.
- **`domain/` 에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이다(§3). 같은 값을 담은 record 를 따로 두지 않는다.
- **계층은 넷이면 충분하다.** 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)을 계층으로 깔지 않는다 — 서비스가 리포지토리를 직접 본다. 규칙 없이 위임만 하는 계층은 고칠 자리를 늘릴 뿐이다.
- **`component/` 는 규칙을 가진 협력자만 둔다.** 두 경우에만 만든다.
  - **규칙을 가진 협력자** — 토큰 회전·만료·업서트(`AuthTokenManager`), 난수 토큰 생성(`RefreshTokenGenerator`), 공급자별 검증기 선택(`SocialIdentityVerifier`), 가입 여부 판단(`UserRegistrar`).
  - **여러 서비스가 같은 순서로 지켜야 하는 쓰기 규칙** — 피드·댓글을 지울 때 딸린 좋아요·댓글을 FK 순서대로 먼저 지우고, 딸린 알림은 삭제 이벤트로 notification 에 맡긴다(`FeedDeleter`). 서비스는 서로를 부르지 않으므로, 같은 규칙이 **두 서비스 이상에 복사될 때** 그 규칙을 가진 feature 의 `component/` 로 옮긴다. 한 서비스 안에서만 쓰면 옮기지 않는다.
  - 어느 쪽이든 단위 테스트가 그 규칙(분기·순서)을 직접 덮는다. **리포지토리 호출 하나를 감싸기만 하는 클래스나, 조회 두세 개를 묶어 넘기기만 하는 클래스는 여기 들어올 수 없다.**
  - `@Component` 를 달고 이름은 하는 일을 말한다(`XxxDeleter`·`XxxGenerator`·`XxxManager`). 컴포넌트는 서비스를 부르지 않는다.
- **설정 클래스는 최상위 `_config/` 한 곳에 모은다.** `@Configuration` 도, 인증 필터·인자 리졸버도 여기 있다. `@ConfigurationProperties` record 는 그 값을 쓰는 feature 안에 두고(`exercise.domain.MediaProperties`), **그 값을 쓰는 빈을 만드는 `_config/` 설정 클래스가 `@EnableConfigurationProperties` 로 직접 등록한다**(`OAuthClientConfig` → `OAuthProperties`, `AuthConfig` → `TokenProperties`). 맞는 설정 클래스가 없으면 등록만 하는 설정 클래스를 둔다(`MediaConfig`). 전체 스캔(`@ConfigurationPropertiesScan`)을 쓰지 않는다 — 새 record 의 등록이 리뷰에서 드러나고, 한 record 를 두 곳에서 등록하지 않는다.
- **`_common` 은 어느 feature 에도 속하지 않는 것만.** 특정 feature 의 예외·DTO 를 여기 두지 않는다.
- **관리자 API 는 `admin/` 에 컨트롤러·DTO 만 둔다.** 경로는 `/api/v1/admin/**` 이고, 관리자 토큰(`scope=admin`)이 없으면 `AdminAuthInterceptor` 가 401 로 막는다(로그인 제외). 유스케이스는 대상 feature 의 서비스에 더해 그 feature 의 엔티티·리포지토리를 그대로 쓴다. 관리자 영역(인증·신고·사용자 …)마다 컨트롤러를 하나씩 둔다.
- 최상위 패키지에는 애플리케이션 클래스만 둔다. feature 가 아닌 폴더는 `_` 접두어를 달아 목록 맨 앞에 모인다(`_config`·`_common`).

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- **`XxxService`·`domain/`은 스프링 웹을 참조하지 않는다.** `org.springframework.web..`·`http..` 금지.
- **같은 대상이 jjwt도 참조하지 않는다.** `io.jsonwebtoken..`은 `auth/jwt/`·`auth/client/` 안에서만 쓴다.
- **`ErrorCode`는 `HttpStatus`를 갖는다.** 상태 코드 숫자를 직접 적으면 오타가 컴파일에 걸리지 않고 `404`·`403`의 뜻을 이름으로 읽을 수 없다. `ErrorCode`는 `_common/exception`에 있고 `domain/`은 enum 상수만 참조하므로, 도메인 코드가 `org.springframework.http`를 import 하는 일은 여전히 없다.
- **구현이 하나뿐이면 인터페이스를 두지 않는다.** 인터페이스는 구현이 여럿이라 골라 써야 할 때만 둔다(`OAuthTokenVerifier`는 `supports()`로 공급자별 구현을 고른다). **테스트는 이유가 되지 않는다** — Mockito는 구체 클래스도 목으로 만든다.
- **생성자는 하나만 둔다.** 생성자가 여럿이면 스프링이 어느 것을 쓸지 몰라 `@Autowired` 명시가 필요해진다. **테스트용 생성자를 따로 만들지 않는다.**
- **`@Configuration`은 외부 라이브러리 객체를 만들거나 프로퍼티 record 를 등록할 때만 둔다**(`OAuthClientConfig`의 `RestClient`, `QuerydslConfig` 의 `JPAQueryFactory`, `MediaConfig` 의 `MediaProperties`).

**참조는 계층 순서로만 흐른다** — `XxxController` → `XxxService` → (`component/`) → `XxxRepository`·`XxxDao`·외부 기술 어댑터.

| 계층 | 자리 | 이름 | 책임 |
| --- | --- | --- | --- |
| Presentation | `@RestController` | `XxxController` | HTTP 요청/응답 변환 |
| Business | `@Service` | `XxxService` | 유스케이스 조율 · 트랜잭션 경계 |
| Data Access | 스프링 데이터 · `@Repository` | `XxxRepository` · `XxxDao` · 외부 기술 어댑터 | 자원 접근 — DB · 외부 공급자 · 토큰 기술 |
| Model | `@Entity` · record | `domain/` · `dto/` | 규칙(엔티티) · 조립(응답 DTO) |

- **`@Service` 가 리포지토리를 직접 쓴다.** 한 유스케이스가 무엇을 읽고 무엇을 쓰는지 그 메서드 안에서 다 보인다.
- **`@Service` 는 다른 `@Service` 를 참조하지 않는다.** 한 유스케이스를 여러 서비스로 흩지 않는다. **다른 feature 의 값이 필요하면 그 feature 의 리포지토리를 직접 주입한다** — `exercise`·`user`·`workouttemplate`·`workout`·`social` 은 하나의 바운디드 컨텍스트 안 애그리거트다.
- **나를 읽는 feature 의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** notification 은 알림 목록을 조립하려고 social 을 읽으므로, social 이 알림까지 직접 쓰면 둘이 서로를 참조하게 된다. 이벤트 record 는 발행하는 feature 의 `domain/` 에 `XxxEvent` 로 두고, 받는 feature 의 서비스가 `@EventListener` 로 같은 트랜잭션 안에서 처리한다(`FeedLikedEvent` → `NotificationService`).
- **여러 서비스의 결과를 합치는 일은 컨트롤러가 한다.** 운동 기록 커밋은 `WorkoutService` 가 식별자를 돌려주고, 컨트롤러가 그 식별자로 `WorkoutQueryService` 에서 상세를 받아 응답한다.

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
public record AuthToken(
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn
) {
}
```

- **record 컴포넌트는 한 줄에 하나씩 쓴다**(§DTO 참고). 개수가 적어도 마찬가지다.

---

## 1. Controller

**책임**: HTTP 요청/응답 변환. 그 이상은 하지 않는다.

- **해야 할 일**
  - 요청 매핑, `@Valid`로 요청 DTO 검증, Service 호출, 응답 DTO 반환.
  - URL·메서드·상태 코드는 [api-conventions.md](./api-conventions.md)를 따른다.
  - 반환 타입은 **응답 DTO 그대로** 둔다. 본문이 없으면 `void`. 상태 코드는 애너테이션으로 명시한다.
  - **응답을 봉투로 감싸지 않는다.** 컨트롤러가 반환한 DTO 가 곧 응답 본문이다.
  - 전건 목록만 `ListApiResponse.of(...)` 로 감싼다. **페이지 목록은 서비스가 `PaginationResponse` 를 그대로 돌려주므로 컨트롤러는 넘겨 주기만 한다**(§7).
  - **파라미터는 목표 타입으로 직접 받는다.** `@RequestParam YearMonth yearMonth` 면 파싱·형식 오류·필수 누락을 스프링이 처리하고 `GlobalExceptionHandler` 가 400 `INVALID_REQUEST` 로 바꾼다. `String` 으로 받아 서비스에서 파싱하지 않는다.
- **하지 말 것**
  - 비즈니스 로직·트랜잭션·리포지토리 직접 호출.
  - 응답을 `ResponseEntity`로 감싸지 않는다 → 상태 코드는 `@ResponseStatus`가 말한다.
  - 엔티티를 응답에 그대로 노출 금지 → 응답 DTO 로 바꾼다(변환은 DTO 가 한다, §6).
- **규칙**
  - **feature 당 컨트롤러 하나.** 종목·근육·장비는 `ExerciseController` 하나가, 프로필·체중 기록·기피 근육·설정은 `UserController` 하나가 받는다 — 한 feature 는 스웨거 태그도 하나다. 조회가 무거워 서비스를 쿼리·커맨드로 가른 feature 도 컨트롤러는 하나다.
  - 클래스명 `XxxController`, `@RestController`. 경로는 클래스에 묶지 않고 **핸들러마다 전체 경로**를 적는다.
  - 상태 코드는 `@ResponseStatus`로 **모든 핸들러에** 명시한다(조회 200, 생성 201, 본문 없는 성공 204).
  - **생성은 만들어진 리소스 식별자만 돌려준다.** 예외는 만든 결과를 그 자리에서 보여 줘야 하는 경우다 — 운동 기록 커밋은 상세를 돌려준다(그 안 세트의 `personalRecord` 로 신기록을 읽는다). 이때도 **서비스는 식별자만 돌려주고 컨트롤러가 조회 서비스로 상세를 만든다.**
  - **전체 교체(PUT)는 응답 본문을 주지 않는다** → `void` + 204.
  - **스웨거 애너테이션을 달지 않는다.** API 스펙은 문서 테스트(`XxxApiDocumentTest`)가 만든다 — [테스트 컨벤션 §6](test-conventions.md).
  - 예외는 던지기만 하고, 변환은 `@RestControllerAdvice`가 전담한다(try-catch 지양).

```java
@RestController
@RequiredArgsConstructor
public class WorkoutController implements WorkoutApi {

    private final WorkoutQueryService workoutQueryService;
    private final WorkoutService workoutService;

    @Override
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/v1/workouts")
    public WorkoutDetailResponse createWorkout(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody CreateWorkoutRequest request
    ) {
        UUID workoutId = workoutService.createWorkout(loginUserId, request);

        return workoutQueryService.getWorkout(loginUserId, workoutId);
    }
}
```

---

## 2. Service

**책임**: 유스케이스 조율(orchestration) + 트랜잭션 경계.

- **해야 할 일**
  - Controller가 넘긴 **요청 DTO를 그대로 받는다.** 개별 필드로 풀어 넘기지 않는다.
  - **리포지토리·DAO 를 직접 주입해 쓴다.** 무엇을 읽고 무엇을 쓰는지 유스케이스 본문에서 다 보이게 한다.
  - **응답 DTO 를 돌려준다.** 조립은 DTO 가 하므로(§6) 서비스는 조회 결과를 그대로 넘긴다.
  - **다른 feature 의 값이 필요하면 그 feature 의 리포지토리를 직접 주입한다.** 다른 `XxxService` 는 부르지 않는다. 다른 서비스와 같은 쓰기 규칙을 지켜야 하면 그 feature 의 `component/` 를 주입한다(`WorkoutService`·`ReportService` → `FeedDeleter`).
  - 트랜잭션 경계는 **클래스 단위**로 `@Transactional(readOnly = true)`를 기본으로 걸고, **변경 메서드에만** `@Transactional`을 붙여 오버라이드한다. 쓰기만 있는 서비스는 클래스에 `@Transactional` 하나로 끝낸다.
  - **요청 DTO 검증은 컨트롤러의 `@Valid` 가 한다.** 서비스는 같은 계약을 다시 걸지 않는다.
  - 존재하지 않는 리소스·권한 위반 등은 `FitsetClientErrorException(ClientErrorCode)`로 던진다. 다른 테이블을 봐야 아는 사전조건(루틴·종목 존재)은 서비스가 `countByIdIn`·`existsById` 로 확인한다.
- **하지 말 것**
  - 복잡한 도메인 규칙(상태 전이·계산)을 Service에 두지 않는다 → 그 값을 가진 엔티티로 내린다(§3).
  - 자료구조 조립(`toMap`·`groupingBy`)을 Service 에 쌓지 않는다 → 응답 DTO 로 내린다(§6).
  - **두세 줄짜리 private 메서드를 만들지 않는다.** 호출부가 여럿이어도 풀어 쓴다. 조회와 소유권 검증을 묶은 `readOwnedXxx` 같은 헬퍼를 두지 않는다 — 리포지토리 호출과 검증이 유스케이스 본문에 그대로 보여야 한다. **이름이 꼭 필요한 규칙**(`verifyExercisesExist`)만 뗀다.
  - HttpServletRequest 등 웹 계층 타입을 Service로 끌고 오지 않는다(요청 DTO는 웹 타입이 아니므로 허용).
- **규칙**
  - 클래스명 `XxxService`. **조회가 무거우면 `XxxQueryService`(읽기) / `XxxService`(쓰기)로 가른다** — 지금은 `workout`·`social`(피드) 이 그렇다. 가르는 경우에도 쓰기 서비스가 조회 서비스를 부르지 않게 한다(생성 응답은 컨트롤러가 합친다, §1).
  - **공개 메서드 이름은 `get`·`create`·`update`·`delete` 네 가지로 시작한다.** **자원 CRUD 가 아닌 동작은 그 동작 이름을 쓴다**(`login`·`logout`).
  - 필드 주입 금지 → **생성자 주입**(`@RequiredArgsConstructor` + `final`).
  - **한 메서드 안의 문장은 같은 추상화 수준으로 맞춘다.**

```java
@Service
@RequiredArgsConstructor
@Transactional
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutTemplateRepository workoutTemplateRepository;

    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);          // 규칙은 값을 가진 엔티티가 지킨다

        workoutRepository.delete(workout);         // 자식은 cascade 가 함께 지운다
    }
}
```

---

## 3. Domain (JPA 엔티티)

**책임**: 비즈니스 규칙과 불변식(invariant)을 스스로 지킨다.

**엔티티가 곧 도메인 모델이다.** `domain/` 에 `@Entity` 를 두고 `Entity` 접미어를 붙이지 않는다(`Workout`·`UserProfile`·`Exercise`). 같은 값을 담은 record 를 따로 만들지 않는다 — 사본을 두면 칼럼 하나를 더할 때 고칠 자리가 넷으로 늘고, 그 사본을 조립하려고 계층이 하나 더 생긴다.

- **해야 할 일**
  - **말이 안 되는 상태를 생성자가 막는다.** 시작·종료 시각의 앞뒤와 실제 운동 시간은 `Workout` 생성자가 본다(`verifyPeriod`) — 그 검증을 지나지 않은 엔티티는 만들어질 수 없다.
  - **소유권·상태 검증을 엔티티가 답한다.** `workout.verifyOwner(loginUserId)` 로 묻는다. 서비스가 `getUserId()` 를 꺼내 비교하지 않는다.
  - **전체 교체는 한 메서드가 맡는다.** `replaceWith(source)` 하나로 값과 자식을 통째로 갈아 끼운다. 호출부가 "비우고 다시 채우는" 순서를 알 필요가 없다.
  - **애그리거트는 연관관계로 묶는다.** 루트에서 `@OneToMany(mappedBy, cascade = ALL, orphanRemoval = true)` + `@OrderBy("sortOrder asc")`, 자식은 `@ManyToOne(fetch = LAZY)`. 자식을 더하는 일은 루트의 `addXxx` 가 하고 `sortOrder` 는 `size()` 로 매긴다. **다른 애그리거트는 식별자로 가리킨다**(`WorkoutExercise.exerciseId`).
  - **목록에서 자식을 다시 읽는 자리는 `@BatchSize` 로 묶는다.** 기록 하나를 펼치면 종목마다 세트를 묻게 되므로, 한 번에 떠 오도록 한다.
  - **부모가 쥔 값은 자식에게 다시 넘기지 않는다.** `addSet` 이 `workout.getUserId()` 를 스스로 꺼낸다.
  - 파생값은 저장하지 않고 계산한다. 계산이 그 값의 것이면 엔티티에 둔다(1RM 환산은 세트가 스스로 한다).
  - **저장 형태 그대로 갖는다.** 미디어는 키(`thumbnails/bench.webp`)를 갖고, 기저 주소를 붙이는 일은 응답 DTO 가 `MediaProperties` 로 한다(§6).
  - 식별자는 UUID 이며 **JPA 가 자동 생성**한다. 랜덤(v4) 대신 **시퀀셜(시간순) UUID**: `@UuidGenerator(style = UuidGenerator.Style.TIME)`.
- **하지 말 것**
  - **같은 값의 record 사본을 만들지 않는다.** `NewXxx` 커맨드도 두지 않는다 — 저장 전 값은 요청 DTO 가 만든 엔티티다(§6).
  - **널검사·방어적 복사·널 보정을 하지 않는다.** 입력 검증은 요청 DTO 의 `@Valid` 가, 생략된 값 채우기는 요청 DTO 가 이미 맡는다.
  - `@Setter` 전면 개방 금지. 상태 변경은 의미 있는 메서드 하나로 노출한다.
  - 요청·응답 DTO 를 참조하지 않는다. 엔티티는 와이어 포맷을 몰라야 한다.
  - **값객체는 규칙이 빈 값 검사뿐이면 만들지 않는다.** 다만 **열거형으로 표현되는 값은 `String` 대신 열거형으로 받는다**(`AuthProvider`). 계산 규칙과 테스트를 가진 값 객체는 남긴다(`RecoveryWindow`·`RankingWindow`).
- **테스트**
  - 엔티티 식별자는 영속화 시점에 생기므로 **DB 없이 도는 단위 테스트에서는 비어 있다.** id 로 맞물리는 테스트가 필요하면 픽스처가 리플렉션으로 심는다(`MuscleFixture.chestEntity(id)`). 목으로 엔티티를 흉내 내지 않는다.

```java
@Entity
@Table(name = "workout_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Workout extends BaseEntity {

    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private final List<WorkoutExercise> exercises = new ArrayList<>();

    public Workout(UUID userId, UUID workoutTemplateId, Instant startedAt, Instant endedAt, int activeDuration) {
        verifyPeriod(startedAt, endedAt, activeDuration);   // 말이 안 되는 기간은 만들어질 수 없다
        this.userId = userId;
        ...
    }

    public void verifyOwner(UUID userId) {
        if (!this.userId.equals(userId)) {
            throw new FitsetClientErrorException(ClientErrorCode.WORKOUT_FORBIDDEN);
        }
    }

    public WorkoutExercise addExercise(UUID exerciseId) {
        WorkoutExercise exercise = new WorkoutExercise(this, exerciseId, exercises.size());
        exercises.add(exercise);

        return exercise;
    }
}
```

---

## 4. Repository · DAO

**책임**: 영속성 접근. 그 이상의 로직은 두지 않는다.

`JpaRepository`를 상속하지 않는다. Spring Data의 마커 인터페이스 **`Repository<T, ID>`** 만 상속하고, 실제로 쓰는 메서드만 **명시적으로 선언**한다. 선언한 메서드만 열려서 리포지토리의 계약이 코드에 그대로 드러난다.

- **해야 할 일**
  - `Repository<T, UUID>`를 상속하고 도메인 언어의 메서드만 선언한다(`findById`·`findAllByUserIdIn`·`save`·`delete` 중 쓰는 것만).
  - 파생 쿼리로 표현되지 않는 조회는 인터페이스에 `@Query`(JPQL)로 선언한다. **집계를 응답 DTO 로 바로 투영하는 것도 여기서 한다**(루틴 목록의 종목 개수).
  - **조건이 붙거나 동적인 조회, 집계는 QueryDSL 로 쓴다.**
    - 제 테이블이 없는 읽기 전용 집계는 `dao/` 에 `XxxDao` 로 둔다(`stats`·`ranking`·`recovery`). 이름이 `Repository` 가 아닌 것이 스프링 데이터가 아니라는 신호다.
    - 제 테이블이 있는 feature 는 **조회 전용 서비스가 `JPAQueryFactory` 를 직접 쓴다**(`WorkoutQueryService`). 그 사이에 DAO 를 하나 더 두지 않는다.
  - **Q 타입은 static import 로 소문자 그대로 쓴다**(`workout.userId.eq(userId)`). 대문자 상수로 다시 이름 붙이지 않는다 — 이미 싱글턴이다. 같은 테이블을 한 쿼리에서 두 번 가리킬 때만 별칭을 새로 만든다(`new QWorkoutExerciseSet("rival")`).
  - **QueryDSL 은 OpenFeign 포크(`io.github.openfeign.querydsl`)를 쓴다.** 본가 `com.querydsl` 은 5.1.0(2024)에서 멈췄다. 7.0 에서 `sum()` 이 `sumLong()`·`sumBigDecimal()` 로 갈렸으니 집계는 돌려받을 폭을 이름으로 고른다. Q 클래스는 애너테이션 프로세서가 `build/generated` 에 만들고 커밋하지 않는다.
- **하지 말 것**
  - `JpaRepository`/`CrudRepository` 상속 금지(전체 CRUD가 열림).
  - 비즈니스 판단(권한·상태) 금지 → Service/Domain 몫.
  - **`Tuple` 을 밖으로 내보내지 않는다.** 조회하는 쪽에서 `Projections.constructor` 로 응답 DTO·값 타입에 바로 담는다.
- **규칙**
  - 인터페이스명 `XxxRepository`, DAO 는 `XxxDao`(`@Repository`).
  - 페이지 목록은 **한 건 더 읽어 `hasNext` 를 판단**한다. 스프링 데이터로 읽으면 `Slice<T>` + `Pageable`, QueryDSL 로 읽으면 `offset`/`limit + 1`. 정렬은 정렬키와 `id`를 함께 걸어 순서를 고정한다.
  - **PK 한 건 조회는 스프링 데이터 리포지토리로 한다.** QueryDSL 로 다시 쓰지 않는다.

```java
public interface WorkoutRepository extends Repository<Workout, UUID> {

    Optional<Workout> findById(UUID id);

    Workout save(Workout workout);

    void delete(Workout workout);
}
```

---

## 5. 예외 처리 · 에러 코드

**원칙**: 모든 도메인/애플리케이션 예외는 `FitsetErrorResponseException` 계열로 통일하고, HTTP 변환은 전역 핸들러가 전담한다. 각 계층에서 try-catch로 응답을 만들지 않는다. **클라이언트 잘못과 서버 잘못은 타입으로 갈라 둔다** — 핸들러가 상태 코드를 다시 해석하지 않고 로그 레벨을 정할 수 있어야 한다.

```
_common/exception/
├── ApiError · FieldErrorDetail          응답 본문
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
└── handler/
    └── GlobalExceptionHandler
```

`_common/exception` 은 **역할별로 하위 폴더를 나눈다.** feature 패키지를 하위 개념으로 나누지 않는 규칙(§구조)과 어긋나 보이지만, 여기 있는 것은 도메인 개념이 아니라 `에러 정의`·`던질 예외`·`HTTP 변환` 이라는 서로 다른 역할이고, 파일이 늘어나는 축도 각각 다르다.

### 5.1 ErrorCode · ClientErrorCode · ServerErrorCode

- 에러의 단일 원천. `code`(enum 이름) · 상태 코드 · 기본 메시지를 한 곳에 정의한다.
- 코드는 **`자원_문제`** (UPPER_SNAKE). 자원명은 리소스 네이밍을 그대로 대문자화(리소스 `routines` → `ROUTINE_*`).
- 신규 에러는 **상태 코드에 맞는 enum 쪽에** 추가하고, [api-conventions.md](./api-conventions.md)의 에러 코드 작성 규칙을 따른다. 두 enum 에 같은 이름을 두지 않는다 — 응답의 `code` 는 enum 이름이라 겹치면 클라이언트가 구분할 수 없다.

```java
public interface ErrorCode {

    String name();

    HttpStatus getStatus();

    String getMessage();
}

@Getter
@RequiredArgsConstructor
public enum ClientErrorCode implements ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증에 실패했습니다."),
    ROUTINE_NOT_FOUND(HttpStatus.NOT_FOUND, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(HttpStatus.FORBIDDEN, "해당 루틴에 접근할 수 없습니다.");

    private final HttpStatus status;
    private final String message;
}

@Getter
@RequiredArgsConstructor
public enum ServerErrorCode implements ErrorCode {

    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;
}
```

### 5.2 FitsetErrorResponseException 계열

- `FitsetErrorResponseException` 은 **추상 클래스**다. 직접 던지지 않고 `FitsetClientErrorException`·`FitsetServerErrorException` 중 하나를 던진다.
- **Service·Domain 이 던지는 것은 대부분 `FitsetClientErrorException`** 이다. 요청이 가리키는 리소스가 없거나, 남의 것이거나, 규칙에 어긋나는 경우다.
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

### 5.3 전역 예외 핸들러

- `@RestControllerAdvice` 한 곳에서 예외 → 규약(api-conventions §5 오류 응답)의 `error` 포맷으로 변환한다.
- **모든 응답은 로그를 남긴다.** 4xx 는 `warn`(메시지만), 5xx 는 `error`(스택트레이스까지). 로그 없이 나가는 응답이 있으면 장애를 사후에 추적할 수 없다.
- **5xx 는 `SlackErrorNotifier` 로 알린다.** 에러 코드·요청 경로·예외·`trace_id` 를 비동기로 보낸다. 웹훅(`fitset.slack.error-webhook-url`)이 비면 보내지 않는다.
- 요청·응답 본문은 `RequestLoggingFilter` 가, 외부 공급자 호출은 `ClientLoggingInterceptor` 가 한 줄씩 남긴다. 핸들러가 다시 남기지 않는다.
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
        return ResponseEntity.status(code.getStatus())
                .body(new ApiError(code.name(), code.getMessage(), details));
    }

    private ResponseEntity<ApiError> serverError(ErrorCode code, Exception e) {
        log.error("[{}] {}", code.name(), e.getMessage(), e);
        return ResponseEntity.status(code.getStatus())
                .body(new ApiError(code.name(), code.getMessage(), List.of()));
    }
}
```

### 5.4 기동 실패 (InitializationErrorCode)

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

### 5.5 규칙 요약

- 검증 실패는 항상 `INVALID_REQUEST`(400) + `details`에 필드별 사유.
- 존재하지 않는 리소스는 `자원_NOT_FOUND`(404), 권한 위반은 `자원_FORBIDDEN`(403) 또는 공통 `FORBIDDEN`.
- 예외 메시지는 사용자 노출용(한글)으로 간결하게. 민감정보·내부 구현 노출 금지.
- 새 에러 코드 추가 시 정본(api-conventions)과 동기화한다.

---

## 6. DTO (요청 · 응답)

**책임**: 바깥과 주고받는 형태. **요청은 엔티티를 만들고, 응답은 조회 결과를 조립한다.**

- **네이밍**
  - **요청 이름은 동작으로 시작한다** — `CreateWorkoutRequest`. 무엇을 하는 요청인지가 먼저 읽힌다.
  - 응답은 담긴 내용으로 이름 짓는다(`WorkoutDetailResponse`·`WorkoutSummaryResponse`). 한 응답을 여러 엔드포인트가 함께 쓰므로 동작을 이름에 박으면 거짓말이 된다.
  - **중첩(내부) DTO record에는 `Inner` 접두어를 붙인다** — `InnerExerciseResponse`·`InnerSetRequest`.
  - 위치는 각 feature 패키지 하위 `dto`.
- **요청 DTO**
  - **엔티티를 만든다.** `toWorkout(userId)` 가 요청을 엔티티 트리로 옮긴다. 중첩 record 가 제 몫을 가져가 `InnerExerciseRequest.addTo(workout)`·`InnerSetRequest.addTo(exercise)` 로 자기 줄만 안다. 커맨드 record(`NewXxx`)를 중간에 두지 않는다.
  - **수정도 요청 DTO 가 만든다.** 전체 교체는 `workout.replaceWith(request.toWorkout(userId))` 로, 만든 것을 엔티티가 받아 갈아 끼운다.
  - **검증 애너테이션은 요청 DTO 에만** 둔다(`@NotBlank`·`@Size`·`@PositiveOrZero`).
  - **생략된 값의 널 보정은 여기서 끝난다.** 요청이 비워 둘 수 있다는 사실이 엔티티까지 넘어가지 않는다.
- **응답 DTO**
  - **조립은 응답 DTO 가 한다.** 서비스는 조회 결과 목록을 그대로 넘기고, 맞물리는 데 필요한 맵·집합은 DTO 가 자기 필요에 맞게 만든다.
  - **저장 형태를 쓰는 형태로 바꾸는 일도 여기서 한다.** 미디어 키에 기저 주소를 붙이는 일은 `MediaProperties` 를 받아 응답 DTO 가 한다.
  - 변환 정적 팩토리는 **`of`**, 목록이면 **`ofAll`**.
  - 페이지 응답의 항목 변환도 응답 DTO 가 한다 — 서비스는 자른 목록과 `hasNext` 만 넘긴다.

```java
public static WorkoutDetailResponse of(
        Workout workout,
        List<Exercise> exercises,
        List<WorkoutExerciseSet> personalRecords
) {
    Map<UUID, Exercise> exerciseById = exercises.stream()
            .collect(toMap(Exercise::getId, identity()));
    Set<UUID> personalRecordSetIds = personalRecords.stream()
            .map(WorkoutExerciseSet::getId)
            .collect(toUnmodifiableSet());

    return new WorkoutDetailResponse(...);
}
```

- **규칙**
  - 모두 **`record`** 로 정의(불변).
  - **컴포넌트는 한 줄에 하나씩 쓴다.** 개수가 적어도 마찬가지다.
  - **생성 응답은 식별자만 담는다.** 예외는 §1 참고.
  - JSON 키는 camelCase(api-conventions §2). 필드 순서는 응답 스키마와 맞춘다.

## 7. 응답 형식

- **성공 응답은 봉투가 없다.** Controller 가 반환한 응답 DTO 가 그대로 본문이 된다. 포맷은 api-conventions §5 정본.
- 오류 응답은 `exception.GlobalExceptionHandler` 가 **`ApiError`**(`code`·`message`·`details`)를 `ResponseEntity` 로 돌려준다. 상태 코드는 `ErrorCode` 가 안다. 4xx 는 `warn`, 5xx 는 `error` 로 로그가 남는다.
- 페이지네이션 없는 전건 목록은 **`ListApiResponse<T>`**(`items`), 페이지네이션 목록은 **`PaginationResponse<T>`**(`items` + `hasNext`)를 쓴다. 어느 쪽이든 아이템 배열 키는 `items`로 통일한다.
- 전건 목록은 Controller 가 `ListApiResponse.of(...)` 로 감싼다. **페이지 목록은 Service 가 `PaginationResponse<T>` 를 그대로 반환**하고 Controller 는 넘겨 주기만 한다 — 한 페이지를 자르고 `hasNext` 를 판단하는 자리가 하나여야 해서다.
- **한 페이지는 조회하는 쪽(리포지토리 · `XxxDao` · 조회 전용 서비스)이 만든다.** `PageQuery`(page + limit)를 받아 한 건 더 읽고 `PaginationResponse<T>` 로 돌려준다. 정렬키가 무엇인지는 그 쿼리에만 적힌다.
- **API 버전은 매핑 경로에 직접 적는다**(`@GetMapping("/api/v1/workouts")`). 공통 접두어 설정이나 `version` 속성을 두지 않는다 — 경로만 보면 어디로 붙는 엔드포인트인지 알 수 있어야 한다.

```java
public record ApiError(                               // 오류 응답
        String code,
        String message,
        List<FieldErrorDetail> details
) {
}

public record ListApiResponse<T>(List<T> items) {}   // 전건 목록(페이지네이션 없음)

public record PaginationResponse<T>(                  // 페이지네이션 목록
        List<T> items,
        boolean hasNext
) {
}
```

---

## 공통 규칙

- **DTO는 record**로. 요청 DTO에만 검증 애너테이션을 둔다.
- **엔티티 ↔ DTO 변환**은 DTO의 정적 팩토리(`of`·`ofAll`)에 둔다. 엔티티에 응답 직렬화 책임을 주지 않는다.
- **예외**는 `FitsetErrorResponseException` 계열로 통일하고, 클라이언트 잘못은 `FitsetClientErrorException`·서버 잘못은 `FitsetServerErrorException` 으로 던진다(상세는 §5).
- **프로덕션 코드에 주석을 달지 않는다.** 설명이 필요하다고 느끼면 이름이나 메서드 분리로 해결할 신호다. 남길 말은 커밋 메시지와 PR 본문에 쓴다. 예외는 테스트 컨벤션이 요구하는 주석이다.
- **프레임워크가 하는 일을 손으로 다시 쓰지 않는다.** 파라미터 타입 변환·필수 검증은 스프링이(§1), PK 조회는 스프링 데이터가(§4) 한다. **일어날 수 없는 경우를 막지 않는다** — `@NotEmpty` 로 걸러진 입력에 빈 목록 가드를 또 두지 않는다.
- **롬복**: `@RequiredArgsConstructor`, `@Getter`는 허용. `@Data`, 전역 `@Setter`는 금지.
- **OSIV 비활성화**: `spring.jpa.open-in-view=false`. 지연 로딩은 트랜잭션(Service) 안에서만 수행한다. 응답에 필요한 데이터는 트랜잭션 안에서 DTO 로 조립해 반환한다.
- **네이밍**: 클래스 PascalCase, 메서드·필드 camelCase, 상수 UPPER_SNAKE, 패키지 소문자.
