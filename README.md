<div align="center">

<img src="docs/images/logo.png" width="96" alt="FitSet 로고">

# FitSet API

[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=asm-hangang_fitset-api&metric=alert_status)](https://sonarcloud.io/dashboard?id=asm-hangang_fitset-api)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=asm-hangang_fitset-api&metric=coverage)](https://sonarcloud.io/component_measures?id=asm-hangang_fitset-api&metric=coverage)
[![Duplicated Lines](https://sonarcloud.io/api/project_badges/measure?project=asm-hangang_fitset-api&metric=duplicated_lines_density)](https://sonarcloud.io/component_measures?id=asm-hangang_fitset-api&metric=duplicated_lines_density)

**스마트워치가 세트와 횟수를 알아서 세는 운동 기록 앱, FitSet의 백엔드 서버입니다.**

[![Google Play](https://img.shields.io/badge/Google_Play-414141?style=for-the-badge&logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.teamhangang.fitset&hl=ko)
[![App Store](https://img.shields.io/badge/App_Store-0D96F6?style=for-the-badge&logo=appstore&logoColor=white)](https://apps.apple.com/kr/app/%ED%94%BC%ED%8A%B8%EC%85%8B-%ED%97%AC%EC%8A%A4-%EC%9A%B4%EB%8F%99%EC%9D%BC%EC%A7%80-%ED%9A%9F%EC%88%98-%EC%9E%90%EB%8F%99-%EA%B8%B0%EB%A1%9D-ai-%EB%A3%A8%ED%8B%B4/id6827933616)
[![Website](https://img.shields.io/badge/fitset.co.kr-C8F52E?style=for-the-badge)](https://fitset.co.kr/)

[서비스 소개](#-서비스-소개) · [출시 성과](#-출시-성과) · [기술 스택](#-기술-스택) · [시스템 구성](#-시스템-구성) · [주요 기능 설계](#-주요-기능-설계) · [부하 테스트](#-부하-테스트) · [패키지 구조](#-패키지-구조) · [문서](#-문서) · [팀](#-팀)

</div>

<br>

## 📱 서비스 소개

운동 기록 앱을 쓰려면 세트가 끝날 때마다 폰을 꺼내 종목, 무게, 횟수를 직접 입력해야 합니다. 이 수동 기록이 귀찮아서 기록을 그만두는 사용자가 많습니다.

FitSet은 갤럭시 워치를 차고 운동만 하면 됩니다. 운동 중인지 쉬는 중인지, 어떤 종목인지를 워치가 자동으로 구분해 세트, 횟수, 심박을 기록하고, 이 기록을 피드로 공유할 수 있습니다. AI·SW마에스트로 17기 팀 프로젝트로 개발해 2026년 11월 3일 Google Play, 11월 5일 App Store에 출시했습니다.

이 저장소는 운동 기록, 루틴, 피드, 랭킹, 알림을 담당하는 백엔드 서버이며, 앱 API와 관리자 API를 함께 제공합니다.

### 주요 화면

<p align="center">
  <img src="docs/images/demo-watch-record.gif" width="49%" alt="워치가 덤벨 컬 세트를 감지해 10회를 기록하는 화면">
  <img src="docs/images/demo-workout-save.gif" width="49%" alt="폰에서 무게를 고치면 워치에 반영되고, 운동을 마쳐 기록을 저장하는 화면">
</p>

<p align="center"><sub>워치가 세트를 감지해 횟수를 세고(왼쪽), 폰에서 고친 무게가 워치에 반영됩니다(오른쪽).</sub></p>

| 피드 | 좋아요·댓글 | 기록 공유 | 랭킹 |
| :-: | :-: | :-: | :-: |
| <img src="docs/images/demo-home-feed.gif" width="200" alt="피드를 스크롤하는 화면"> | <img src="docs/images/demo-like-comment.gif" width="200" alt="피드에 좋아요를 누르고 댓글을 남기는 화면"> | <img src="docs/images/demo-feed-delivery.gif" width="200" alt="기록을 전체 공개로 저장하면 피드 맨 위에 나타나는 화면"> | <img src="docs/images/demo-ranking.gif" width="200" alt="운동 시간과 볼륨, 주간과 월간 랭킹을 바꿔 보는 화면"> |

<br>

## 🚀 출시 성과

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

## 🧰 기술 스택

| 분류 | 기술 |
| --- | --- |
| Language · Framework | ![Java](https://img.shields.io/badge/Java_25-ED8B00?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot](https://img.shields.io/badge/Spring_Boot_4.1-6DB33F?style=flat-square&logo=springboot&logoColor=white) |
| Data | ![MySQL](https://img.shields.io/badge/MySQL_8.4-4479A1?style=flat-square&logo=mysql&logoColor=white) ![Redis](https://img.shields.io/badge/Redis-DC382D?style=flat-square&logo=redis&logoColor=white) ![JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat-square&logo=spring&logoColor=white) ![QueryDSL](https://img.shields.io/badge/QueryDSL_7.0-0769AD?style=flat-square) |
| Messaging · Storage | ![Amazon SQS](https://img.shields.io/badge/Amazon_SQS-FF4F8B?style=flat-square&logo=amazonsqs&logoColor=white) ![Amazon S3](https://img.shields.io/badge/Amazon_S3-569A31?style=flat-square&logo=amazons3&logoColor=white) ![FCM](https://img.shields.io/badge/FCM-DD2C00?style=flat-square&logo=firebase&logoColor=white) |
| Infra · DevOps | ![Amazon EC2](https://img.shields.io/badge/Amazon_EC2-FF9900?style=flat-square&logo=amazonec2&logoColor=white) ![Amazon EKS](https://img.shields.io/badge/Amazon_EKS-FF9900?style=flat-square&logo=amazoneks&logoColor=white) ![Docker](https://img.shields.io/badge/Docker_Compose-2496ED?style=flat-square&logo=docker&logoColor=white) ![nginx](https://img.shields.io/badge/nginx-009639?style=flat-square&logo=nginx&logoColor=white) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white) ![Datadog](https://img.shields.io/badge/Datadog-632CA6?style=flat-square&logo=datadog&logoColor=white) ![Sentry](https://img.shields.io/badge/Sentry-362D59?style=flat-square&logo=sentry&logoColor=white) |
| Test · Quality | ![JUnit5](https://img.shields.io/badge/JUnit_5-25A162?style=flat-square&logo=junit5&logoColor=white) ![Testcontainers](https://img.shields.io/badge/Testcontainers-291A3F?style=flat-square&logo=testcontainers&logoColor=white) ![k6](https://img.shields.io/badge/k6-7D64FF?style=flat-square&logo=k6&logoColor=white) ![ArchUnit](https://img.shields.io/badge/ArchUnit-555555?style=flat-square) ![NullAway](https://img.shields.io/badge/NullAway-555555?style=flat-square) ![REST Docs](https://img.shields.io/badge/REST_Docs-6DB33F?style=flat-square&logo=spring&logoColor=white) |

<br>

## 🌐 시스템 구성

출시와 부하 테스트는 EKS에서 진행했습니다. 지금은 비용을 줄이기 위해 EC2 t4g.medium 한 대에서 Docker Compose로 운영합니다.

<p align="center">
  <a href="docs/images/architecture.png">
    <img src="docs/images/architecture.png" width="100%" alt="이전 EKS 환경에서는 ALB가 API 파드로 요청을 분산하고, 파드가 RDS와 ElastiCache, SQS, S3에 접근했습니다.">
  </a>
</p>

<p align="center">
  <a href="docs/images/architecture-ec2.png">
    <img src="docs/images/architecture-ec2.png" width="100%" alt="현재는 EC2 t4g.medium 한 대에서 nginx, API, MySQL, Redis를 실행하고 SQS와 S3는 별도로 사용합니다.">
  </a>
</p>

<br>

## 🔧 주요 기능 설계

### 1. 피드

작성자 `U3`이 운동 기록을 공개 글 `F42`로 올리면 팔로워 `U7`의 타임라인에 새 글이 추가됩니다. 두 그림에서는 같은 글의 저장과 조회 과정을 따라갑니다. 실제 ID는 UUID이며 예시에서는 짧게 표기했습니다.

<p align="center">
  <a href="docs/images/feed.png">
    <img src="docs/images/feed.png" width="100%" alt="공개 글의 ID F42를 SQS로 전달해 작성자 U3과 팔로워 U7의 타임라인에 넣습니다. 발행 실패는 아웃박스에서, 수신 후 반복된 처리 실패는 DLQ에서 복구합니다.">
  </a>
</p>

#### 글 저장과 전달

- 피드는 조회가 쓰기보다 약 100배 많습니다. **글을 쓸 때 피드 ID를 미리 전달**하면 읽을 때마다 글을 모아 정렬할 필요가 없습니다. 공개 글은 작성자와 팔로워의 타임라인에, 비공개 글은 작성자의 타임라인에만 넣습니다.
- **트랜잭셔널 아웃박스**: 피드와 아웃박스 행을 한 트랜잭션에 저장하고, 커밋 뒤 SQS로 메시지를 보낸 다음 아웃박스 행을 지웁니다. DB 저장과 메시지 발행은 한 트랜잭션으로 묶을 수 없기 때문입니다.
- **멱등한 전달**: 타임라인에는 같은 점수로 `ZADD`하므로 같은 메시지가 여러 번 와도 결과가 같습니다. 다섯 번 실패한 메시지는 DLQ로 이동합니다. DLQ에 쌓인 메시지는 관리자 화면에서 건수와 목록을 확인하고 원래 큐로 되돌려 재처리합니다.

#### 전송 실패 시 복구

- **1분마다** 서버의 cron이 재전송용 내부 API를 호출합니다. 커밋 직후 서버가 내려가도 아웃박스 행은 남으므로, 내부 API가 10초 넘게 남은 행을 골라 메시지를 다시 보냅니다. 중복 전송을 허용하므로 재전송할 행을 잠그지 않습니다.
- **CDC 대신 주기 재전송**: CDC(Debezium)도 검토했지만 커넥터와 Kafka를 따로 운영해야 해서 택하지 않았습니다.

#### 피드 조회

팔로워 `U7`의 타임라인에는 피드 ID와 작성 시각만 저장합니다. API는 이 목록에서 `F42`를 읽고, 카드에 있는 작성자 ID `U3`으로 프로필을 찾습니다. 같은 글을 여러 명이 읽어도 카드와 작성자 정보는 공유합니다.

<p align="center">
  <a href="docs/images/feed-redis.png">
    <img src="docs/images/feed-redis.png" width="100%" alt="timeline:{U7}에서 피드 F42를 읽고 feed-card:v1:F42에서 작성자 U3을 찾습니다. feed-author:v1:U3의 프로필과 feed-reaction:count:F42의 좋아요 42개, 댓글 3개를 합쳐 응답합니다.">
  </a>
</p>

- **A. 타임라인** `timeline:{U7}`<br>
  `ZSET`의 멤버는 피드 ID, 점수는 작성 시각(µs)입니다. 최신 100개를 보관합니다. 새 글만 담긴 임시 목록은 10초, DB에서 다시 채운 목록은 7일간 유지합니다.
- **B. 피드 카드** `feed-card:v1:F42`<br>
  `STRING`에 작성자 ID, 운동 요약, 공개 설정을 JSON으로 담아 1일간 보관합니다. 조회자에게 보여 줄 글을 고르고 무게 숨김 설정을 적용합니다.
- **C. 작성자** `feed-author:v1:U3`<br>
  `STRING`에 닉네임과 프로필 이미지 URL을 JSON으로 담아 1일간 보관합니다. 같은 작성자의 글이 여러 건이어도 프로필은 한 번만 읽습니다.
- **D. 반응 수** `feed-reaction:count:F42`<br>
  `HASH`의 `LIKE`와 `COMMENT` 필드를 `HMGET`으로 읽습니다. 만료 시간은 1일입니다. 값이 빠졌으면 피드 행의 집계를 읽고, Redis 조회가 실패하면 좋아요와 댓글 원본을 다시 셉니다.

타임라인이 없거나 남은 시간이 10초 이하이면 DB의 최신 글과 그사이에 도착한 글을 합쳐 다시 만듭니다. 카드와 작성자 정보는 각각 `MGET`으로 읽고 없는 항목만 DB에서 가져옵니다. 수정 직후에는 30초간 빈 값을 둬 이전 조회가 옛 내용을 다시 저장하지 못하게 합니다.

[전체 Redis 키와 집계 작업의 처리 순서](docs/architecture.md#피드-redis-키)

### 2. 좋아요·댓글 수

<p align="center">
  <a href="docs/images/reaction-count.png">
    <img src="docs/images/reaction-count.png" width="100%" alt="반응 수 해시를 갱신하며 피드 ID를 pending과 touched 집합에 추가합니다. 매분 flushing으로 옮겨 DB에 반영하고 매일 reconciling으로 옮겨 원본과 대조합니다.">
  </a>
</p>

- **기록과 개수 분리**: 좋아요 행은 바로 DB에 저장해 중복을 막고, 개수는 커밋 뒤 Redis에서 `HINCRBY`로 바꿉니다. 인기 글 한 행에 쓰기가 몰려 행 잠금을 기다리는 일이 사라집니다.
- **1분마다 write-back**: 좋아요·댓글 수가 바뀐 피드만 DB에 반영합니다. 반영할 피드 목록을 먼저 분리한 뒤 현재 수를 그대로 쓰기 때문에, 중간에 실패해 다시 돌려도 결과가 같습니다.
- **하루 한 번 보정**: 어긋난 수는 좋아요, 댓글 행을 다시 세어 바로잡습니다.

### 3. 랭킹

주간·월간 운동 볼륨과 운동 시간 순위를 전체 사용자 기준과 팔로잉 기준으로 보여 줍니다.

<p align="center">
  <a href="docs/images/ranking.png">
    <img src="docs/images/ranking.png" width="100%" alt="운동 기록이 바뀌면 해당 사용자의 점수를 갱신하고 5분마다 보드를 재구축합니다. 전체와 팔로잉 순위는 같은 보드에서 조회합니다.">
  </a>
</p>

- **증분 갱신**: 이번 주, 이번 달 보드를 Redis ZSET으로 두고, 기록이 저장, 수정, 삭제되면 커밋 뒤 그 사용자의 점수만 갱신합니다. 기간 안의 모든 세트를 매번 집계하지 않아도 됩니다.
- **5분마다 통째로 교체**: DB 집계로 임시 키에 새 보드를 채운 뒤 `RENAME`으로 바꿉니다. 교체하는 동안에도 비어 있거나 반쯤 찬 보드가 조회되지 않습니다.
- **팔로잉 랭킹**: 보드를 따로 만들지 않고, 전체 보드에서 내 점수와 내가 팔로잉한 사용자의 점수만 꺼내 순위를 매깁니다.
- **DB 폴백**: 보드가 없거나 Redis에 연결할 수 없으면 QueryDSL로 집계해 같은 순위를 반환합니다.

<br>

## 📈 부하 테스트

목표는 **1,400 TPS 이상, p95 200ms 이하**로 잡았습니다. 일일 활성 사용자 100만 명이 하루 30번씩 요청하면 평균 초당 약 300건이고, 피크를 평균의 3배로 보면 초당 약 1,000건입니다. 피크에서도 사용률이 70% 정도에 머물도록 목표를 정했습니다. 실제 트래픽이 아니라 부하 테스트 목표를 정하려고 세운 가정입니다.

<p align="center">
  <a href="docs/images/loadtest-env.png">
    <img src="docs/images/loadtest-env.png" width="100%" alt="EKS에서 k6 파드 1개로 API 파드 3개에 부하를 줬습니다. 아웃박스 적용 후 한계 처리량은 1,479 TPS로 목표 1,400 TPS를 넘었습니다.">
  </a>
</p>

| 항목 | 내용 |
| --- | --- |
| 환경 | EKS m7i.large 노드 4대(API 파드 3개, k6 1개), RDS db.m7g.large, ElastiCache cache.m7g.large |
| 데이터 | 1년치 데이터(운동 기록 718만 건, 세트 1.25억 건, 팔로우 472만 건) |
| 시나리오 | 사용자 1만 명의 토큰으로 피드 조회 100번에 기록 저장 1번 비율, 초당 요청 수를 점점 늘림(k6 ramping arrival rate) |
| 한계 TPS 기준 | 10초 구간의 p95가 200ms를 넘거나 오류가 난 구간이 두 번 이어지기 직전의 도착률 |

| 단계 | 한계 TPS | 요청당 DB CPU 시간 | 다음 병목 |
| --- | ---: | ---: | --- |
| 개선 전: 조회할 때마다 DB 쿼리(fan-out on read) | 200 | 8.7ms | 타임라인 쿼리 |
| [피드](#1-피드): 타임라인 + 카드 캐시 | 1,377 | 1.16ms | 좋아요·댓글 수 |
| [좋아요·댓글 수](#2-좋아요댓글-수): write-back | 1,632 | 0.92ms | API 파드 CPU |
| [피드](#1-피드): 아웃박스로 전달 보장 | **1,479** | 0.94ms | API 파드 CPU |

아웃박스는 처리량을 높이기 위해서가 아니라 메시지 유실을 막기 위해 도입했습니다. 처리량은 9% 줄었지만 목표는 넘겼습니다.

<br>

## 🧱 패키지 구조

Gradle 단일 모듈이고 최상위 패키지는 세 개입니다. `core`와 `admin` 바로 아래가 도메인이고, 도메인 아래에는 계층 폴더만 둡니다.

```
src
├── main
│   ├── java
│   │   └── com.fitset
│   │       ├── core                  # 앱 API (/api/v1/**)
│   │       │   ├── training          # 운동 기록, 루틴, 근육 회복도
│   │       │   │   ├── controller
│   │       │   │   ├── service
│   │       │   │   ├── dto
│   │       │   │   ├── domain
│   │       │   │   ├── repository
│   │       │   │   ├── event
│   │       │   │   └── listener
│   │       │   ├── exercise          # 종목 카탈로그: 종목, 근육, 장비
│   │       │   ├── social            # 피드, 좋아요, 댓글, 타임라인, 팔로우, 차단
│   │       │   ├── user              # 프로필, 체중, 설정
│   │       │   ├── notification      # 알림, FCM 푸시
│   │       │   ├── auth              # 소셜 로그인, 토큰, 가입 동의, 탈퇴
│   │       │   ├── ranking           # 랭킹 조회, Redis 랭킹 보드
│   │       │   ├── report            # 신고
│   │       │   └── app               # 앱 설정, 운동 인식 모델 배포 정보
│   │       ├── admin                 # 관리자 API (/api/v1/admin/**)
│   │       ├── global                # 설정, 인증(JWT), 예외, 공통 타입, 외부 연동
│   │       └── FitsetApplication.java
│   └── resources
│       ├── db                        # 스키마 참고 파일, 종목 시드
│       └── application.yaml          # 환경 설정 (local, dev, prod 프로필)
└── test
    ├── java
    │   └── com.fitset
    │       ├── core                  # 도메인별 단위, 인수, 문서 테스트
    │       ├── admin                 # 관리자 API 테스트
    │       ├── global                # 공통 설정, 인증 테스트
    │       ├── fixture               # 요청과 엔티티를 만드는 픽스처
    │       ├── BoundedContextArchitectureTest.java   # 컨텍스트 의존 규칙
    │       └── LayerArchitectureTest.java            # 계층 이름, 위치, 주입 규칙
    └── resources
```

### 계층

<p align="center">
  <a href="docs/images/layers.png">
    <img src="docs/images/layers.png" width="100%" alt="컨트롤러와 리스너는 서비스에 처리를 맡깁니다. 피드 조회는 FeedController, FeedQueryService, FeedTimelineService를 거쳐 타임라인 캐시를 읽습니다.">
  </a>
</p>

### 컨텍스트 사이 의존

<p align="center">
  <a href="docs/images/contexts.png">
    <img src="docs/images/contexts.png" width="100%" alt="컨텍스트 9개 사이의 직접 참조 15개와 운동 기록 예시. 이벤트는 training에서 social로 전달되고 코드는 social이 training을 참조합니다.">
  </a>
</p>

ArchUnit으로 `core` 컨텍스트 사이의 순환과 금지된 Java 의존 방향을 검사합니다. 예를 들어 운동을 저장하면 트레이닝이 `WorkoutRecordedEvent`를 발행하고 소셜이 이를 받아 피드를 만듭니다. 트레이닝 서비스는 소셜 서비스를 참조하지 않습니다.

여러 컨텍스트의 입력과 응답을 조합하는 `controller`와 `dto`에서 시작하는 의존은 이 검사에서 제외합니다. 쿼리 문자열 안의 엔티티·테이블 참조는 코드 리뷰에서 확인합니다.

### 테스트

[동시성·장애 복구·성능 실측과 재현 방법](docs/backend-reliability/README.md)

JDK 25로 저장소 루트에서 실행합니다. 아래 두 태스크는 Docker 없이 실행할 수 있습니다.

```bash
./gradlew unitTest architectureTest
```

MySQL과 Redis를 쓰는 테스트는 Docker를 실행해 두면 Testcontainers가 필요한 컨테이너를 띄웁니다.

| 명령 | 검증 범위 |
| --- | --- |
| `./gradlew integrationTest` | 저장소 쿼리, Redis, 이벤트, 동시성 |
| `./gradlew acceptanceTest` | API를 통한 사용자 시나리오 |
| `./gradlew documentTest` | REST Docs 요청·응답 스니펫 |
| `./gradlew spotlessCheck test bootJar` | 포맷 검사, 전체 테스트, OpenAPI 문서를 포함한 실행 JAR 생성 |

[테스트 작성 및 실행 가이드](docs/test-conventions.md)에 태그와 결과 보고서 경로를 정리했습니다.

- **로직은 단위 테스트로, 흐름은 인수 테스트로 검증합니다.** 인수 테스트에는 인증, 검증 연결, 롤백처럼 스프링을 실행해야 확인할 수 있는 항목만 포함합니다.
- **DB를 쓰는 테스트는 운영과 같은 MySQL 8.4 컨테이너에서 돌립니다.**
- **API 문서는 테스트를 통해 생성합니다.** 문서 테스트에서 응답 필드 목록과 실제 응답을 대조하므로, 문서화되지 않은 응답 필드를 감지합니다. 필드 설명에 적은 정책은 도메인 테스트와 함께 검토합니다.

### 코드 품질

`develop`으로 보내는 PR에서 [SonarQube Cloud](https://sonarcloud.io/dashboard?id=asm-hangang_fitset-api)가 변경한 코드의 품질 기준 통과 여부를 표시합니다. `develop`에 푸시하면 다시 분석해 상단의 품질 게이트, 테스트 커버리지, 중복률 배지를 갱신합니다.

분석은 전체 테스트가 만든 JaCoCo 보고서(`build/reports/jacoco/test/jacocoTestReport.xml`)를 사용합니다. GitHub Actions는 OIDC로 분석용 단기 토큰을 발급받습니다. 포크와 Dependabot의 PR에서는 기존 검증만 실행합니다.

- **IntelliJ IDEA**에서 SonarQube for IDE를 설치하고 저장소 루트를 열면 [공유 설정](.sonarlint/connectedMode.json)으로 연결을 제안합니다. 본인 계정으로 인증하면 프로젝트 규칙을 적용할 수 있습니다.
- **[CodeQL](https://github.com/asm-hangang/fitset-api/security/code-scanning)**은 GitHub의 기본 설정으로 Java, JavaScript, Python과 GitHub Actions를 검사합니다.
- **[Renovate](renovate.json)**는 Gradle, Gradle Wrapper, GitHub Actions, Dockerfile 업데이트를 PR로 제안합니다. 메이저 업데이트는 Dependency Dashboard에서 먼저 승인합니다. 자동 병합은 꺼져 있습니다.
- **[async-profiler](docs/backend-reliability/runbook.md)**는 격리된 k6 부하 시험에서 CPU, 메모리 할당, 락 경합을 기록합니다. 수동·주간 Reliability 실행의 `reliability` 아티팩트에서 그래프를 내려받을 수 있습니다.

<br>

## 📚 문서

| 문서 | 내용 |
| --- | --- |
| [아키텍처 다이어그램 (draw.io)](docs/images/fitset-architecture.drawio) | README에 실린 그림 9장의 편집 원본입니다. 본문 순서대로 탭을 구성했습니다. |
| [최종 발표 자료 (PDF)](https://github.com/asm-hangang/fitset-api/releases/download/final-presentation/fitset-final-presentation.pdf) | AI·SW마에스트로 17기 최종 발표 자료입니다. 기획 의도부터 자동 기록 기술, 성능 개선, 출시 성과까지 프로젝트 전체를 다룹니다. |
| [모듈러 모놀리스와 단일 모듈](https://github.com/asm-hangang/fitset-api/wiki/모듈러-모놀리스와-단일-모듈) | 서버와 Gradle 모듈을 나누지 않은 이유와, 나누지 않고도 경계를 지키는 방법을 설명합니다. |
| [피드 아키텍처](https://github.com/asm-hangang/fitset-api/wiki/피드-아키텍처) | 피드를 타임라인, 카드, 좋아요 수로 나눠 설계한 이유와 그 결과를 설명합니다. |
| [ERD와 인덱스 설계](https://github.com/asm-hangang/fitset-api/wiki/ERD와-인덱스-설계) | 테이블 구성과, 조회마다 인덱스 전후의 실행 계획을 비교한 기록입니다. |
| [부하 테스트와 성능 개선](https://github.com/asm-hangang/fitset-api/wiki/부하-테스트와-성능-개선) | 한계 처리량을 초당 200건에서 1,479건으로 올린 과정을 정리한 기록입니다. |
| [워치 운동 자동 기록 모델 개발기](https://github.com/asm-hangang/fitset-api/wiki/워치-운동-자동-기록-모델-개발기) | 워치의 IMU 센서로 종목과 반복 횟수를 기록하는 과정과, 모델을 개발하면서 겪은 문제의 해결 기록입니다. |

<br>

## 👥 팀

<div align="center">

| <img src="https://github.com/kih1015.png" width="100" alt="강인화"> | <img src="https://github.com/ItzTree.png" width="100" alt="강준형"> | <img src="https://github.com/LeeJuhan0.png" width="100" alt="이주한"> |
| :-: | :-: | :-: |
| [**강인화**](https://github.com/kih1015) | [**강준형**](https://github.com/ItzTree) | [**이주한**](https://github.com/LeeJuhan0) |
| Backend, Infra | Mobile | AI, ML |
| Spring Boot API와 DB 설계<br>AWS EKS, CI/CD<br>부하 테스트와 성능 개선 | Android, iOS 앱(KMP)<br>Wear OS, watchOS 앱<br>온디바이스 추론과 연동 | 운동 분류, 반복 횟수 모델<br>FastAPI AI 채팅 서버<br>ML 서버와 배포 파이프라인 |

</div>

<br>

---

<div align="center">

<a href="https://www.swmaestro.ai/"><img src="docs/images/swmaestro.png" width="170" alt="AI·SW마에스트로"></a>

<sub>AI·SW마에스트로 17기 · 팀 한강 · 2026</sub>

<sub>이 저장소는 열람용으로 공개하며 라이선스를 부여하지 않습니다. 코드의 복제, 수정, 배포는 허용하지 않습니다.</sub>

</div>
