# FitSet 코드 컨벤션 (계층별)

> 스택: Spring Boot 4.1 · Java 25 · base package `com.fitset`
> 아키텍처: Controller → Service → Domain / Repository 의 단방향 의존.
> 각 계층은 아래 책임만 지고, 바깥 계층으로 의존하지 않는다.

## 모듈 구조

실행 모듈 하나와, 구현 기술을 가두는 모듈들로 나눈다.

```
fitset/
├── fitset-api                 실행 모듈 (bootJar) = 조립 루트. controller · 설정 · 빈 등록
├── fitset-core                도메인 · 비즈니스 · DTO · 포트(인터페이스) · BusinessException
└── modules/
    ├── support-token          토큰 발급·검증 — access(JWT)·refresh(난수) (jjwt 격리)
    └── client-oauth           카카오·구글 토큰 검증 (HTTP 클라이언트 격리)
```

의존 방향은 한쪽으로만 흐른다.

```
fitset-api ──implementation──▶ fitset-core ◀──compileOnly── support-token · client-oauth
     └──────runtimeOnly─────────────────────────────────────▶
```

- **`fitset-core`는 아무것도 모른다.** 구현 모듈·스프링 웹·jjwt를 참조할 수 없다(컴파일 차단).
- **`fitset-api`도 구현체를 모른다.** 구현 모듈을 **`runtimeOnly`로** 의존하므로 `JwtProvider`·`KakaoTokenVerifier` 같은 클래스를 컴파일 시점에 참조할 수 없다. 포트로만 쓴다.
- **구현 모듈이 core를 향해 의존한다.** core가 소유한 포트(`AccessTokenProvider`, `OAuthTokenVerifier`, `RefreshTokenGenerator`)를 구현하고, **비즈니스 에러(`BusinessException`)를 직접 던진다.** 번역 어댑터를 두지 않는다.
- **구현 모듈은 core를 `compileOnly`로 건다.** 명세를 보고 컴파일할 뿐이고 **런타임에는 실행 모듈이 제공한다.** 모듈이 core를 껴안고 다니지 않는다는 뜻이며, 모듈 자체 테스트에는 `testImplementation`으로 따로 건다.
- **기술 의존은 모듈 안에서 `implementation`으로 건다.** `api`로 걸면 상위 모듈까지 전파되어 격리가 깨진다.
- **구현 클래스가 직접 빈이 된다.** 실행 모듈이 구현체를 못 보므로 `@Bean`으로 등록할 수 없다. `@Component` + 생성자 주입으로 스스로 등록하며, 모듈 패키지가 `com.fitset.*` 아래라 기본 컴포넌트 스캔에 그대로 걸린다. `@ConfigurationProperties` record는 진입점의 `@ConfigurationPropertiesScan`이 활성화한다.
- **생성자는 하나만 둔다.** 생성자가 여럿이면 스프링이 어느 것을 쓸지 몰라 `@Autowired` 명시가 필요해진다. **테스트용 생성자를 따로 만들지 않는다** — 협력자를 감추지 말고 생성자로 받으면(예: `RestClient`) 같은 생성자로 목을 넘길 수 있다.
- **모듈의 `@Configuration`은 외부 라이브러리 객체를 만들 때만 둔다**(`OAuthClientConfig`의 `RestClient`). 우리 클래스는 `@Component`로 등록한다.
- **`fitset-core`는 스프링 웹·구현기술을 모르지만 스프링 자체는 안다.** `@Service`·`@Transactional`·`@Component`가 있다(트랜잭션 경계 때문. 4단계에서 다시 다룬다).
- 실행 모듈의 `@Configuration`은 **웹 관심사만** 맡는다(`AuthConfig`의 인자 리졸버).
- **`ErrorCode`는 `HttpStatus` 대신 상태 코드 숫자를 갖는다.** 웹 타입을 core에 들이지 않기 위해서다. 변환은 `GlobalExceptionHandler`가 한다.
- 새 외부 연동·기술이 생기면 `fitset-api`에 의존성을 추가하지 말고 모듈을 하나 더 만든다.

## 패키지 구조

**개념 단위로 묶고, 계층으로 나누지 않는다.** 계층은 이미 모듈이 나눈다(위 §모듈 구조). 패키지까지 계층으로 또 나누면 한 개념의 클래스가 흩어져, 같은 개념 안에서 옆 패키지를 부르는 임포트만 늘어난다.

```
com.fitset
├── exercise                Exercise · ExerciseRepository · ExerciseQueryService
│   │                       ExerciseController · ExerciseResponse · MediaUrlFactory
│   ├── equipment           Equipment · EquipmentRepository · EquipmentQueryService …
│   └── muscle              Muscle · MuscleRole · ExerciseMuscle · MuscleRepository …
├── user                    User · UserRepository
│   ├── profile             UserProfile · Gender · Level · WorkoutGoal · …Service · …Response
│   ├── bodyweight          BodyWeightLog · …Repository · …Service · …Request/Response
│   └── avoidedmuscle       UserAvoidedMuscle · …Repository · …Service · …Request/Response
├── routine                 Routine · RoutineSet · …Repository · …Service · …Controller · dto
├── workout                 (routine 과 같은 모양)
├── auth                    AuthService · RefreshToken · 포트 · dto · AuthConfig · 필터
└── common                  ApiResponse · BusinessException · TraceIdFilter …
```

- **한 개념의 클래스는 한 패키지에 모은다.** 컨트롤러·서비스·엔티티·DTO를 갈라 두지 않는다.
- **개념이 커지면 계층이 아니라 더 구체적인 개념으로 나눈다**(`exercise` → `equipment`·`muscle`). 대략 15개를 넘어가면 하위 개념이 보이는지 살핀다. **나눌 개념이 안 보이면 평평하게 둔다** — `routine`·`workout`·`auth`가 그렇다.
- **모듈이 달라도 개념 패키지 이름은 같게 맞춘다.** `fitset-api`의 `com.fitset.exercise.equipment`와 `fitset-core`의 같은 패키지가 짝이 되어, 컨트롤러가 서비스를 임포트 없이 쓴다.
- **`common`은 어느 개념에도 속하지 않는 것만.** 특정 개념의 설정·필터를 여기 두지 않는다(`AuthConfig`·`JwtAuthenticationFilter`는 `auth`에 있다).
- 최상위 패키지에는 애플리케이션 클래스만 둔다.

계층은 패키지가 아니라 **클래스 역할로 식별한다** — 아래 접미사가 곧 계층이다. `LayerRuleTest`·`ControllerRuleTest`(ArchUnit)가 이 규칙을 강제한다.

| 계층 | 마커 | 이름 | 책임 |
| --- | --- | --- | --- |
| Presentation | `@RestController` | `XxxController` | HTTP 요청/응답 변환 |
| Business | `@Service` | `XxxService` | 유스케이스 조율 · 트랜잭션 경계 · DTO 조립 |
| **Implement** | **`@Implement`** | `XxxReader` · `XxxWriter` · `XxxValidator` · `XxxManager` | 상세 구현 로직. 규칙을 소유하고 여러 유스케이스가 재사용한다 |
| Data Access | **`@DataAccess`** | `XxxRepository` · 기술 포트 | 자원 접근 — DB · 외부 공급자 · 토큰 기술 |

`@Implement` 는 `@Component` 를 포함해 빈으로 등록된다. `@DataAccess` 는 표시만 한다 — 리포지토리는 스프링 데이터가, 포트 구현은 기술 모듈이 각자 등록하기 때문이다. **이름 접미사가 아니라 이 마커가 계층의 근거다** — 이름으로 판별하면 `org.springframework.stereotype.Service` 처럼 단순 이름이 겹치는 것까지 걸린다.

- **`@Service` 는 `@DataAccess` 를 참조하지 않는다.** 예외 없음 — 자원 접근은 Implement 계층이 맡는다.
- **`@Service` 는 다른 `@Service` 를 참조하지 않는다.** 한 유스케이스를 여러 서비스로 흩지 않고, 재사용은 Implement 계층에서 한다.
- **Implement 끼리는 서로 참조할 수 있다.** 이 예외가 도구 클래스의 재사용을 늘린다.
- **`XxxReader` 는 값을 돌려주는 메서드만 갖는다.** 조회로 답이 나오는 존재 검증은 조회가 맡는다 — `readAllByIds` 가 못 찾은 id 를 만나면 그 자리에서 예외를 던지지, 앞에서 `count` 로 한 번 더 세지 않는다. 돌려줄 값이 없는 사전조건(`verifyExistsIfPresent`·`verifyNotExists`)만 **`XxxValidator`** 로 가른다.
- **Implement 는 트랜잭션을 열지 않는다.** 경계는 서비스에 둔다.
- **여러 값을 함께 나르는 타입은 중첩 record 로 숨기지 않고 별도 파일로 둔다**(`AuthToken`·`RegisteredUser`). 계층 사이를 오가는 값이라 한 클래스에 갇히면 재사용도 테스트도 어려워진다. 요청·응답 DTO 안의 `Inner*` 중첩 record 는 예외다.
- **`XxxController` 는 `@Service` 만 호출한다.** `@Implement`·`@DataAccess` 를 건너뛰어 참조하지 않는다.

아래 §1~§4의 계층별 책임 규칙은 그대로 지킨다.

원칙: **의존 방향은 항상 안쪽으로**. Controller는 Service를, Service는 Domain·Repository를 알지만, Domain은 어떤 상위 계층도 모른다.

---

## 포맷

- **파라미터·컴포넌트가 여러 줄이면 닫는 괄호를 내린다.** 메서드·생성자·record 모두 마지막 줄 뒤에 `) {` 를 붙이지 않는다. 항목이 늘거나 줄 때 마지막 줄을 건드리지 않아, 그 변경이 diff 에 섞이지 않는다. 한 줄에 들어가는 시그니처는 그대로 둔다.

```java
public static Exercise create(
        String name,
        String slug,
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
  - 반환 타입은 **`ResponseEntity<T>`** 로 통일한다(`T`는 응답 DTO). 상태 코드는 `ResponseEntity`로 명시한다(§4 상태 코드 규약).
  - **공통 래퍼(`ApiResponse<T>`)는 컨트롤러에서 감싸지 않는다.** `ApiResponseAdvice`가 응답 본문을 `traceId` + `data`로 감싼다. 손으로 감싸면 빠뜨려도 컴파일러가 잡지 못한다.
  - 목록은 `ListResponse.of(...)`로 감싸 반환한다 → `data.items`로 직렬화된다.
- **하지 말 것**
  - 비즈니스 로직·트랜잭션·엔티티 직접 접근. 엔티티를 응답에 그대로 노출 금지 → 반드시 DTO로 변환.
  - Service를 거치지 않고 Repository 직접 호출 금지.
  - 반환 타입을 원시 DTO로 두지 않는다 → 항상 `ResponseEntity`로 감싼다.
- **규칙**
  - 클래스명 `XxxController`, `@RestController` + `@RequestMapping("/api/v1/...")`.
  - 요청 본문은 `record` DTO로 받는다. 검증 애너테이션은 DTO에 둔다.
  - 상태 코드는 `ResponseEntity.ok(...)`·`ResponseEntity.status(CREATED)` 등으로 명시한다. 생성은 `Location` 헤더를 함께 반환.
  - 예외는 던지기만 하고, 변환은 `@RestControllerAdvice`가 전담한다(try-catch 지양).
  - 컨트롤러 반환 타입이 곧 OpenAPI 스키마이므로, 문서의 래퍼는 `OpenApiConfig`의 `OpenApiCustomizer`가 맞춘다.

```java
@RestController
@RequestMapping("/api/v1/exercises")
@RequiredArgsConstructor
public class ExerciseController {

    private final ExerciseQueryService exerciseQueryService;

    @GetMapping
    public ResponseEntity<PageResponse<ExerciseResponse>> getExercises(
            @Valid ExerciseSearchRequest request) {
        return ResponseEntity.ok(exerciseQueryService.search(request));
    }
}
```

---

## 2. Service

**책임**: 유스케이스 조율(orchestration) + 트랜잭션 경계.

- **해야 할 일**
  - Controller가 넘긴 **요청 DTO를 그대로 받아** 처리한다(Controller에서 개별 필드로 풀어 넘기지 않아도 된다).
  - Repository로 엔티티를 가져와 도메인 메서드를 호출하고, 결과를 **응답 DTO로 조립해 반환**한다.
  - 트랜잭션 경계는 **클래스 단위**로 `@Transactional(readOnly = true)`를 기본으로 걸고, **변경 메서드에만** `@Transactional`을 붙여 오버라이드한다.
  - **클래스에 `@Validated`를 걸고 요청 파라미터에 `@Valid`를 붙인다.** 검증을 요청 계약으로 옮긴 만큼, 웹을 거치지 않는 호출에서도 계약이 돌아야 한다. 위반은 `ConstraintViolationException` 으로 나오고 `GlobalExceptionHandler` 가 400 으로 변환한다.
  - 존재하지 않는 리소스·권한 위반 등은 `BusinessException(ErrorCode)`로 던진다.
  - **같은 BC 안이라면 다른 도메인의 Repository를 직접 주입·호출한다(읽기·쓰기 모두).** Service는 유스케이스를 조율하는 자리고, `exercise`·`user`·`routine`·`workout`은 하나의 바운디드 컨텍스트 안 애그리거트다. 한 유스케이스를 여러 서비스에 흩지 말고 한자리에서 조율한다.
- **하지 말 것**
  - 복잡한 도메인 규칙(상태 전이·계산)을 Service에 두지 않는다 → Domain으로 내린다.
  - HttpServletRequest 등 웹 계층 타입을 Service로 끌고 오지 않는다(요청 DTO는 웹 타입이 아니므로 허용).
  - 엔티티를 반환하지 않는다 → 트랜잭션 밖으로 새지 않게 응답 DTO로 변환.
  - **다른 도메인에 넘겨주려고 위임만 하는 메서드를 만들지 않는다.** Repository 호출을 그대로 감싸기만 하는 `getXxxEntities`·`existsByXxx`는 지키는 것 없이 간접 계층만 늘린다. 호출자가 Repository를 직접 쓰게 하고, 그런 메서드는 호출자가 사라지면 지운다.
- **규칙**
  - 클래스명 `XxxService`. 조회 부담이 크면 `XxxQueryService` / `XxxCommandService`로 분리 가능.
  - 필드 주입 금지 → **생성자 주입**(`@RequiredArgsConstructor` + `final`).
  - 입력은 요청 DTO, 출력은 응답 DTO. 엔티티 → DTO 변환은 응답 DTO의 정적 팩토리(`from`)에 둔다.
  - **한 메서드 안의 문장은 같은 추상화 수준으로 맞춘다.** 이름 붙인 의도와 기계적 조립이 같은 높이로 섞이면 무엇을 하는 코드인지 읽히지 않는다. **규칙·검증처럼 이름이 필요한 것만** private 메서드로 떼고, 조회·조립은 같은 평면에 남긴다. 단순 조회까지 이름을 붙여 계층을 만들지 않는다.
  - **헬퍼 이름은 동작과 일치시킨다.** `findAllExisting`은 "존재하는 것만 골라온다"로 읽히므로 없으면 예외를 던지는 메서드에 쓰면 안 된다 → `verifyAllExist`. 검증 메서드는 값을 겸해 반환하지 않는다. 반환값을 겸하면 규칙이 그 뒤에 숨는다.

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // 클래스 기본: 읽기 전용
public class RoutineCommandService {

    private final RoutineRepository routineRepository;

    @Transactional   // 변경 메서드만 오버라이드
    public RoutineResponse rename(UUID routineId, UUID userId, RenameRoutineRequest request) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.rename(userId, request.name());   // 규칙 검증은 도메인이 수행
        return RoutineResponse.from(routine);      // 응답은 DTO로
    }
}
```

---

## 3. Domain (엔티티 · 값객체)

**책임**: 비즈니스 규칙과 불변식(invariant)을 스스로 지킨다.

이 원칙이 §2의 "다른 도메인 Repository 직접 접근 허용"을 떠받친다. 생성·상태 전이가 반드시 도메인 메서드를 지나므로, Repository로 바로 저장해도 우회되는 검증이 없다. **규칙을 Service로 올리기 시작하면 그 전제가 깨진다.**

- **해야 할 일**
  - 엔티티 생성은 **정적 팩토리 메서드**(`create`)로 한다. 필수값 검증·UUID 할당을 생성 시점에 강제.
  - 상태 변경은 의미 있는 메서드로 노출(`rename`, `complete`, `addExercise`). setter 대신 행위 메서드.
  - 불변식은 엔티티 안에서 검증(예: 소유자 확인, 상태 전이 가능 여부).
  - **존재 여부는 생성자에서 `requireNonNull` 로 막는다.** `if (a == null || b == null ...) throw` 로 필드를 나열하지 않는다. 값이 없는 것은 호출자의 잘못이지 사용자 입력 오류가 아니다(입력 검증은 요청 DTO 의 `@Valid` 가 맡는다).
  - **요청 DTO 가 이미 검증한 값을 도메인에서 다시 검증하지 않는다.** 빈 문자열·범위는 `@NotBlank`·`@Positive` 가 맡는다. 도메인은 자기 전제(존재 여부)와 **요청으로 표현할 수 없는 규칙**(교차 필드·상태 전이·소유자)만 본다.
  - **값객체는 규칙이 빈 값 검사뿐이면 만들지 않는다.** 타입만 늘고 얻는 게 없다. 다만 **열거형으로 표현되는 값은 `String` 대신 열거형으로 받는다**(`User.provider` → `AuthProvider`) — 잘못된 값 자체가 표현 불가능해진다.
  - 값 묶음은 값객체(record 또는 `@Embeddable`)로 표현.
- **하지 말 것**
  - `@Setter` 전면 개방 금지. public 무인자 생성자 대신 `protected` 기본 생성자(JPA용).
  - `new`로 직접 생성하지 않는다 → 생성자는 감추고 팩토리로만 생성.
  - Repository·Service·웹 타입 의존 금지. 도메인은 순수하게 유지.
  - 다만 **요청 DTO 는 웹 타입이 아니므로**(§2 와 같은 기준) 팩토리가 그대로 받아도 된다. 같은 값을 옮겨 담기만 하는 중간 값객체를 두지 않는다.
  - **요청의 필드를 하나씩 풀어 넘기지 않는다.** `Workout.create(userId, request)` 처럼 요청째로 받는다. 필드를 풀면 호출부가 요청 구조를 알아야 하고, 필드가 늘 때마다 시그니처와 호출부가 함께 흔들린다. 기본값 보정(`isAiGenerated` 의 null → false)도 도메인이 한자리에서 처리한다.
- **규칙**
  - 생성자는 `protected`(JPA용) + `private` 전체 생성자. 외부 생성 경로는 팩토리 하나로 통일.
  - 식별자는 UUID이며 **JPA가 자동 생성**한다. 랜덤(v4) 대신 **시퀀셜(시간순) UUID**를 쓴다: `@UuidGenerator(style = UuidGenerator.Style.TIME)`. 시간순 정렬이 되어 인덱스 지역성이 좋다. 팩토리에서 id를 수동 할당하지 않으며, 영속화 전에는 `id`가 `null`이다.
  - 연관관계는 지연 로딩(`FetchType.LAZY`) 기본. 양방향은 꼭 필요할 때만.
  - 도메인 규칙 위반은 도메인 예외 또는 `BusinessException`으로 표현.

```java
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Routine {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.TIME)   // 시퀀셜(시간순) UUID
    private UUID id;
    private UUID ownerId;
    private String name;

    private Routine(UUID ownerId, String name) {
        this.ownerId = ownerId;
        this.name = name;
    }

    // 생성은 정적 팩토리로만. 이름에 의도를 드러내고 불변식을 검증한다.
    public static Routine create(UUID ownerId, String name) {
        if (ownerId == null || name == null || name.isBlank() || name.length() > 100) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return new Routine(ownerId, name);
    }

    public void rename(UUID requesterId, String newName) {
        if (!ownerId.equals(requesterId)) {
            throw new BusinessException(ErrorCode.ROUTINE_FORBIDDEN);
        }
        if (newName == null || newName.isBlank() || newName.length() > 100) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        this.name = newName;
    }
}
```

---

## 4. Repository

**책임**: 영속성 접근. 그 이상의 로직은 두지 않는다.

`JpaRepository`를 상속하지 않는다. Spring Data의 마커 인터페이스 **`Repository<T, ID>`** 만 상속하고, 실제로 쓰는 메서드만 **명시적으로 선언**한다. 구현은 Spring Data가 생성하지만, `JpaRepository`가 물고 오는 전체 CRUD 표면(`deleteAll`·`findAll` 등)은 노출되지 않는다.

- **왜**
  - 선언한 메서드만 열린다 → 리포지토리의 계약이 코드에 그대로 드러난다.
  - 어댑터 위임 보일러플레이트 없이도 원치 않는 메서드 노출을 막는다.
- **해야 할 일**
  - `Repository<T, UUID>`를 상속하고 도메인 언어의 메서드만 선언(`findById`, `findByOwnerId`, `save` 등 쓰는 것만).
  - 복잡·동적 조회(검색·필터·커서 페이지네이션)는 커스텀 인터페이스(`XxxRepositoryCustom`) + `XxxRepositoryImpl`로 분리해 QueryDSL/`EntityManager`로 구현.
- **하지 말 것**
  - `JpaRepository`/`CrudRepository` 상속 금지(전체 CRUD가 열림).
  - 비즈니스 판단(권한·상태) 금지 → Service/Domain 몫.
  - 엔티티를 넘어선 가공·DTO 조립을 넣지 않는다(프로젝션 조회는 예외).
- **규칙**
  - 인터페이스명 `XxxRepository`. 커스텀 조회는 `XxxRepositoryCustom` + `XxxRepositoryImpl`.
  - 커서 페이지네이션은 `lastCursor` 기준(응답 규약과 일치).
  - `findById` 등 Optional 반환은 Service에서 존재 검증 후 예외 변환.

```java
// 마커 인터페이스만 상속하고, 쓰는 메서드만 선언한다.
public interface RoutineRepository extends Repository<Routine, UUID> {

    Optional<Routine> findById(UUID id);

    List<Routine> findByOwnerId(UUID ownerId);

    Routine save(Routine routine);
}
```

---

## 5. 예외 처리 · 에러 코드

**원칙**: 모든 도메인/애플리케이션 예외는 `BusinessException` 하나로 통일하고, HTTP 변환은 전역 핸들러가 전담한다. 각 계층에서 try-catch로 응답을 만들지 않는다.

### 5.1 ErrorCode (enum)

- 에러의 단일 원천. `code`(문자열) · HTTP 상태 · 기본 메시지를 한 곳에 정의한다.
- 코드는 **`자원_문제`** (UPPER_SNAKE). 자원명은 리소스 네이밍을 그대로 대문자화(리소스 `routines` → `ROUTINE_*`).
- 신규 에러는 이 enum에 추가하고, [api-conventions.md](./api-conventions.md)의 에러 코드 작성 규칙을 따른다.

```java
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청값이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증에 실패했습니다."),
    ROUTINE_NOT_FOUND(HttpStatus.NOT_FOUND, "루틴을 찾을 수 없습니다."),
    ROUTINE_FORBIDDEN(HttpStatus.FORBIDDEN, "루틴에 접근할 권한이 없습니다."),
    EXERCISE_NOT_FOUND(HttpStatus.NOT_FOUND, "종목을 찾을 수 없습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;
}
```

### 5.2 BusinessException

- 비즈니스 규칙 위반을 나타내는 **단일 런타임 예외**. 항상 `ErrorCode`를 들고 다닌다.
- Service·Domain은 이 예외만 던진다(계층마다 별도 예외 클래스를 만들지 않는다).

```java
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }
}
```

### 5.3 전역 예외 핸들러

- `@RestControllerAdvice` 한 곳에서 예외 → 규약(api-conventions §5 오류 응답)의 `error` 포맷으로 변환한다.
- 처리 대상:
  - `BusinessException` → 해당 `ErrorCode`의 상태·코드로 응답.
  - `MethodArgumentNotValidException`(`@Valid` 검증 실패) → `INVALID_REQUEST` + 필드별 `details`.
  - 그 외 미처리 예외 → `INTERNAL_ERROR`(500). 스택트레이스는 로그로만, 응답 본문에 노출 금지.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        return ResponseEntity.status(code.getStatus())
                .body(ApiResponse.error(code.name(), code.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException e) {
        List<FieldErrorDetail> details = e.getBindingResult().getFieldErrors().stream()
                .map(FieldErrorDetail::from)
                .toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(ErrorCode.INVALID_REQUEST.name(),
                        ErrorCode.INVALID_REQUEST.getMessage(), details));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
        log.error("Unhandled exception", e);   // 상세는 로그로만
        ErrorCode code = ErrorCode.INTERNAL_ERROR;
        return ResponseEntity.status(code.getStatus())
                .body(ApiResponse.error(code.name(), code.getMessage()));
    }
}
```

### 5.4 규칙 요약

- 검증 실패는 항상 `INVALID_REQUEST`(400) + `error.details`에 필드별 사유.
- 존재하지 않는 리소스는 `자원_NOT_FOUND`(404), 권한 위반은 `자원_FORBIDDEN`(403) 또는 공통 `FORBIDDEN`.
- 예외 메시지는 사용자 노출용(한글)으로 간결하게. 민감정보·내부 구현 노출 금지.
- 새 `ErrorCode` 추가 시 정본(api-conventions)과 동기화한다.

---

## 6. DTO (요청 · 응답)

**책임**: 계층 경계를 넘나드는 데이터 전달. 엔티티를 대신해 외부와 주고받는다.

- **네이밍**
  - 요청 `XxxRequest`, 응답 `XxxResponse`. 목록 아이템도 `XxxResponse`를 쓰고, 단건 상세는 `XxxDetailResponse`로 구분한다.
  - **중첩(내부) DTO record에는 `Inner` 접두어를 붙인다** — 예: `RoutineDetailResponse`의 `InnerExerciseResponse`·`InnerSetResponse`, `RoutineCommitRequest`의 `InnerExerciseRequest`·`InnerSetRequest`. 최상위 DTO와 그 안에 감싸인 하위 구조를 이름만으로 구분하기 위함.
  - 위치는 각 도메인 패키지 하위 `dto`.
- **규칙**
  - 모두 **`record`** 로 정의(불변).
  - **컴포넌트는 한 줄에 하나씩 쓴다.** 개수가 적어도 마찬가지다 — 필드가 늘거나 검증 애너테이션이 붙을 때 줄바꿈부터 하지 않도록, 처음부터 같은 모양으로 둔다.

```java
public record WorkoutExercisePlan(
        UUID exerciseId,
        List<WorkoutSetPlan> sets
) {
}
```
  - **요청 DTO에만** 검증 애너테이션(`@NotBlank`, `@Size` 등)을 둔다.
  - 응답 DTO는 **엔티티 → DTO 변환을 정적 팩토리 `from`** 에 둔다. 엔티티를 응답에 그대로 노출하지 않는다.
  - JSON 키는 camelCase(api-conventions §2). 필드 순서는 응답 스키마와 맞춘다.

```java
// 요청 — 검증은 여기에만
public record RenameRoutineRequest(
        @NotBlank @Size(max = 100) String name) {}

// 응답 — 변환은 정적 팩토리로
public record RoutineResponse(
        UUID id,
        String name
) {
    public static RoutineResponse from(Routine routine) {
        return new RoutineResponse(routine.getId(), routine.getName());
    }
}
```

## 7. 공통 응답 래퍼

- 모든 응답은 `common.response`의 **`ApiResponse<T>`** 로 감싼다(`traceId` + `data` 또는 `error`). 포맷은 api-conventions §5 정본.
- **감싸는 주체는 `common.web.ApiResponseAdvice`다.** 성공 응답은 Controller가 반환한 본문을 advice가 감싸고, 오류 응답은 `GlobalExceptionHandler`가 `ApiResponse.error(...)`로 직접 만든다(이미 감싼 응답은 advice가 건드리지 않는다).
- 목록은 `data`에 담되, 페이지네이션 없는 전건 목록은 **`ListResponse<T>`**(`items`), 커서 페이지네이션 목록은 **`PageResponse<T>`**(`items` + `page{hasNext, lastCursor}`)를 쓴다. 어느 쪽이든 아이템 배열 키는 `items`로 통일한다.
- **`ListResponse`/`PageResponse` 래핑은 Controller에서 한다.** Service는 목록을 **`List<T>`** 로 반환하고, Controller가 `ListResponse.of(...)`로 감싸 반환한다. Service가 응답 래퍼 타입을 반환하지 않는다.
- 정적 팩토리 `ApiResponse.ok(data)`·`ApiResponse.error(code, message[, details])`는 advice와 예외 핸들러가 쓴다. Controller에서는 호출하지 않는다.
- `traceId`는 공통 필터/인터셉터에서 생성해 채운다. 개별 Controller/Service가 직접 세팅하지 않는다.

```java
public record ApiResponse<T>(
        String traceId,
        T data,
        ApiError error
) {
    public static <T> ApiResponse<T> ok(T data) { /* traceId 주입 */ }
    public static <T> ApiResponse<T> error(String code, String message) { /* ... */ }
}

public record ListResponse<T>(List<T> items) {}                // 전건 목록(페이지네이션 없음)
public record PageResponse<T>(List<T> items, PageInfo page) {}  // 커서 페이지네이션 목록
public record PageInfo(boolean hasNext, String lastCursor) {}
```

---

## 공통 규칙

- **DTO는 record**로. 요청 DTO에만 검증 애너테이션(`@NotBlank`, `@Size` 등)을 둔다.
- **엔티티 ↔ DTO 변환**은 DTO의 정적 팩토리(`from`) 또는 매퍼에 둔다. 엔티티에 응답 직렬화 책임을 주지 않는다.
- **예외**는 `BusinessException(ErrorCode)`로 통일한다(상세는 §5).
- **롬복**: `@RequiredArgsConstructor`, `@Getter`는 허용. `@Data`, 전역 `@Setter`는 금지.
- **OSIV 비활성화**: `spring.jpa.open-in-view=false`. 지연 로딩은 트랜잭션(Service) 안에서만 수행하고, 준영속 엔티티가 뷰로 새지 않게 한다. 응답에 필요한 데이터는 Service에서 DTO로 조립해 반환.
- **네이밍**: 클래스 PascalCase, 메서드·필드 camelCase, 상수 UPPER_SNAKE, 패키지 소문자.
