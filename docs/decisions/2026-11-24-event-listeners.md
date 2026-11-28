# 이벤트 리스너를 서비스에서 뗀다

- 날짜: 2026-11-24 · 결정: 강인화

## 결정

이벤트를 받는 메서드는 서비스가 아니라 `{대상}EventListener`(`@Component`)에 둔다. 리스너는 `@EventListener`·`@TransactionalEventListener`·`@Async`·`@Order` 만 갖고, 이벤트에서 값을 꺼내 제 서비스 메서드 하나에 위임한다. 서비스는 이벤트 record 가 아니라 값을 받고 흐름과 `@Transactional` 을 가진다. 리스너는 리포지토리를 주입하지 않는다(ArchUnit 이 막는다).

## 이유

리스너 26개가 서비스 12개의 메서드로 흩어져 있어, 어떤 이벤트가 언제·어떤 순서로 처리되는지(탈퇴 `@Order` 포함) 보려면 서비스를 전부 열어야 했다. `@Async` 와 `@Transactional(REQUIRES_NEW)` 가 한 메서드에 함께 걸리면 프록시 적용 순서도 읽기 어려웠다.

## 상태

유지. 처음에는 리스너를 최상위 `com.fitset.listener` 한 폴더에 모았는데, 위치는 [2026-11-28 패키지 구조](2026-11-28-package-structure.md)로 대체됐다. 지금은 위임하는 서비스가 있는 도메인의 `listener/` 에 둔다.
