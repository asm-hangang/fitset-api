# FitSet 테스트 코드 컨벤션

> 스택: JUnit 5 · AssertJ · Mockito · Spring Boot Test (`spring-boot-starter-test`)
> 테스트는 **단위 테스트**와 **통합 테스트** 두 종류만 둔다. 로직은 빠른 단위 테스트로 두껍게, 흐름은 통합 테스트로 얇게 검증한다.

## 1. 단위 테스트 (Unit)

스프링 컨텍스트를 띄우지 않는 빠른 테스트. **Domain·Service의 로직**을 검증한다.

- **Domain** — 순수 객체 테스트. 불변식·상태 전이·규칙 위반 예외를 검증한다.
- **Service** — `@ExtendWith(MockitoExtension.class)` + `@Mock` Repository + `@InjectMocks` Service. Repository는 목킹하고, **유스케이스 흐름·예외 변환**을 검증한다(존재하지 않는 리소스 → `자원_NOT_FOUND` 등).
- DB·웹 등 외부 의존은 목으로 대체한다. 실제 컨텍스트를 로드하지 않는다.

```java
// Domain
class RoutineTest {

    @Nested
    class 사용자는_루틴_이름을_수정할_수_있다 {

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() {
            // given
            Routine routine = Routine.create(UUID.randomUUID(), "가슴 루틴");

            // when & then
            assertThatThrownBy(() -> routine.rename(UUID.randomUUID(), "등 루틴"))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.ROUTINE_FORBIDDEN);
        }
    }
}

// Service
@ExtendWith(MockitoExtension.class)
class RoutineCommandServiceTest {

    @Mock RoutineRepository routineRepository;
    @InjectMocks RoutineCommandService service;

    @Nested
    class 사용자는_루틴_이름을_수정할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() {
            // given
            given(routineRepository.findById(any())).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() ->
                    service.rename(UUID.randomUUID(), UUID.randomUUID(), new RenameRoutineRequest("x")))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
```

## 2. 통합 테스트 (Integration)

`@SpringBootTest`로 실제 컨텍스트를 띄워 **Controller → Service → Repository → DB 흐름**을 검증한다.

- `@SpringBootTest` + `@AutoConfigureMockMvc` + `MockMvc`로 HTTP 진입점부터 끝까지 확인한다.
- 검증할 것: 요청 매핑·검증 실패(`400 INVALID_REQUEST`)·응답 포맷(`traceId`·`data`/`error`)·상태 코드, 그리고 DB에 실제 반영되는지.
- 모든 경우를 통합으로 덮지 않는다. **핵심 성공 경로와 주요 실패 케이스**만 최소한으로.
- DB는 임베디드로 기본 구성하고, 실제 DB(PostgreSQL) 의존 기능은 Testcontainers 도입을 검토한다(별도 합의).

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
                    .andExpect(jsonPath("$.traceId").exists())
                    .andExpect(jsonPath("$.data.items").isArray());
        }
    }
}
```

## 3. 네이밍 · 구조

- 클래스명: 단위 `{대상}Test`, 통합 `{대상}IntegrationTest`.
- **패키지는 `테스트종류 → 도메인 → 계층` 순으로 나눈다.** 최상위를 `unit`·`integration`·`fixture`로 가르고, 그 아래 도메인(`exercise` 등), 단위는 다시 계층(`domain`·`service`)으로 둔다. 프로덕션 패키지를 그대로 미러링하지 않는다.
  - 단위: `com.fitset.unit.<도메인>.domain` / `com.fitset.unit.<도메인>.service`
  - 통합: `com.fitset.integration.<도메인>`
  - 픽스처: `com.fitset.fixture.<도메인>` (§5)
- **`@DisplayName`은 쓰지 않는다.** 대신 **메서드명·중첩 클래스명을 한글**로 적어 의도를 드러낸다(공백 대신 `_`).
- **`@Nested`로 유저스토리를 묶는다.** 중첩 클래스명은 `사용자는_..._할_수_있다`, 그 하위 `@Test`는 각 케이스(성공·실패)를 한글 메서드명으로 둔다.
- 테스트 메서드명은 **조건과 기대결과**가 드러나게: `존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외`.
- 본문은 **given-when-then** 세 구획으로 나눈다.
- 단언은 **AssertJ**(`assertThat`)로 통일한다. 예외는 `assertThatThrownBy`.

```java
class RoutineCommandServiceTest {

    @Nested
    class 사용자는_루틴을_삭제할_수_있다 {

        @Test
        void 존재하지_않는_루틴이면_ROUTINE_NOT_FOUND_예외() { ... }

        @Test
        void 소유자가_아니면_ROUTINE_FORBIDDEN_예외() { ... }

        @Test
        void 소유자가_요청하면_루틴이_삭제된다() { ... }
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

- **위치**: 둘 다 `com.fitset.fixture.<도메인>` 패키지에 둔다. 단위·통합 어느 쪽에서도 쓰므로 `unit`·`integration` 아래 두지 않는다.
- **소스셋은 갈라 둔다.** `XxxFixture`는 `fitset-core`의 `testFixtures`에, `XxxPersister`는 `fitset-api`의 `test`에 산다. 영속이 필요한 쪽은 통합 테스트뿐이라, 픽스처 소스셋이 JPA를 의존하지 않게 하려는 것이다.
- **`XxxFixture`는 순수 객체만 만든다.** `EntityManager`를 받지 않으며 DB를 건드리지 않는다. 그래야 컨텍스트를 띄우지 않는 단위 테스트에서도 그대로 쓸 수 있다.
- **저장은 `XxxPersister`가 전담한다.** 도메인당 하나를 두고 `EntityManager`를 받아 `persistXxx(...)`로 저장한다. 연관 엔티티·`flush`·`clear`처럼 영속성 컨텍스트가 있어야 하는 일은 전부 여기 모은다.
- **시그니처로 구분한다.** `EntityManager`가 있으면 저장, 없으면 순수 객체다. 호출부만 보고 DB 접근 여부를 알 수 있어야 한다.
- **생성은 도메인 팩토리로.** 엔티티는 `Xxx.create(...)` 정적 팩토리로 만든다. private 필드를 리플렉션으로 직접 채우지 않는다(도메인 불변식을 우회하지 않는다).
- **통합 테스트의 시드는 퍼시스터로.** 테스트 본문에서 `em.persist(...)`를 나열하지 않는다.

리포지토리로 저장하지 않고 `Persister`를 두는 이유는, 이 프로젝트가 Spring Data 마커 `Repository`를 쓰고 필요한 메서드만 직접 선언하기 때문이다. 읽기 전용인 `Exercise`·`Equipment`·`Muscle` 리포지토리에는 `save`가 없고, 테스트 때문에 프로덕션 리포지토리에 `save`를 뚫지 않는다.

```java
// 순수 객체 — 단위·통합 공용
public final class ExerciseFixture {

    public static Exercise benchPress() {
        return benchPress(EquipmentFixture.barbell());
    }
}

// 저장 전담 — 통합 테스트 전용
public final class ExercisePersister {

    public static Exercise persistBenchPress(EntityManager em) {
        Equipment barbell = EquipmentFixture.barbell();
        Muscle chest = MuscleFixture.chest();
        em.persist(barbell);
        em.persist(chest);

        Exercise exercise = ExerciseFixture.benchPress(barbell);
        em.persist(exercise);
        em.persist(ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY));

        em.flush();
        em.clear();
        return exercise;
    }
}
```

```java
// 단위 테스트 — DB 없이
given(exerciseQueryService.getExerciseEntity(any())).willReturn(ExerciseFixture.benchPress());

// 통합 테스트 — 저장이 필요할 때
Exercise bench = ExercisePersister.persistBenchPress(em);
```

```
fitset-core/src/test/java/com/fitset/
├── exercise/                                // 대상 클래스와 같은 패키지
│   ├── ExerciseTest.java                    // 도메인 단위(불변식·팩토리)
│   ├── ExerciseQueryServiceTest.java        // 서비스 단위
│   ├── ExerciseReaderTest.java              // 구현 계층 단위
│   └── equipment/
│       └── EquipmentQueryServiceTest.java
└── architecture/                            // 계층 규칙 (ArchUnit)
    └── LayerRuleTest.java

fitset-core/src/testFixtures/java/com/fitset/
└── fixture/                                 // 단위·통합이 공유 (java-test-fixtures)
    └── exercise/
        └── ExerciseFixture.java             // 순수 객체 — JPA 를 모른다

fitset-api/src/test/java/com/fitset/
├── ApiIntegrationTestSupport.java           // @SpringBootTest 셋업·MockMvc·bearer
├── fixture/
│   └── exercise/
│       └── ExercisePersister.java           // 저장 전담 (통합 전용)
├── exercise/
│   └── ExerciseApiIntegrationTest.java      // 통합
└── architecture/
    └── ControllerRuleTest.java
```

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration` 으로 먼저 나누지 않는다 — 그건 계층을 패키지로 나누던 것과 같은 실수이고, 종류는 클래스 이름(`XxxTest`·`XxxApiIntegrationTest`)이 이미 말해준다. 어느 모듈에 있는지가 곧 단위/통합의 구분이기도 하다. 픽스처만 `testFixtures` 소스셋이라 따로 산다.

**요청 계약도 테스트한다.** 빈 값·범위·개수 규칙이 도메인이 아니라 요청 DTO 의 애너테이션에 있으므로, `XxxRequestTest` 가 `Validator` 로 그 계약이 실제로 거르는지 확인한다. 메시지 보간은 확인 대상이 아니라 EL 구현 없이 `ParameterMessageInterpolator` 로 돌린다.


