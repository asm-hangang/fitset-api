# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 단일 모듈** · base package `com.fitset`

---

## 1. 패키지 구조

**feature 로 먼저 나누고, 그 안을 계층 폴더로 나눈다.**

```
src/main/java/com/fitset
├── _config/            전역 설정 — OpenApiConfig · WebConfig
├── _resolver/          인증 필터 · 로그인 사용자 리졸버
├── auth/               인증·온보딩
│   ├── client/         공급자에게 물어보는 기술 — RestClient
│   ├── jwt/            토큰을 만들고 읽는 기술 — jjwt
│   └── _config/        AuthConfig · AuthOpenApiConfig
├── user/               프로필·체중 기록·기피 근육을 한 폴더에서 본다
├── exercise/           종목·근육·장비를 한 폴더에서 본다
├── workout/            운동 기록 (세션)
├── workouttemplate/    운동 템플릿 (루틴)
└── common/             공통 응답·예외·베이스 엔티티 — feature 가 아니다
```

**feature 안은 일곱 개의 계층 폴더로 나뉜다.**

```
workouttemplate/
├── controller/  WorkoutTemplateController · WorkoutTemplateApi       HTTP 진입점
├── service/     WorkoutTemplateService                   @Service    유스케이스
├── component/   WorkoutTemplateFinder · WorkoutTemplateManager
│                WorkoutTemplateValidator                 @Component  구현·규칙
├── repository/  WorkoutTemplateRepository …                          DB 접근
├── domain/      WorkoutTemplate · WorkoutExerciseTemplate · WorkoutExerciseSetTemplate
├── entity/      WorkoutTemplateEntity …
└── dto/         WorkoutTemplateCommitRequest · WorkoutTemplateDetailResponse
```

- **계층 폴더를 판다.** `controller/`·`service/`·`component/`·`repository/`·`domain/`·`entity/`·`dto/` 일곱 개다. 폴더를 열었을 때 무엇이 유스케이스 입구고 무엇이 재사용 부품인지 이름을 하나씩 읽지 않아도 갈린다
- **`service/` 에는 `XxxService` 만 둔다.** 유스케이스를 조율하는 것은 `XxxService` 하나, 그 서비스가 재사용하는 구현 역할(`XxxReader`·`XxxWriter`·`XxxFinder`·`XxxValidator`)은 `component/` 에 산다. 이름은 하는 일을 따른다(`UserRegistrar`·`SimilarExerciseFinder`·`MediaUrlFactory`)
- **feature 안을 하위 개념으로 더 나누지 않는다.** 계층 폴더 일곱 개면 충분하다. `exercise` 는 종목·근육·장비를, `user` 는 프로필·체중 기록·기피 근육을 한 폴더에서 본다
- **외부 기술은 그 기술 이름의 폴더로 격리한다.** `auth/client/` 에 `RestClient` 로 공급자에게 물어보는 코드가, `auth/jwt/` 에 jjwt 로 토큰을 만들고 읽는 코드가 산다. 폴더 이름이 곧 "여기 들어가면 이 기술을 만난다"는 경고판이다. `infra/` 처럼 무엇이든 들어갈 수 있는 이름은 두지 않는다. 인터페이스를 둔다면 그 구현과 같은 폴더에 둔다(`OAuthTokenVerifier`)

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- `XxxService`·구현 역할·`domain/` 은 `org.springframework.web..`·`http..` 를 참조하지 않는다
- 같은 대상이 `io.jsonwebtoken..` 도 참조하지 않는다. jjwt 는 `auth/jwt/`·`auth/client/` 안에서만 산다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>XxxController"];
    B["Business<br/>@Service<br/>유스케이스 조율 · 트랜잭션 경계 · DTO 조립"];
    I["Implement<br/>@Component<br/>Reader · Writer · Finder · Validator"];
    D["Data Access<br/>Repository · 토큰 · 외부 공급자"];
    C --> B;
    B --> I;
    I --> D;
```

**폴더와 클래스 이름이 같은 계층을 가리킨다.** `XxxController` → `XxxService` → `XxxReader`·`XxxValidator` → `XxxRepository`·기술 어댑터 순서로 참조가 흐른다. **서비스는 리포지토리를 주입하지 않는다** — 아래 §Implement 를 언제 거치나 참고.

| 계층 | 자리 | 하는 일 | 예 |
| --- | --- | --- | --- |
| Controller | `controller/` · `XxxController` `@RestController` | HTTP 진입점 | `WorkoutTemplateController` (9개) |
| Business | `service/` · `XxxService` `@Service` | 유스케이스 조율, 트랜잭션 경계 | `WorkoutTemplateService` (9개) |
| Implement | `component/` · `XxxReader`·`XxxWriter`·`XxxFinder`·`XxxValidator` … `@Component` | 상세 구현 로직, 규칙 소유, 재사용 | `WorkoutTemplateFinder`·`WorkoutTemplateValidator` (23개) |
| Data Access | `repository/` · `XxxRepository` · 외부 기술 어댑터 | DB·외부 공급자·토큰 기술 | `WorkoutTemplateRepository`·`JwtProvider` (리포지토리 15 · 어댑터는 `auth/client/`·`auth/jwt/`) |

### Implement 를 언제 거치나

**자원 접근은 전부 거친다.** 조회는 `XxxReader`·`XxxFinder`, 저장·삭제는 `XxxManager`·`XxxWriter`, 사전조건 검증은 `XxxValidator` 다.

| 하는 일 | 자리 |
| --- | --- |
| 없으면 예외를 던지는 조회 | `WorkoutTemplateFinder.read` 의 `orElseThrow(ROUTINE_NOT_FOUND)` |
| 사전조건 검증 | `WorkoutTemplateValidator.verifyExistsIfPresent` |
| 여러 단계를 묶는 읽기·쓰기 | `UserRegistrar.findOrRegister` |
| 조립 규칙 | `MediaUrlFactory.url` |
| `save`·`delete`·`flush` | `WorkoutTemplateManager` |

**호출 한 줄을 감싸는 것처럼 보여도 거친다.** 지금 지킬 규칙이 없다는 이유로 서비스가 리포지토리를 직접 부르기 시작하면, 규칙이 생기는 날 호출 지점이 이미 흩어져 있다. 한 테이블에 무엇이 일어나는지 그 feature 의 `component/` 만 읽으면 다 드러난다.

### 지키는 규칙

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| I[Implement];
    C -.->|건너뛰기| D[Data Access];
    I -.->|역류| B[Business];
    B -.->|서로 참조| B;
```

- **컨트롤러는 `XxxService` 만 호출한다.** 구현 역할·자원 접근을 참조하지 않는다
- **구현 계층은 서비스를 거꾸로 참조하지 않는다.** 참조 방향은 역류하지 않는다
- **서비스는 다른 서비스를 참조하지 않는다.** 한 유스케이스를 여러 서비스로 흩지 않고, 재사용은 구현 계층에서 한다
- **도메인·비즈니스는 웹 기술을 모른다.** `org.springframework.web..`·`http..` 참조 금지
- **도메인·비즈니스는 토큰 기술을 모른다.** `io.jsonwebtoken..` 참조 금지 — jjwt 는 `auth/jwt/`·`auth/client/` 안에서만 산다

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutTemplateController"];
    WS["WorkoutTemplateService<br/>@Service"];
    WF["WorkoutTemplateFinder<br/>@Component"];
    WM["WorkoutTemplateManager<br/>@Component"];
    WP["WorkoutTemplateRepository"];
    DB[(MySQL)];
    WC --> WS;
    WS --> WF;
    WS -->|save · delete · flush| WM;
    WF --> WP;
    WM --> WP;
    WP --> DB;
```

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
src/test/java/com/fitset/
├── <feature>/<계층>/    단위 — 컨텍스트를 띄우지 않는다        XxxTest
│                        통합 — @SpringBootTest + MockMvc      XxxApiIntegrationTest
└── fixture/<feature>/   순수 객체 픽스처 — JPA 를 모른다        XxxFixture
                         영속 픽스처                            XxxPersister
```

- `XxxFixture`는 `EntityManager`를 받지 않는다. 그래야 컨텍스트 없는 단위 테스트에서도 쓸 수 있다
- `XxxPersister`는 `EntityManager`를 받아 저장만 전담한다. 통합 테스트에서만 쓴다
- 통합 테스트는 대상 컨트롤러와 같은 패키지에 두고, `ApiIntegrationTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다

---

## 4. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | 계층별 규칙, 예외·에러코드, DTO, 공통 응답 래퍼 |
| [테스트 컨벤션](docs/test-conventions.md) | 단위·통합 전략, `@Nested` 유저스토리 구조, 픽스처·퍼시스터 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 5. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew bootRun       # 로컬 실행
./gradlew bootJar       # 실행 가능 jar
```
