<div align="center">

<img src="docs/images/logo.png" width="96" alt="FitSet 로고">

# FitSet API

**스마트워치가 세트와 횟수를 알아서 세는 운동 기록 앱, FitSet의 백엔드 서버입니다.**

[![Google Play](https://img.shields.io/badge/Google_Play-414141?style=for-the-badge&logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.teamhangang.fitset&hl=ko)
[![App Store](https://img.shields.io/badge/App_Store-0D96F6?style=for-the-badge&logo=appstore&logoColor=white)](https://apps.apple.com/kr/app/%ED%94%BC%ED%8A%B8%EC%85%8B-%ED%97%AC%EC%8A%A4-%EC%9A%B4%EB%8F%99%EC%9D%BC%EC%A7%80-%ED%9A%9F%EC%88%98-%EC%9E%90%EB%8F%99-%EA%B8%B0%EB%A1%9D-ai-%EB%A3%A8%ED%8B%B4/id6827933616)
[![Website](https://img.shields.io/badge/fitset.co.kr-C8F52E?style=for-the-badge)](https://fitset.co.kr/)

[서비스 소개](#서비스-소개) · [출시 성과](#출시-성과) · [시스템 구성](#시스템-구성) · [주요 기능과 구조](#주요-기능과-구조) · [성능 테스트](#성능-테스트) · [배포와 운영](#배포와-운영) · [코드 구조](#코드-구조) · [기술 스택](#기술-스택) · [팀](#팀)

</div>

<br>

## 서비스 소개

FitSet은 갤럭시 워치를 차고 운동하면 종목, 세트, 횟수, 심박을 자동으로 기록하고, 이 기록을 피드로 공유할 수 있는 앱입니다. AI·SW마에스트로 17기 팀 프로젝트로 개발해 2026년 11월 3일 Google Play, 11월 5일 App Store에 출시했습니다.

이 저장소에는 앱 API와 관리자 API를 함께 제공하는 백엔드 서버 코드가 있습니다. 운동 기록, 루틴, 소셜 피드, 랭킹, 알림 기능을 담당합니다.

<div align="center">

| 홈 피드 처리량 | 좋아요 응답 시간(p95) | 피드 전달 유실 |
| :-: | :-: | :-: |
| **200 → 1,479 TPS** | **1,034 → 37ms** | **장애 상황 4가지에서 0건** |

<sub>일일 활성 사용자 100만 명의 피크를 가정한 부하 테스트에서 측정했습니다. 측정 방법은 [성능 테스트](#성능-테스트)에 정리했습니다.</sub>

</div>

### 주요 화면

<p align="center">
  <img src="docs/images/demo-watch-record.gif" width="49%" alt="워치가 덤벨 컬 세트를 감지해 10회를 기록하는 화면">
  <img src="docs/images/demo-workout-save.gif" width="49%" alt="폰에서 무게를 고치면 워치에 반영되고, 운동을 마쳐 기록을 저장하는 화면">
</p>

<p align="center"><sub>왼쪽은 워치가 세트를 감지해 횟수를 세는 장면, 오른쪽은 폰에서 고친 무게가 워치에 반영되고 기록을 저장하는 장면입니다.</sub></p>

| 홈 피드 | 좋아요·댓글 | 기록 공유 | 랭킹 |
| :-: | :-: | :-: | :-: |
| <img src="docs/images/demo-home-feed.gif" width="200" alt="홈 피드를 스크롤하는 화면"> | <img src="docs/images/demo-like-comment.gif" width="200" alt="피드에 좋아요를 누르고 댓글을 남기는 화면"> | <img src="docs/images/demo-feed-delivery.gif" width="200" alt="기록을 전체 공개로 저장하면 피드 맨 위에 나타나는 화면"> | <img src="docs/images/demo-ranking.gif" width="200" alt="운동 시간과 볼륨, 주간과 월간 랭킹을 바꿔 보는 화면"> |

<br>

## 출시 성과

<div align="center">

| Google Play 설치 | 가입자 | 운동 세트 기록 | 워치가 자동으로 기록한 세트 | Google Play 건강/피트니스 |
| :-: | :-: | :-: | :-: | :-: |
| **2,600+** | **660명** | **1,300건** | **82%** | **인기 무료 32위** |

</div>

- **출시 10일 만에 Google Play 인기 무료 건강/피트니스 앱 32위에 올랐습니다.** (2026년 11월 13일 기준)
- **워치 사용자가 남긴 세트 446개 중 364개를 워치가 자동으로 기록했습니다.** 이 가운데 348개(96%)는 수정이나 삭제 없이 그대로 저장됐습니다.
- **AI 루틴 생성 804건, AI 채팅 157건을 기록했습니다.**

<sub>설치 수는 Google Play 기준입니다. 가입자와 기록 수는 2026년 11월 2일부터 13일까지 GA와 운영 DB 기준입니다. 워치 세트 비율은 11월 2일부터 14일까지 워치 사용자 21명 기준입니다.</sub>

<br>

## 시스템 구성

<p align="center">
  <img src="docs/images/architecture.png" width="100%" alt="FitSet 시스템 구성도">
</p>

- **앱 API와 관리자 API를 한 서버로 운영합니다.** EKS의 dev, prod 네임스페이스에 같은 이미지를 배포합니다.
- **원본 데이터는 MySQL에 저장하고, Redis에는 언제든 다시 만들 수 있는 사본을 저장합니다.** 타임라인, 캐시, 카운터, 랭킹은 Redis가 비어 있거나 장애가 발생해도 DB를 조회해 같은 응답을 반환합니다.
- **팔로워 수에 비례하는 쓰기 작업은 SQS를 통해 처리합니다.** 글을 저장하는 요청은 팔로워가 몇 명이든 바로 끝납니다.
- **주기 작업은 CronJob으로 내부 API를 호출해 처리합니다.** `@Scheduled`를 쓰면 배포 중에 새 파드와 옛 파드가 같은 작업을 두 번 돌리기 때문입니다.

<br>

## 주요 기능과 구조

### 1. 홈 피드

팔로우한 사람들의 운동 기록이 최신순으로 쌓입니다.

<p align="center">
  <img src="docs/images/home-feed.png" width="100%" alt="홈 피드의 이전 조회 방식과 지금 구조">
</p>

<p align="center"><sub>위는 이전 조회 방식이고, 아래가 지금 구조입니다.</sub></p>

- **글을 쓸 때 타임라인을 미리 만들어 둡니다(fan-out on write).** 홈 피드는 조회가 쓰기보다 약 100배 많아서, 글이 저장되면 작성자와 팔로워의 Redis 타임라인(ZSET, 최신 100개)에 피드 id를 넣어 둡니다. 조회할 때는 이 순서만 읽으면 됩니다.
- **타임라인이 없으면 DB에서 다시 만듭니다.** 처음 접속했거나 7일이 지나 만료됐거나 팔로우 관계가 바뀐 사용자는 조회할 때 DB에서 최신 글 100개를 모아 타임라인을 새로 만듭니다. 새로 만드는 동안 올라온 글도 빠지지 않도록 결과에 합칩니다.
- **카드 내용은 cache-aside로 읽습니다.** 제목, 운동 요약, 작성자처럼 누가 보든 같은 내용만 캐시하고, 공개 범위나 무게 숨김은 응답을 만들 때 적용합니다. 글을 고치면 캐시 키를 지우는 대신 30초 동안 빈 값을 둡니다. 수정 전에 시작된 조회가 옛 내용을 다시 캐시에 넣는 일을 막기 위해서입니다.

> 한계 처리량이 **200 TPS에서 1,377 TPS로** 올랐고, 요청당 DB CPU 시간은 8.7ms에서 1.16ms로 줄었습니다.

### 2. 좋아요·댓글 수

좋아요와 댓글을 남기면 피드의 좋아요·댓글 수가 바로 갱신됩니다.

<p align="center">
  <img src="docs/images/reaction-count.png" width="100%" alt="좋아요 수 컬럼 직접 갱신과 write-back 구조 비교">
</p>

<p align="center"><sub>위는 검토했던 컬럼 직접 갱신 방식이고, 아래가 지금 구조입니다.</sub></p>

- **좋아요 기록과 개수를 나눴습니다.** 좋아요 행은 바로 DB에 저장해 중복을 막고, 개수만 커밋 뒤 Redis에서 `HINCRBY`로 바꿉니다. 인기 글 한 행에 쓰기가 몰려 행 잠금을 기다리는 일이 사라집니다.
- **1분마다 좋아요·댓글 수가 바뀐 피드만 DB에 반영합니다(write-back).** 반영할 피드 목록을 먼저 떼어 낸 뒤 현재 수를 그대로 쓰기 때문에, 중간에 실패해 다시 돌려도 결과가 같습니다. 어긋난 수는 하루 한 번 좋아요, 댓글 행을 다시 세어 바로잡습니다.

> 같은 부하(594 TPS)에서 좋아요 p95가 **1,034ms에서 37ms로** 줄었고, 행 잠금 대기는 26,041회에서 8회가 됐습니다. 홈 피드 처리량도 1,632 TPS까지 올랐습니다.

### 3. 피드 전달 보장

운동 기록을 공유하면 팔로워의 홈 피드에 바로 나타납니다. 서버가 도중에 내려가도 빠지지 않습니다.

<p align="center">
  <img src="docs/images/feed-delivery.png" width="100%" alt="아웃박스와 SQS로 피드 전달 유실을 막는 구조">
</p>

<p align="center"><sub>위는 정상 전달이고, 아래는 SQS 전송에 실패했을 때의 복구 경로입니다.</sub></p>

- **피드와 전달 기록을 한 트랜잭션에 저장합니다(트랜잭셔널 아웃박스).** DB 저장과 메시지 발행은 한 트랜잭션으로 묶을 수 없습니다. 피드를 저장할 때 아웃박스 행을 함께 남기고 커밋 뒤 SQS로 보낸 다음, 보낸 행을 지웁니다.
- **남은 행은 1분마다 다시 보냅니다.** 커밋 직후 파드가 내려가 보내지 못한 행은 CronJob이 10초 넘게 남은 것만 골라 다시 보냅니다. CDC(Debezium)도 검토했지만 커넥터와 Kafka를 따로 운영해야 해서 주기 재전송을 택했습니다.
- **중복 전송은 허용합니다.** 타임라인에 추가할 때는 같은 점수로 `ZADD`를 실행하므로 여러 번 실행해도 결과가 같습니다. 재전송할 행을 잠그지 않은 이유입니다. 다섯 번 실패한 메시지는 DLQ로 이동합니다.

> 팔로워 9,556명인 계정으로 SQS 전송 실패, 저장 직후 파드 강제 종료, 전송 전 파드 0개 축소 상황을 직접 재현해 확인했고, **유실은 한 건도 없었습니다.** 처리량은 1,479 TPS로 목표인 1,400 TPS를 넘겼습니다.

### 4. 랭킹

주간·월간 운동 볼륨과 운동 시간 순위를 전체 사용자 기준과 팔로잉 기준으로 보여 줍니다.

<p align="center">
  <img src="docs/images/ranking.png" width="100%" alt="랭킹 보드 갱신, 재구축, 조회 흐름">
</p>

- **기록이 바뀐 사용자의 점수만 다시 계산합니다.** 기간 안의 모든 세트를 매번 집계하지 않도록 이번 주, 이번 달 보드를 Redis ZSET으로 둡니다. 기록이 저장, 수정, 삭제되면 커밋 뒤 그 사용자의 점수만 갱신합니다.
- **5분마다 보드를 통째로 교체합니다.** DB 집계로 임시 키에 새 보드를 채운 뒤 `RENAME`으로 바꾸므로, 교체하는 동안에도 비어 있거나 반쯤 찬 보드가 조회되지 않습니다.
- **팔로잉 랭킹은 같은 보드에서 조회합니다.** 보드를 따로 만들지 않고, 전체 보드에서 나와 팔로잉한 사용자의 점수만 꺼내 순위를 매깁니다.
- **보드가 없으면 DB를 조회해 응답합니다.** Redis에 연결할 수 없을 때도 QueryDSL로 집계해 같은 순위를 반환합니다.

<br>

## 성능 테스트

목표는 **1,400 TPS 이상, p95 200ms 이하**로 잡았습니다. 일일 활성 사용자 100만 명이 하루 30번씩 요청하면 평균 초당 약 300건이고, 피크를 평균의 3배로 보면 초당 약 1,000건입니다. 피크에서도 사용률이 70% 정도에 머물도록 목표를 정했습니다. 실제 트래픽이 아니라 부하 테스트 목표를 정하려고 세운 가정입니다.

<p align="center">
  <img src="docs/images/loadtest-env.png" width="620" alt="부하 테스트 환경">
</p>

| 항목 | 내용 |
| --- | --- |
| 환경 | EKS m7i.large 노드 4대(API 파드 3개, k6 1개), RDS db.m7g.large, ElastiCache cache.m7g.large |
| 데이터 | 1년치 데이터(운동 기록 718만 건, 세트 1.25억 건, 팔로우 472만 건) |
| 시나리오 | 사용자 1만 명의 토큰으로 홈 피드 조회 100번에 기록 저장 1번 비율, 초당 요청 수를 점점 늘림(k6 ramping arrival rate) |
| 한계 TPS 기준 | 10초 구간의 p95가 200ms를 넘거나 오류가 난 구간이 두 번 이어지기 직전의 도착률 |

| 단계 | 한계 TPS | 요청당 DB CPU 시간 | 다음 병목 |
| --- | ---: | ---: | --- |
| 조회할 때 모으기(fan-out on read) | 200 | 8.7ms | 타임라인 쿼리 |
| [홈 피드](#1-홈-피드): 타임라인 + 카드 캐시 | 1,377 | 1.16ms | 좋아요·댓글 수 |
| [좋아요·댓글 수](#2-좋아요댓글-수): write-back | 1,632 | 0.92ms | API 파드 CPU |
| [피드 전달 보장](#3-피드-전달-보장): 아웃박스 | **1,479** | 0.94ms | API 파드 CPU |

아웃박스는 처리량을 높이기 위해서가 아니라 메시지 유실을 막기 위해 도입했습니다. 처리량은 9% 줄었지만 목표는 넘겼습니다.

<br>

## 배포와 운영

- **GitHub Actions로 배포합니다.** 이미지를 ECR에 올리고 EKS의 dev, prod 네임스페이스에 롤아웃하며, 새 파드가 뜨지 못하면 이전 버전으로 자동 롤백합니다.
- **Datadog, Sentry, Slack으로 모니터링합니다.** Datadog으로 APM, 로그, 메트릭을 모으고 Sentry로 오류를 추적합니다. p95 지연, 5xx 비율, 파드 메모리, 노드 CPU가 기준을 넘거나 파드가 내려가면 슬랙으로 알림이 옵니다.
- **스토어 심사에 맞춰 출시를 준비했습니다.** 회원 탈퇴(데이터 즉시 삭제), 양방향 차단, 신고 기능을 만들었습니다. 애플 로그인 사용자가 탈퇴하면 애플 토큰도 철회하고, 가입 동의는 항목별로 남깁니다.
- **주기 작업 6개는 CronJob으로 내부 API(`/internal/v1/**`)를 호출해 처리합니다.**

| 작업 | 주기 |
| --- | --- |
| 남은 fan-out 아웃박스 다시 보내기 | 1분 |
| 좋아요·댓글 수를 DB에 반영 | 1분 |
| 랭킹 보드 재구축 | 5분 |
| 좋아요·댓글 수 다시 세어 보정 | 하루 |
| 팔로워 수 보정 | 하루 |
| 접수한 지 1년이 지난 신고 삭제 | 하루 |

### 운영 중 장애 대응: 가입 API 400 급증

<p align="center">
  <img src="docs/images/incident-signup.png" width="520" alt="Datadog에서 가입 API 400 응답이 급증한 그래프와 핫픽스 커밋">
</p>

- **Datadog 대시보드에서 이상을 먼저 발견했습니다.** 2026년 11월 5일 13시쯤 가입 단계의 프로필 등록 API(`POST /api/v1/users/me/profile`)에서 400 응답이 갑자기 늘었습니다.
- **원인은 구버전 앱이었습니다.** 구버전 앱이 보내는 닉네임이 새로 추가한 형식 검증에 걸리고 있었습니다.
- **당일 핫픽스로 약 1시간 만에 정상화했습니다.** 닉네임 형식 검증을 빼서 구버전 앱과 호환되게 한 핫픽스(#552)를 배포했고, 14시 이후 가입 요청은 다시 정상 처리됐습니다.

<br>

## 코드 구조

Gradle 단일 모듈이고 최상위 패키지는 세 개입니다. `core`와 `admin` 바로 아래가 도메인이고, 도메인 아래에는 계층 폴더만 둡니다. 도메인 안에 하위 도메인을 다시 두지 않습니다.

```
src/main/java/com/fitset
├── core/                 앱 API (/api/v1/**)
│   ├── exercise/         종목 카탈로그: 종목, 근육, 장비
│   ├── training/         운동 기록, 루틴, 근육 회복도
│   ├── social/           피드, 좋아요, 댓글, 홈 타임라인, 팔로우, 차단
│   ├── user/             프로필, 체중, 설정
│   ├── notification/     알림, FCM 푸시
│   ├── auth/             소셜 로그인, 토큰, 가입 동의, 탈퇴
│   ├── ranking/          랭킹 조회, Redis 랭킹 보드
│   ├── report/           신고
│   └── app/              앱 설정, 운동 인식 모델 배포 정보
├── admin/                관리자 API (/api/v1/admin/**)
│   └── auth · user · exercise · social · report · app · metrics
└── global/               설정, 인증(JWT), 예외, 공통 타입, 여러 도메인이 함께 쓰는 외부 연동
```

한 기능의 컨트롤러, 서비스, DTO, 엔티티, 리스너를 한 도메인 폴더에 모아 둡니다. 계층 폴더 이름은 클래스 이름의 접미어에 맞춥니다.

```
core/training/
├── controller/   RoutineController · WorkoutController · MuscleRecoveryController
├── service/      RoutineService · WorkoutService · MuscleRecoveryService
├── dto/          CreateRoutineRequest · RoutineDetailResponse · CreateWorkoutRequest …
├── domain/       Routine · Workout · WorkoutExerciseSet · MuscleFatigue …
├── repository/   RoutineRepository · WorkoutRepository · WorkoutQueryDslRepository …
├── event/        WorkoutRecordedEvent · WorkoutChangedEvent · WorkoutDeletedEvent …
└── listener/     WorkoutEventListener
```

### 계층

| 계층 | 하는 일 |
| --- | --- |
| Controller | HTTP 요청과 응답을 DTO로 변환하고, 입력이 비었는지만 검증한 뒤 서비스를 호출합니다 |
| EventListener | 이벤트 수신 시점과 순서만 정하고 서비스 메서드 하나를 호출합니다 |
| Service | API 하나에 공개 메서드 하나를 둡니다. 처리 흐름과 트랜잭션 경계를 정의합니다 |
| DTO | 요청을 엔티티로(`toXxx`), 엔티티를 응답으로(`from`, `of`) 바꿉니다 |
| Repository · Client | DB, Redis, 외부 공급자에 접근합니다 |
| Entity | 값 범위, 소유권, 상태에 관한 규칙을 정의합니다. JPA 엔티티가 곧 도메인 모델입니다 |

- **서비스 메서드 하나만 읽으면 API 흐름이 다 보입니다.** 서비스에 리포지토리를 직접 주입하고, 조회, 검증, 저장 로직을 메서드 하나에 순서대로 작성합니다.
- **검증 로직은 역할을 드러내는 이름의 메서드로 분리합니다.** 검증은 엔티티 메서드(`routine.verifyOwner`)와 리포지토리 `default` 메서드(`getXxx`, `verifyExistsByXxx`)에서 처리하므로, 서비스에는 `orElseThrow`를 작성하지 않습니다.
- **서비스에는 다른 서비스를 주입하지 않습니다.** 여러 서비스에서 공통으로 사용하는 구성 요소는 세 가지뿐입니다. 조회 절차를 묶은 Reader(`HomeTimelineReader`, `FeedCardReader` 등), 순서를 지켜야 하는 연쇄 삭제를 묶은 Remover(`FeedRemover`, `CommentRemover`), 토큰을 발급하는 `TokenIssuer`입니다.
- **기본적으로 null을 사용하지 않습니다.** null이 될 수 있는 값만 `@Nullable`로 표시하고, NullAway로 이 표시를 위반하는 역참조를 컴파일 오류로 처리합니다.

### 컨텍스트 사이 의존

`core` 바로 아래 폴더 하나가 바운디드 컨텍스트 하나이고, 컨텍스트 간 참조는 한 방향으로만 허용합니다. 이 규칙은 빌드 시 ArchUnit 테스트(`BoundedContextArchitectureTest`, `LayerArchitectureTest`)로 검증합니다.

| 규칙 | 의미 |
| --- | --- |
| 컨텍스트 사이에 순환 의존이 없습니다 | 두 컨텍스트가 서로를 참조하지 않습니다 |
| 카탈로그(`exercise`)는 다른 컨텍스트를 참조하지 않습니다 | 종목 데이터가 가장 아래에 있습니다 |
| 트레이닝은 소셜을 참조하지 않습니다 | 운동 기록을 저장하는 코드에서는 피드를 참조하지 않습니다 |
| 소셜은 알림을 참조하지 않습니다 | 좋아요, 댓글 코드에서는 알림을 참조하지 않습니다 |
| 계정(`auth`)은 소셜, 트레이닝, 알림을 참조하지 않습니다 | 탈퇴 처리 시 다른 컨텍스트의 데이터를 직접 삭제하지 않습니다 |
| 리스너는 리포지토리를 쓰지 않습니다 | 리스너에서는 서비스를 호출하기만 합니다 |

### 이벤트로 이어지는 흐름

아래쪽 컨텍스트에서는 위쪽 컨텍스트를 참조할 수 없으므로, 위쪽 컨텍스트에서 처리할 작업은 이벤트로 알립니다. 이벤트는 발행하는 도메인의 `event/`에 정의하고, 수신하는 도메인의 `listener/`에서 받아 해당 도메인의 서비스를 호출합니다. 처리 시점은 리스너의 애너테이션으로 지정합니다.

| 애너테이션 | 처리 시점 | 쓰는 곳 |
| --- | --- | --- |
| `@EventListener` | 보낸 트랜잭션 안에서 바로 | 함께 성공하거나 함께 실패해야 하는 작업(피드 생성과 삭제, 알림 저장, 탈퇴 정리) |
| `@TransactionalEventListener` | 커밋 뒤 | 되돌릴 수 없는 외부 반영(캐시 무효화, Redis 반응 수, 타임라인 초기화, 슬랙 알림) |
| `@Async` + `@TransactionalEventListener` | 커밋 뒤, 다른 스레드에서 | 요청 처리 중 완료를 기다릴 필요가 없는 작업(타임라인 fan-out, 푸시 발송, 랭킹 보드 반영) |

탈퇴도 같은 방식입니다. `AccountService.withdraw`가 `UserWithdrawnEvent`를 보내면 컨텍스트마다 자기 데이터를 같은 트랜잭션에서 지웁니다. 외래 키에 따라 삭제 순서가 정해지므로 리스너의 `@Order`로 고정했습니다(알림 → 소셜 → 트레이닝 → 프로필 → 계정). 테스트 DB에는 컨텍스트 사이 외래 키가 없어서, CI에서 실제 스키마(`db/schema.sql`)로 탈퇴 인수 테스트를 한 번 더 실행해 이 순서를 확인합니다.

### 테스트

```
src/test/java/com/fitset
├── BoundedContextArchitectureTest   컨텍스트 의존 규칙
├── LayerArchitectureTest            계층 이름, 위치, 주입 규칙
├── core/<도메인>/
│   ├── controller/   인수 테스트(@SpringBootTest + MockMvc), 문서 테스트(REST Docs)
│   ├── service/      서비스 단위 테스트(리포지토리 목)
│   ├── domain/       엔티티, 값 객체 단위 테스트
│   ├── dto/          요청 검증 테스트
│   └── repository/   리포지토리 슬라이스(@DataJpaTest), Redis 저장소 테스트
├── admin/<도메인>/   관리자 API 테스트
└── fixture/          요청과 엔티티를 만드는 픽스처
```

- **로직은 단위 테스트로 상세히 검증하고, 흐름은 인수 테스트로 필요한 부분만 검증합니다.** 실패 분기는 단위 테스트로 검증하고, 인수 테스트에는 인증, 검증 연결, 롤백처럼 스프링을 실행해야 확인할 수 있는 항목만 포함합니다.
- **DB를 쓰는 테스트는 운영과 같은 MySQL 8.4 컨테이너에서 돌립니다.** 내장 DB로 바꾸지 않습니다.
- **API 문서는 테스트를 통해 생성합니다.** 문서 테스트에서 응답 필드 목록과 실제 응답을 대조하므로, 스펙이 코드와 달라지면 빌드가 실패합니다.

<br>

## 기술 스택

| 분류 | 기술 |
| --- | --- |
| Language · Framework | ![Java](https://img.shields.io/badge/Java_25-ED8B00?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white) |
| Data | ![MySQL](https://img.shields.io/badge/MySQL_8.4-4479A1?style=flat-square&logo=mysql&logoColor=white) ![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white) ![JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat-square&logo=spring&logoColor=white) ![QueryDSL](https://img.shields.io/badge/QueryDSL_7.0-0769AD?style=flat-square) |
| Messaging · Storage | ![Amazon SQS](https://img.shields.io/badge/Amazon_SQS-FF4F8B?style=flat-square&logo=amazonsqs&logoColor=white) ![Amazon S3](https://img.shields.io/badge/Amazon_S3-569A31?style=flat-square&logo=amazons3&logoColor=white) ![FCM](https://img.shields.io/badge/FCM-DD2C00?style=flat-square&logo=firebase&logoColor=white) |
| Infra · DevOps | ![Amazon EKS](https://img.shields.io/badge/Amazon_EKS-FF9900?style=flat-square&logo=amazoneks&logoColor=white) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white) ![Datadog](https://img.shields.io/badge/Datadog-632CA6?style=flat-square&logo=datadog&logoColor=white) ![Sentry](https://img.shields.io/badge/Sentry-362D59?style=flat-square&logo=sentry&logoColor=white) |
| Test · Quality | ![JUnit5](https://img.shields.io/badge/JUnit_5-25A162?style=flat-square&logo=junit5&logoColor=white) ![Testcontainers](https://img.shields.io/badge/Testcontainers-291A3F?style=flat-square&logo=testcontainers&logoColor=white) ![k6](https://img.shields.io/badge/k6-7D64FF?style=flat-square&logo=k6&logoColor=white) ![ArchUnit](https://img.shields.io/badge/ArchUnit-555555?style=flat-square) ![NullAway](https://img.shields.io/badge/NullAway-555555?style=flat-square) ![REST Docs](https://img.shields.io/badge/REST_Docs-6DB33F?style=flat-square&logo=spring&logoColor=white) |

<br>

## 팀

<div align="center">

| <img src="https://github.com/kih1015.png" width="100" alt="강인화"> | <img src="https://github.com/ItzTree.png" width="100" alt="강준형"> | <img src="https://github.com/LeeJuhan0.png" width="100" alt="이주한"> |
| :-: | :-: | :-: |
| [**강인화**](https://github.com/kih1015) | [**강준형**](https://github.com/ItzTree) | [**이주한**](https://github.com/LeeJuhan0) |
| Backend, Infra | Mobile | AI, ML |
| Spring Boot API와 DB 설계<br>AWS EKS, CI/CD<br>부하 테스트와 성능 개선 | Android, iOS 앱(KMP)<br>Wear OS, watchOS 앱<br>온디바이스 추론과 연동 | 운동 분류, 반복 횟수 모델<br>FastAPI AI 채팅 서버<br>ML 서버와 배포 파이프라인 |

</div>

<br>

## 로컬 실행

<details>
<summary>필요한 것, 설정, 명령 보기</summary>

<br>

**필요한 것**

| 대상 | 용도 | 비고 |
| --- | --- | --- |
| JDK 25 | 빌드, 실행 | Gradle 툴체인(Amazon Corretto)이 없으면 내려받습니다 |
| MySQL 8.4 | 주 저장소 | `localhost:3306`의 `fitset` 데이터베이스 |
| Redis | 닉네임 선점, 홈 타임라인, 피드 캐시, 랭킹 보드 | `localhost:6379` |
| Docker | 테스트 | Testcontainers가 MySQL, Redis 컨테이너를 띄웁니다 |

아래 값이 비어 있어도 로컬에서 서버를 실행할 수 있습니다. 비어 있으면 그 기능만 건너뜁니다.

- JWT 서명 키가 없으면 기동할 때 키 쌍을 만듭니다.
- SQS 큐 주소(`FEED_FAN_OUT_QUEUE_URL`)가 없으면 큐 없이 같은 프로세스에서 타임라인에 넣습니다.
- FCM 서비스 계정과 슬랙 웹훅이 없으면 푸시와 알림을 보내지 않습니다.
- 구글, 애플 클라이언트 id가 없으면 토큰의 `aud` 검증을 건너뜁니다.

AWS 자격 증명은 운동 인식 모델 URL 발급과 관리자 썸네일 업로드에만 씁니다.

**설정**

기본 프로필은 `local`입니다(`SPRING_PROFILES_ACTIVE`). 로컬 설정은 `src/main/resources/application-local.yaml`에 있고, 템플릿은 `application-local.yaml.example`입니다. DB 접속 정보는 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` 환경변수로 바꿀 수 있습니다.

`local` 프로필에서는 엔티티로 스키마를 만들고(`ddl-auto: update`), 기동할 때 종목, 근육, 장비 시드(`db/seed.sql`)를 넣습니다. dev와 prod는 스키마를 자동으로 바꾸지 않고 `ddl-auto: validate`로 확인만 합니다. `db/schema.sql`은 현재 스키마를 적어 둔 참고 파일입니다.

**명령**

```bash
./gradlew bootRun           # 로컬 실행 (http://localhost:8080)
./gradlew test              # 전체 테스트 (Docker가 켜져 있어야 함)
./gradlew jacocoTestReport  # 커버리지 리포트 (build/reports/jacoco/test/html)
./gradlew bootJar           # 실행 가능한 jar (테스트와 OpenAPI 스펙 생성 포함)
```

로그인할 때 카카오, 구글, 애플이 발급한 토큰을 검증하므로, 로컬에서 인증이 필요한 API를 호출하려면 실제 공급자 토큰이 필요합니다.

API 스펙은 문서 테스트를 통해 생성합니다. `bootJar` 실행 시 `build/api-spec/openapi3.yaml`을 jar에 포함하며, jar를 실행한 뒤 Swagger UI(`/api/swagger-ui.html`)에서 스펙을 확인하면 됩니다.

</details>

<br>

---

<div align="center">
<sub>AI·SW마에스트로 17기 · 팀 한강 · 2026</sub>
</div>
