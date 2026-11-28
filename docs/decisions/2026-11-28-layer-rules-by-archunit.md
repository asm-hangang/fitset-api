# 규칙을 도구로 지킨다 — 계층 규칙 ArchUnit

- 날짜: 2026-11-28 · 결정: 강인화

## 결정

문서로만 지키던 계층 규칙을 `LayerArchitectureTest`(ArchUnit)로 옮긴다.

- `controller` 에는 이름이 `Controller` 로 끝나는 `@RestController` 만 둔다.
- `service` 에는 `@Service` 와 서비스가 함께 쓰는 `@Component` 만 두고, `@Service` 의 이름은 `Service` 로 끝난다.
- `listener`·`repository`·`event`·`dto` 의 클래스 이름은 `EventListener`·`Repository`·`Event`·`Request`/`Response` 로 끝난다.
- `service` 의 클래스는 다른 `@Service` 를 주입하지 않는다.
- `controller` 는 `repository` 를 쓰지 않는다.
- `domain` 은 `controller`·`service`·`dto`·`listener` 를 모른다.

## 이유

규칙에 예외가 많고 문서로만 지키면, 처음 보는 사람은 "나도 예외를 만들어도 된다"고 읽는다. 빌드가 막는 규칙은 예외를 만들려면 테스트를 고쳐야 하므로 리뷰에서 드러난다.

## 상태

유지. 이름 규칙은 애너테이션을 기준으로 정해, Reader·Remover·`TokenIssuer` 를 예외 목록으로 적지 않아도 된다.
