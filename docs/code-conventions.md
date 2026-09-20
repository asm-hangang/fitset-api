# FitSet 코드 컨벤션 (계층별)

> 스택: Spring Boot 4.1 · Java 25 · base package `com.fitset`
> 아키텍처: Controller → Service → 구현 역할 → Domain / Repository 의 단방향 의존.
> 각 계층은 아래 책임만 지고, 바깥 계층으로 의존하지 않는다.

## 패키지 구조

**단일 모듈이다.** feature 로 먼저 나누고, 그 안을 계층 폴더로 나눈다. 폴더와 클래스 이름이 같은 계층을 가리킨다.

```
src/main/java/com/fitset
├── _config/          MetricsConfig · OpenApiConfig · WebConfig — 전역 설정
├── _resolver/        JwtAuthenticationFilter · LoginUser · LoginUserArgumentResolver
├── auth/             controller/ · service/ · component/ · repository/ + domain/ · dto/ · entity/
│   ├── client/       공급자에게 물어보는 기술 — RestClient
│   │                 OAuthTokenVerifier · Kakao·GoogleTokenVerifier · OAuthClientConfig
│   ├── jwt/          토큰을 만들고 읽는 기술 — jjwt
│   │                 JwtProvider · RsaKeyProvider · TokenProperties
│   └── _config/      AuthConfig · AuthOpenApiConfig
├── user/             controller/ · service/ · component/ · repository/ + domain/ · dto/ · entity/
│                     프로필·체중 기록·기피 근육을 한 폴더에서 본다
├── exercise/         controller/ · service/ · component/ · repository/ + domain/ · dto/ · entity/
│                     종목·근육·장비를 한 폴더에서 본다
├── workout/          controller/ · service/ · component/ · repository/ + domain/ · dto/ · entity/
├── workouttemplate/  controller/ · service/ · component/ · repository/ + domain/ · dto/ · entity/
├── stats/            controller/ · service/ · dao/ + domain/ · dto/
│                     기간으로 접어 읽는 집계. 제 테이블이 없어 entity/ 가 없고,
│                     조회뿐이라 component/ 없이 service/ 가 dao/ 를 직접 쓴다
├── recovery/         controller/ · service/ · dao/ + domain/ · dto/
│                     부위별 회복도. stats 와 같은 모양이지만 기간이 아니라 지금 시각으로 접는다
└── common/           BusinessException · TraceIdFilter … — feature 가 아니다
    ├── dto/          ApiResponse · ListApiResponse · PageApiResponse
    └── page/         PageQuery · PageSlice — 페이지네이션
```

- **feature 를 먼저 나눈다.** 한 기능을 고치려고 최상위 폴더 여럿을 오가지 않게 한다.
- **feature 안은 계층 폴더로 나눈다.** `controller/`·`service/`·`component/`·`repository/`, 그리고 `domain/`·`dto/`·`entity/`. **`service/` 에는 `XxxService` 만 두고, 구현 역할(`XxxReader`·`XxxFinder`·`XxxManager`·`XxxValidator`)은 `component/` 에 둔다** — 폴더를 열었을 때 유스케이스 입구와 재사용 부품이 바로 갈린다. 테스트도 같은 모양으로 둔다.
- **feature 안을 하위 개념으로 더 나누지 않는다.** 계층 폴더 일곱 개면 충분하다 — 하위 개념까지 폴더로 가르면 한 기능을 고치는 동안 오가는 폴더만 늘고, 어디까지가 한 덩어리인지도 사람마다 다르게 읽힌다. `exercise` 는 종목·근육·장비를, `user` 는 프로필·체중 기록·기피 근육을 한 폴더에서 본다. 예외는 **외부 기술을 격리하는 폴더**(`auth` 의 `client/`·`jwt/`)로, 계층이 아니라 기술을 담는 것이 목적이라 이유가 다르다.
- **`XxxService`와 구현 역할을 가른다.** 유스케이스를 조율하는 것은 `XxxService` 하나, 그 서비스가 재사용하는 것은 `XxxReader`·`XxxWriter`·`XxxFinder`·`XxxValidator` 다. 이름은 하는 일을 따른다(`UserRegistrar`·`SimilarExerciseFinder`·`MediaUrlFactory`).
- **외부 기술을 담는 폴더는 그 기술 이름으로 짓는다.** `auth/client/` 에 `RestClient` 로 공급자에게 물어보는 코드가, `auth/jwt/` 에 jjwt 로 토큰을 만들고 읽는 코드가 산다. 폴더 이름이 곧 "여기 들어가면 이 기술을 만난다"는 경고판이라, 기술이 새는지 한눈에 보인다. 인터페이스를 둔다면 그 구현과 같은 폴더에 둔다. `infra/`처럼 무엇이든 들어갈 수 있는 이름은 두지 않는다 — 반박이 안 되는 이름은 결국 잡동사니가 된다.
- **`common`은 어느 feature에도 속하지 않는 것만.** 특정 feature의 설정을 여기 두지 않는다(`AuthConfig`는 `auth/_config/`, `JwtAuthenticationFilter`는 `_resolver/`에 있다).
- 최상위 패키지에는 애플리케이션 클래스만 둔다.

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- **`XxxService`·구현 역할·`domain/`은 스프링 웹을 참조하지 않는다.** `org.springframework.web..`·`http..` 금지.
- **같은 대상이 jjwt도 참조하지 않는다.** `io.jsonwebtoken..`은 `auth/jwt/`·`auth/client/` 안에서만 쓴다(`auth/client/` 는 구글 id_token 을 파싱한다).
- **`ErrorCode`는 `HttpStatus` 대신 상태 코드 숫자를 갖는다.** 웹 타입을 도메인에 들이지 않기 위해서다. 변환은 `GlobalExceptionHandler`가 한다.
- **구현이 하나뿐이면 인터페이스를 두지 않는다.** 인터페이스는 구현이 여럿이라 골라 써야 할 때만 둔다(`OAuthTokenVerifier`는 `supports()`로 공급자별 구현을 고른다). **테스트는 이유가 되지 않는다** — Mockito는 구체 클래스도 목으로 만든다.
- **구현 클래스가 직접 빈이 된다.** `@Component` + 생성자 주입으로 등록하고, `@ConfigurationProperties` record는 진입점의 `@ConfigurationPropertiesScan`이 활성화한다.
- **생성자는 하나만 둔다.** 생성자가 여럿이면 스프링이 어느 것을 쓸지 몰라 `@Autowired` 명시가 필요해진다. **테스트용 생성자를 따로 만들지 않는다** — 협력자를 감추지 말고 생성자로 받으면(예: `RestClient`) 같은 생성자로 목을 넘길 수 있다.
- **`@Configuration`은 외부 라이브러리 객체를 만들 때만 둔다**(`OAuthClientConfig`의 `RestClient`). 우리 클래스는 `@Component`로 등록한다.

**참조는 계층 순서로만 흐른다** — `XxxController` → `XxxService` → `XxxReader`·`XxxValidator` → `XxxRepository`·외부 기술 어댑터.

| 계층 | 자리 | 이름 | 책임 |
| --- | --- | --- | --- |
| Presentation | `@RestController` | `XxxController` | HTTP 요청/응답 변환 |
| Business | `@Service` | `XxxService` | 유스케이스 조율 · 트랜잭션 경계 · DTO 조립 |
| **Implement** | `@Component` | `XxxReader` · `XxxWriter` · `XxxFinder` · `XxxValidator` · `XxxManager` | 상세 구현 로직. 규칙을 소유하고 여러 유스케이스가 재사용한다 |
| Data Access | 스프링 데이터 · `@Component` | `XxxRepository` · 외부 기술 어댑터 | 자원 접근 — DB · 외부 공급자 · 토큰 기술 |

구현 역할은 `@Component` 로 등록한다. 리포지토리는 스프링 데이터가, 외부 기술 어댑터는 `auth/client/`·`auth/jwt/` 의 `@Component` 가 각자 등록한다.

- **`@Service` 는 리포지토리를 직접 쓰지 않는다.** 자원 접근은 전부 구현 역할을 거친다 — 조회는 `XxxReader`·`XxxFinder`, 저장·삭제는 `XxxManager`·`XxxWriter`, 사전조건 검증은 `XxxValidator` 다. 한 테이블에 무엇이 일어나는지 그 feature 의 구현 역할만 읽으면 다 드러나고, 조회 조건이나 저장 순서가 바뀔 때 고칠 자리도 한 곳이다.
- **호출 한 줄을 감싸는 것처럼 보여도 구현 역할을 거친다.** 지금 지킬 규칙이 없다는 이유로 서비스가 리포지토리를 직접 부르기 시작하면, 규칙이 생기는 날 호출 지점이 이미 흩어져 있다.
- **`@Service` 는 다른 `@Service` 를 참조하지 않는다.** 한 유스케이스를 여러 서비스로 흩지 않고, 재사용은 Implement 계층에서 한다.
- **Implement 끼리는 서로 참조할 수 있다.** 이 예외가 도구 클래스의 재사용을 늘린다.
- **`XxxReader` 는 값을 돌려주는 메서드만 갖는다.** 조회로 답이 나오는 존재 검증은 조회가 맡는다 — `readAllByIds` 가 못 찾은 id 를 만나면 그 자리에서 예외를 던지지, 앞에서 `count` 로 한 번 더 세지 않는다. 돌려줄 값이 없는 사전조건(`verifyExistsIfPresent`·`verifyNotExists`)만 **`XxxValidator`** 로 가른다.
- **Implement 는 트랜잭션을 열지 않는다.** 경계는 서비스에 둔다.
- **여러 값을 함께 나르는 타입은 중첩 record 로 숨기지 않고 별도 파일로 둔다**(`AuthToken`·`RegisteredUser`). 계층 사이를 오가는 값이라 한 클래스에 갇히면 재사용도 테스트도 어려워진다. 요청·응답 DTO 안의 `Inner*` 중첩 record 는 예외다.
- **`XxxController` 는 `@Service` 만 호출한다.** 구현 계층·자원 접근을 건너뛰어 참조하지 않는다.

아래 §1~§4의 계층별 책임 규칙은 그대로 지킨다.

원칙: **의존 방향은 항상 안쪽으로**. Controller는 Service를, Service는 Domain·구현 역할을, 구현 역할은 Domain·Repository를 알지만, Domain은 어떤 상위 계층도 모른다.

---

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
  - 반환 타입은 **응답 DTO 그대로** 둔다. 본문이 없으면 `void`. 상태 코드는 애너테이션으로 명시한다(§4 상태 코드 규약).
  - **공통 래퍼(`ApiResponse<T>`)는 컨트롤러에서 감싸지 않는다.** `ApiResponseAdvice`가 응답 본문을 `traceId` + `data`로 감싼다. 손으로 감싸면 빠뜨려도 컴파일러가 잡지 못한다.
  - 목록은 Controller가 감싼다. 전건 목록은 `ListApiResponse.of(...)`, 페이지네이션 목록은 `PageApiResponse.of(...)` → `data.items`(+`data.page`)로 직렬화된다.
- **하지 말 것**
  - 비즈니스 로직·트랜잭션·엔티티 직접 접근. 엔티티를 응답에 그대로 노출 금지 → 반드시 DTO로 변환.
  - Service를 거치지 않고 Repository 직접 호출 금지.
  - 응답을 `ResponseEntity`로 감싸지 않는다 → 상태 코드는 `@ResponseStatus`가 말한다.
- **규칙**
  - 클래스명 `XxxController`, `@RestController`. 경로는 클래스에 묶지 않고 **핸들러마다 전체 경로**를 적는다.
  - 요청 본문은 `record` DTO로 받는다. 검증 애너테이션은 DTO에 둔다.
  - 상태 코드는 `@ResponseStatus`로 **모든 핸들러에** 명시한다(조회 200, 생성 201, 본문 없는 성공 204).
  - **생성은 만들어진 리소스 식별자만 돌려준다**(`CreateWorkoutResponse(workoutId)`). 만든 것 전체가 필요하면 그 식별자로 상세를 다시 조회한다.
  - **전체 교체(PUT)는 응답 본문을 주지 않는다** → `void` + 204.
  - **스웨거 애너테이션은 `XxxApi` 인터페이스로 분리**하고 컨트롤러가 구현한다. 인터페이스에는 `@Tag`·`@Operation`·`@Parameter` 만, 컨트롤러에는 매핑과 `@PathVariable`·`@RequestParam`·`@RequestBody`·`@Valid` 만 둔다(파라미터 애너테이션은 인터페이스에서 상속되지 않는다).
  - **여러 feature 의 값을 합치는 일은 컨트롤러가 한다.** 운동 기록 상세는 `WorkoutService` 에서 기록을, `ExerciseService` 에서 종목을 받아 응답 DTO 에서 합친다. 종목 목록도 `ExerciseService`·`MuscleService`·`EquipmentService` 에서 각각 받아 컨트롤러가 합친다 — **`XxxService` 는 응답 DTO 를 돌려주지 않는다.**
  - 예외는 던지기만 하고, 변환은 `@RestControllerAdvice`가 전담한다(try-catch 지양).
  - 컨트롤러 반환 타입이 곧 OpenAPI 스키마이므로, 문서의 래퍼는 `OpenApiConfig`의 `OpenApiCustomizer`가 맞춘다.

```java
@Tag(name = "종목", description = "운동 종목 조회 API")
public interface ExerciseApi {

    @Operation(summary = "종목 목록 조회", description = "전체 종목을 돌려준다.")
    ListApiResponse<ExerciseResponse> getExercises();
}

@RestController
@RequiredArgsConstructor
public class ExerciseController implements ExerciseApi {

    private final ExerciseService exerciseService;

    @Override
    @ResponseStatus(HttpStatus.OK)
    @GetMapping(path = "/exercises", version = "1")
    public ListApiResponse<ExerciseResponse> getExercises() {
        return ListApiResponse.of(exerciseService.getExercises());
    }
}
```

---

## 2. Service

**책임**: 유스케이스 조율(orchestration) + 트랜잭션 경계.

- **해야 할 일**
  - Controller가 넘긴 **요청 DTO를 그대로 받아** 처리한다(Controller에서 개별 필드로 풀어 넘기지 않아도 된다).
  - 구현 역할로 도메인 모델을 가져와 그 도메인 메서드를 호출하고, **도메인 모델을 반환**한다. 응답 DTO 조립은 Controller 가 한다.
  - **다른 feature 의 값이 필요하면 그 feature 의 구현 역할을 부른다.** 종목 실물은 `ExerciseReader.readAllByIds`, 존재만 확인하면 되는 자리는 `ExerciseValidator.verifyAllExist` 다. 다른 `XxxService` 는 부르지 않는다.
  - **요청 → 엔티티 조립은 서비스의 private 메서드가 맡는다**(`newWorkoutTemplate`·`replaceSnapshot`·`addExercises`). 요청 필드를 풀고 생략된 값을 채우는 일은 유스케이스 안쪽 사정이라 공개 API 로 내보내지 않는다.
  - 트랜잭션 경계는 **클래스 단위**로 `@Transactional(readOnly = true)`를 기본으로 걸고, **변경 메서드에만** `@Transactional`을 붙여 오버라이드한다.
  - **요청 DTO 검증은 컨트롤러의 `@Valid` 가 한다.** 서비스는 검증을 다시 걸지 않는다 — 같은 계약을 두 자리에서 돌리지 않는다.
  - 존재하지 않는 리소스·권한 위반 등은 `BusinessException(ErrorCode)`로 던진다.
  - **같은 BC 안이라면 다른 feature 의 구현 역할을 직접 주입·호출한다(읽기·쓰기 모두).** `exercise`·`user`·`workouttemplate`·`workout` 는 하나의 바운디드 컨텍스트 안 애그리거트라, 한 유스케이스를 여러 서비스에 흩지 말고 한자리에서 조율한다. 남의 테이블도 그 feature 의 구현 역할을 지나서 만진다.
  - **자원 접근은 전부 구현 역할을 거친다.** `save`·`delete`·`flush` 처럼 지금은 지킬 규칙이 없는 호출도 마찬가지다 — 서비스에는 리포지토리를 주입하지 않는다.
- **하지 말 것**
  - 복잡한 도메인 규칙(상태 전이·계산)을 Service에 두지 않는다 → Domain으로 내린다.
  - HttpServletRequest 등 웹 계층 타입을 Service로 끌고 오지 않는다(요청 DTO는 웹 타입이 아니므로 허용).
  - **JPA 엔티티를 반환하지 않는다.** 트랜잭션 밖으로 새지 않게 도메인 모델로 바꿔 내보낸다.
  - **다른 도메인에 넘겨주려고 위임만 하는 메서드를 `XxxService` 에 만들지 않는다.** 남이 쓸 접근이면 그 feature 의 구현 역할에 두고, 호출자가 그 구현 역할을 직접 주입한다. 서비스를 우회로로 쓰면 한 유스케이스의 입구가 둘이 된다.
- **규칙**
  - 클래스명 `XxxService`. 조회 부담이 크면 `XxxQueryService` / `XxxCommandService`로 분리 가능.
  - **공개 메서드 이름은 `get`·`create`·`update`·`delete` 네 가지로 시작한다.** 서비스는 유스케이스의 입구라 바깥이 무엇을 하려는지가 이름에 드러나야 한다. `read*` 는 자원을 읽어 오는 구현 역할(`XxxReader`·`XxxFinder`)의 말이므로 서비스에 쓰지 않고, 전체 교체도 `replace*` 대신 `update*` 로 적는다(PUT 이 전체 교체라는 사실은 HTTP 메서드가 말한다). **자원 CRUD 가 아닌 동작은 그 동작 이름을 쓴다**(`login`·`logout`) — `createLogin` 은 무엇을 만드는지 말하지 못한다.
  - 필드 주입 금지 → **생성자 주입**(`@RequiredArgsConstructor` + `final`).
  - 입력은 커맨드(`NewXxx`)나 식별자, 출력은 도메인 모델. 생성은 **만들어진 식별자만** 돌려주고, 전체 교체는 아무것도 돌려주지 않는다.
  - **한 메서드 안의 문장은 같은 추상화 수준으로 맞춘다.** 이름 붙인 의도와 기계적 조립이 같은 높이로 섞이면 무엇을 하는 코드인지 읽히지 않는다. **규칙·검증처럼 이름이 필요한 것만** private 메서드로 떼고, 조회·조립은 같은 평면에 남긴다. 단순 조회까지 이름을 붙여 계층을 만들지 않는다.
  - **헬퍼 이름은 동작과 일치시킨다.** `findAllExisting`은 "존재하는 것만 골라온다"로 읽히므로 없으면 예외를 던지는 메서드에 쓰면 안 된다 → `verifyAllExist`. 검증 메서드는 값을 겸해 반환하지 않는다. 반환값을 겸하면 규칙이 그 뒤에 숨는다.

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)   // 클래스 기본: 읽기 전용
public class WorkoutTemplateService {

    private final WorkoutTemplateReader workoutTemplateReader;
    private final WorkoutTemplateManager workoutTemplateManager;

    @Transactional   // 변경 메서드만 오버라이드
    public void deleteWorkoutTemplate(UUID loginUserId, UUID workoutTemplateId) {
        WorkoutTemplate workoutTemplate = workoutTemplateReader.read(workoutTemplateId);  // 없으면 ROUTINE_NOT_FOUND
        workoutTemplate.verifyOwner(loginUserId);               // 규칙 검증은 도메인이 수행

        workoutTemplateManager.delete(workoutTemplate.id());    // 자원 접근은 구현 역할이 맡는다
    }
}
```

---

## 3. Domain (도메인 모델 · JPA 엔티티)

**책임**: 비즈니스 규칙과 불변식(invariant)을 스스로 지킨다.

**도메인 모델과 JPA 엔티티를 나눈다.** 도메인은 규칙을 말하는 `record`(`domain/`), 엔티티는 테이블을 말하는 `@Entity`(`entity/`) 다. 둘을 잇는 조립은 `component/` 의 구현 역할이 맡는다. 엔티티가 도메인을 모르므로 의존이 한 방향으로만 흐른다.

### 3.1 도메인 모델 (record)

- **해야 할 일**
  - 값과 규칙만 담는 `record` 로 쓴다. **아직 저장되지 않은 값은 `NewXxx` 커맨드로 따로 둔다**(`NewWorkout`) — id 가 있는 값과 없는 값을 타입으로 가른다.
  - **요청으로 표현할 수 없는 규칙만** 검증한다(교차 필드·상태 전이·소유자). `NewWorkout` 이 시작·종료 시각의 앞뒤와 실제 운동 시간을 보는 것이 그렇다.
  - 파생값은 저장하지 않고 계산한다(`Workout.pause()`). 함께 저장하면 원본과 어긋난 값이 남는다.
  - 자식은 식별자로 가리킨다(`WorkoutExercise.exerciseId`). 다른 애그리거트의 실물을 품지 않는다 — 실물을 붙이는 일은 응답을 만들 때 한 번만 한다.
  - **저장 형태가 아니라 쓰는 형태로 갖는다.** 미디어는 키(`thumbnails/bench.webp`)가 아니라 완성된 URL 을 담는다. 키를 URL 로 바꾸는 일은 엔티티를 도메인으로 조립하는 `XxxReader` 가 `MediaUrlFactory` 로 한 번만 하고, 그 뒤 계층은 붙일 기저 주소를 몰라도 된다. 키는 테이블을 말하는 엔티티에만 남는다.
  - 생성은 **생성자**로 한다. 문자열 파싱처럼 이름이 필요한 변환은 정적 팩토리 대신 그 타입을 받는 생성자를 더한다(`new WorkoutMonth("2026-07")`).
- **하지 말 것**
  - **널검사를 두지 않는다.** `requireNonNull` 로 필드를 훑지 않는다. 값이 없는 것은 호출자의 잘못이고, 입력 검증은 요청 DTO 의 `@Valid` 가 이미 맡는다.
  - **방어적 복사를 하지 않는다.** `List.copyOf` 로 컬렉션을 다시 뜨지 않는다.
  - **널 보정을 하지 않는다.** 생략된 값을 0 으로 채우는 것은 요청 계약의 일이다. 도메인은 채워진 값만 받는다.
  - **요청 DTO 가 이미 검증한 값을 다시 검증하지 않는다.** 빈 문자열·범위는 `@NotBlank`·`@PositiveOrZero` 가 맡는다.
  - JPA·Repository·웹 타입 의존 금지.
  - **값객체는 규칙이 빈 값 검사뿐이면 만들지 않는다.** 타입만 늘고 얻는 게 없다. 다만 **열거형으로 표현되는 값은 `String` 대신 열거형으로 받는다**(`AuthProvider`) — 잘못된 값 자체가 표현 불가능해진다.
- **규칙**
  - **컴포넌트는 한 줄에 하나씩 쓴다**(§6 DTO 와 같다). 개수가 적어도 마찬가지다.
  - 규칙 위반은 `BusinessException(ErrorCode)` 로 표현한다.

```java
// 저장 전 — id 가 없고, 시간 규칙은 여기서 끝난다
public record NewWorkout(
        UUID userId,
        UUID workoutTemplateId,
        Instant startedAt,
        Instant endedAt,
        int activeDuration,
        List<NewWorkoutExercise> exercises
) {

    public NewWorkout {
        validateSession(startedAt, endedAt, activeDuration);
    }

    public record NewWorkoutExercise(
            UUID exerciseId,
            List<NewWorkoutSet> sets
    ) {
    }
}
```

### 3.2 JPA 엔티티

- **해야 할 일**
  - 클래스명 `XxxEntity`, 위치는 `entity/`. 테이블 매핑과 자기 필드만 안다.
  - 생성자는 `public` + **자기 필드만** 받는다. JPA 용 기본 생성자는 `protected`.
  - 상태 변경은 의미 있는 메서드 하나로 노출한다(`apply(...)`). 인자는 도메인 타입이 아니라 원시 필드로 받는다.
  - 식별자는 UUID 이며 **JPA 가 자동 생성**한다. 랜덤(v4) 대신 **시퀀셜(시간순) UUID**: `@UuidGenerator(style = UuidGenerator.Style.TIME)`. 영속화 전에는 `id` 가 `null` 이다.
  - 연관관계는 지연 로딩(`FetchType.LAZY`) 기본. 양방향은 꼭 필요할 때만.
- **하지 말 것**
  - **도메인 변환 메서드를 두지 않는다.** `of(도메인)`·`toXxx()` 를 엔티티에 두지 않는다 — 엔티티는 `domain` 패키지를 import 하지 않는다. 엔티티 ↔ 도메인 조립은 `component/` 의 구현 역할이 한다.
  - `@Setter` 전면 개방 금지.
  - 요청 DTO 를 받지 않는다. 요청을 받으면 엔티티가 와이어 포맷을 알게 된다.

```java
@Entity
@Table(name = "workout_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkoutEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    public WorkoutEntity(UUID userId, Instant startedAt, Instant endedAt, int activeDuration) {
        this.userId = userId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
    }

    // 교체는 통째로. 도메인 타입이 아니라 필드를 받는다.
    public void apply(Instant startedAt, Instant endedAt, int activeDuration) {
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.activeDuration = activeDuration;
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
  - 파생 쿼리로 표현되지 않는 조회는 인터페이스에 `@Query`(JPQL)로 선언한다. 목록의 `(정렬키, id)` 정렬이나 달력 집계가 그렇다.
  - 런타임에 조건을 조립해야 하는 동적 조회(검색·필터)가 생기면 `XxxRepositoryCustom` + `XxxRepositoryImpl`로 분리해 **QueryDSL**(`JPAQueryFactory`)로 구현한다.
  - **제 테이블이 없는 읽기 전용 집계는 `dao/` 에 `XxxDao` 로 두고 QueryDSL 로 직접 쓴다**(`stats/dao/WorkoutStatsDao`). 스프링 데이터 인터페이스를 쓰지 않는다 — 남의 엔티티를 접어 읽을 뿐이라 `Repository<T, ID>` 에 붙일 엔티티가 없고, 선언한 메서드만 열리는 것은 마커 인터페이스와 같다. 이름이 `Repository` 가 아닌 것이 스프링 데이터가 아니라는 신호다.
  - **`XxxDao` 는 `@Service` 가 직접 주입해 쓴다.** 돌려줄 값이 집계뿐이라 그 사이에 `XxxFinder` 를 두면 위임만 하는 계층이 하나 늘고, 한 테이블에 무엇이 일어나는지 모으려는 구현 역할의 이유(§2)도 서지 않는다 — 쓰기가 없다.
  - **QueryDSL 은 OpenFeign 포크(`io.github.openfeign.querydsl`)를 쓴다.** 본가 `com.querydsl` 은 5.1.0(2024)에서 멈춰 최신 JDK·Jakarta 대응이 끊겼다. 7.0 에서 `sum()` 이 `sumLong()`·`sumBigDecimal()` 로 갈렸으니 집계는 돌려받을 폭을 이름으로 고른다. Q 클래스는 애너테이션 프로세서가 `build/generated` 에 만들고 커밋하지 않는다.
  - **JPA 연관관계가 아닌 식별자 컬럼으로 잇는 조인은 QueryDSL 이 맡는다.** `join(Q엔티티).on(...)` 로 적는다 — JPQL 로는 중첩 서브쿼리가 되어 무엇을 세는 쿼리인지 읽히지 않는다.
- **하지 말 것**
  - `JpaRepository`/`CrudRepository` 상속 금지(전체 CRUD가 열림).
  - 비즈니스 판단(권한·상태) 금지 → Service/Domain 몫.
  - 엔티티를 넘어선 가공·DTO 조립을 넣지 않는다(프로젝션 조회는 예외).
- **규칙**
  - 인터페이스명 `XxxRepository`. 커스텀 조회는 `XxxRepositoryCustom` + `XxxRepositoryImpl`.
  - 목록 조회는 `Slice<T>` + `Pageable` 로 선언한다. 한 건 넘겨 읽어 다음 페이지 유무를 판단하는 일을 스프링 데이터가 대신하고, count 쿼리도 나가지 않는다. 정렬은 정렬키와 `id`를 함께 걸어 순서를 고정한다.
  - `findById` 등 Optional 반환은 구현 역할(`XxxReader`·`XxxFinder`)에서 존재 검증 후 예외 변환.
  - **호출자는 구현 역할뿐이다.** `XxxService`·`XxxController` 는 리포지토리를 주입하지 않는다.

```java
// 마커 인터페이스만 상속하고, 쓰는 메서드만 선언한다.
public interface WorkoutTemplateRepository extends Repository<WorkoutTemplate, UUID> {

    Optional<WorkoutTemplate> findById(UUID id);

    List<WorkoutTemplate> findByOwnerId(UUID ownerId);

    WorkoutTemplate save(WorkoutTemplate workoutTemplate);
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
  - **요청값을 읽다 실패한 예외도 같이 `INVALID_REQUEST`(400)** + `details` 로 답한다. `MethodArgumentTypeMismatchException`(`@PathVariable UUID` 에 UUID 가 아닌 값, `page` 에 숫자가 아닌 값) · `MissingServletRequestParameterException`(필수 파라미터 누락) · `HttpMessageNotReadableException`(본문 JSON 파싱 실패)다. **핸들러를 두지 않으면 클라이언트 잘못이 서버 잘못으로 나간다** — 앞의 것은 `ErrorResponse` 를 구현하지 않아 catch-all 에 걸려 `500` 이 되고, 뒤의 둘은 `400` 이지만 `error.code` 가 규약에 없는 `BAD_REQUEST` 가 된다.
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
  - **요청 이름은 동작으로 시작한다** — `CreateWorkoutRequest`·`CreateWorkoutTemplateRequest`. 무엇을 하는 요청인지가 먼저 읽힌다.
  - 응답은 담긴 내용으로 이름 짓는다(`WorkoutDetailResponse`·`WorkoutSummaryResponse`). 한 응답을 여러 엔드포인트가 함께 쓰므로 동작을 이름에 박으면 거짓말이 된다. 다만 **한 동작에만 쓰이는 응답은 동작을 앞에 둔다**(`CreateWorkoutResponse`).
  - 목록 아이템도 `XxxResponse`를 쓰고, 단건 상세는 `XxxDetailResponse`로 구분한다.
  - **중첩(내부) DTO record에는 `Inner` 접두어를 붙인다** — 예: `WorkoutTemplateDetailResponse`의 `InnerExerciseResponse`·`InnerSetResponse`, `CreateWorkoutTemplateRequest`의 `InnerExerciseRequest`·`InnerSetRequest`. 최상위 DTO와 그 안에 감싸인 하위 구조를 이름만으로 구분하기 위함.
  - 위치는 각 도메인 패키지 하위 `dto`.
- **규칙**
  - 모두 **`record`** 로 정의(불변).
  - **컴포넌트는 한 줄에 하나씩 쓴다.** 개수가 적어도 마찬가지다 — 필드가 늘거나 검증 애너테이션이 붙을 때 줄바꿈부터 하지 않도록, 처음부터 같은 모양으로 둔다.

```java
public record InnerExerciseRequest(
        UUID exerciseId,
        List<InnerSetRequest> sets
) {
}
```
  - **요청 DTO에만** 검증 애너테이션(`@NotBlank`, `@Size` 등)을 둔다.
  - 응답 DTO는 **엔티티 → DTO 변환을 정적 팩토리 `from`** 에 둔다. 엔티티를 응답에 그대로 노출하지 않는다.
  - **요청 DTO 가 커맨드로 옮긴다.** `toNewWorkout(userId)` 처럼 요청을 `NewXxx` 로 바꾸는 일은 요청 DTO 가 맡는다. **생략된 필드의 널 보정도 여기서 끝난다** — 요청이 비워 둘 수 있다는 사실이 도메인까지 넘어가지 않는다.
  - **생성 응답은 식별자만 담는다.** 만든 것 전체가 필요하면 그 식별자로 상세를 다시 조회한다.
  - JSON 키는 camelCase(api-conventions §2). 필드 순서는 응답 스키마와 맞춘다.

```java
// 요청 — 검증은 여기에만
public record RenameWorkoutTemplateRequest(
        @NotBlank @Size(max = 100) String name) {}

// 응답 — 변환은 정적 팩토리로
public record WorkoutTemplateResponse(
        UUID id,
        String name
) {
    public static WorkoutTemplateResponse from(WorkoutTemplate workoutTemplate) {
        return new WorkoutTemplateResponse(workoutTemplate.getId(), workoutTemplate.getName());
    }
}
```

## 7. 공통 응답 래퍼

- 모든 응답은 `common.dto`의 **`ApiResponse<T>`** 로 감싼다(`traceId` + `data` 또는 `error`). 포맷은 api-conventions §5 정본.
- **감싸는 주체는 `common.ApiResponseAdvice`다.** 성공 응답은 Controller가 반환한 본문을 advice가 감싸고, 오류 응답은 `GlobalExceptionHandler`가 `ApiResponse.error(...)`로 직접 만든다(이미 감싼 응답은 advice가 건드리지 않는다).
- 목록은 `data`에 담되, 페이지네이션 없는 전건 목록은 **`ListApiResponse<T>`**(`items`), 페이지네이션 목록은 **`PageApiResponse<T>`**(`items` + `page{hasNext}`)를 쓴다. 어느 쪽이든 아이템 배열 키는 `items`로 통일한다.
- **래핑은 Controller에서 한다.** Service는 전건 목록이면 **`List<T>`**, 페이지 목록이면 **`PageSlice<T>`** 를 반환하고, Controller가 `ListApiResponse.of(...)`·`PageApiResponse.of(...)`로 감싼다. Service가 응답 래퍼 타입을 반환하지 않는다.
- **한 페이지는 `XxxFinder`가 만든다.** `PageQuery`(page + limit)를 받아 `query.toPageRequest()` 로 리포지토리에서 `Slice<엔티티>`를 읽고 `PageSlice<엔티티>`로 돌려준다 — 한 건 넘겨 읽어 `hasNext`를 판단하는 일은 스프링 데이터가 한다. 정렬키가 무엇인지는 리포지토리 쿼리에만 적힌다. Service는 `PageSlice.map` 으로 응답 DTO로 바꾸기만 한다.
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

public record ListApiResponse<T>(List<T> items) {}   // 전건 목록(페이지네이션 없음)

public record PageApiResponse<T>(                    // 페이지네이션 목록
        List<T> items,
        InnerPage page
) {
    public record InnerPage(boolean hasNext) {}
}
```

---

## 공통 규칙

- **DTO는 record**로. 요청 DTO에만 검증 애너테이션(`@NotBlank`, `@Size` 등)을 둔다.
- **엔티티 ↔ DTO 변환**은 DTO의 정적 팩토리(`from`) 또는 매퍼에 둔다. 엔티티에 응답 직렬화 책임을 주지 않는다.
- **예외**는 `BusinessException(ErrorCode)`로 통일한다(상세는 §5).
- **롬복**: `@RequiredArgsConstructor`, `@Getter`는 허용. `@Data`, 전역 `@Setter`는 금지.
- **OSIV 비활성화**: `spring.jpa.open-in-view=false`. 지연 로딩은 트랜잭션(Service) 안에서만 수행하고, 준영속 엔티티가 뷰로 새지 않게 한다. 응답에 필요한 데이터는 Service에서 DTO로 조립해 반환.
- **네이밍**: 클래스 PascalCase, 메서드·필드 camelCase, 상수 UPPER_SNAKE, 패키지 소문자.
