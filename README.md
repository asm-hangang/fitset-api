# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 단일 모듈** · base package `com.fitset`

---

## 1. 패키지 구조

**feature 로 먼저 나누고, 큰 feature 는 하위 개념으로 한 번 더 나눈다.**

```
src/main/java/com/fitset
├── _config/            전역 설정 — MetricsConfig · OpenApiConfig · WebConfig
├── _resolver/          인증 필터 · 로그인 사용자 리졸버
├── auth/               인증·온보딩
│   ├── account/        누구인지 — SocialUser · UserRegistrar · UserRepository
│   ├── social/         공급자에게 물어 사용자를 알아낸다
│   └── token/          토큰을 만들고 읽는다
├── user/               사용자에 대한 정보
│   ├── profile/        프로필
│   ├── bodyweight/     체중 기록
│   └── avoidedmuscle/  기피 근육
├── exercise/           종목 라이브러리
│   ├── muscle/         근육
│   └── equipment/      장비
├── workouttemplate/    운동 템플릿 (루틴)
├── workouthistory/     운동 기록 (세션)
└── common/             공통 응답·예외·베이스 엔티티 — feature 가 아니다
```

**계층은 폴더가 아니라 이름으로 드러난다.**

```
workouttemplate/
├── WorkoutTemplateController                    HTTP 진입점
├── WorkoutTemplateService          @Service     유스케이스
├── WorkoutTemplateReader           @Component   구현·규칙
├── WorkoutTemplateValidator        @Component
├── WorkoutTemplateRepository                    DB 접근
├── dto/       WorkoutTemplateCommitRequest · WorkoutTemplateDetailResponse
│              WorkoutTemplateSummaryResponse
└── domain/    WorkoutTemplate · WorkoutExerciseTemplate · WorkoutExerciseSetTemplate
```

- **계층 폴더를 두지 않는다.** `controller/`·`service/`·`implement/`·`repository/` 는 파지 않는다. 무슨 계층인지는 클래스 이름이 이미 말하고, 한 기능을 고치려고 폴더 넷을 오갈 이유가 없다
- **`domain/` 과 `dto/` 만 폴더로 남긴다.** 엔티티와 요청·응답은 늘 같은 자리에 있어야 찾기 쉽다
- **`XxxService` 와 구현 역할을 가른다.** 유스케이스를 조율하는 것은 `XxxService` 하나, 그 서비스가 재사용하는 것은 `XxxReader`·`XxxWriter`·`XxxValidator` 다. 이름은 하는 일을 따른다(`UserRegistrar`·`SimilarExerciseFinder`·`MediaUrlFactory`)
- **서로 참조하지 않는 덩어리가 보이면 하위 개념으로 나눈다.** `user` 의 `profile`·`bodyweight`·`avoidedmuscle`, `exercise` 의 `muscle`·`equipment`, `auth` 의 `account`·`social`·`token` 이 그렇다. 나눈 폴더의 진입점은 하나로 둔다(`SocialIdentityVerifier`·`AuthTokenManager`) — 바깥은 그것만 알면 된다
- **외부 기술을 기술 이름의 폴더에 모으지 않는다.** jjwt·`RestClient` 를 물고 있는 코드도 하는 일을 따라 `auth/social`·`auth/token` 에 나눠 산다. `infra/` 처럼 무엇이든 들어갈 수 있는 이름은 두지 않는다. 인터페이스를 둔다면 그 구현과 같은 폴더에 둔다(`OAuthTokenVerifier`)

### 기술 격리

모듈로 갈라 두었을 때는 클래스패스가 달라 컴파일러가 막아 주었다. 단일 모듈에서는 전부 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- `XxxService`·구현 역할·`domain/` 은 `org.springframework.web..`·`http..` 를 참조하지 않는다
- 같은 대상이 `io.jsonwebtoken..` 도 참조하지 않는다. jjwt 는 `auth/token/`·`auth/social/` 안에서만 산다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>XxxController"];
    B["Business<br/>@Service<br/>유스케이스 조율 · 트랜잭션 경계 · DTO 조립"];
    I["Implement<br/>@Component<br/>Reader · Writer · Validator"];
    D["Data Access<br/>Repository · 토큰 · 외부 공급자"];
    C --> B;
    B --> I;
    I --> D;
    B -.->|책임 없는 단순 접근| D;
```

**계층은 폴더가 아니라 이름이다.** `XxxController` → `XxxService` → `XxxReader`·`XxxValidator` → `XxxRepository`·기술 어댑터 순서로 참조가 흐른다. **서비스는 리포지토리를 건너뛰어 쓸 수 있다** — 아래 §Implement 를 언제 거치나 참고.

| 계층 | 자리 | 하는 일 | 예 |
| --- | --- | --- | --- |
| Controller | `XxxController` `@RestController` | HTTP 진입점 | `WorkoutTemplateController` (9개) |
| Business | `XxxService` `@Service` | 유스케이스 조율, 트랜잭션 경계, DTO 조립 | `WorkoutTemplateService` (9개) |
| Implement | `XxxReader`·`XxxWriter`·`XxxValidator` … `@Component` | 상세 구현 로직, 규칙 소유, 재사용 | `WorkoutTemplateReader`·`WorkoutTemplateValidator` (16개) |
| Data Access | `XxxRepository` · 외부 기술 어댑터 | DB·외부 공급자·토큰 기술 | `WorkoutTemplateRepository`·`JwtProvider` (리포지토리 10 · 어댑터 6) |

### Implement 를 언제 거치나

**책임이 생기면 거치고, 아니면 리포지토리를 직접 쓴다.**

| 리포지토리 직접 | 구현 역할을 거친다 |
| --- | --- |
| `save`·`delete`·`flush` | 없으면 예외를 던지는 조회 — `WorkoutTemplateReader.read` 의 `orElseThrow(ROUTINE_NOT_FOUND)` |
| 결과를 그대로 쓰는 `findAll` | 사전조건 검증 — `WorkoutTemplateValidator.verifyExistsIfPresent` |
| | 여러 단계를 묶는 읽기·쓰기 — `UserRegistrar.findOrRegister` |
| | 조립 규칙 — `MediaUrlFactory.url` |

리포지토리 호출 한 줄을 그대로 감싸기만 하는 `XxxWriter`·`XxxReader` 는 두지 않는다. 지키는 것 없이 간접 계층만 늘린다.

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
- **도메인·비즈니스는 토큰 기술을 모른다.** `io.jsonwebtoken..` 참조 금지 — jjwt 는 `auth/token/`·`auth/social/` 안에서만 산다

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutTemplateController"];
    WS["WorkoutTemplateService<br/>@Service"];
    WR["WorkoutTemplateReader<br/>@Component"];
    WP["WorkoutTemplateRepository"];
    DB[(MySQL)];
    WC --> WS;
    WS --> WR;
    WS -.->|save · delete · flush| WP;
    WR --> WP;
    WP --> DB;
```

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
src/test/java/com/fitset/
├── <feature>/[<하위개념>/]  단위 — 컨텍스트를 띄우지 않는다     XxxTest
│                        통합 — @SpringBootTest + MockMvc      XxxApiIntegrationTest
└── fixture/             순수 객체 픽스처 — JPA 를 모른다        XxxFixture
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
