# 선택적 파사드와 도메인 리포지토리 소유권

- 날짜: 2026-12-04 · 결정: 강인화

## 결정

서비스 아래 보조 컴포넌트(`Reader`·`Remover`·`TokenIssuer`)를 모두 제거하고, **선택적 파사드(`facade/`) + 도메인 리포지토리 소유권** 구조를 채택한다.

- **도메인 리포지토리 소유권**: `@Service` 는 자기 도메인의 리포지토리만 주입한다(`core/{도메인}/service` → `core/{도메인}/repository`, `admin/{도메인}/service` → `admin/{도메인}/repository`·`core/{도메인}/repository`). `BoundedContextArchitectureTest` 가 모든 `core`·`admin` 도메인에 대해 강제한다.
- **선택적 파사드**: 둘 이상의 도메인 서비스를 조합하거나 외부 I/O(Redis·OAuth·Apple·Kakao·FCM)와 DB 트랜잭션을 분리해야 할 때만 `facade/` 에 `{대상}Facade`(`@Component`)를 둔다. 단일 도메인 기능은 `Controller`/`EventListener` → `Service` → `Repository` 3계층을 유지한다.
- **계층 제약**: `service/` 패키지에는 `*Service`(`@Service`)만 두고, 서비스는 다른 서비스나 파사드를 주입하지 않는다. 파사드는 서비스만 주입하며 리포지토리·컨트롤러·다른 파사드를 주입하지 않는다(`LayerArchitectureTest`).
- **트랜잭션 경계**: 쓰기 조합에서 원자성이 필요하면 파사드 메서드에 `@Transactional` 을 허용한다. 반대로 Redis·외부 HTTP 호출이 섞인 파사드 메서드는 `@Transactional` 을 두지 않고, DB 작업을 각 서비스의 짧은 트랜잭션으로 분리한다.

## 이유

- 기존에는 서비스가 다른 도메인의 리포지토리를 직접 주입하면서 도메인 경계가 흐려졌고, 공통 조회·삭제를 묶으려 `service/` 아래 `Reader`·`Remover`·`TokenIssuer` 를 두면서 계층 기준이 모호해졌다.
- 교차 도메인 오케스트레이션을 서비스 위쪽의 파사드로 올리면 각 서비스는 자기 도메인 리포지토리만 책임지고, 연쇄 삭제(`FeedService`, `CommentService`)·토큰 발급(`TokenService`)도 별도 컴포넌트 없이 소유 도메인 서비스에 자연스럽게 모인다.
- 외부 I/O(OAuth 검증, Apple/Kakao API, FCM 전송, Redis 캐시/타임라인/랭킹 보드)를 파사드에서 트랜잭션 밖으로 분리해 DB 커넥션 점유 시간을 줄일 수 있다.
- 단일 도메인 기능까지 파사드로 감싸지 않으므로 불필요한 위임 보일러플레이트가 늘어나지 않는다.

## 버린 안

- **`Reader`·`Remover`·`TokenIssuer` 유지**: 서비스 아래 보조 계층과 서비스의 타 도메인 리포지토리 직접 참조가 공존해 책임 경계가 흐려진다.
- **모든 API 에 전면 파사드 도입**: 단일 도메인 CRUD 까지 빈 위임 클래스가 생겨 수정 지점만 늘어난다.
- **서비스 간 직접 주입 허용**: 서비스끼리 참조가 얽히면 순환 의존과 트랜잭션 경계 추적이 어려워진다.

## 상태

보조 컴포넌트 제거와 계층 제약은 유지. 교차 도메인 조합을 파사드가 맡는 부분과 도메인 리포지토리 소유권은 [2026-12-10 결정](2026-12-10-facade-only-for-io-separation.md)으로 대체됨.
