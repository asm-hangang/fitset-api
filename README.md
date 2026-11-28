# FitSet API

스마트워치로 웨이트 트레이닝을 자동 기록하고, 운동 기록을 공유하는 앱 **FitSet** 의 백엔드 API 서버.

[웹사이트](https://fitset.co.kr/) · [Google Play](https://play.google.com/store/apps/details?id=com.teamhangang.fitset&hl=ko) · [App Store](https://apps.apple.com/kr/app/%ED%94%BC%ED%8A%B8%EC%85%8B-%ED%97%AC%EC%8A%A4-%EC%9A%B4%EB%8F%99%EC%9D%BC%EC%A7%80-%ED%9A%9F%EC%88%98-%EC%9E%90%EB%8F%99-%EA%B8%B0%EB%A1%9D-ai-%EB%A3%A8%ED%8B%B4/id6827933616)

<p align="center">
  <img src="docs/images/demo-watch-record.gif" width="640" alt="워치가 세트와 횟수를 자동으로 기록하는 화면">
</p>

- AI·SW마에스트로 17기 팀 프로젝트로, 2026년 11월 3일 Google Play 에 출시했다(다운로드 2,600+).
- 운동 기록·루틴·소셜 피드·랭킹·알림·관리자 API 를 한 서버에서 제공한다.
- 일일 활성 사용자 100만 명의 피크를 가정한 부하 테스트에서 홈 피드 시나리오 **1,479 TPS**(목표 1,400 TPS, p95 200ms 이하)를 냈다.

## 목차

1. [시스템 구성](#시스템-구성)
2. [주요 기능과 아키텍처](#주요-기능과-아키텍처)
   - [운동 기록 저장](#1-운동-기록-저장)
   - [홈 피드](#2-홈-피드)
   - [좋아요·댓글 수](#3-좋아요댓글-수)
   - [피드 전달 보장](#4-피드-전달-보장)
   - [랭킹](#5-랭킹)
3. [부하 테스트](#부하-테스트)
4. [코드 구조](#코드-구조)
5. [배포와 운영](#배포와-운영)
6. [기술 스택](#기술-스택)
7. [로컬 실행](#로컬-실행)

## 시스템 구성

![FitSet 시스템 구성도](docs/images/architecture.png)

| 구성 요소 | 역할 |
| --- | --- |
| API 서버 | 앱 API(`/api/v1/**`)와 관리자 API(`/api/v1/admin/**`)를 한 프로세스에서 제공한다 |
| MySQL | 운동 기록·피드·사용자의 원본 저장소 |
| Redis | 홈 타임라인, 피드 카드 캐시, 좋아요·댓글 수, 랭킹 보드. 모두 DB 에서 다시 만들 수 있는 사본이다 |
| SQS + DLQ | 피드를 팔로워 타임라인에 퍼뜨리는 fan-out 작업 큐 |
| S3 | 미디어와 워치용 운동 인식 모델 파일 |
| CronJob | 반영·보정·재전송·랭킹 재구축 주기 작업 6개를 내부 API 로 호출한다 |
| 외부 서비스 | FCM 푸시, 카카오·구글·애플 로그인, 슬랙 알림, Datadog APM·로그·메트릭 |

## 주요 기능과 아키텍처

### 1. 운동 기록 저장

<p align="center">
  <img src="docs/images/demo-workout-save.gif" width="640" alt="운동을 마치고 기록을 저장하는 화면">
</p>

워치가 종목·세트·횟수·심박을 기록하고, 운동이 끝나면 앱이 기록을 한 번에 저장한다. 저장 한 번으로 피드 생성과 랭킹 반영이 이어지지만, 기록을 저장하는 코드는 피드와 랭킹이 있는지 모른다. 컨텍스트 사이는 이벤트로만 잇는다.

```mermaid
graph LR;
    A["앱·워치"] -->|"POST /api/v1/workouts"| W["WorkoutService.createWorkout<br/>기록·세트·심박 저장"];
    W -->|"WorkoutRecordedEvent<br/>같은 트랜잭션"| F["FeedService.createFeed<br/>피드 + 아웃박스 저장"];
    W -->|"WorkoutChangedEvent<br/>커밋 뒤 · 비동기"| R["RankingService.updateBoards<br/>랭킹 보드 점수 갱신"];
    F -->|"FeedCreatedEvent<br/>커밋 뒤 · 비동기"| T["FeedTimelineService.relayFanOut<br/>팔로워 타임라인으로 전달"];
```

- **재전송해도 한 번만 저장된다.** 앱이 기록마다 만든 `clientId` 를 함께 보내고, 같은 사용자의 같은 `clientId` 가 이미 있으면 새로 저장하지 않고 기존 기록을 돌려준다. 워치·폰 사이 연결이 끊겨 앱이 다시 보내도 기록이 둘로 늘지 않는다.
- **이벤트의 처리 시점은 리스너 애너테이션이 정한다.** 기록과 함께 성공하거나 실패해야 하는 피드 생성은 같은 트랜잭션(`@EventListener`)에서, 되돌릴 수 없는 랭킹 반영과 fan-out 은 커밋 뒤 다른 스레드(`@Async` + `@TransactionalEventListener`)에서 처리해 저장 응답을 붙잡지 않는다.
- **의존 방향은 빌드가 강제한다.** 트레이닝 → 소셜 방향의 참조는 ArchUnit 테스트(`BoundedContextArchitectureTest`)가 빌드에서 막는다.

### 2. 홈 피드

<p align="center">
  <img src="docs/images/demo-home-feed.gif" width="320" alt="홈 피드를 스크롤하는 화면">
</p>

홈 피드는 조회가 쓰기보다 약 100배 많다. 그래서 조회할 때 팔로우한 사용자의 글을 모으지 않고, 글을 쓸 때 팔로워의 타임라인에 미리 넣어 둔다(fan-out on write). 목록에 필요한 카드 내용은 cache-aside 로 읽는다.

```mermaid
graph LR;
    subgraph 쓰기
        P["피드 생성"] --> O["팔로워 타임라인에 id 추가<br/>ZSET timeline:{userId}"];
    end
    subgraph 읽기
        Q["GET /api/v1/feeds"] --> H["HomeTimelineReader<br/>타임라인에서 id 한 페이지"];
        H --> C["FeedCardReader · FeedAuthorReader<br/>카드·작성자 캐시, 없는 것만 DB"];
        C --> V["보는 사람 기준 적용<br/>공개 범위 · 무게 숨김"];
    end
```

- **타임라인에는 id 만 둔다.** 사용자마다 최신 100개를 Redis ZSET 에 두고 7일 동안 보관한다. 이미 타임라인이 있는 사용자에게만 추가하므로, 메모리는 최근에 접속한 사용자 수에만 비례한다.
- **타임라인이 없으면 DB 에서 다시 만든다.** 처음 접속했거나 만료됐거나 팔로우 관계가 바뀌어 지운 경우, `HomeTimelineReader` 가 DB 에서 최신 100개를 모아 다시 만든다. 재구축을 시작할 때 짧게 표시를 남겨, 재구축 도중 등록된 글도 fan-out 을 받아 결과에 합쳐지게 한다.
- **카드는 보는 사람과 무관한 모양으로 캐시한다.** 제목·운동 요약·근육(`feed-card:v1:*`)과 닉네임·프로필 이미지(`feed-author:v1:*`)는 누가 보든 같으므로 하루 동안 캐시해 여러 요청이 나눠 쓴다. 공개 범위와 무게 숨김처럼 보는 사람에 따라 달라지는 것은 응답을 만들 때 적용한다.
- **수정 직후 옛 값이 다시 캐시되지 않게 한다.** 글이 바뀌면 키를 지우는 대신 30초 동안 빈 값을 두고, 캐시는 `SET NX` 로만 채운다. 수정 전에 시작된 조회가 옛 데이터를 다시 써 넣지 못한다.
- **Redis 가 비거나 닿지 않으면 DB 로 같은 답을 만든다.** 100개를 넘는 페이지도 DB 쿼리로 읽는다.

이 구조로 한계 처리량이 200 TPS 에서 1,377 TPS 로 올랐고, 요청당 DB CPU 시간은 8.7ms 에서 1.16ms 로 줄었다.

### 3. 좋아요·댓글 수

<p align="center">
  <img src="docs/images/demo-like-comment.gif" width="320" alt="피드에 좋아요와 댓글을 남기는 화면">
</p>

좋아요가 생길 때마다 `feed` 행의 수를 고치면 인기 있는 글 한 행에 쓰기가 몰려 행 잠금을 기다리게 된다. 좋아요·댓글 행은 바로 DB 에 저장해 원본으로 두고, **수만 Redis 에서 먼저 바꾼 뒤 1분마다 DB 에 반영한다**(write-back).

```mermaid
graph LR;
    L["좋아요 · 댓글<br/>행은 DB 에 바로 저장"] -->|"커밋 뒤"| R["Redis HINCRBY<br/>feed-reaction:count:{feedId}<br/>바뀐 피드 id 를 pending 집합에"];
    R -->|"1분마다"| F["flushReactionCounts<br/>pending → flushing 으로 바꾸고<br/>현재 수를 DB 컬럼에 쓰기"];
    R -->|"하루마다"| C["reconcileReactionCounts<br/>좋아요·댓글 행을 다시 세어 보정"];
    G["피드 조회"] --> R;
```

- **Redis 에는 증감이 아니라 현재 수를 둔다.** 처음 증감할 때 DB 컬럼 값을 `HSETNX` 로 채운 뒤 `HINCRBY` 로 바꾸므로, Redis 의 값이 곧 화면에 보일 수다. 조회는 이 값을 읽고, 없으면 DB 컬럼을 읽는다.
- **반영은 다시 실행해도 결과가 같다.** 반영 작업은 바뀐 피드 목록(`pending`)을 `flushing` 으로 옮겨 그 사이 들어온 증감과 섞이지 않게 하고, 현재 수를 그대로 컬럼에 쓴다. 커밋 뒤에 `flushing` 을 지우므로, 중간에 실패하면 다음 반영이 같은 목록을 다시 쓴다. 반영 작업끼리는 토큰을 가진 Redis 락으로 겹치지 않게 한다.
- **어긋난 수는 원본으로 바로잡는다.** 하루 한 번 최근 반응이 있었던 피드의 좋아요·댓글 행을 다시 세어 컬럼과 맞춘다.

같은 부하(594 TPS)에서 좋아요 API 의 p95 가 원자적 `UPDATE` 방식의 1,034ms 에서 37ms 로 줄었고, 홈 피드 전체 처리량은 1,377 TPS 에서 1,632 TPS 로 올랐다.

### 4. 피드 전달 보장

<p align="center">
  <img src="docs/images/demo-feed-delivery.gif" width="640" alt="기록을 공유하면 팔로워의 홈 피드에 나타나는 화면">
</p>

팔로워에게 글을 퍼뜨리는 작업은 팔로워 수만큼 Redis 쓰기가 생긴다(팔로워 3만 7천 명이면 682ms). 그래서 요청 스레드가 아니라 SQS 소비자가 처리한다. DB 저장과 메시지 발행은 한 트랜잭션으로 묶이지 않으므로, **트랜잭셔널 아웃박스**로 둘 중 하나만 성공하는 경우를 막는다.

```mermaid
graph LR;
    A["FeedService.createFeed<br/>피드 + 아웃박스 행을<br/>한 트랜잭션으로 저장"] -->|"커밋 뒤"| B["relayFanOut<br/>SQS 로 보내고 아웃박스 행 삭제"];
    B --> Q[("SQS")];
    Q --> C["FeedFanOutListener → fanOut<br/>작성자·팔로워 타임라인에 ZADD"];
    Q -->|"5번 실패"| D[("DLQ")];
    E["relayLeftFanOuts · 1분마다<br/>10초 넘게 남은 행을 다시 보냄"] --> Q;
```

- **커밋 직후 서버가 죽어도 전달된다.** 피드와 "팔로워에게 퍼뜨려야 한다"는 기록을 같은 트랜잭션에 남기므로, 발행 전에 파드가 내려가도 아웃박스 행이 남는다. 주기 작업이 10초 넘게 남은 행을 다시 보낸다. 10초는 커밋 직후 정상 전송 중인 행과 겹치지 않게 두는 여유다.
- **중복 전송을 허용한다.** 재전송할 행을 잠그지 않는 대신, 타임라인 추가가 같은 점수의 `ZADD` 라 여러 번 실행해도 결과가 같다. CDC(Debezium)도 검토했지만 커넥터와 Kafka 를 따로 운영해야 해서 주기 재전송을 골랐다.
- **큐가 없는 환경에서는 같은 프로세스에서 바로 넣는다.** 로컬과 테스트는 SQS 없이 같은 코드 경로로 돈다.

팔로워 9,556명인 계정으로 SQS 전송 실패, 저장 직후 파드 3개 강제 종료, 전송 전 파드 0개 축소를 직접 만들어 확인했고, 네 경우 모두 유실이 없었다(DLQ 0건). 처리량은 1,632 TPS 에서 1,479 TPS 로 9% 줄었지만 목표를 넘겼다.

### 5. 랭킹

<p align="center">
  <img src="docs/images/demo-ranking.gif" width="320" alt="주간 운동 볼륨 랭킹 화면">
</p>

주·월 단위로 운동 볼륨과 운동 시간 랭킹을 전체·팔로잉 범위로 보여 준다. 기간 안의 모든 세트를 매번 집계하지 않도록, 지금 주·달의 보드를 Redis ZSET 으로 둔다.

```mermaid
graph LR;
    W["WorkoutChangedEvent<br/>기록 저장·수정·삭제"] -->|"커밋 뒤 · 비동기"| U["updateBoards<br/>그 사용자 점수만 다시 계산해 ZADD"];
    J["rebuildBoards · 5분마다"] -->|"DB 집계로 새 키를 만들고 RENAME"| B[("ZSET<br/>ranking:workout-volume:*<br/>ranking:workout-duration:*")];
    U --> B;
    Q["랭킹 조회"] --> B;
    Q -.->|"보드가 없거나 Redis 장애"| D["QueryDSL 집계 쿼리"];
```

- **기록이 바뀐 사용자의 점수만 고친다.** 기록이 저장·수정·삭제되면 커밋 뒤 그 사용자의 이번 주·이번 달 점수를 DB 에서 다시 계산해 보드에 쓴다.
- **보드를 통째로 갈아 끼운다.** 5분마다 DB 집계로 임시 키에 새 보드를 만든 뒤 `RENAME` 으로 바꾸므로, 재구축 중에도 조회는 비거나 반쯤 찬 보드를 보지 않는다.
- **팔로잉 범위는 같은 보드에서 고른다.** 팔로잉 랭킹은 보드를 따로 두지 않고, 전체 보드에서 나와 팔로잉한 사용자의 점수만 골라 순위를 매긴다.
- **보드가 없으면 DB 로 답한다.** 보드가 없거나 Redis 가 닿지 않으면 같은 순위를 QueryDSL 집계 쿼리로 만든다.

## 부하 테스트

목표는 **1,400 TPS 이상, p95 200ms 이하**다. 일일 활성 사용자 100만 명이 1인당 하루 30회 요청하면 평균 초당 약 300건이고, 피크를 평균의 3배로 보면 초당 약 1,000건이다. 피크에서 사용률이 약 70%가 되도록 목표를 정했다. 실제 트래픽이 아니라 부하 테스트 목표를 정하기 위한 가정이다.

| 항목 | 내용 |
| --- | --- |
| 인프라 | EKS m7i.large 노드 4대(API 파드 3개, k6 1개), RDS db.m7g.large, ElastiCache cache.m7g.large |
| 데이터 | 1년치 데이터 — 운동 기록 718만 건, 세트 1.25억 건, 팔로우 472만 건 |
| 시나리오 | 1만 명의 토큰으로 홈 피드 조회 100번에 기록 저장 1번 비율, k6 ramping arrival rate |
| 한계 TPS | 10초 구간의 p95 가 200ms 를 넘거나 오류가 난 구간이 두 번 연속 나오기 직전의 도착률 |

| 단계 | 한계 TPS | 요청당 DB CPU 시간 | 다음 병목 |
| --- | ---: | ---: | --- |
| 조회할 때 모으기(fan-out on read) | 200 | 8.7ms | 타임라인 쿼리 |
| [홈 피드](#2-홈-피드) — 쓸 때 퍼뜨리기 + 카드 캐시 | 1,377 | 1.16ms | 좋아요·댓글 수 |
| [좋아요·댓글 수](#3-좋아요댓글-수) — write-back | 1,632 | 0.92ms | API 파드 CPU |
| [피드 전달 보장](#4-피드-전달-보장) — 아웃박스 | 1,479 | 0.94ms | API 파드 CPU |

## 코드 구조

Gradle 단일 모듈이고, `core` 바로 아래 폴더가 바운디드 컨텍스트다. 컨텍스트 사이 참조는 아래 방향으로만 흐르며, 거꾸로 알려야 할 일은 이벤트로 알린다.

```mermaid
graph LR;
    auth --> user;
    auth --> app;
    notification --> social;
    notification --> user;
    report --> social;
    report --> user;
    ranking --> social;
    ranking --> user;
    social --> training;
    social --> exercise;
    social --> user;
    training --> exercise;
    training --> user;
    user --> exercise;
```

```
src/main/java/com/fitset
├── core/        앱 API — exercise · training · social · user · notification · auth · ranking · report · app
├── admin/       관리자 API — 종목 관리, 신고 처리, 콘텐츠·사용자 조회, 지표 대시보드, 앱 설정
└── global/      설정 · 인증(JWT) · 예외 · 공통 타입 · 여러 도메인이 함께 쓰는 외부 연동
```

- 컨텍스트 사이 의존 방향과 계층 이름·위치·주입 규칙은 ArchUnit 테스트가 빌드에서 막는다.
- null 일 수 있는 값만 `@Nullable` 로 표기하고, NullAway 가 어긋난 역참조를 컴파일 오류로 막는다.
- API 문서는 REST Docs 테스트가 만든다. 응답 필드가 문서와 다르면 테스트가 실패하므로 스펙이 코드와 달라지지 않는다.

계층 규칙, 이벤트 처리 시점, 설계 선택과 그 대가, 테스트 구조는 [아키텍처와 설계 규칙](docs/architecture.md) 에 있다.

## 배포와 운영

- **배포** — GitHub Actions 가 이미지를 ECR 에 올리고 EKS 의 dev·prod 네임스페이스에 롤아웃한다. 새 파드가 뜨지 못하면 이전 버전으로 자동 롤백한다.
- **주기 작업** — `@Scheduled` 를 쓰면 배포 중 새 파드와 옛 파드가 같은 작업을 두 번 돌린다. 그래서 작업을 `/internal/v1/**` 내부 API 로 열고 k8s CronJob 이 한 번씩 부른다.

  | 작업 | 주기 |
  | --- | --- |
  | 남은 fan-out 아웃박스 다시 보내기 | 1분 |
  | 좋아요·댓글 수를 DB 에 반영 | 1분 |
  | 랭킹 보드 재구축 | 5분 |
  | 좋아요·댓글 수 다시 세어 보정 | 하루 |
  | 팔로워 수 보정 | 하루 |
  | 접수 1년이 지난 신고 삭제 | 하루 |

- **모니터링** — Datadog 으로 APM·로그·메트릭을 모은다. p95 지연, 5xx 비율, 파드 메모리, 노드 CPU 가 기준을 넘거나 파드가 내려가면 슬랙으로 알린다.
- **출시 준비** — 스토어 심사에 맞춰 회원 탈퇴(데이터 즉시 삭제), 양방향 차단, 신고를 만들었다. 애플 로그인 사용자가 탈퇴하면 애플 토큰도 철회하고, 가입 동의는 항목별로 기록한다.

## 기술 스택

| 구분 | 사용 기술 |
| --- | --- |
| 언어·프레임워크 | Java 25 · Spring Boot 4.1 (Spring MVC) |
| 영속성 | Spring Data JPA · QueryDSL(OpenFeign 포크 7.0) · MySQL 8.4 |
| 캐시·랭킹·타임라인 | Redis (Lettuce) |
| 작업 큐 | AWS SQS (Spring Cloud AWS) |
| 외부 연동 | 카카오·구글·애플 OAuth, FCM, S3, 슬랙 웹훅 |
| 인프라·운영 | AWS EKS · ECR · RDS · ElastiCache · GitHub Actions · Datadog |
| 정적 분석 | Error Prone · NullAway(JSpecify `@Nullable`) · ArchUnit |
| 테스트·문서 | JUnit 5 · Mockito · Testcontainers(MySQL·Redis) · Spring REST Docs → OpenAPI 3 · JaCoCo · k6 |

## 로컬 실행

<details>
<summary>필요한 것, 설정, 명령</summary>

### 필요한 것

| 대상 | 용도 | 비고 |
| --- | --- | --- |
| JDK 25 | 빌드·실행 | Gradle 툴체인(Amazon Corretto)이 없으면 내려받는다 |
| MySQL 8.4 | 주 저장소 | `localhost:3306` 의 `fitset` 데이터베이스 |
| Redis | 닉네임 선점, 홈 타임라인, 피드 캐시, 랭킹 보드 | `localhost:6379` |
| Docker | 테스트 | Testcontainers 가 MySQL·Redis 컨테이너를 띄운다 |

아래는 값이 없어도 로컬에서 뜬다. 비어 있으면 그 기능만 생략된다.

- JWT 서명 키 — 없으면 기동할 때 키페어를 만든다.
- SQS 큐 주소(`FEED_FAN_OUT_QUEUE_URL`) — 없으면 큐 없이 같은 프로세스에서 타임라인에 넣는다.
- FCM 서비스 계정, 슬랙 웹훅 — 없으면 푸시·알림을 보내지 않는다.
- 구글·애플 클라이언트 id — 없으면 토큰의 `aud` 검증을 생략한다.

AWS 자격 증명은 운동 인식 모델 URL 발급과 관리자 썸네일 업로드에서만 쓴다.

### 설정

프로필 기본값은 `local` 이다(`SPRING_PROFILES_ACTIVE`). 로컬 설정은 `src/main/resources/application-local.yaml` 에 있고, 템플릿은 `application-local.yaml.example` 이다. DB 접속 정보는 `DB_URL`·`DB_USERNAME`·`DB_PASSWORD` 환경변수로 바꿀 수 있다.

`local` 프로필은 스키마를 엔티티에서 만들고(`ddl-auto: update`) 기동할 때 종목·근육·장비 시드(`db/seed.sql`)를 넣는다. dev·prod 는 스키마를 자동으로 바꾸지 않고 `ddl-auto: validate` 로 확인만 한다. `db/schema.sql` 은 현재 스키마를 적어 둔 참고 파일이다.

### 명령

```bash
./gradlew bootRun           # 로컬 실행 (http://localhost:8080)
./gradlew test              # 전체 테스트 — Docker 가 켜져 있어야 한다
./gradlew jacocoTestReport  # 커버리지 (build/reports/jacoco/test/html) — test 가 끝나면 함께 만든다
./gradlew bootJar           # 실행 가능 jar — 테스트와 OpenAPI 스펙 생성을 포함한다
```

로그인은 카카오·구글·애플이 발급한 토큰을 검증하므로, 로컬에서 인증이 필요한 API 를 부르려면 실제 공급자 토큰이 있어야 한다.

API 스펙은 문서 테스트가 만든다. `bootJar` 가 `build/api-spec/openapi3.yaml` 을 jar 에 담고, 그 jar 를 실행하면 Swagger UI(`/api/swagger-ui.html`)가 이 스펙을 보여 준다.

</details>

## 규약 문서

| 문서 | 내용 |
| --- | --- |
| [아키텍처와 설계 규칙](docs/architecture.md) | 패키지 구조·계층 규칙·컨텍스트 의존·이벤트 흐름·설계 선택과 그 대가·테스트 구조 |
| [API 기본 규약](docs/api-conventions.md) | 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답 |
| [코드 컨벤션](docs/code-conventions.md) | Controller·Service·Domain·Repository 계층별 규칙, Request·Response DTO, 예외·에러 코드 |
| [테스트 컨벤션](docs/test-conventions.md) | 단위·인수·문서 테스트, 리포지토리 슬라이스, 픽스처·시드 |
| [Git 컨벤션](docs/git-conventions.md) | 브랜치 전략·커밋 메시지·PR 규칙·라벨 |
| [결정 기록](docs/decisions/README.md) | 규칙이 왜 이렇게 됐는지와 버린 안 |
| [ERD](docs/erd.dbml) | 테이블 구조(DBML) |
