# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 단일 모듈** · base package `com.fitset`

---

## 1. 패키지 구조

**feature 로 먼저 나누고, 그 안을 계층 폴더로 나눈다.**

```
src/main/java/com/fitset
├── _config/            전역 설정 — QuerydslConfig · AuthConfig · 인증 필터 · 리졸버 · 인터셉터
├── _common/            예외 · 베이스 엔티티 · 페이지 질의 · 슬랙 에러 알림 — feature 가 아니다
├── auth/               로그인·토큰 재발급·로그아웃·탈퇴·동의·관리자 로그인
│   ├── client/         공급자에게 물어보는 기술 — RestClient
│   └── jwt/            토큰을 만들고 읽는 기술 — jjwt
├── user/               프로필·체중 기록·기피 근육·설정을 한 폴더에서 본다
├── exercise/           종목·근육·장비를 한 폴더에서 본다
├── routine/            루틴
├── workout/            운동 기록 (세션)
├── social/             피드·댓글·좋아요·팔로우·차단
├── notification/       푸시 토큰·알림 목록·푸시 발송 (client/ 에 FCM)
├── report/             피드 글·댓글·사용자 신고 (client/ 에 슬랙 웹훅)
├── appconfig/          앱 최소 버전·스토어 링크
├── mlmodel/            앱이 내려받을 운동 인식 모델 — 제 테이블 없이 ml-server 에 묻는다
├── stats/              관리자 대시보드 지표 — 제 테이블이 없다
├── recovery/           부위별 회복도 — 제 테이블이 없다
├── ranking/            사용자 간 볼륨·운동 시간 순위 — 제 테이블이 없다
└── admin/              관리자 API 의 입구 — 컨트롤러·요청 record 만. 유스케이스는 각 feature 에
```

**feature 안은 계층 폴더로 나뉜다.** `service/` 는 둘 이상의 유스케이스가 같은 규칙을 지켜야 할 때만 생긴다.

```
routine/
├── controller/  RoutineController                                                 HTTP 진입점
│   └── dto/     CreateRoutineRequest · UpdateRoutineRequest                       요청 본문
├── usecase/     GetRoutinesUseCase · GetRoutineUseCase · CreateRoutineUseCase ·
│                UpdateRoutineUseCase · DeleteRoutineUseCase            @Component  요구사항 하나의 흐름 · Input/Output
│   ├── input/   ExerciseInput · SetInput                                           생성·수정이 함께 받는 입력 조각
│   └── output/  RoutineOutput · ExerciseOutput · SetOutput …                       응답 조립(of)
├── service/     RoutineService                                        @Service    공유 규칙 — 소유자 검증 조회
├── repository/  RoutineRepository                                                  DB 접근
└── domain/      Routine · RoutineExercise · RoutineSet                 @Entity     규칙을 가진 모델
```

- **계층은 `controller` → `usecase` → (`service`) → `repository`(또는 `XxxQueryDslRepository`) 다.** 유스케이스가 리포지토리·클라이언트를 직접 주입하고, 다른 feature 의 리포지토리도 직접 본다. 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)과 `component/` 를 두지 않는다
- **유스케이스 하나가 요구사항 하나다.** `Input`·`Output` record 를 안에 두고 `execute()` 하나만 연다. 액터가 다르면 코드가 비슷해도 유스케이스를 따로 둔다(`GetUsersUseCase` 와 `AdminGetUsersUseCase`)
- **`domain/` 에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이라 `Entity` 접미어를 붙이지 않고, 같은 값을 담은 record 사본도 두지 않는다. 값 범위·개수 규칙은 엔티티 생성자가 막는다
- **feature 바로 아래 `dto/` 는 없다.** 요청 본문 record 는 `controller/dto/` 에 있고 `toInput(loginUserId)` 로 `Input` 을 만든다. 응답은 `Output` 의 `of` 가 조회 결과를 조립한다
- **feature 안을 하위 개념으로 더 나누지 않는다.** `exercise` 는 종목·근육·장비를, `user` 는 프로필·체중 기록·기피 근육·설정을 한 폴더에서 본다
- **외부 기술은 그 기술 이름의 폴더로 격리한다.** `auth/client/` 에 `RestClient`, `auth/jwt/` 에 jjwt, `notification/client/` 에 firebase-admin 이 산다. `infra/` 처럼 무엇이든 들어갈 수 있는 이름은 두지 않는다

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- `XxxUseCase`·`XxxService`·`domain/` 은 `org.springframework.web..`·`http..` 를 참조하지 않는다
- 같은 대상이 `io.jsonwebtoken..` 도 참조하지 않는다. jjwt 는 `auth/jwt/`·`auth/client/` 안에서만 산다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>XxxController · XxxRequest"];
    U["UseCase<br/>@Component<br/>Input → execute → Output · 트랜잭션 경계"];
    S["Service<br/>@Service<br/>둘 이상이 지키는 규칙"];
    D["Port<br/>XxxRepository · XxxQueryDslRepository · XxxClient"];
    M["Domain<br/>@Entity — 규칙 · 불변식"];
    C --> U;
    U --> S;
    U --> D;
    S --> D;
    U --> M;
    S --> M;
```

| 계층 | 자리 | 하는 일 | 개수 |
| --- | --- | --- | --- |
| Controller | `controller/` · `XxxController` `@RestController` | HTTP ↔ `Input`/`Output` 변환, 입력값 비었는지 검증 | 20 |
| UseCase | `usecase/` · `{동사}{대상}UseCase` `@Component` | 요구사항 하나의 흐름, `Input`/`Output` 소유, 트랜잭션 경계, 이벤트 수신 | 82 |
| Service | `service/` · `XxxService` `@Service` | 둘 이상의 유스케이스가 함께 지키는 규칙. 필요할 때만 생긴다 | 9 |
| Port | `repository/` · `XxxRepository` · `XxxQueryDslRepository` / `client/` · `XxxClient` | DB·외부 공급자·토큰 기술 | 리포지토리 25 · QueryDSL 5 |

### 무엇이 어디에 사나

| 하는 일 | 자리 |
| --- | --- |
| 말이 안 되는 상태 막기, 값 범위·개수 규칙 | 엔티티 생성자 — `Workout` 의 `verifyPeriod`, `Routine` 의 종목 개수 |
| 비었는지만 검사 | 요청 record 의 `@NotBlank`·`@NotNull` |
| 소유권·상태 검증 | 엔티티 메서드 — `workout.verifyOwner(loginUserId)` |
| 전체 교체 | 엔티티 메서드 — `workout.replaceWith(source)` |
| 요청 → Input → 엔티티 | `CreateWorkoutRequest.toInput(userId)` → `Input.toWorkout()` |
| 조회 결과 → 응답 (맵·집합 조립 포함) | `Output.of(...)` · `usecase/output/` 의 record |
| 어떤 순서로 무엇을 읽고 쓰는지 | 유스케이스 `execute()` |
| 둘 이상의 유스케이스가 지키는 규칙 | 서비스 — `RoutineService.getRoutine(id, loginUserId)` |
| 동적 조건·집계 쿼리 | `XxxQueryDslRepository` — 나머지는 Spring Data 메서드·JPQL |

### 지키는 규칙

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| D[Port];
    U1[UseCase] -.->|서로 참조| U2[UseCase];
    S1[Service] -.->|서로 참조| S2[Service];
    M[domain 엔티티] -.->|역류| IO[Input · Output · Request];
```

- **컨트롤러는 유스케이스의 `execute()` 만 부른다.** 리포지토리·서비스를 주입하지 않는다. 여러 유스케이스의 결과를 합치는 것은 생성 응답(식별자 → 상세)뿐이다
- **유스케이스는 유스케이스를, 서비스는 서비스를 부르지 않는다.** 조합은 유스케이스 한 곳에서만 한다
- **유스케이스엔 판단이 없다.** 허용·거부·계산은 엔티티와 서비스에 있다. 유스케이스는 흐름·조립·트랜잭션 경계만 가진다
- **나를 읽는 feature 의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** social 이 발행한 좋아요·댓글·팔로우 이벤트를 notification 의 `NotifyXxxUseCase` 가 `@EventListener` 로 받는다
- **엔티티는 요청·`Input`·`Output` 을 모른다.** 와이어 포맷은 `controller/`·`usecase/` 안에서 끝난다
- **도메인·유스케이스·서비스는 웹·토큰 기술을 모른다.** `org.springframework.web..`·`io.jsonwebtoken..` 참조 금지

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutController"];
    CW["CreateWorkoutUseCase<br/>@Transactional · 쓰기"];
    GW["GetWorkoutUseCase<br/>@Transactional(readOnly) · 읽기"];
    WS["WorkoutService<br/>소유자 검증 조회"];
    ES["ExerciseService<br/>종목 존재 확인"];
    WR["WorkoutRepository · WorkoutQueryDslRepository · FeedRepository …"];
    DB[(MySQL)];
    WC -->|POST| CW;
    WC -->|GET| GW;
    CW --> ES;
    CW --> WR;
    GW --> WR;
    WC -. 생성 응답은 id 로 상세 조회 .-> GW;
    WR --> DB;
```

운동 기록 생성은 `CreateWorkoutUseCase` 가 식별자만 돌려주고, 컨트롤러가 그 식별자로 `GetWorkoutUseCase` 를 불러 상세를 응답한다. 쓰기 유스케이스가 읽기 유스케이스를 부르지 않는다.

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
src/test/java/com/fitset/
├── <feature>/domain/      단위 — 엔티티 규칙                      XxxTest
├── <feature>/usecase/     단위 — 리포지토리·서비스 목 + 유스케이스   XxxUseCaseTest
├── <feature>/controller/  통합 — @SpringBootTest + MockMvc        XxxApiIntegrationTest
│                          문서 — 유스케이스 목 + REST Docs         XxxApiDocumentTest
│   └── dto/               단위 — 요청 계약(Validator)              XxxRequestTest
└── fixture/<feature>/     순수 객체 픽스처 — JPA 를 모른다          XxxFixture
                           영속 픽스처                              XxxPersister
```

- 유스케이스마다 `XxxUseCaseTest` 가 하나씩 있다. `@Mock` 리포지토리·서비스 + `@InjectMocks` 유스케이스로 분기(소유권·중복·조건부 저장)와 `Output` 조립을 검증한다
- `XxxFixture`는 `EntityManager`를 받지 않는다. 엔티티나 요청 record 를 만들어 단위·통합 어느 쪽에서도 쓴다
- `XxxPersister`는 `EntityManager`를 받아 저장만 전담하고, 심은 것의 **엔티티나 식별자**를 돌려준다. 통합 테스트에서만 쓴다
- 통합 테스트는 대상 컨트롤러와 같은 패키지에 두고, `ApiIntegrationTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다
- 문서 테스트는 `ApiDocumentTestSupport`를 상속해 모든 유스케이스를 `@MockitoBean` 으로 받고, 통과하면 OpenAPI 스펙을 만든다. `bootJar` 가 스펙을 jar 에 담는다(커밋하지 않음, Swagger UI `/api/swagger-ui.html`)

---

## 4. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | Controller/UseCase/Service/Port/Domain 규칙, Input·Output, 예외·에러코드 |
| [테스트 컨벤션](docs/test-conventions.md) | 유스케이스·도메인 단위, 통합·문서 테스트, `@Nested` 유저스토리 구조, 픽스처·퍼시스터 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 5. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew bootRun       # 로컬 실행
./gradlew bootJar       # 실행 가능 jar
```
