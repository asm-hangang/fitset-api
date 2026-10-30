# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.

**Spring Boot 4.1 · Java 25 · JPA · Gradle 멀티모듈** · base package `com.fitset`

---

## 1. 모듈·패키지 구조

**엔티티·리포지토리와 공통 설정은 `fitset-core` 에, API 는 실행 모듈에 둔다.** 패키지 이름은 모듈 경로를 따른다.

| 모듈 | 패키지 | 의존 | 담는 것 |
| --- | --- | --- | --- |
| `fitset-core:domain` | `com.fitset.core.domain` | 없음 | 엔티티 · 리포지토리 · 예외·에러 코드 · 스키마 참고 파일 — 서비스는 두지 않는다 |
| `fitset-core:infra` | `com.fitset.core.infra` | domain | 실행 모듈이 골라 켜는 공통 설정과 외부 연동 — QueryDSL · JWT · 슬랙 · 전역 예외·요청 로그 · OAuth · FCM · ML 서버 · 미디어 S3 |
| `fitset-api` | `com.fitset.api` | domain · infra | 앱이 부르는 컨트롤러 · 서비스 · DTO — 실행 jar |
| `fitset-admin` | `com.fitset.admin` | domain · infra | 관리자 웹이 부르는 `/api/v1/admin/**` — 실행 jar. dev 는 같은 호스트에서 이 경로만 받는다 |

```
fitset-api/src/main/java/com/fitset/api
├── config/             CoreConfig(core 설정 선택) · AuthConfig · 인증 리졸버 · 인터셉터
├── auth/               login(로그인·토큰 재발급·로그아웃) · withdrawal(탈퇴) · consent(동의)
├── user/               profile(프로필) · body(체중 기록) · option(기피 근육·설정)
├── exercise/           종목·근육·장비를 한 폴더에서 본다
├── routine/            루틴
├── workout/            운동 기록 (세션)
├── social/             feed(피드·좋아요) · comment(댓글) · follow(팔로우) · block(차단) · member(사용자 프로필·검색·추천)
├── notification/       inbox(알림 목록·읽음) · push(푸시 토큰·발송, 발송 기술은 core infra/firebase) · event(소셜 이벤트 → 알림)
├── report/             피드 글·댓글·사용자 신고 (슬랙 알림은 core infra/slack)
├── appconfig/          앱 최소 버전·스토어 링크
├── mlmodel/            앱이 내려받을 운동 인식 모델 — 제 테이블 없이 ml-server 에 묻는다
├── recovery/           부위별 회복도 — 제 테이블이 없다
└── ranking/            사용자 간 볼륨·운동 시간 순위 — 제 테이블이 없다

fitset-admin/src/main/java/com/fitset/admin
├── config/             CoreConfig · AuthConfig · 관리자 토큰 리졸버 · 인증·접속기록 인터셉터 · 미디어 S3
└── auth/ exercise/ report/ social/ stats/ user/ appconfig/   feature 마다 Admin{대상}Controller · Admin{대상}Service · dto/ — 앱 모듈과 같은 모양
```

**feature 하나는 core 와 실행 모듈에 같은 이름으로 나뉜다.** 실행 모듈은 feature 를 열면 컨트롤러·서비스·`dto/` 가 바로 보인다 — 서비스의 공개 메서드가 곧 그 feature 의 API 목록이다. `service/` 는 둘 이상의 API 가 같은 규칙을 지켜야 할 때만 생긴다.

```
fitset-api … api/routine/
├── RoutineController                                                   @RestController  HTTP 진입점 — 서비스 하나에 위임
├── RoutineService                                                      @Service     getRoutines · getRoutine · createRoutine · updateRoutine · deleteRoutine
│                                                                                    메서드 하나가 API 하나 · 흐름 · 트랜잭션 경계
└── dto/         CreateRoutineRequest · UpdateRoutineRequest                           요청 — toRoutine(userId) · exerciseIds()
                 CreateRoutineResponse · RoutineDetailResponse · RoutineListResponse   응답 — from(routine) · of(routine, exercises)

fitset-core:domain … core/domain/routine/
├── Routine · RoutineExercise · RoutineSet                              @Entity     규칙을 가진 모델
└── RoutineRepository                                                               DB 접근 — 엔티티 옆, repository/ 폴더 없음
```

- **모듈 사이 의존은 `implementation` 만 쓴다.** 하위 모듈의 라이브러리가 위로 새지 않는다. 필요한 모듈이 직접 선언한다
- **공통 설정은 실행 모듈이 골라 켠다.** infra 의 설정은 `@Configuration`·`@Component` 없이 `FitsetConfig` 를 구현하고, 실행 모듈이 `@EnableFitsetConfig({JPA, QUERYDSL, JWT, SLACK, WEB, OAUTH, FIREBASE, ML_MODEL})` 처럼 그룹을 고른다(`config/CoreConfig`). 엔티티·리포지토리 등록도 `JPA` 그룹이 한다 — domain 은 Spring Boot 를 모른다
- **core 에는 서비스를 두지 않는다.** 액터가 다르면 비슷한 조회라도 실행 모듈마다 서비스를 따로 둔다(`ExerciseService` 와 `AdminExerciseService`). 두 실행 모듈은 서로를 의존하지 않는다
- **계층은 `{대상}Controller` → `{대상}Service` → (`service/{대상}{목적}Service`) → `repository`(또는 `XxxQueryDslRepository`) 다.** 서비스가 리포지토리·클라이언트를 직접 주입하고, 다른 feature 의 리포지토리도 직접 본다. 구현 역할(`XxxReader`·`XxxManager`·`XxxFinder`·`XxxValidator`)·유스케이스·매퍼·`component/` 를 두지 않는다
- **서비스의 공개 메서드 하나가 요구사항 하나다.** feature 마다 `{대상}Service` 하나이고, 메서드마다 `@Transactional` 을 붙인다. 인자는 로그인 사용자·경로 변수·쿼리 파라미터를 각각, 본문은 `Request` 하나로 받고 `Response` 를 돌려준다. 이벤트 리스너·스케줄러도 서비스 메서드다. 액터가 다르면 코드가 비슷해도 서비스를 따로 둔다(`MemberService.getUsers` 와 `AdminUserService.getUsers`)
- **core 의 feature 패키지에 JPA 엔티티를 둔다.** 엔티티가 곧 도메인 모델이라 `Entity` 접미어를 붙이지 않고, 같은 값을 담은 record 사본도 두지 않는다. 값 범위·개수 규칙은 엔티티 생성자가 막는다
- **DTO 가 자기 변환을 가진다.** feature 의 `dto/` 에 `{동작}{대상}Request`·`{대상}DetailResponse`·`{대상}ListResponse` 를 두고, 요청은 `toRoutine(userId)`·`exerciseIds()` 로 엔티티와 조회 키를, 응답은 `from(routine)`(하나에서)·`of(routine, exercises)`(여럿을 맞물려) 로 자신을 만든다. 중첩 record 는 `{내용}Request`·`{내용}Response`(`RoutineDetailResponse.ExerciseResponse`). 서비스에는 흐름만 남는다
- **API 가 많은 feature 만 하위 개념으로 나눈다.** 앱 모듈의 `auth`·`user`·`social`·`notification` 이 그렇고, 하위 패키지마다 feature 와 같은 모양(컨트롤러·서비스·`dto/`)이다. 공용 자리는 없다 — 여러 하위 패키지가 쓰는 공유 규칙 서비스도 가장 어울리는 하위 패키지의 `service/` 에 둔다(`social/feed/service/FeedVisibilityService`). `exercise` 는 종목·근육·장비를 `ExerciseService` 하나에서 본다
- **외부 기술은 core 의 `infra/<기술>/` 로 격리한다.** `infra/oauth/` 에 `RestClient`·jjwt, `infra/jwt/` 에 jjwt, `infra/firebase/` 에 firebase-admin, `infra/mlmodel/`·`infra/media/` 에 AWS SDK 가 산다. 한 실행 모듈만 쓰더라도 그렇다. SDK 는 infra 의 `implementation` 이라 실행 모듈은 SDK 타입을 import 할 수 없다

### 기술 격리

`fitset-core:domain` 은 실행 모듈과 infra 를 볼 수 없어서 엔티티가 서비스·설정을 참조하면 컴파일이 막는다. 외부 SDK(jjwt·firebase-admin·AWS SDK)도 infra 의 `implementation` 이라 실행 모듈에서 import 하면 컴파일이 막는다. 실행 모듈 안의 계층은 한 클래스패스라 **도구가 막아 주지 않는다.** 아래는 리뷰에서 지키는 약속이다.

- `XxxService`·`dto/`·엔티티는 `org.springframework.web..`·`http..` 를 참조하지 않는다

---

## 2. 레이어 구조와 규칙

```mermaid
graph LR;
    C["Controller<br/>@RestController<br/>{대상}Controller"];
    U["Service<br/>@Service<br/>{대상}Service — API 하나 = 메서드 하나 · 트랜잭션 경계"];
    T["DTO<br/>dto/ record<br/>Request.toXxx · Response.from/of"];
    S["공유 규칙 Service<br/>@Service · service/<br/>{대상}{목적}Service"];
    D["Port<br/>XxxRepository · XxxQueryDslRepository · XxxClient"];
    M["Domain<br/>@Entity — 규칙 · 불변식"];
    C --> U;
    C --> T;
    U --> T;
    U --> S;
    U --> D;
    S --> D;
    U --> M;
    T --> M;
    S --> M;
```

| 계층 | 자리 | 하는 일 | 개수 |
| --- | --- | --- | --- |
| Controller | feature 바로 아래 · `{대상}Controller` `@RestController` | HTTP ↔ `Request`/`Response`, 입력값 비었는지 검증, 서비스 하나에 위임 | 29 |
| Service | feature 바로 아래 · `{대상}Service` `@Service` | feature 의 API 마다 공개 메서드 하나 — 흐름, 트랜잭션 경계, 이벤트 수신·스케줄 | 31 |
| 공유 규칙 Service | `service/` · `{대상}{목적}Service` `@Service` | 둘 이상의 API 가 함께 지키는 규칙. 필요할 때만 생긴다 | 5 |
| DTO | `dto/` · `{동작}{대상}Request` · `{대상}Response` record | 바깥과 주고받는 형태와 그 변환(`toXxx`·`from`·`of`) | 69 |
| Port | core feature 패키지 · `XxxRepository` · `XxxQueryDslRepository` / infra · `XxxClient` | DB·외부 공급자·토큰 기술 | 리포지토리 28 · QueryDSL 3 |

### 무엇이 어디에 사나

| 하는 일 | 자리 |
| --- | --- |
| 말이 안 되는 상태 막기, 값 범위·개수 규칙 | 엔티티 생성자 — `Workout` 의 `verifyPeriod`, `Routine` 의 종목 개수 |
| 비었는지만 검사 | 요청 record 의 `@NotBlank`·`@NotNull` |
| 소유권·상태 검증 | 엔티티 메서드 — `workout.verifyOwner(loginUserId)` |
| 전체 교체 | 엔티티 메서드 — `workout.replaceWith(source)` |
| 요청 → 엔티티 | `Request` 의 `toXxx(...)` — `CreateRoutineRequest.toRoutine(userId)`·`CreateWorkoutRequest.toWorkout(userId, clientId)` |
| 조회 결과 → 응답 (맵·집합 조립 포함) | `Response` 의 정적 팩토리 — 하나에서 `from(routine)`, 여럿을 맞물려 `of(routines, lastPerformed, exercises)` |
| 어떤 순서로 무엇을 읽고 쓰는지 | 서비스 공개 메서드 — 같은 높이의 문장만 |
| 조회 키 뽑기·쿼리 고르기·대상별 조립 같은 세부 | 서비스 private 메서드 — `referencedFeedIdsOf(notifications)`·`findRoutines(...)`·`reportOnFeed(loginUserId, request)`. 요청에서 뽑는 키는 `request.exerciseIds()` |
| 둘 이상의 API 가 지키는 규칙 | 공유 규칙 서비스 — `FeedVisibilityService.getVisibleFeed(loginUserId, feedId)` |
| 없으면 예외인 조회·존재 확인 | 리포지토리 `default` — `getByIdAndDeletedAtIsNull(id)`·`getByTokenValue(token)`·`verifyAllExistByIdIn(ids)` |
| 동적 조건·집계 쿼리 | `XxxQueryDslRepository` — 나머지는 Spring Data 메서드·JPQL |

### 지키는 규칙

아래 참조는 **전부 금지**다.

```mermaid
graph LR;
    C[Controller] -.->|건너뛰기| D[Port];
    U1[Service A] -.->|서로 참조| U2[Service B];
    S1[공유 규칙 Service] -.->|서로 참조| S2[공유 규칙 Service];
    M[domain 엔티티] -.->|역류| IO[Request · Response];
```

- **컨트롤러는 자기 feature 의 서비스 하나만 부른다.** 리포지토리·공유 규칙 서비스를 주입하지 않는다. 두 메서드의 결과를 합치는 것은 생성 응답(식별자 → 상세)뿐이다
- **서비스는 다른 feature 의 서비스를, 공유 규칙 서비스는 서비스를 부르지 않는다.** 조합은 `{대상}Service` 의 메서드 한 곳에서만 한다
- **서비스 메서드엔 판단이 없다.** 허용·거부·계산은 엔티티와 공유 규칙 서비스·리포지토리 `default` 에 있다. 서비스는 흐름·트랜잭션 경계만 가지고, 조립은 DTO 에 맡긴다
- **나를 읽는 feature 의 데이터는 직접 쓰지 않고 이벤트를 발행한다.** social 이 발행한 좋아요·댓글·팔로우 이벤트를 notification 의 `NotificationEventService` 가 `@EventListener` 로 받는다
- **엔티티는 `Request`·`Response` 를 모른다.** 와이어 포맷은 실행 모듈의 `dto/` 안에서 끝난다
- **도메인·서비스·DTO 는 웹·토큰 기술을 모른다.** `org.springframework.web..`·`io.jsonwebtoken..` 참조 금지

### 호출 흐름

```mermaid
graph LR;
    WC["WorkoutController"];
    WS["WorkoutService<br/>createWorkout @Transactional · getWorkout @Transactional(readOnly)"];
    WR["WorkoutRepository · WorkoutQueryDslRepository · FeedRepository …"];
    DB[(MySQL)];
    WC -->|POST → createWorkout| WS;
    WC -->|GET → getWorkout| WS;
    WC -. 생성 응답은 id 로 getWorkout .-> WS;
    WS --> WR;
    WR --> DB;
```

운동 기록 생성은 `WorkoutService.createWorkout` 이 식별자만 돌려주고, 컨트롤러가 그 식별자로 같은 서비스의 `getWorkout` 을 불러 상세를 응답한다. 서비스 안에서 쓰기 메서드가 읽기 메서드를 부르지 않는다.

---

## 3. 테스트 구조

**테스트는 대상 클래스와 같은 패키지에 둔다.** `unit`·`integration`으로 먼저 나누지 않는다 — 종류는 클래스 이름이 이미 말해준다.

```
fitset-core/domain/src/
├── test/…/core/domain/<feature>/              단위 — 엔티티 규칙 · 리포지토리 슬라이스(@DataJpaTest)   XxxTest · XxxRepositoryTest
└── testFixtures/…/core/domain/fixture/<feature>/  엔티티 픽스처 — 요청 record 를 모른다   XxxFixture
fitset-core/infra/src/test/…/core/infra/       단위 — JWT · 슬랙 · 필터 · OAuth · ML 서버 · 외부 호출 로그
fitset-api/src/test/java/com/fitset/api/    (fitset-admin 은 com/fitset/admin/ 아래 같은 모양)
├── <feature>/             단위 — 리포지토리·공유 규칙 서비스 목 + 서비스   {대상}ServiceTest (API 마다 @Nested)
│                          통합 — @SpringBootTest + MockMvc             {대상}ApiIntegrationTest
│                          문서 — 서비스 목 + REST Docs                  {대상}ApiDocumentTest
│   ├── dto/               단위 — 요청 계약(Validator)                   XxxRequestTest
│   └── service/           단위 — 공유 규칙 서비스                       {대상}{목적}ServiceTest
└── fixture/<feature>/     요청 record 를 쓰는 픽스처                     XxxFixture
```

- `fitset-api` 테스트는 `testFixtures(project(':fitset-core:domain'))` 로 엔티티 픽스처를 함께 쓴다
- 리포지토리 쿼리는 core domain 의 `XxxRepositoryTest`(`@DataJpaTest`·MySQL 컨테이너)가, API 흐름은 실행 모듈 통합 테스트가 같은 MySQL 컨테이너로 검증한다

- 서비스마다 `{대상}ServiceTest` 가 하나씩 있고 공개 메서드마다 `@Nested` 유저스토리를 둔다. `@Mock` 리포지토리·공유 규칙 서비스 + `@InjectMocks` 서비스로 분기(소유권·중복·조건부 저장)와 `Response` 조립을 검증한다
- `XxxFixture`는 `EntityManager`를 받지 않는다. 엔티티나 요청 record 를 만들어 단위·통합 어느 쪽에서도 쓴다
- 시드는 리포지토리 `save` 로 심는다(`followRepository.save(new Follow(a, b))`). 여러 애그리거트 묶음만 기반 클래스 헬퍼(`saveBenchPress()`·`saveBenchFeed(...)`)로 둔다
- 통합 테스트는 대상 컨트롤러와 같은 패키지에 두고, `ApiIntegrationTestSupport`를 상속해 스프링 셋업·`MockMvc`·`bearer()`를 물려받는다
- 실패 분기는 단위 테스트가 덮고, 통합 테스트에는 인증·검증 연결·롤백·여러 API 시나리오처럼 컨텍스트를 띄워야 보이는 실패만 둔다
- 문서 테스트는 `ApiDocumentTestSupport`를 상속해 모든 서비스를 `@MockitoBean` 으로 받고, 통과하면 OpenAPI 스펙을 만든다. `bootJar` 가 스펙을 jar 에 담는다(커밋하지 않음, Swagger UI `/api/swagger-ui.html`)

---

## 4. 규약 문서

| 문서 | 내용 |
| --- | --- |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | Controller/Service/Port/Domain 규칙, Request·Response DTO, 예외·에러코드 |
| [테스트 컨벤션](docs/test-conventions.md) | 서비스·도메인 단위, 통합·문서 테스트, `@Nested` 유저스토리 구조, 리포지토리 슬라이스, 픽스처·시드 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙 |

---

## 5. 실행

```bash
./gradlew test          # 전체 테스트
./gradlew testCodeCoverageReport  # 모듈 통합 커버리지 (build/reports/jacoco/testCodeCoverageReport/html)
./gradlew bootRun       # 로컬 실행
./gradlew bootJar       # 실행 가능 jar
```
