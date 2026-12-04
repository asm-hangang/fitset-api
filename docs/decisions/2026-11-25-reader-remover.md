# 서비스가 함께 쓰는 단위는 Reader·Remover 뿐

- 날짜: 2026-11-24(계층 제거) · 2026-11-25(Reader·Remover) · 결정: 강인화

## 결정

서비스 아래에 계층을 두지 않는다. 여러 서비스가 함께 쓰는 단위는 `service/` 의 `@Component` 로 두고, 종류는 셋뿐이다.

- `{대상}Reader`: 서비스의 흐름을 가리는 조회 절차(캐시 → 재구축 → DB 등)
- `{대상}Remover`: 정해진 순서를 지켜야 하는 연쇄 삭제
- `TokenIssuer`: 로그인·테스트 로그인이 함께 쓰는 토큰 발급

## 이유

- 2026-11-24 에는 서비스 아래 재사용 컴포넌트(`FeedReader`·`FeedReactionCountReader`·`FeedSummaryReader`·`UserReachabilityReader`·`WorkoutDetailReader`·`FeedWriter`·`CommentWriter`)를 모두 지우고 쓰던 서비스로 옮겼다. 규칙 없이 위임만 하는 계층이 고칠 자리만 늘렸기 때문이다.
- 2026-11-25 에 실제로 문제가 난 곳만 다시 떼어 냈다.
  - **피드 조회**: `FeedService` 에 타임라인 선택(Redis·재구축·DB)과 캐시 조회 절차가 쌓여 흐름이 가려졌다 → `HomeTimelineReader`·`FeedCardReader`·`FeedAuthorReader`·`FeedReactionCountReader`.
  - **피드 요약**: 알림·푸시·신고가 피드 제목 하나를 만들려고 기록·근육 리포지토리 셋을 각자 주입해 같은 조회를 적었다 → `FeedSummaryReader`. 이로써 알림·신고 컨텍스트가 트레이닝·카탈로그를 모르게 됐고, 지웠던 ArchUnit 규칙("알림과 신고는 트레이닝·카탈로그를 직접 읽지 않는다")을 되살렸다.
  - **연쇄 삭제**: 같은 삭제 순서가 앱·관리자 서비스 세 곳에 복사돼, 딸린 테이블이 늘 때 한 곳만 고치면 외래 키 오류가 났다 → `FeedRemover`·`CommentRemover`.

## 버린 안

- 서비스 아래 `Reader`·`Writer`·`Manager`·`Validator` 계층을 미리 두는 구조.

## 상태

대체됨(2026-12-04 [선택적 파사드와 도메인 리포지토리 소유권](2026-12-04-selective-facade.md)). `Reader`·`Remover`·`TokenIssuer` 를 모두 제거하고, 교차 도메인 조합과 외부 I/O 분리는 `facade/` 계층으로, 연쇄 삭제와 토큰 발급은 소유 도메인 서비스로 옮겼다.
