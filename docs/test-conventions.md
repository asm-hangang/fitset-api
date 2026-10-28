# FitSet 테스트 코드 컨벤션

> 스택: JUnit 5 · AssertJ · Mockito · Spring Boot Test (`spring-boot-starter-test`)
> 테스트는 **단위 테스트**와 **통합 테스트** 두 종류로 검증한다. 로직은 빠른 단위 테스트로 두껍게, 흐름은 통합 테스트로 얇게 검증한다.
> 여기에 API 문서를 만드는 **문서 테스트**(§6)를 따로 둔다 — 검증이 아니라 스펙 생성이 목적이다.

## 1. 단위 테스트 (Unit)

스프링 컨텍스트를 띄우지 않는 빠른 테스트. **규칙·흐름·조립**을 검증한다.

- **Domain(엔티티)** — 불변식·상태 전이·규칙 위반 예외를 검증한다. 생성자가 막는 것(`verifyPeriod`, 종목 개수·값 범위), 소유권(`verifyOwner`), 계산(1RM 환산)이 대상이다.
- **Request(요청 record)** — 요청 계약(§5 끝)을 검증한다. 비었는지(`@NotBlank`·`@NotNull`)만 본다 — 값 범위·개수는 도메인 몫이다.
- **UseCase** — `@ExtendWith(MockitoExtension.class)` + `@Mock` **리포지토리·서비스·클라이언트** + `@InjectMocks` 유스케이스. 검증 대상은 **흐름의 분기**(소유권·존재 확인·중복 방지·조건부 저장·이벤트 발행)와 **`Output` 조립**(카운트·좋아요 여부·프로필이 제자리에 붙는지, 순번·`hasNext`)이다. 공유 규칙(`XxxService`)은 목으로 세운다 — 그 규칙 자체는 `XxxServiceTest` 가 덮는다. 대상이 리포지토리 `default` 메서드(`getById` 등)를 부르면 그 리포지토리 목만 `@Mock(answer = Answers.CALLS_REAL_METHODS)` 로 세운다 — `findById` 스텁이 그대로 쓰이고, 없을 때의 `NOT_FOUND` 도 실제 `default` 메서드를 거쳐 검증된다.
- DB·웹 등 외부 의존은 목으로 대체한다. 실제 컨텍스트를 로드하지 않는다.

**유스케이스마다 `XxxUseCaseTest` 를 하나씩 둔다.** 분기가 있으면 분기마다 테스트 하나(성공 + 각 실패), 조회만 하고 조립하는 유스케이스는 빈 목록·조인 결과·페이지 전달 같은 성공 경로 한두 개로 얇게 덮는다. `Input`·`Output` 은 메서드가 없어 따로 테스트하지 않는다 — 조립은 `execute()` 를 거쳐 덮는다. 계산 하나만 복잡하면 그 계산을 담은 유스케이스의 package-private static 메서드를 직접 불러 검증해도 된다(`GetSocialProfileUseCaseTest` 의 `weeklyStreak`).

- 의존이 전부 빈이면 `@InjectMocks`. 설정 record(`ConsentProperties`)처럼 목이 아닌 값이 생성자에 들어가면 `@BeforeEach` 에서 직접 `new` 한다.
- 엔티티 식별자는 영속화 시점에 생기므로(§5) 필요하면 `ReflectionTestUtils.setField(entity, "id", id)` 로 심거나, 픽스처가 id 를 심어 주는 메서드(`MuscleCategoryFixture.chestEntity(id)`)를 쓴다.
- 페이지는 `new SliceImpl<>(items, pageable, hasNext)` 로 돌려준다.
- `verify` 는 결과가 부작용일 때만 — 저장했다/안 했다, 삭제했다/안 했다, 이벤트를 발행했다. 호출 횟수를 세지 않는다.
- 불필요 스텁 경고(`UnnecessaryStubbingException`)는 그 스텁을 지워서 없앤다. `Strictness.LENIENT` 는 공통 `@BeforeEach` 스텁이 일부 테스트에서만 쓰일 때만 켠다.

```java
// Domain
class WorkoutTest {

    @Nested
    class 사용자는_본인_운동_기록만_볼_수_있다 {

        @Test
        void 소유자가_아니면_WORKOUT_FORBIDDEN_예외() {
            // given
            Workout workout = CreateWorkoutMapper.toWorkout(
                    WorkoutFixture.benchWorkoutRequest(null, UUID.randomUUID()).toInput(UUID.randomUUID()));

            // when & then
            assertThatThrownBy(() -> workout.verifyOwner(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_FORBIDDEN);
        }
    }
}

// UseCase — 목으로 세우는 것은 리포지토리·서비스·클라이언트다
@ExtendWith(MockitoExtension.class)
class CreateRoutineUseCaseTest {

    @Mock RoutineRepository routineRepository;
    @Mock ExerciseRepository exerciseRepository;
    @InjectMocks CreateRoutineUseCase createRoutineUseCase;

    private final UUID owner = UUID.randomUUID();
    private final UUID benchPressId = UUID.randomUUID();
    private final CreateRoutineUseCase.Input input =
            RoutineFixture.chestTemplateRequest(benchPressId).toInput(owner);

    @Nested
    class 앱이_같은_루틴을_다시_보내도_하나만_만들어진다 {

        @Test
        void 같은_clientId_가_이미_있으면_저장하지_않고_그_id_를_돌려준다() {
            // given
            Routine created = CreateRoutineMapper.toRoutine(input);
            ReflectionTestUtils.setField(created, "id", UUID.randomUUID());
            given(routineRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.of(created));

            // when
            CreateRoutineUseCase.Output output = createRoutineUseCase.execute(input);

            // then
            assertThat(output.routineId()).isEqualTo(created.getId());
            verify(routineRepository, never()).save(any());
        }

        @Test
        void 처음_보는_clientId_면_종목을_확인하고_저장한다() {
            given(routineRepository.findByUserIdAndClientId(owner, input.clientId())).willReturn(Optional.empty());
            given(routineRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));

            createRoutineUseCase.execute(input);

            verify(exerciseRepository).verifyAllExistByIdIn(Set.of(benchPressId));
            verify(routineRepository).save(any(Routine.class));
        }
    }
}
```

## 2. 통합 테스트 (Integration)

`@SpringBootTest`로 실제 컨텍스트를 띄워 **Controller → UseCase → (Service) → Repository → DB 흐름**을 검증한다.

- `@SpringBootTest` + `@AutoConfigureMockMvc` + `MockMvc`로 HTTP 진입점부터 끝까지 확인한다.
- 검증할 것: 요청 매핑·검증 실패(`400 INVALID_REQUEST`)·응답 포맷·상태 코드, 그리고 DB에 실제 반영되는지.
- 모든 경우를 통합으로 덮지 않는다. **핵심 성공 경로와 주요 실패 케이스**만 최소한으로.
- DB 는 H2 임베디드로 돈다(`fitset-api/src/test/resources/application.yaml`, `ddl-auto: create-drop`). 프로덕션은 MySQL 이므로, H2 가 흉내 내지 못하는 기능에 의존하는 쿼리가 생기면 Testcontainers 도입을 검토한다(별도 합의).

```java
@SpringBootTest
@AutoConfigureMockMvc
class ExerciseApiIntegrationTest {

    @Autowired MockMvc mockMvc;

    @Nested
    class 사용자는_종목_목록을_조회할_수_있다 {

        @Test
        void 조회에_성공하면_200과_목록_응답() throws Exception {
            mockMvc.perform(get("/api/v1/exercises"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray());
        }
    }
}
```

## 3. 네이밍 · 구조

- 클래스명: 단위 `{대상}Test`, 통합 `{대상}IntegrationTest`, 문서 `{대상}ApiDocumentTest`.
- **패키지는 프로덕션을 그대로 미러링한다.** 테스트는 대상 클래스와 같은 패키지에 둔다 — `unit`·`integration` 으로 먼저 가르지 않는다. 종류는 클래스 이름(`XxxTest`·`XxxIntegrationTest`)이 이미 말한다.
  - 단위·통합: 엔티티·리포지토리는 `com.fitset.core.domain.<feature>[.<하위 패키지>]`(`social.feed`), 나머지는 프로덕션 패키지 그대로 — 앱 모듈 유스케이스는 `com.fitset.api.<feature>`(하위 패키지가 있으면 `com.fitset.api.social.feed`), 서비스·컨트롤러는 그 아래 `service`·`controller`, 관리자 모듈은 `com.fitset.admin.<feature>.<계층>`
  - 모듈도 대상 클래스를 따른다. 엔티티 단위 테스트는 `fitset-core:domain`, infra 단위 테스트는 `fitset-core:infra`, 컨텍스트를 띄우는 통합·문서 테스트는 그 API 가 사는 실행 모듈(`fitset-api`·`fitset-admin`)에 둔다. 두 실행 모듈은 각자 `ApiIntegrationTestSupport`·`ApiDocumentTestSupport` 를 갖는다
- 앱 API 로 쓰고 관리자 API 로 읽는 식으로 두 실행 모듈을 넘나드는 테스트는 만들 수 없다. 읽는 쪽 테스트가 퍼시스터로 상태를 직접 심는다(`AppConfigPersister`)
  - 픽스처: 엔티티만 만들면 `com.fitset.core.domain.fixture.<feature>`, 요청 record·유스케이스를 쓰면 `com.fitset.api.fixture.<feature>` (§5)
- **`@DisplayName`은 쓰지 않는다.** 대신 **메서드명·중첩 클래스명을 한글**로 적어 의도를 드러낸다(공백 대신 `_`).
- **`@Nested`로 유저스토리를 묶는다.** 중첩 클래스명은 `사용자는_..._할_수_있다`, 그 하위 `@Test`는 각 케이스(성공·실패)를 한글 메서드명으로 둔다.
- 테스트 메서드명은 **조건과 기대결과**가 드러나게: `존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외`.
- 본문은 **given-when-then** 세 구획으로 나눈다.
- 단언은 **AssertJ**(`assertThat`)로 통일한다. 예외는 `assertThatThrownBy`.

```java
class DeleteRoutineUseCaseTest {

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() { ... }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() { ... }

        @Test
        void 소유자가_요청하면_루틴이_삭제되고_기록의_루틴_참조가_풀린다() { ... }
    }
}
```

## 4. 공통 규칙

- 테스트는 **서로 독립**이어야 한다. 실행 순서·공유 상태에 의존하지 않는다(통합 테스트는 `@Transactional` 롤백 등으로 격리).
- 하나의 테스트는 **하나의 행위**를 검증한다. 여러 입력은 `@ParameterizedTest`로.
- 테스트 데이터는 팩토리 메서드/**픽스처**(§5)로 만들고, 매직값 대신 의도가 드러나는 값을 쓴다.
- 검증은 결과(상태·반환·예외) 중심. 구현 세부(호출 횟수 등)에 대한 과한 `verify`는 지양한다.
- **버그 수정 시 재현 테스트를 먼저** 추가하고 통과시키는 순서를 따른다.

## 5. 픽스처(Fixture)와 퍼시스터(Persister)

반복되는 테스트 데이터는 픽스처로 모아 재사용한다. **객체 생성과 저장은 클래스를 나눈다.**

- **위치**: 엔티티만 만드는 픽스처는 `fitset-core:domain` 의 `testFixtures` 소스셋(`com.fitset.core.domain.fixture.<도메인>`)에, 요청 record·유스케이스를 쓰는 픽스처는 그 실행 모듈의 `src/test`(`com.fitset.api.fixture.<도메인>`·`com.fitset.admin.fixture.<도메인>`)에 둔다. core 모듈은 실행 모듈의 클래스를, 실행 모듈은 서로의 클래스를 볼 수 없어서다. `fitset-admin` 픽스처는 앱의 요청 record 대신 엔티티 생성자와 루트의 `addXxx(...)` 로 같은 상태를 만든다. 단위·통합 어느 쪽에서도 쓰므로 `unit`·`integration` 아래 두지 않는다.
- **`fitset-api` 테스트는 `testFixtures(project(':fitset-core:domain'))` 로 엔티티 픽스처를 함께 쓴다.** 같은 픽스처를 두 소스셋에 복사하지 않는다.
- **`XxxFixture`는 저장하지 않는다.** `EntityManager`를 받지 않는다. 엔티티나 요청 record 를 만들어 돌려주므로 컨텍스트를 띄우지 않는 단위 테스트에서도 그대로 쓸 수 있다.
- **저장은 `XxxPersister`가 전담한다.** `EntityManager`를 받아 `persistXxx(...)`로 저장하고, 심은 **엔티티나 식별자**를 돌려준다. 연관 엔티티·`flush`·`clear`는 전부 여기 모은다.
- **시그니처로 구분한다.** `EntityManager`가 있으면 저장, 없으면 만들기만 한다.
- **생성은 프로덕션과 같은 길로.** 애그리거트는 요청 record 의 `toInput(...)` → 유스케이스 매퍼의 `toXxx(input)`(`CreateWorkoutMapper.toWorkout`)나 루트의 `addXxx(...)` 로 만든다. 픽스처가 저장 순서를 따로 흉내 내면 프로덕션이 바뀔 때 조용히 어긋난다.
- **식별자는 영속화 시점에 생긴다.** DB 없이 도는 단위 테스트에서 엔티티의 `id` 는 비어 있다. id 로 맞물리는 테스트가 필요하면 **픽스처가 리플렉션으로 심고**(`MuscleCategoryFixture.chestEntity(id)`), 그 예외를 픽스처 한 곳에 가둔다 — 테스트 본문에서 리플렉션을 쓰거나 엔티티를 목으로 흉내 내지 않는다.
- **통합 테스트의 시드는 퍼시스터로.** 테스트 본문에서 `em.persist(...)`를 나열하지 않는다.

리포지토리로 저장하지 않고 `Persister`를 두는 이유는, 이 프로젝트가 Spring Data 마커 `Repository`를 쓰고 필요한 메서드만 직접 선언하기 때문이다. 종목·장비·근육 리포지토리의 `save`는 관리자 수정 유스케이스가 쓰는 것이지 테스트용이 아니다 — 테스트 때문에 프로덕션 리포지토리에 메서드를 뚫지 않는다.

```java
// 만들기만 — 단위·통합 공용
public final class WorkoutFixture {

    public static CreateWorkoutRequest benchWorkoutRequest(UUID routineId, UUID exerciseId) { ... }
}

// 저장 전담 — 통합 테스트 전용. 프로덕션과 같은 길로 만든다
public final class WorkoutPersister {

    public static UUID persistBenchWorkoutAt(EntityManager em, UUID userId, ... ) {
        Workout workout = CreateWorkoutMapper.toWorkout(WorkoutFixture
                .benchWorkoutRequest(routineId, exercise.getId(), startedAt, endedAt)
                .toInput(userId));
        em.persist(workout);
        em.flush();
        em.clear();

        return workout.getId();
    }
}
```

```java
// 단위 테스트 — DB 없이
Workout workout = CreateWorkoutMapper.toWorkout(WorkoutFixture.benchWorkoutRequest(null, exerciseId).toInput(userId));

// 통합 테스트 — 저장이 필요할 때
UUID workoutId = WorkoutPersister.persistBenchWorkout(em, ownerId, bench);
```

```
fitset-core/domain/src/
├── test/java/com/fitset/core/domain/workout/
│   └── WorkoutExerciseSetTest.java              // 엔티티 단위(1RM 환산)
└── testFixtures/java/com/fitset/core/domain/fixture/  // 엔티티만 만드는 픽스처 — 실행 모듈 테스트도 쓴다
    └── exercise/
        ├── ExerciseFixture.java                 // 만들기만 — EntityManager 를 받지 않는다
        └── ExercisePersister.java               // 저장 전담 (통합 전용)

fitset-api/src/test/java/com/fitset/api/
├── ApiIntegrationTestSupport.java               // @SpringBootTest 셋업·MockMvc·bearer
├── ApiDocumentTestSupport.java                  // 문서 테스트 셋업 — 모든 유스케이스 @MockitoBean
├── workout/                                     // 대상 클래스와 같은 패키지
│   ├── CreateWorkoutUseCaseTest.java            // 유스케이스 단위 — 목 + 흐름 분기
│   └── controller/
│       ├── dto/
│       │   └── CreateWorkoutRequestTest.java    // 요청 계약
│       ├── WorkoutApiIntegrationTest.java       // 통합
│       └── WorkoutApiDocumentTest.java          // 문서
└── fixture/                                     // 요청 record·유스케이스를 쓰는 픽스처
    └── workout/
        ├── WorkoutFixture.java
        └── WorkoutPersister.java
```

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration` 으로 먼저 나누지 않는다 — 종류는 클래스 이름(`XxxTest`·`XxxApiIntegrationTest`)이 이미 말해준다. 픽스처만 도메인별 `fixture/` 에 따로 모인다.

**요청 계약도 테스트한다.** 비었는지 검사는 요청 record 의 애너테이션에 있으므로, `XxxRequestTest` 가 `Validator` 로 그 계약이 실제로 거르는지 확인한다. 값 범위·개수 규칙은 엔티티 생성자에 있으니 `XxxTest`(도메인)가 덮는다. 메시지 보간은 확인 대상이 아니라 EL 구현 없이 `ParameterMessageInterpolator` 로 돌린다.

## 6. 문서 테스트 (API Document)

API 스펙(Swagger UI 가 보여 주는 OpenAPI 3)은 **문서 테스트가 만든다.** 컨트롤러·요청 record·`Output` 에 스웨거 애너테이션을 달지 않는다.

- Spring REST Docs + `restdocs-api-spec`. 테스트가 실제 요청·응답을 적어 둔 필드 목록과 대조하고, 통과하면 스니펫을 남긴다. 적지 않은 필드가 응답에 있거나 적은 필드가 없으면 **테스트가 실패한다** — 스펙이 코드와 어긋날 수 없다.
- 컨트롤러 하나에 `{대상}ApiDocumentTest` 하나, 컨트롤러와 같은 패키지. `ApiDocumentTestSupport` 를 상속한다(모든 유스케이스 `@MockitoBean`, `bearer()`, `document(...)`). 유스케이스를 목으로 세우고 `given(xxxUseCase.execute(input)).willReturn(output)` 으로 응답을 준다. DB 흐름은 검증하지 않는다 — 그건 통합 테스트 몫이다.
- 엔드포인트 하나에 성공 케이스 하나. 메서드명은 동작 이름(`루틴_상세_조회`), 스니펫 식별자는 영문 kebab-case(`routine-detail`).
- 태그·요약·설명·필드 설명은 한글로 `ResourceSnippetParameters` 에 적는다. 요청·응답·경로·쿼리 파라미터를 빠짐없이 적고, null 이거나 생략할 수 있는 것은 `.optional()`.
- 경로 파라미터는 `RestDocumentationRequestBuilders` 로 요청해야 잡힌다. 숫자·불리언 파라미터는 `ResourceDocumentation.parameterWithName(...).type(SimpleType.XXX)`.

```java
class RoutineApiDocumentTest extends ApiDocumentTestSupport {

    @Test
    void 루틴_상세_조회() throws Exception {
        given(getRoutineUseCase.execute(new GetRoutineUseCase.Input(LOGIN_USER_ID, ROUTINE_ID)))
                .willReturn(new GetRoutineUseCase.Output(ROUTINE_ID, "가슴·삼두 루틴 A", false, List.of(...)));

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
