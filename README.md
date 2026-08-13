# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 멀티모듈** · base package `com.fitset`

---

## 1. 모듈 구조

기술을 모듈로 격리한다. **도메인 코어는 자신을 구현하는 모듈을 모른다.**

```mermaid
graph TD;
    api["fitset-api<br/>실행 모듈<br/>Controller · 웹 · 기동 설정"];
    core["fitset-core<br/>도메인 · 비즈니스<br/>엔티티 · Service · 포트(인터페이스)"];
    token["modules:support-token<br/>JWT 발급·검증<br/>jjwt 를 가둔다"];
    oauth["modules:client-oauth<br/>카카오·구글 사용자 조회<br/>HTTP 클라이언트를 가둔다"];
    api -->|implementation| core;
    api -.->|runtimeOnly| token;
    api -.->|runtimeOnly| oauth;
    token -.->|compileOnly| core;
    oauth -.->|compileOnly| core;
```

| 화살표 | 뜻 |
| --- | --- |
| **실선** `implementation` | 컴파일·런타임 모두 참조한다 |
| **점선** `runtimeOnly` | 런타임에만 제공한다. **구현 클래스를 컴파일 시점에 참조할 수 없다** |
| **점선** `compileOnly` | 포트 명세를 보고 컴파일만 한다. 런타임 제공은 실행 모듈의 몫 |

핵심은 `fitset-api → modules`가 **`runtimeOnly`**라는 점이다. 실행 모듈은 구현 클래스의 이름조차 부를 수 없고 오직 `fitset-core`의 포트로만 쓴다. 그래서 각 구현 모듈은 **빈 등록과 설정 바인딩을 스스로** 한다.

구현 모듈의 서드파티 의존은 전부 `implementation`이라 상위로 전파되지 않는다. `api`로 걸면 격리가 깨진다.

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>fitset-api"];
    B["Business<br/>@Service<br/>유스케이스 조율 · 트랜잭션 경계 · DTO 조립"];
    I["Implement<br/>@Implement<br/>Reader · Writer · Manager"];
    D["Data Access<br/>@DataAccess<br/>Repository · 토큰 · 외부 공급자"];
    C --> B;
    B --> I;
    I --> D;
```

**패키지는 개념 단위라 계층이 경로에 드러나지 않는다. 계층은 마커로 판별한다.**

| 계층 | 마커 | 하는 일 | 예 |
| --- | --- | --- | --- |
| Controller | `@RestController` | HTTP 진입점 | `RoutineController` |
| Business | `@Service` | 유스케이스 조율, 트랜잭션 경계, DTO 조립 | `RoutineService` (9개) |
| Implement | `@Implement` | 상세 구현 로직, 규칙 소유, 재사용 | `RoutineReader`·`RoutineWriter` (18개) |
| Data Access | `@DataAccess` | DB·외부 공급자·토큰 기술 | `RoutineRepository`·`AccessTokenProvider` (13개) |

### 강제되는 규칙 (ArchUnit)

`LayerRuleTest`·`ControllerRuleTest`가 위반을 실제로 잡는다.

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| I[Implement];
    C -.->|건너뛰기| D[Data Access];
    B[Business] -.->|건너뛰기| D;
    I -.->|역류| B;
    B -.->|서로 참조| B;
```

- **컨트롤러는 `Service`만 호출한다.** 구현 계층·자원 접근을 참조하지 않는다
- **비즈니스 계층은 자원 접근을 참조하지 않는다.** 서비스 9개 중 Repository 를 주입하는 것은 **0개**
- **구현 계층은 서비스를 거꾸로 참조하지 않는다.** 참조 방향은 역류하지 않는다
- **서비스는 다른 서비스를 참조하지 않는다.** 한 유스케이스를 여러 서비스로 흩지 않고, 재사용은 구현 계층에서 한다
- **도메인·비즈니스는 웹 기술을 모른다.** `org.springframework.web..`·`http..` 참조 금지

---

## 3. 패키지 구조

**계층이 아니라 개념(도메인)으로 묶는다.** 한 도메인에 필요한 것이 한 디렉터리에 모여 있다.

```
com.fitset
├── auth/                 인증·온보딩
├── user/                 사용자
│   ├── profile/          프로필
│   ├── bodyweight/       체중 기록
│   └── avoidedmuscle/    기피 근육
├── exercise/             종목 라이브러리
│   ├── equipment/        장비
│   └── muscle/           근육
├── routine/              루틴 (운동 템플릿)
├── workout/              워크아웃 (운동 세션)
└── common/               공통 응답·예외·마커
```

`fitset-api`와 `fitset-core`가 **같은 패키지 트리**를 쓴다. 모듈이 계층을 가르고, 패키지가 개념을 가른다.

### 한 도메인 안에는

`routine` 패키지를 열면 그 도메인의 전부가 보인다.

```
routine/
├── Routine.java                    엔티티 (애그리거트 루트)
├── RoutineExercise.java            엔티티
├── RoutineSet.java                 엔티티
├── RoutineCommitRequest.java       요청 DTO — 검증 계약을 소유한다
├── RoutineDetailResponse.java      응답 DTO
├── RoutineSummaryResponse.java     응답 DTO
├── RoutineService.java             @Service      — Business
├── RoutineReader.java              @Implement    — Implement
├── RoutineWriter.java              @Implement    — Implement
└── RoutineRepository.java          @DataAccess   — Data Access
```

```mermaid
graph LR;
    RC["RoutineController<br/>fitset-api"];
    RS["RoutineService<br/>@Service"];
    RR["RoutineReader<br/>@Implement"];
    RW["RoutineWriter<br/>@Implement"];
    RP["RoutineRepository<br/>@DataAccess"];
    DB[(MySQL)];
    RC --> RS;
    RS --> RR;
    RS --> RW;
    RR --> RP;
    RW --> RP;
    RP --> DB;
```

---

## 4. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해주고, 어느 모듈에 있는지가 곧 단위/통합의 구분이다.

```
fitset-core/src/test/          단위 — 컨텍스트를 띄우지 않는다      XxxTest
fitset-core/src/testFixtures/  순수 객체 픽스처 — JPA 를 모른다      XxxFixture
fitset-api/src/test/           통합 — @SpringBootTest + MockMvc     XxxApiIntegrationTest
                               영속 픽스처                          XxxPersister
```

- `XxxFixture`는 `EntityManager`를 받지 않는다. 그래야 컨텍스트 없는 단위 테스트에서도 쓸 수 있다
- `XxxPersister`는 `EntityManager`를 받아 저장만 전담한다. 통합 테스트에서만 쓰이므로 `fitset-api` 쪽에 산다
- 통합 테스트는 `ApiIntegrationTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다

---

## 5. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | 계층별 규칙, 예외·에러코드, DTO, 공통 응답 래퍼 |
| [테스트 컨벤션](docs/test-conventions.md) | 단위·통합 전략, `@Nested` 유저스토리 구조, 픽스처·퍼시스터 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 6. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew bootRun       # 로컬 실행 (fitset-api)
./gradlew bootJar       # 실행 가능 jar
```
