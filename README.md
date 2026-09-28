# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 단일 모듈** · base package `com.fitset`

---

## 1. 패키지 구조

**feature 로 먼저 나누고, 그 안을 계층 폴더로 나눈다.**

```
src/main/java/com/fitset
├── _config/            전역 설정 — QuerydslConfig · AuthConfig · 인증 필터 · 리졸버
├── _common/            예외 · 베이스 엔티티 · 목록/페이지 응답 — feature 가 아니다
├── auth/               인증·온보딩
│   ├── client/         공급자에게 물어보는 기술 — RestClient
│   ├── jwt/            토큰을 만들고 읽는 기술 — jjwt
│   └── component/      규칙을 가진 협력자 — AuthTokenManager …
├── user/               프로필·체중 기록·기피 근육을 한 폴더에서 본다
├── exercise/           종목·근육·장비를 한 폴더에서 본다
├── workout/            운동 기록 (세션)
├── workouttemplate/    운동 템플릿 (루틴)
├── stats/              기간별 통계 — 제 테이블이 없다
├── recovery/           부위별 회복도 — 제 테이블이 없다
└── ranking/            사용자 간 볼륨 순위 — 제 테이블이 없다
```

**feature 안은 네 개의 계층 폴더와 두 개의 모델 폴더로 나뉜다.**

```
workouttemplate/
├── controller/  WorkoutTemplateController · WorkoutTemplateApi       HTTP 진입점
├── service/     WorkoutTemplateService                   @Service    유스케이스
├── repository/  WorkoutTemplateRepository                            DB 접근
├── domain/      WorkoutTemplate · WorkoutExerciseTemplate · WorkoutExerciseSetTemplate
│                                                         @Entity     규칙을 가진 모델
└── dto/         CreateWorkoutTemplateRequest · WorkoutTemplateDetailResponse
```

- **계층은 `controller` → `service` → `repository`(또는 `dao`) 셋이다.** 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)을 두지 않는다 — 서비스가 리포지토리를 직접 본다. 규칙 없이 위임만 하는 계층은 고칠 자리를 늘릴 뿐이다
- **`domain/` 에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이라 `Entity` 접미어를 붙이지 않고, 같은 값을 담은 record 사본도 두지 않는다
- **`dto/` 가 양쪽 조립을 맡는다.** 요청 DTO 가 엔티티를 만들고(`toWorkout`), 응답 DTO 가 조회 결과를 합친다(`WorkoutDetailResponse.of`)
- **`component/` 는 규칙을 가진 협력자만.** 지금은 `auth` 넷뿐이다(`AuthTokenManager`·`RefreshTokenGenerator`·`SocialIdentityVerifier`·`UserRegistrar`). 리포지토리 호출을 감싸기만 하는 클래스는 들어올 수 없다
- **feature 안을 하위 개념으로 더 나누지 않는다.** `exercise` 는 종목·근육·장비를, `user` 는 프로필·체중 기록·기피 근육을 한 폴더에서 본다
- **외부 기술은 그 기술 이름의 폴더로 격리한다.** `auth/client/` 에 `RestClient`, `auth/jwt/` 에 jjwt 가 산다. `infra/` 처럼 무엇이든 들어갈 수 있는 이름은 두지 않는다

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- `XxxService`·`domain/` 은 `org.springframework.web..`·`http..` 를 참조하지 않는다
- 같은 대상이 `io.jsonwebtoken..` 도 참조하지 않는다. jjwt 는 `auth/jwt/`·`auth/client/` 안에서만 산다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>XxxController"];
    B["Service<br/>@Service<br/>유스케이스 조율 · 트랜잭션 경계"];
    D["Data Access<br/>XxxRepository · XxxDao<br/>토큰 · 외부 공급자"];
    M["Model<br/>domain/ 엔티티 — 규칙<br/>dto/ — 조립"];
    C --> B;
    B --> D;
    B --> M;
```

| 계층 | 자리 | 하는 일 | 개수 |
| --- | --- | --- | --- |
| Controller | `controller/` · `XxxController` `@RestController` | HTTP 진입점. **feature 당 하나** | 8 |
| Service | `service/` · `XxxService` `@Service` | 유스케이스 조율, 트랜잭션 경계, 응답 DTO 반환 | 11 |
| Data Access | `repository/` · `XxxRepository` / `dao/` · `XxxDao` | DB·외부 공급자·토큰 기술 | 리포지토리 11 · DAO 3 |

### 무엇이 어디에 사나

| 하는 일 | 자리 |
| --- | --- |
| 말이 안 되는 상태 막기 | 엔티티 생성자 — `Workout` 의 `verifyPeriod` |
| 소유권·상태 검증 | 엔티티 메서드 — `workout.verifyOwner(loginUserId)` |
| 전체 교체 | 엔티티 메서드 — `workout.replaceWith(source)` |
| 요청 → 엔티티 | 요청 DTO — `request.toWorkout(userId)` |
| 조회 결과 → 응답 (맵·집합 조립 포함) | 응답 DTO — `WorkoutDetailResponse.of(...)` |
| 다른 테이블을 봐야 아는 사전조건 | 서비스 — `exerciseRepository.countByIdIn(...)` |
| 조건·집계 쿼리 | `XxxDao`(제 테이블 없는 집계) · 조회 전용 서비스(`WorkoutQueryService`) |

### 지키는 규칙

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| D[Data Access];
    B1[Service] -.->|서로 참조| B2[Service];
    M[domain 엔티티] -.->|역류| DTO[요청·응답 DTO];
```

- **컨트롤러는 `XxxService` 만 호출한다.** 리포지토리를 주입하지 않는다
- **서비스는 다른 서비스를 참조하지 않는다.** 다른 feature 의 값이 필요하면 그 feature 의 **리포지토리**를 직접 주입한다. 여러 서비스의 결과를 합치는 일은 컨트롤러가 한다
- **엔티티는 DTO 를 모른다.** 와이어 포맷은 `dto/` 안에서 끝난다
- **도메인·서비스는 웹·토큰 기술을 모른다.** `org.springframework.web..`·`io.jsonwebtoken..` 참조 금지

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutController"];
    WS["WorkoutService<br/>@Service · 쓰기"];
    WQ["WorkoutQueryService<br/>@Service · 읽기(QueryDSL)"];
    WR["WorkoutRepository"];
    DB[(MySQL)];
    WC -->|커밋·수정·삭제| WS;
    WC -->|목록·상세| WQ;
    WS --> WR;
    WQ --> DB;
    WR --> DB;
```

운동 기록 커밋은 `WorkoutService` 가 식별자만 돌려주고, 컨트롤러가 그 식별자로 `WorkoutQueryService` 에서 상세를 받아 응답한다. 쓰기 서비스가 조회 서비스를 부르지 않는다.

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
src/test/java/com/fitset/
├── <feature>/<계층>/    단위 — 컨텍스트를 띄우지 않는다        XxxTest
│                        통합 — @SpringBootTest + MockMvc      XxxApiIntegrationTest
│                        문서 — 서비스 목 + REST Docs          XxxApiDocumentTest
└── fixture/<feature>/   순수 객체 픽스처 — JPA 를 모른다        XxxFixture
                         영속 픽스처                            XxxPersister
```

- `XxxFixture`는 `EntityManager`를 받지 않는다. 엔티티나 요청 DTO 를 만들어 단위·통합 어느 쪽에서도 쓴다
- `XxxPersister`는 `EntityManager`를 받아 저장만 전담하고, 심은 것의 **엔티티나 식별자**를 돌려준다. 통합 테스트에서만 쓴다
- 통합 테스트는 대상 컨트롤러와 같은 패키지에 두고, `ApiIntegrationTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다
- 문서 테스트는 `ApiDocumentTestSupport`를 상속하고, 통과하면 OpenAPI 스펙을 만든다. `./gradlew copyOpenApiSpec` 으로 `static/api/docs/openapi3.yaml` 을 갱신해 커밋한다(Swagger UI `/api/swagger-ui.html`)

---

## 4. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | 계층별 규칙, 예외·에러코드, DTO, 응답 형식 |
| [테스트 컨벤션](docs/test-conventions.md) | 단위·통합 전략, `@Nested` 유저스토리 구조, 픽스처·퍼시스터 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 5. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew bootRun       # 로컬 실행
./gradlew bootJar       # 실행 가능 jar
```
