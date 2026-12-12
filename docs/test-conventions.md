# FitSet 테스트 코드 컨벤션

> 스택: JUnit 5 · AssertJ · Mockito · Spring Boot Test (`spring-boot-starter-test`)
도메인 규칙은 단위 테스트로, 저장소 쿼리와 외부 자원 연동은 통합 테스트로 검증한다. 인수 테스트는 인증과 요청 검증이 연결되는 지점, 여러 API를 거치는 사용자 흐름에 집중한다.

## 테스트 실행

저장소 루트에서 실행한다. 통합·인수·전체 테스트는 Docker가 필요하다.

| 명령 | 대상 | 분류 기준 |
|---|---|---|
| `./gradlew unitTest` | 도메인, 서비스, DTO | 아래 네 태그가 없는 테스트 |
| `./gradlew integrationTest` | JPA, Redis, 설정, 이벤트, 동시성 | `integration` |
| `./gradlew acceptanceTest` | MockMvc로 검증하는 사용자 시나리오 | `acceptance` 중 `integration` 제외 |
| `./gradlew documentTest` | 앱·관리자 MVC 문서와 스니펫 | `document` |
| `./gradlew architectureTest` | ArchUnit 규칙 | `architecture` |
| `./gradlew test` | 전체 회귀 검사와 JaCoCo | 태그 필터 없음 |

기능을 개발할 때는 `./gradlew unitTest --tests '*WorkoutTest*'`처럼 범위를 좁힌다. 결과는 `build/reports/tests/<태스크>/index.html`에서 확인한다. PR에서는 `./gradlew spotlessCheck test bootJar`로 전체 검증과 문서 패키징을 확인한다. CI는 회원 탈퇴 시나리오를 실제 스키마로 한 번 더 실행한다.

### 새 테스트를 추가할 때

1. 같은 규칙을 검증하는 테스트가 있는지 찾는다. 요청과 준비 데이터가 같고 응답 필드만 다르면 한 시나리오로 합친다. 하위 계층으로 옮길 때는 기존 검증을 먼저 재현하고, HTTP 바인딩과 권한 검증은 인수 테스트에 남긴다.
2. `RepositoryTestSupport`, `AcceptanceTestSupport`, `ApiDocumentTestSupport`의 태그는 상속된다. Redis 슬라이스나 설정 컨텍스트처럼 기반 클래스가 없는 통합 테스트에는 `@Tag("integration")`을 붙인다. 인수 기반을 재사용하는 통합 테스트에도 이 태그를 붙인다. 혼합 클래스는 해당 `@Nested`에만 태그를 붙인다.
3. 독립된 기능이 늘면 `WorkoutSyncAcceptanceTest`, `WorkoutIdempotencyAcceptanceTest`처럼 분리한다. 같은 도메인의 여러 테스트에서 쓰는 요청 헬퍼만 패키지 안의 지원 클래스에 공유한다.
4. 시각을 입력받는 규칙에는 고정된 시각을 사용한다. 경계 직전과 정각을 모두 검증한다. 랭킹은 `Clock`으로 집계 시각과 운동 시작을 맞춘다. Redis의 절대 만료 시각을 고려해 통합 테스트에서는 최근 시각을 기준으로 고정한다.
5. 실제 커밋이 필요한 테스트는 자신이 만든 DB 행과 Redis 키를 정리한다. 단독 실행과 전체 실행에서 같은 결과가 나오는지 확인한다.

## 1. 단위 테스트 (Unit)

스프링 컨텍스트를 띄우지 않는 빠른 테스트. **규칙·흐름·조립**을 검증한다.

- **Domain(엔티티)** — 불변식·상태 전이·규칙 위반 예외를 검증한다. 생성자가 막는 것(`verifyPeriod`, 종목 개수·값 범위), 소유권(`verifyOwner`), 계산(1RM 환산)이 대상이다.
- **Request(요청 record)** — 요청 계약(§5 끝)을 검증한다. 비었는지(`@NotBlank`·`@NotNull`)만 본다 — 값 범위·개수는 도메인 몫이다.
- **Service** — `@ExtendWith(MockitoExtension.class)` + `@Mock` **서비스가 주입하는 리포지토리·클라이언트·협력 서비스** + `@InjectMocks` 서비스. 검증 대상은 **흐름의 분기**(소유권·존재 확인·중복 방지·조건부 저장·연쇄 삭제 순서 `InOrder`·이벤트 발행·사전 검증 실패 시 후속 저장 미호출)와 **`Response` 조립**(다른 도메인에서 읽은 프로필·카운트·좋아요 여부가 제자리에 붙는지, 순번·`hasNext`)이다. 이벤트로 불리는 서비스 메서드도 값을 넘겨 직접 부른다(`notificationService.notifyFeedLiked(feed, liker)`) — 위임만 하는 `{대상}EventListener` 는 단위 테스트를 두지 않고, 발행부터 처리까지는 인수·통합 테스트가 덮는다. 대상이 리포지토리 `default` 메서드(`getById` 등)를 부르면 그 리포지토리 목만 `@Mock(answer = Answers.CALLS_REAL_METHODS)` 로 세운다 — `findById` 스텁이 그대로 쓰이고, 없을 때의 `NOT_FOUND` 도 실제 `default` 메서드를 거쳐 검증된다.
- 서비스 조합은 호출 순서와 실패 시 후속 호출 여부를 검증한다.
- DB·웹 등 외부 의존은 목으로 대체한다. 실제 컨텍스트를 로드하지 않는다.

**서비스마다 `{대상}ServiceTest` 를 하나씩 두고, 공개 메서드(API)마다 `@Nested`(`"~할 때"`)를 둔다.** 분기가 있으면 분기마다 테스트 하나(성공 + 각 실패), 조회만 하고 조립하는 메서드는 빈 목록·조인 결과·페이지 전달 같은 성공 경로 한두 개로 얇게 덮는다. `Response` 의 `from`·`of` 는 따로 테스트하지 않는다 — 조립은 서비스 메서드를 거쳐 덮는다. `Request` 의 `toXxx`·조회 키도 서비스 테스트가 저장된 엔티티·`verify` 인자로 덮는다. 계산이 복잡하면 그 계산은 값을 쥔 엔티티나 값 객체로 옮겨 그 단위로 테스트한다(`WeeklyStreakTest`) — 서비스 테스트에서 계산을 다시 덮지 않는다.

- 의존이 전부 빈이면 `@InjectMocks`. 설정 record(`MediaProperties`·`TestLoginProperties`)나 실제 `PasswordEncoder` 처럼 목이 아닌 값이 생성자에 들어가면 `@BeforeEach` 에서 직접 `new` 한다.
- 엔티티 식별자는 영속화 시점에 생기므로(§5) 필요하면 `ReflectionTestUtils.setField(entity, "id", id)` 로 심거나, 픽스처가 id 를 심어 주는 메서드(`MuscleCategoryFixture.chestEntity(id)`)를 쓴다.
- 페이지는 `new SliceImpl<>(items, pageable, hasNext)` 로 돌려준다.
- `verify` 는 결과가 부작용일 때만 — 저장했다/안 했다, 삭제했다/안 했다, 이벤트를 발행했다. 호출 횟수를 세지 않는다.
- 불필요 스텁 경고(`UnnecessaryStubbingException`)는 그 스텁을 지워서 없앤다. `Strictness.LENIENT` 는 공통 `@BeforeEach` 스텁이 일부 테스트에서만 쓰일 때만 켠다.

```java
// Domain
@DisplayName("운동 기록")
class WorkoutTest {

    @Nested
    @DisplayName("소유자를 확인할 때")
    class VerifyOwner {

        @Test
        @DisplayName("소유자가 아니면 WORKOUT_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() {
            // given
            Workout workout = WorkoutFixture.benchWorkout(UUID.randomUUID(), UUID.randomUUID());

            // when & then
            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}

// Service — 목으로 세우는 것은 리포지토리·클라이언트다
@ExtendWith(MockitoExtension.class)
@DisplayName("루틴 서비스")
class RoutineServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) RoutineRepository routineRepository;
    @Mock WorkoutRepository workoutRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks RoutineService routineService;

    private final UUID owner = UUID.randomUUID();
    private final UUID routineId = UUID.randomUUID();
    private final UUID exerciseId = UUID.randomUUID();

    @Nested
    @DisplayName("루틴을 만들 때")
    class CreateRoutine {

        private final CreateRoutineRequest request = RoutineFixture.chestTemplateRequest(exerciseId);

        private Routine savedRoutineWithSameClientId() {
            Routine saved = RoutineFixture.chestTemplate(owner, routineId, exerciseId);
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.of(saved));

            return saved;
        }

        @Test
        @DisplayName("같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다")
        void returnsExistingIdWhenSameClientId() {
            savedRoutineWithSameClientId();

            CreateRoutineResponse response = routineService.createRoutine(owner, request);

            assertThat(response.routineId()).isEqualTo(routineId);
            verify(routineRepository, never()).save(any());
        }

        @Test
        @DisplayName("저장 전에 종목이 있는지 확인한다")
        void verifiesExercisesBeforeSave() {
            given(routineRepository.findByUserIdAndClientId(owner, request.clientId())).willReturn(Optional.empty());
            given(routineRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            routineService.createRoutine(owner, request);

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(exerciseId));
        }
    }
}
```

## 2. 인수 테스트 (Acceptance)

`@SpringBootTest`로 실제 컨텍스트를 띄워 **Controller → Service → Repository → DB 흐름**을 사용자 시나리오 단위로 검증한다.

- `AcceptanceTestSupport` 를 상속한다(`@SpringBootTest` + `@Transactional`, `MockMvc`·`bearer()`·시드용 리포지토리). HTTP 진입점부터 끝까지 확인한다.
- 검증할 것: 요청 매핑·응답 포맷·상태 코드, 그리고 DB에 실제 반영되는지.
- 모든 경우를 인수로 덮지 않는다. 성공 경로는 엔드포인트마다, 실패는 아래 기준에 드는 것만 둔다.
- **메서드 하나 = 시나리오 하나.** `@Nested` 를 쓰지 않고 시나리오를 클래스 바로 아래에 평평하게 둔다. 기능이 커지면 중첩하지 말고 클래스를 나눈다(`FeedAcceptanceTest`·`CommentAcceptanceTest`). 여러 시나리오가 함께 쓰는 준비 헬퍼·요청 본문은 클래스 필드·private 메서드로 둔다.
- 컨텍스트는 띄우지만 기능 시나리오가 아닌 것(전역 예외 핸들러·동시성)은 `{대상}IntegrationTest` 로 두고, 모양은 인수 테스트와 같다(`GlobalExceptionHandlerIntegrationTest`·`PushTokenConcurrencyIntegrationTest`).
- DB 는 운영과 같은 MySQL 8.4.10 컨테이너다(Testcontainers JDBC URL, `src/test/resources/application.yaml`, `ddl-auto: create-drop`). 인수·문서·리포지토리 슬라이스 테스트가 모두 같은 방식으로 띄우고, 한 테스트 JVM 이 컨테이너 하나를 나눠 쓴다. 로컬에서는 Docker 가 켜져 있어야 한다.

```java
@DisplayName("종목 관련 기능")
class ExerciseAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("종목 목록을 조회하면 200과 목록을 응답한다")
    void getExercises() throws Exception {
        mockMvc.perform(get("/api/v1/exercises"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    @DisplayName("인증이 없으면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithoutToken() throws Exception { ... }
}
```

### 인수 테스트가 맡는 실패

실패 분기는 단위 테스트가 먼저 덮는다. 인수 테스트에는 **컨텍스트를 띄워야만 보이는 실패**만 남긴다.

| 남긴다 | 기준 | 예 |
|---|---|---|
| 인증 | 테스트 클래스마다 401 하나. 앱↔관리자 토큰을 섞어 보내는 경계는 그 경계를 가진 클래스에 | "인증이 없으면 401 UNAUTHORIZED 를 응답한다"·"관리자 토큰이면 401 UNAUTHORIZED 를 응답한다" |
| 검증 연결 | `@Valid` 본문을 받는 엔드포인트마다 비었는지 검사 하나, `@RequestParam` 에 건 제약도 하나 — 애너테이션이 컨트롤러에 실제로 걸렸는지는 컨텍스트만 안다 | "name 이 비면 400 INVALID_REQUEST 를 응답한다"·"검색어가 공백뿐이면 400 을 응답한다" |
| 롤백 | 실패했을 때 DB 가 그대로인지(트랜잭션이 되돌리는지) | "없는 근육을 넣으면 404 이고 매핑을 건드리지 않는다" |
| 여러 API 시나리오 | 한 API 가 남긴 상태가 다른 API 를 막는지 | 지운 뒤 다시 읽기·고치기, 차단 뒤 프로필·피드·팔로우, 비공개 피드의 상세·댓글·좋아요 |
| HTTP·프레임워크 | 캐시·형식 변환처럼 웹 계층이 답하는 것 | ETag `304`, `GlobalExceptionHandlerIntegrationTest` |

**인수로 두지 않는다** — 아래는 단위 테스트가 덮는다. 상태 코드 변환은 `GlobalExceptionHandlerTest` 가 한 번 본다.

- 서비스가 고르는 실패: 없음(`XXX_NOT_FOUND`)·소유권(`XXX_FORBIDDEN`)·중복·자기 자신 대상·버전 불일치 → `{대상}ServiceTest`
- 값 범위·개수·기간 규칙(`INVALID_REQUEST`) → 엔티티 단위 테스트, 페이지 범위는 `PageQuery`
- 필드별 비었는지 → `XxxRequestTest`(요청 계약), 쿼리 파라미터 형식·enum 값 → `GlobalExceptionHandlerIntegrationTest`

인수에서 실패 케이스를 지우거나 새로 고를 때는 같은 분기가 단위 테스트에 있는지 먼저 본다. 없으면 단위 테스트로 내린 뒤 지운다. 서비스 단위 테스트는 실패하면 저장·삭제·업로드를 하지 않는다는 것까지 `verify(..., never())` 로 본다.

### 리포지토리 쿼리 (슬라이스)

리포지토리 쿼리는 `@DataJpaTest` 로 따로 검증한다. 앱 컨텍스트 없이 JPA 만 띄우고, DB 는 운영과 같은 **MySQL 8.4.10 컨테이너**(Testcontainers)다.

- `RepositoryTestSupport` 를 상속한다(`@DataJpaTest` + QueryDSL 리포지토리·`JPAQueryFactory` `@Import`, `em` 주입). 테스트마다 트랜잭션 롤백으로 격리된다.
- 컨테이너는 JDBC URL(`jdbc:tc:mysql:8.4.10:///fitset?TC_DAEMON=true&TC_TMPFS=...`)로 띄운다. 한 테스트 JVM 이 컨테이너 하나를 나눠 쓴다. 로컬에서 돌리려면 Docker 가 켜져 있어야 한다.
- 리포지토리 하나에 `{리포지토리}Test` 하나, 리포지토리와 같은 패키지.
- **무엇을 테스트하나**
  - 직접 쓴 `@Query` JPQL 은 모두. 조건 로직을 직접 쓴 것이다.
  - QueryDSL 리포지토리는 모두. 동적 조건 분기마다 하나씩.
  - 메서드 이름 쿼리는 조건이 3개 이상이거나 `Or` 가 섞일 때, `IsNull`·`LessThanEqual`·`GreaterThan` 처럼 경계·null 이 결과를 가를 때, 정렬·페이지(`Slice`·`findFirst`)·연관 경로(`WorkoutExerciseWorkoutDeletedAtIsNull`)를 쓸 때. `findByUserId` 같은 단순 조회는 컨텍스트 기동이 이미 검증한다.
  - `default` 메서드의 없으면 예외(`getXxx`·`verifyXxx`). 서비스 단위 테스트는 `findXxx` 만 스텁하므로, 실제로 비교·조회해서 던지는지는 여기서 본다.
- **걸러져야 할 행을 함께 심는다.** 결과 개수만 보지 않는다. 남의 것·지운 것·기간 밖·차단·비공개를 같이 넣고 빠지는지 본다.
- 경계값은 양쪽을 다 본다(KST 자정 직전·직후, 기준 시각과 같은 행).
- 정렬은 `containsExactly` 로 순서까지 본다. `createdAt` 은 저장 시각이라 저장 순서가 곧 정렬 순서다.

## 3. 네이밍 · 구조

- 클래스명: 단위·리포지토리 슬라이스 `{대상}Test`, 인수 `{기능}AcceptanceTest`(기능 시나리오가 아닌 컨텍스트 테스트는 `{대상}IntegrationTest`), 문서 `{대상}ApiDocumentTest`.
- **패키지는 프로덕션을 그대로 미러링한다.** 테스트는 대상 클래스와 같은 패키지에 둔다 — `unit`·`integration` 으로 먼저 가르지 않는다. 종류는 클래스 이름(`XxxTest`·`XxxIntegrationTest`)이 이미 말한다.
  - 대상 클래스가 있는 도메인의 계층 패키지에 둔다 — 엔티티는 `com.fitset.core.<도메인>.domain`, 서비스는 `.service`, 리포지토리는 `.repository`, 요청 record 는 `.dto`, 컨트롤러(인수·문서) 테스트는 `.controller`(`core.training.controller.WorkoutAcceptanceTest`). 관리자는 같은 모양으로 `com.fitset.admin.<도메인>.*`, 설정·인증·외부 연동 테스트는 `com.fitset.global.*`. 기능 이름으로 짓는 인수 테스트(`NicknameAvailabilityAcceptanceTest`)는 그 API 의 컨트롤러가 있는 도메인에 둔다
  - 앱과 관리자는 각각 `core.support`와 `admin.support`의 `AcceptanceTestSupport`를 사용한다. 문서는 `global.support.ApiDocumentTestSupport`에서 하나의 `@WebMvcTest` 컨텍스트와 JWT 설정을 공유한다.
- 앱 API 로 쓰고 관리자 API 로 읽는 식으로 두 진입점을 넘나드는 테스트는 만들지 않는다. 읽는 쪽 테스트가 리포지토리로 상태를 직접 심는다(`appConfigRepository.save(AppConfigFixture.config(...))`)
  - 픽스처: 도메인마다 `com.fitset.fixture.<도메인>` 한 곳 (§5)
- **클래스·메서드 이름은 영어, 사람이 읽는 설명은 `@DisplayName` 으로 한글.** 테스트 결과(IDE·Gradle 리포트)가 한글 문장으로 읽히도록 쓴다. 식별자에 한글·`_` 를 쓰지 않는다. 준비 헬퍼(`savedRoutine()`·`noRoutine()`·`exercisesExist()`)도 영어다.
- **인수 테스트는 `@Nested` 를 쓰지 않는다.** 클래스 `@DisplayName` 은 "~ 관련 기능", 메서드는 동사로 시작하는 영어(`createRoutine`·`createRoutineWithBlankName`), `@DisplayName` 은 사용자 시나리오 문장 "~한다"("루틴을 생성하면 201과 만들어진 식별자만 응답한다"). 메서드 하나가 시나리오 하나이고 given-when-then 이 한눈에 보여야 한다.
- **단위 테스트는 `@Nested` 를 쓴다.** 최상위 클래스 `@DisplayName` 은 대상 이름("루틴"·"루틴 서비스"·"루틴 리포지토리"·"루틴 생성 요청"), `@Nested` 는 메서드나 상황 단위로 "~할 때"·"~이면"(`CreateRoutine`·"루틴을 만들 때"), 테스트 메서드 `@DisplayName` 은 결과 "~한다"·"~예외가 발생한다"(`notFoundWhenMissing`·"존재하지 않는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생한다"). 결과 트리가 "루틴 서비스 → 루틴을 만들 때 → 같은 clientId 가 있으면 저장하지 않고 기존 id 를 돌려준다" 로 읽힌다.
  - 서비스 테스트는 공개 메서드 하나가 `@Nested` 하나이고, 그 메서드만 쓰는 준비 헬퍼(`savedRoutineWithSameClientId()`)와 요청 record 는 `@Nested` 안에 둔다. 여러 `@Nested` 가 쓰는 것만 클래스 필드·메서드로 올린다.
  - 그룹별 준비가 필요하면 해당 `@Nested` 안에 `@BeforeEach`. 중첩은 최대 2단계까지. 기본은 1단계이고, 같은 조건의 준비를 여러 테스트가 나눌 때만 "~이면" 2단계를 둔다.
- 본문은 **given-when-then** 세 구획으로 나눈다.
- 단언은 **AssertJ**(`assertThat`)로 통일한다. 예외는 `assertThatThrownBy`.

```java
@DisplayName("루틴 서비스")
class RoutineServiceTest {

    @Nested
    @DisplayName("루틴을 삭제할 때")
    class DeleteRoutine {

        @Test
        @DisplayName("존재하지 않는 루틴이면 ROUTINE_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() { ... }

        @Test
        @DisplayName("소유자가 아니면 ROUTINE_FORBIDDEN 예외가 발생한다")
        void forbiddenWhenNotOwner() { ... }

        @Test
        @DisplayName("소유자가 요청하면 루틴이 삭제되고 기록의 루틴 참조가 풀린다")
        void deletesAndUnlinksWorkouts() { ... }
    }
}
```

## 4. 공통 규칙

- 테스트는 **서로 독립**이어야 한다. 실행 순서·공유 상태에 의존하지 않는다(인수 테스트는 `@Transactional` 롤백 등으로 격리).
- 하나의 테스트는 **하나의 행위**를 검증한다. 여러 입력은 `@ParameterizedTest`로.
- 테스트 데이터는 팩토리 메서드/**픽스처**(§5)로 만들고, 매직값 대신 의도가 드러나는 값을 쓴다.
- 검증은 결과(상태·반환·예외) 중심. 구현 세부(호출 횟수 등)에 대한 과한 `verify`는 지양한다.
- **버그 수정 시 재현 테스트를 먼저** 추가하고 통과시키는 순서를 따른다.

## 5. 픽스처(Fixture)와 저장

반복되는 테스트 데이터는 픽스처로 모아 재사용한다. **엔티티를 만드는 일은 픽스처가, 저장은 리포지토리의 `save` 가 맡는다.**

- **위치**: 도메인마다 `com.fitset.fixture.<도메인>` 에 `XxxFixture` 하나. 요청 record(`benchWorkoutRequest`)와 저장 전 엔티티(`benchWorkoutEntity`)와 id 가 심긴 엔티티(`benchWorkout`)를 한 클래스가 만든다. 엔티티·리포지토리·서비스·인수·관리자 테스트가 같은 픽스처를 쓴다. 단위·인수 어느 쪽에서도 쓰므로 `unit`·`integration` 아래 두지 않는다.
- **`XxxFixture`는 저장하지 않는다.** `EntityManager`·리포지토리를 받지 않는다. 엔티티나 요청 record 를 만들어 돌려주므로 컨텍스트를 띄우지 않는 단위 테스트에서도 그대로 쓸 수 있다. 저장 전 엔티티를 돌려주는 메서드는 `xxxEntity`(`ExerciseFixture.benchPressEntity`·`RoutineFixture.chestTemplateEntity`)로 이름 짓는다.
- **시드는 리포지토리로 저장한다.** `UUID feedId = feedRepository.save(...).getId()`, `followRepository.save(new Follow(me, other))`. 타입이 맞지 않으면 컴파일러가 잡고, 엔티티·연관이 바뀌면 시드도 같이 따라온다. 테스트 본문에서 `em.persist(...)` 를 쓰지 않고, 저장만 하는 `XxxPersister` 도 두지 않는다.
- **저장할 리포지토리는 테스트 기반 클래스가 주입해 둔다.** `RepositoryTestSupport`(슬라이스)·`AcceptanceTestSupport`(앱·관리자 인수)가 시드에 쓰는 리포지토리를 `protected` 로 갖는다. 테스트 클래스가 같은 리포지토리를 다시 `@Autowired` 하지 않는다.
- **여러 애그리거트를 한 번에 심어야 하는 묶음만 기반 클래스의 헬퍼로 둔다.** 벤치프레스(장비·근육·종목·근육 매핑 `saveBenchPress()`)·기록과 피드(`saveBenchFeed(...)`)·심박 요약까지 붙은 기록(`saveBenchWorkoutWithHeartRate(...)`)처럼 매번 같은 순서로 여러 리포지토리에 저장하는 것들이다. 헬퍼도 리포지토리 `save` 만 부른다. 엔티티 하나는 테스트가 직접 저장한다.
- **생성은 프로덕션과 같은 길로.** 애그리거트는 요청 record 의 `toXxx(...)`(`CreateRoutineRequest.toRoutine(userId)`·`CreateWorkoutRequest.toWorkout(userId, clientId)`)나 루트의 `addXxx(...)` 로 만든다. 픽스처가 저장 순서를 따로 흉내 내면 프로덕션이 바뀔 때 조용히 어긋난다.
- **식별자는 영속화 시점에 생긴다.** DB 없이 도는 단위 테스트에서 엔티티의 `id` 는 비어 있다. id 로 맞물리는 테스트가 필요하면 **픽스처가 리플렉션으로 심고**(`MuscleCategoryFixture.chestEntity(id)`), 그 예외를 픽스처 한 곳에 가둔다. 테스트 본문에서 리플렉션을 쓰거나 엔티티를 목으로 흉내 내지 않는다. `save` 는 `id` 를 바로 채워 돌려준다.
- **`save` 는 flush 하지 않는다.** JPQL·파생 쿼리는 실행 전에 알아서 flush 하니 보통은 신경 쓰지 않는다. 다만 아래 두 경우는 테스트가 직접 맞춘다.
  - `em.clear()` 앞에는 `em.flush()` 를 둔다. 아니면 아직 DB 에 들어가지 않은 시드가 함께 버려진다.
  - 벌크 수정·삭제(`@Modifying`)를 부르는 API 를 호출한 뒤 결과를 다시 읽으면, 확인 전에 `em.clear()` 로 1차 캐시를 비운다. 벌크 쿼리는 영속성 컨텍스트를 거치지 않아, 테스트가 저장해 둔 엔티티가 바뀌기 전 값으로 남는다(알림 모두 읽기).
  - `@UpdateTimestamp`·`@CreationTimestamp` 값을 기준으로 쓰면 flush·clear 뒤 DB 에서 다시 읽어 쓴다. MySQL `datetime(6)` 이 마이크로초 아래를 반올림해 메모리 값과 달라질 수 있다.

```java
// 만들기만 — 단위·인수 공용
public final class WorkoutFixture {

    public static CreateWorkoutRequest benchWorkoutRequest(UUID routineId, UUID exerciseId) { ... }

    public static Workout benchWorkoutEntity(UUID userId, UUID routineId, UUID exerciseId) {
        return toWorkout(userId, benchWorkoutRequest(routineId, exerciseId));
    }
}
```

```java
// 단위 테스트 — DB 없이
Workout workout = WorkoutFixture.benchWorkoutEntity(userId, null, exerciseId);

// 인수 테스트 — 리포지토리로 저장
Exercise bench = saveBenchPress();
UUID workoutId = workoutRepository.save(WorkoutFixture.benchWorkoutEntity(ownerId, null, bench.getId())).getId();
followRepository.save(new Follow(ownerId, friendId));
```

```
src/test/java/com/fitset
├── core/support/
│   ├── AcceptanceTestSupport.java                   // @SpringBootTest 셋업·MockMvc·bearer·시드용 리포지토리·saveBenchPress
│   └── RepositoryTestSupport.java                   // JPA 슬라이스
├── global/support/
│   └── ApiDocumentTestSupport.java                  // 앱·관리자 공통 MVC 문서 테스트
├── core/training/
│   ├── controller/
│   │   ├── WorkoutAcceptanceTest.java               // 인수 — 컨트롤러와 같은 패키지, @Nested 없이 평평하게
│   │   └── WorkoutApiDocumentTest.java              // 문서
│   ├── dto/
│   │   └── CreateWorkoutRequestTest.java            // 요청 계약
│   ├── service/
│   │   └── WorkoutServiceTest.java                  // 서비스 단위 — 목 + 흐름 분기, API 마다 @Nested("~할 때")
│   ├── domain/
│   │   └── WorkoutExerciseSetTest.java              // 엔티티 단위(1RM 환산)
│   └── repository/
│       └── WorkoutRepositoryTest.java               // 리포지토리 슬라이스(@DataJpaTest)
├── admin/                                           // 관리자 — support/ 와 <도메인>/controller·service·domain·repository·dto
├── fixture/training/
│   └── WorkoutFixture.java                          // 요청 record·엔티티를 만드는 픽스처 — EntityManager·리포지토리를 받지 않는다
└── global/security/token/
    └── JwtProviderTest.java                         // 설정·인증·외부 연동 단위
```

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration` 으로 먼저 나누지 않는다 — 종류는 클래스 이름(`XxxTest`·`XxxAcceptanceTest`)이 이미 말해준다. 픽스처만 도메인별 `fixture/` 에 따로 모인다.

**요청 계약도 테스트한다.** 비었는지 검사는 요청 record 의 애너테이션에 있으므로, `XxxRequestTest` 가 `Validator` 로 그 계약이 실제로 거르는지 확인한다. 값 범위·개수 규칙은 엔티티 생성자에 있으니 `XxxTest`(도메인)가 덮는다. 메시지 보간은 확인 대상이 아니라 EL 구현 없이 `ParameterMessageInterpolator` 로 돌린다.

## 6. 문서 테스트 (API Document)

API 스펙(Swagger UI 가 보여 주는 OpenAPI 3)은 **문서 테스트가 만든다.** 컨트롤러·`Request`·`Response` 에 스웨거 애너테이션을 달지 않는다.

- Spring REST Docs + `restdocs-api-spec`. 테스트가 실제 요청·응답을 적어 둔 필드 목록과 대조하고, 통과하면 스니펫을 남긴다. 적지 않은 필드가 응답에 있거나 적은 필드가 없으면 **테스트가 실패한다** — 스펙이 코드와 어긋날 수 없다.
- 컨트롤러 하나에 `{대상}ApiDocumentTest` 하나, 컨트롤러와 같은 패키지. `ApiDocumentTestSupport` 를 상속한다(컨트롤러가 주입하는 `{대상}Service` `@MockitoBean`, `bearer()`, `document(...)`). 서비스를 목으로 세우고 `given(routineService.getRoutine(LOGIN_USER_ID, ROUTINE_ID)).willReturn(response)` 으로 응답을 준다. 본문을 받는 API 는 `any()` 로 스텁한다 — 문서 테스트는 JSON 문자열로 요청하므로 record 를 같이 만들어 맞추지 않는다. DB 흐름은 검증하지 않는다 — 그건 인수 테스트 몫이다.
- 엔드포인트 하나에 성공 케이스 하나. 메서드명은 컨트롤러 메서드와 같은 영어(`getRoutine`), `@DisplayName` 은 동작 이름("루틴 상세 조회"), 클래스 `@DisplayName` 은 "~ API 문서", 스니펫 식별자는 영문 kebab-case(`routine-detail`).
- 태그·요약·설명·필드 설명은 한글로 `ResourceSnippetParameters` 에 적는다. 요청·응답·경로·쿼리 파라미터를 빠짐없이 적고, null 이거나 생략할 수 있는 것은 `.optional()`.
- 경로 파라미터는 `RestDocumentationRequestBuilders` 로 요청해야 잡힌다. 숫자·불리언 파라미터는 `ResourceDocumentation.parameterWithName(...).type(SimpleType.XXX)`.

```java
@DisplayName("루틴 API 문서")
class RoutineApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    @DisplayName("루틴 상세 조회")
    void getRoutine() throws Exception {
        given(routineService.getRoutine(LOGIN_USER_ID, ROUTINE_ID))
                .willReturn(new RoutineDetailResponse(ROUTINE_ID, "가슴·삼두 루틴 A", false, List.of(...)));

        mockMvc.perform(get("/api/v1/routines/{routineId}", ROUTINE_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("routine-detail", ResourceSnippetParameters.builder()
                        .tag("루틴")
                        .summary("루틴 상세 조회")
                        .pathParameters(parameterWithName("routineId").description("루틴 ID"))
                        .responseFields(
                                fieldWithPath("id").type(STRING).description("루틴 ID"),
                                fieldWithPath("exercises[].sets[].defaultWeight").type(NUMBER).description("목표 무게(kg)"))
                        .build()));
    }
}
```

**스펙은 커밋하지 않는다.** `./gradlew openapi3` 가 스니펫을 모아 `build/api-spec/openapi3.yaml` 을 만들고, `bootJar` 가 이를 jar 의 `static/api/docs/` 에 담는다(`bootJar` → `openapi3` → `test`). CD 가 GitHub Actions 에서 `bootJar` 로 jar 를 만들고 이미지는 그 jar 만 복사하므로, 배포본의 스펙은 항상 그 커밋의 문서 테스트 결과다. API 를 바꾸면 문서 테스트만 고치면 된다.
