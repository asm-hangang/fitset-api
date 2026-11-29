# feature 마다 서비스 하나

- 날짜: 2026-11-24 · 결정: 강인화

## 결정

API 로 불리든 이벤트·주기 작업으로 불리든 한 feature 의 흐름은 서비스 하나에 둔다. 호출 경로로 서비스를 나누지 않는다(`{대상}EventService` 를 두지 않는다).

## 이유

도메인 서비스가 34개였는데, 그중 `{대상}EventService` 7개는 이벤트로 불린다는 것 말고 따로 둘 이유가 없었다. 제 서비스에 합쳐 25개로 줄였다(`FeedTimelineEventService` 만 `FeedTimelineService` 로 이름을 바꿔 남겼다).

## 버린 안

- 호출 경로별 서비스(`{대상}EventService`·`{대상}SchedulerService`).

## 상태

유지. 처음에는 "서비스가 더 필요하면 하위 패키지(`feed/like`·`feed/timeline`·`notification/push` …)를 만든다" 를 함께 정했는데, 이 부분은 [2026-11-28 패키지 구조](2026-11-28-package-structure.md)로 대체됐다. 지금은 같은 도메인의 `service/` 에 서비스를 나란히 둔다.
