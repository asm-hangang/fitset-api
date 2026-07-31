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

## 5. 픽스처(Fixture)

반복되는 테스트 데이터는 픽스처로 모아 재사용한다.

- **위치**: `com.fitset.fixture.<도메인>` 패키지에 `XxxFixture`로 둔다. 단위·통합 어느 쪽에서도 쓰므로 `unit`·`integration` 아래 두지 않는다.
- **생성은 도메인 팩토리로.** 엔티티는 `Xxx.create(...)` 정적 팩토리로 만든다. private 필드를 리플렉션으로 직접 채우지 않는다(도메인 불변식을 우회하지 않는다).
- **인메모리와 영속화를 구분한다.** 순수 객체가 필요하면 엔티티를 그대로 반환하고, DB가 필요하면 `persistXxx(EntityManager)`처럼 연관까지 영속화한 뒤 반환한다.
- **통합 테스트의 시드는 픽스처로.** 테스트 본문에서 `em.persist(...)`를 나열하지 말고 픽스처 메서드를 호출한다.

```
src/test/java/com/fitset/
├── unit/
│   └── exercise/
│       ├── domain/
│       │   └── ExerciseTest.java            // 도메인 단위(불변식·팩토리)
│       └── service/
│           └── ExerciseQueryServiceTest.java // 서비스 단위
├── integration/
│   └── exercise/
│       └── ExerciseApiIntegrationTest.java  // 통합
└── fixture/
    └── exercise/
        └── ExerciseFixture.java             // 공용 픽스처
```

```java
public final class ExerciseFixture {

    private ExerciseFixture() {}

    // 연관(장비·근육)까지 영속화하고 clear 후 반환
    public static Exercise persistBenchPress(EntityManager em) {
        Equipment barbell = Equipment.create("barbell", "바벨");
        Muscle chest = Muscle.create("chest", "가슴");
        em.persist(barbell);
        em.persist(chest);

        Exercise exercise = Exercise.create("바벨 벤치프레스", "barbell-bench-press",
                Difficulty.INTERMEDIATE, barbell, List.of(new Instruction(1, "...")));
        em.persist(exercise);
        em.persist(ExerciseMuscle.create(exercise, chest, MuscleRole.PRIMARY));

        em.flush();
        em.clear();
        return exercise;
    }
}
```
