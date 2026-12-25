# 아키텍처와 설계 규칙

코드를 고치는 사람을 위한 문서다. 패키지 구조, 계층 규칙, 컨텍스트 사이 의존, 이벤트 흐름, 피드 조회 구조, 주기 작업, 설계 선택과 그 대가, 테스트 구조를 적는다. 서비스 소개와 주요 기능은 [README](../README.md) 에 있다.

> 새 기능을 만들 때는 `core/training` 의 루틴(`RoutineController` · `RoutineService` · `CreateRoutineRequest`·`RoutineDetailResponse` · `Routine` · `RoutineRepository` · 각 테스트)을 그대로 따라 한다. 규칙이 왜 이렇게 됐는지는 [`docs/decisions/`](decisions/README.md) 에 있다.

## 패키지 구조

Gradle 단일 모듈이고 최상위 패키지는 셋이다. `core`·`admin` 바로 아래가 도메인이고, 도메인 아래는 계층 폴더다. 도메인 아래에 하위 도메인을 다시 두지 않는다.

| 패키지 | 담는 것 |
| --- | --- |
| `com.fitset.core` | 앱 API. 바운디드 컨텍스트마다 `controller/`·`service/`·`dto/`·`listener/`·`domain/`·`repository/`·`event/`·`infra/` |
| `com.fitset.admin` | 관리자 API 전부. 도메인마다 `controller/`·`service/`·`dto/`·`domain/`·`repository/` |
| `com.fitset.global` | `config/`·`security/`·`exception/`·`common/`·`event/`·`infra/` — 설정, 인증, 예외, 공통 타입, 여러 도메인이 함께 쓰는 외부 연동 |

```
src/main/java/com/fitset
├── FitsetApplication
├── core/
│   ├── exercise/         종목 카탈로그 — 종목 · 근육 · 장비
│   ├── training/         기록 · 루틴 · 근육 회복도
│   ├── social/           피드 · 좋아요 · 타임라인 · 반응 수 · 댓글 · 팔로우 · 차단 · 다른 사용자
│   ├── user/             프로필 · 체중 · 설정
│   ├── notification/     알림 · 푸시
│   ├── auth/             계정 · 토큰 · 동의
│   ├── ranking/          랭킹 조회 · Redis 랭킹 보드
│   ├── report/           신고
│   └── app/              앱 설정 · 운동 인식 모델 배포 정보
├── admin/
│   └── auth/ · user/ · exercise/ · social/ · report/ · app/ · metrics/
└── global/
    ├── config/           WebConfig · QuerydslConfig · 필터
    ├── security/         token/(JWT · 리프레시 토큰) · web/(인증 필터 · 로그인 사용자 리졸버 · 관리자 인터셉터)
    ├── exception/        예외 계열 · code/(ErrorCode) · handler/(GlobalExceptionHandler)
    ├── common/           BaseEntity · PageQuery
    ├── event/            UserWithdrawnEvent · UserLoggedOutEvent
    └── infra/            media/ · firebase/ · slack/ · client/ — 여러 도메인이 함께 쓰는 외부 연동
```

한 기능의 컨트롤러·서비스·DTO·리스너·엔티티가 한 도메인 폴더 아래에 모인다. 계층 폴더는 클래스 이름의 접미어를 따르고, 한 도메인에 서비스가 여럿이면 `service/` 에 나란히 둔다.

```
core/training/
├── controller/   RoutineController · WorkoutController · MuscleRecoveryController
├── service/      RoutineService(getRoutines · getRoutine · createRoutine · updateRoutine · deleteRoutine) · WorkoutService · MuscleRecoveryService
├── dto/          CreateRoutineRequest(toRoutine · exerciseIds) · RoutineDetailResponse(of) …
├── domain/       Routine · RoutineExercise · RoutineSet · Workout …   규칙을 가진 엔티티
├── repository/   RoutineRepository · WorkoutRepository · WorkoutQueryDslRepository …
├── event/        WorkoutRecordedEvent · WorkoutDeletedEvent …
└── listener/     WorkoutEventListener
```

## 계층과 규칙

```mermaid
graph LR;
    C["Controller<br/>{대상}Controller"];
    L["EventListener<br/>{대상}EventListener"];
    S["Service<br/>{대상}Service — 공개 메서드 하나 = API 하나 · 트랜잭션 경계"];
    T["DTO<br/>Request.toXxx · Response.from/of"];
    R["Repository · Client<br/>XxxRepository · XxxQueryDslRepository · RedisXxxCache · RedisXxxStore · XxxClient"];
    E["Entity<br/>규칙 · 불변식"];
    C --> S;
    C --> T;
    L --> S;
    S --> T;
    S --> R;
    S --> E;
    T --> E;
```

| 계층 | 자리 | 하는 일 |
| --- | --- | --- |
| Controller | `{도메인}/controller/` | HTTP ↔ `Request`/`Response`, 입력이 비었는지 검증, 서비스에 위임 |
| EventListener | `core/{도메인}/listener/` | 이벤트를 언제·어떤 순서로 받을지(`@EventListener`·`@TransactionalEventListener`·`@Async`·`@Order`)만 정하고 서비스 메서드 하나에 위임 |
| Service | `{도메인}/service/` | API 마다 공개 메서드 하나 — 흐름과 트랜잭션 경계 |
| DTO | `{도메인}/dto/` | 바깥과 주고받는 형태와 그 변환(`toXxx`·`from`·`of`) |
| Repository · Cache · Store · Client | `repository/`·`cache/`·`store/`·`infra/` | DB·Redis·외부 서비스 접근. 여러 도메인이 함께 쓰는 외부 연동은 `global/infra/` 에 둔다. |
| Entity | `{도메인}/domain/` | 값 범위·소유권·상태 규칙. JPA 엔티티가 곧 도메인 모델이다 |

- **서비스가 처리 흐름을 조정한다.** 공개 메서드에서 조회·검증·저장 순서가 드러나게 하고, 필요한 리포지토리나 다른 서비스를 주입한다.
- **판단은 이름을 가진 자리에 둔다.** 엔티티와 값 객체가 소유권·상태 등의 규칙을 지킨다. 리포지토리는 조회 결과를 반환하고, 서비스가 조회 실패 시 어떤 오류를 반환할지 정한다.
- **서비스끼리 순환 의존하지 않는다.** `LayerArchitectureTest` 가 서비스 클래스 사이의 순환 의존을 검사한다. [서비스 조합과 순환 의존 검사](decisions/2026-12-12-service-dependencies.md)에 결정 근거가 있다.
- **컨트롤러는 자기 서비스에 위임만 한다.** 결과를 합치는 것은 생성 응답(식별자 → 상세)뿐이다.
- **null 은 기본 금지다.** null 일 수 있는 값만 `@Nullable` 로 표기하고, 빌드의 NullAway 가 어긋난 역참조를 오류로 막는다.

## 바운디드 컨텍스트와 의존 방향

`core` 바로 아래 폴더가 바운디드 컨텍스트다. 화살표는 참조하는 쪽에서 참조하는 대상으로 향한다. 여러 컨텍스트의 입출력을 조합하는 `controller`와 `dto`에서 시작하는 참조는 제외한다.

```mermaid
graph LR;
    auth --> user;
    auth --> app;
    notification --> social;
    notification --> user;
    report --> social;
    report --> user;
    ranking --> social;
    ranking --> training;
    ranking --> user;
    social --> training;
    social --> exercise;
    social --> user;
    training --> exercise;
    training --> user;
    user --> exercise;
```

그림은 현재 코드의 직접 참조를 나타낸다. `BoundedContextArchitectureTest`(ArchUnit)가 순환 의존과 금지된 참조를 검사한다.

| 규칙 | 뜻 |
| --- | --- |
| 컨텍스트 사이에 순환 의존이 없다 | 두 컨텍스트가 서로를 참조하지 않는다 |
| 카탈로그(`exercise`)는 다른 컨텍스트를 모른다 | 종목 데이터는 가장 아래에 있다 |
| 프로필(`user`)은 카탈로그 말고 다른 컨텍스트를 모른다 | |
| 트레이닝은 소셜과 그 위 컨텍스트를 모른다 | 기록을 저장하는 코드는 피드가 있는지 모른다 |
| 소셜은 알림을 모른다 | 좋아요·댓글 코드는 알림이 있는지 모른다 |
| 계정(`auth`)은 소셜·트레이닝·알림을 모른다 | 탈퇴가 다른 컨텍스트의 데이터를 직접 지우지 않는다 |
| 이벤트 리스너는 리포지토리를 직접 쓰지 않는다 | 리스너는 서비스에 위임만 한다 |

같은 컨텍스트 안에서는 서비스가 다른 기능의 리포지토리를 직접 쓴다.

## 이벤트로 이어지는 흐름

아래쪽 컨텍스트는 위쪽 컨텍스트를 참조할 수 없으므로, 위쪽이 해야 할 일은 이벤트로 알린다. 이벤트 record 는 발행하는 쪽 도메인의 `event/` 에 있고, 받는 쪽 도메인의 `listener/` 에 있는 `{대상}EventListener` 가 받아 제 서비스에 위임한다. 도메인의 `listener/` 를 열면 그 도메인이 어떤 이벤트를 언제 처리하는지 보인다.

리스너의 애너테이션이 처리 시점을 정한다.

| 애너테이션 | 처리 시점 | 쓰는 곳 |
| --- | --- | --- |
| `@EventListener` | 발행한 트랜잭션 안에서 바로 | 함께 성공하거나 함께 실패해야 하는 것 — 피드 생성·삭제, 알림 저장, 탈퇴 정리 |
| `@TransactionalEventListener` | 커밋 뒤 | 되돌릴 수 없는 외부 반영 — 캐시 무효화, Redis 반응 수, 타임라인 초기화, 슬랙 알림 |
| `@Async` + `@TransactionalEventListener` | 커밋 뒤, 다른 스레드에서 | 요청을 붙잡지 않아도 되는 것 — 타임라인 fan-out, 푸시 발송, 랭킹 보드 반영 |

운동 기록 하나를 저장하면 다음이 이어진다.

```mermaid
graph TD;
    W["WorkoutService.createWorkout"];
    W -->|"WorkoutRecordedEvent — 같은 트랜잭션"| F["FeedService.createFeed<br/>피드와 fan-out 아웃박스 저장"];
    W -->|"WorkoutChangedEvent — 커밋 뒤 · 비동기"| R["RankingBoardService.updateUserRankings<br/>이 사용자의 랭킹 보드 점수 갱신"];
    F -->|"FeedCreatedEvent — 커밋 뒤 · 비동기"| T["FeedFanOutService.relayFanOut<br/>SQS에 피드 ID 발행"];
```

탈퇴는 `AccountService.withdraw` 가 `UserWithdrawnEvent` 를 발행하고, 컨텍스트마다 제 데이터를 같은 트랜잭션에서 지운다. 지우는 순서는 외래 키가 정하므로 리스너의 `@Order` 로 고정한다(알림 → 소셜 → 트레이닝 → 프로필, 마지막에 계정). 테스트 DB 는 엔티티로 만들어 컨텍스트 사이 외래 키가 없으므로, CI 가 `db/schema.sql` 로 만든 스키마에서 `WithdrawalAcceptanceTest` 를 한 번 더 돌려 이 순서를 확인한다.

## 피드 조회 구조

피드 조회에는 타임라인, 운동 요약을 담은 카드, 작성자 정보, 좋아요·댓글 수가 필요하다. 사용자별로 저장하는 것은 작성 시각을 점수로 쓰는 타임라인의 피드 ID 목록이다. 카드와 반응 수는 피드별로, 프로필은 작성자별로 공유한다.

**타임라인 — fan-out on write.** 새 피드 ID를 작성자의 타임라인에 넣는다. 공개 글은 팔로워의 타임라인에도 넣는다. 조회할 때는 한 페이지 분량의 ID를 읽고 삭제된 글을 걸러 낸다.

```mermaid
graph LR;
    A["FeedService.createFeed<br/>피드 + 아웃박스 행을 한 트랜잭션으로 저장"];
    B["FeedFanOutService.relayFanOut<br/>커밋 뒤 SQS 로 보내고 아웃박스 행 삭제"];
    Q[("SQS")];
    C["FeedFanOutListener → FeedFanOutService.fanOut<br/>공개 범위에 따라 타임라인에 ID 추가"];
    D["retryPendingFanOuts<br/>10초 넘게 남은 아웃박스 행을 다시 보낸다"];
    A --> B --> Q --> C;
    D --> Q;
```

- 피드 저장과 "팔로워에게 퍼뜨려야 한다"는 기록(`FeedFanOutOutbox`)을 한 트랜잭션에 넣는다. 커밋 직후 프로세스가 죽어도 아웃박스 행이 남고, 주기 작업 `retryPendingFanOuts` 가 다시 보낸다.
- 팔로워 수만큼 걸리는 쓰기는 요청 스레드가 아니라 SQS 소비 쪽에서 한다. 큐 주소가 없는 환경(로컬·테스트)에서는 같은 프로세스에서 바로 넣는다.
- 타임라인이 없거나 남은 TTL이 10초 이하면 `FeedTimelineService.readHomeTimeline`이 DB에서 최신 글을 읽어 목록을 다시 채운다. 기존 키에 `ZADD`로 합쳐 그사이에 도착한 글을 보존한다. 다음 페이지 유무까지 확인하려면 100건을 넘어 읽어야 하는 경우(`offset + limit >= 100`)와 Redis 조회 실패 시에는 DB에서 페이지를 읽는다.
- 팔로우·언팔로우·차단을 하면 그 사용자의 타임라인을 지워 다음 조회 때 다시 만들게 한다.

### 피드 Redis 키

`<viewerId>`는 조회자, `<authorId>`는 작성자, `<feedId>`는 글의 UUID로 바꾼다. 중괄호는 실제 키에 남는다. 예를 들어 조회자가 `U7`이라면 `timeline:{U7}`이고, `{dirty}`는 모든 피드에 공통인 고정 문자열이다.

| 키 형식 | 자료형 | 저장값과 수명 |
| --- | --- | --- |
| `timeline:{<viewerId>}` | ZSET | 멤버는 피드 ID, 점수는 생성 시각(Unix epoch 기준 마이크로초). 최근 100개를 남긴다. 새 글을 전달할 때 `EXPIRE timeline:{U7} 10 NX`처럼 만료 시간이 없는 키에만 10초를 설정한다. DB에서 다시 채우면 7일로 설정한다. |
| `feed-card:v1:<feedId>` | STRING | `FeedCard` JSON. 작성자 ID, 공개 범위, 무게 숨김 설정, 운동 요약 등을 1일 보관한다. |
| `feed-author:v1:<authorId>` | STRING | `FeedAuthor` JSON. 사용자 ID, 닉네임, 프로필 이미지 URL을 1일 보관한다. |
| `feed-reaction:count:<feedId>` | HASH | `LIKE`와 `COMMENT` 필드에 현재 개수를 저장한다. 캐시를 채우거나 수를 바꾸면 TTL을 1일로 설정한다. |
| `feed-reaction:{dirty}:pending` | SET | 다음 일괄 반영을 기다리는 피드 ID. |
| `feed-reaction:{dirty}:flushing` | SET | DB 반영 중인 피드 ID. 커밋 후 잠금 소유권을 확인하고 집합을 지운다. |
| `feed-reaction:touched` | SET | 원본과 다시 대조할 피드 ID. |
| `feed-reaction:reconciling` | SET | 최대 500개씩 가져온 보정 대상 ID. 보정 성공 후 집합을 지운다. |
| `feed-reaction:lock` | STRING | 반영과 보정이 공유하는 잠금 토큰. 소유자가 작업을 마치면 해제하며 TTL은 60초다. |

**피드 조회.** `FeedQueryService.getFeeds`가 타임라인의 ID 순서에 맞춰 카드를 읽는다. `FeedCardService`와 `FeedAuthorService`는 각각 `MGET`으로 읽고 누락된 항목만 DB에서 채운다. 카드나 작성자 정보가 바뀌면 30초간 빈 값을 두므로, 수정 전에 시작된 조회가 `SET NX`로 옛 값을 되살릴 수 없다. 조회자의 팔로우 관계와 공개 범위를 확인하고 응답을 만들 때 무게 숨김과 본인의 좋아요 여부를 적용한다.

**반응 수 조회.** `FeedReactionCountService.readAll`은 피드별 `HMGET`을 파이프라인으로 보낸다. 필드가 빠진 피드만 `feed.like_count`와 `feed.comment_count`에서 읽어 채운다. Redis 조회에서 `DataAccessException`이 발생하면 요청한 피드들의 원본 좋아요와 댓글을 DB에서 일괄 집계한다.

**좋아요·댓글 수 write-back.** 인기 피드의 한 행에 쓰기가 몰리는 것을 줄인다. 좋아요·댓글 원본을 커밋한 뒤 Redis에서 수를 증감한다. 두 집계 필드가 모두 있으면 DB를 읽지 않는다. 없을 때만 피드의 집계 컬럼을 읽어 누락된 필드를 초기화한다. 증감과 TTL 갱신, 반영·보정 대상 등록은 Lua로 함께 실행한다. 현재 키는 단일 Redis 인스턴스를 전제한다.

- 1분마다 `RENAMENX`로 `pending`을 `flushing`으로 옮기고 최신 절댓값을 DB에 쓴다. 이전에 처리하던 `flushing`이 남았으면 먼저 재시도한다. 반영 중 새로 바뀐 피드는 `pending`에 남는다.
- 매일 `SMOVE`로 `touched`의 피드 ID를 최대 500개씩 `reconciling`으로 옮긴 뒤 원본을 재집계한다. 보정 중 다시 바뀐 캐시는 지우지 않고 다음 보정에서 처리한다.
- 두 작업은 락을 공유한다. 서비스는 DB 갱신 후 커밋 직전에 소유권을 확인한다. 저장소는 커밋 성공 후 소유권을 다시 확인하고 처리 목록을 지운다. 실패하면 다음 실행이 남은 목록부터 재시도한다.
- 원본 커밋과 Redis 기록은 별개다. Redis 장애로 보정 대상 등록까지 누락되면 전체 보정(`PUT /internal/v1/feed-reaction-counts?all=true`)으로 복구한다.

### 랭킹 보드

주·월 랭킹은 각 기간의 운동 기록에 저장된 총 볼륨과 실제 운동 시간을 사용자별로 합산한다. 지금 주·달의 보드를 Redis ZSET 으로 두고, 기록이 바뀐 사용자의 점수만 커밋 뒤 갱신한다(`RankingBoardService.updateUserRankings`). 5분마다 DB 집계로 보드를 통째로 다시 만들어 어긋남을 바로잡는다(`rebuildBoards`). 보드가 없거나 Redis 가 닿지 않으면 QueryDSL 집계 쿼리로 응답한다.

## 주기 작업

주기 작업은 `@Scheduled` 로 돌리지 않는다. 배포 중에는 새 컨테이너와 옛 컨테이너가 함께 떠 있어 같은 작업이 두 번 돈다. 대신 서비스 메서드를 `Internal{대상}Controller` 의 `/internal/v1/**`(인증 없음)로 열고, 서버의 cron 이 컨테이너 안에서 한 번 부른다. 밖에서 오는 `/internal`·`/actuator` 요청은 앞단 nginx 가 404 로 막는다.

| 경로 | 하는 일 | 운영 주기 |
| --- | --- | --- |
| `POST /internal/v1/feed-fan-out-relays` | 남은 fan-out 아웃박스 다시 보내기 | 1분 |
| `POST /internal/v1/feed-reaction-count-flushes` | 좋아요·댓글 수를 DB 에 반영 | 1분 |
| `PUT /internal/v1/ranking-boards` | 랭킹 보드 재구축 | 5분 |
| `PUT /internal/v1/feed-reaction-counts` | 좋아요·댓글 수 다시 세어 보정 | 하루 |
| `PUT /internal/v1/follower-counts` | 팔로워 수 보정 | 하루 |
| `DELETE /internal/v1/expired-reports` | 접수 1년이 지난 신고 삭제 | 하루 |

## 설계 선택과 그 대가

구조를 정하면서 얻은 것과 치른 것을 함께 적는다.

**서비스가 `api.dto` 의 `Request`·`Response` 를 직접 쓰고, DTO 가 자기 변환을 가진다.**
서비스는 `Request` 를 받아 `Response` 를 돌려주고, 요청 → 엔티티(`request.toRoutine(userId)`)와 조회 결과 → 응답(`RoutineDetailResponse.of(routine, exercises)`)은 DTO 가 한다. 얻는 것은 두 가지다. 서비스 공개 메서드에 흐름만 남아 메서드 하나로 API 를 읽을 수 있고, 매퍼·커맨드 객체 같은 중간 계층이 없어 필드 하나를 더할 때 고칠 파일이 적다. 대가는 `domain` 의 서비스가 `api.dto` 를 참조하고 `api.dto` 가 다시 `domain` 의 엔티티를 참조해, 두 패키지가 서로를 안다는 점이다. 서비스를 HTTP 가 아닌 진입점에서 다시 쓰려면 그 DTO 를 함께 가져가야 하고, 응답 모양이 바뀌면 서비스 테스트도 바뀐다. 엔티티만은 `Request`·`Response` 를 참조하지 않게 지킨다. 2026-10-25 에 유스케이스·`Input`·`Output`·매퍼로 나눈 구조를 써 보았으나 흐름 한 줄에 파일 다섯 개가 걸려 지금 구조로 돌아왔다.

**JPA 엔티티가 곧 도메인 모델이다.**
도메인 모델과 영속성 엔티티를 따로 두고 변환하지 않는다. 변환 코드와 같은 값을 담은 사본이 없는 대신, 도메인 규칙이 JPA 애너테이션·지연 로딩과 같은 클래스에 산다.

**서비스를 조합해 조회 절차를 나눈다.**
피드를 조회할 때 `FeedQueryService.getFeeds`는 `FeedTimelineService`로 피드 ID를 읽고, `FeedCardService`와 `FeedAuthorService`로 카드와 작성자 정보를 모은다. 캐시 처리와 DB 조회가 각 서비스에 모이므로, 전체 흐름을 볼 때는 호출 관계를 따라가야 한다.

**컨텍스트 사이를 이벤트로 잇는다.**
트레이닝이 소셜을, 소셜이 알림을 모르게 되어 의존이 한 방향으로 유지된다. 대가는 "기록을 저장하면 무슨 일이 일어나는가"가 `WorkoutService` 한 파일에서 보이지 않는다는 점이다. 리스너를 도메인마다 `listener/` 에 모으고 리스너에는 위임만 두어, 이벤트를 따라가는 길을 줄였다.

**Redis 를 주 저장소가 아니라 다시 만들 수 있는 사본으로 쓴다.**
타임라인·카드 캐시·랭킹 보드는 Redis 조회 장애 때 DB로 응답한다. 반응 수는 캐시 값이 없으면 DB 집계 컬럼을 읽고 Redis 조회가 실패하면 원본을 다시 센다. 대가는 같은 조회에 경로가 둘씩 있다는 점과, 반응 수·랭킹이 짧은 시간 동안 DB 와 다를 수 있다는 점이다. 주기 작업이 이 차이를 바로잡는다.

**단일 모듈이다.**
2026-10-31 에 Gradle 멀티모듈을 한 모듈로 합쳤다. 빌드가 단순하고 기능 하나를 고치려고 모듈을 오가지 않는다. 대신 모듈 경계가 막아 주던 의존을 컴파일러가 막지 않으므로, 컨텍스트 사이 의존은 ArchUnit 테스트가 대신 막는다.

## 테스트

테스트는 대상 클래스와 같은 패키지에 둔다. 종류는 클래스 이름이 말한다.

```
src/test/java/com/fitset
├── BoundedContextArchitectureTest   컨텍스트 의존 규칙(ArchUnit)
├── LayerArchitectureTest            계층 이름·위치·주입 규칙(ArchUnit)
├── core/<도메인>/
│   ├── controller/         인수 — @SpringBootTest + MockMvc           {기능}AcceptanceTest
│   │                       문서 — 서비스 목 + REST Docs               {대상}ApiDocumentTest
│   ├── dto/                요청 계약(Validator)                       XxxRequestTest
│   ├── domain/             엔티티·값 객체 단위                         XxxTest
│   ├── service/            서비스 단위 — 리포지토리 목                 {대상}ServiceTest
│   └── repository/         리포지토리 슬라이스 — @DataJpaTest          XxxRepositoryTest
│                           Redis 저장소 — Redis 컨테이너               RedisXxxCacheTest · RedisXxxStoreTest
├── core/support/           앱 인수·문서·리포지토리 테스트의 공통 부모
├── admin/<도메인>/          관리자 — controller/(인수·문서) · service/ · domain/ · repository/ · dto/
├── admin/support/          관리자 인수·문서 테스트의 공통 부모
├── fixture/<도메인>/        요청 record·엔티티를 만드는 픽스처           XxxFixture
└── global/                 설정 · 인증 · 예외 핸들러 · 외부 연동 단위
```

- 로직은 스프링을 띄우지 않는 단위 테스트로 두껍게, 흐름은 인수 테스트로 얇게 검증한다. 실패 분기는 단위 테스트가 덮고, 인수 테스트에는 인증·검증 연결·롤백·여러 API 시나리오처럼 컨텍스트를 띄워야 보이는 것만 둔다.
- DB 를 쓰는 테스트는 운영과 같은 MySQL 8.4 컨테이너에서 돈다. 내장 DB 로 바꾸지 않는다.
- 문서 테스트는 응답 필드를 적어 둔 목록과 실제 응답을 대조한다. 어긋나면 실패하므로 API 스펙이 코드와 달라질 수 없다.
- 클래스·메서드 이름은 영어, 설명은 `@DisplayName` 한글 문장이다.
