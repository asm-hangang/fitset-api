# 파사드는 외부 I/O 분리에만 쓴다

- 날짜: 2026-12-10 · 결정: 강인화

## 결정

[선택적 파사드와 도메인 리포지토리 소유권](2026-12-04-selective-facade.md)(2026-12-04) 중 "교차 도메인 조합을 파사드가 맡는다"와 "서비스는 자기 도메인 리포지토리만 주입한다"를 대체한다.

- **파사드는 외부 I/O(Redis·OAuth·Apple·Kakao·FCM)와 DB 트랜잭션을 분리해야 할 때만 둔다.** 남는 파사드는 `AccountFacade`·`ProfileFacade`·`FeedFacade`·`PushFacade` 와 `WorkoutFacade`(상세 조회가 Redis 반응 수를 읽는다)다.
- **외부 I/O 가 섞여도 DB 쪽이 읽기 쿼리뿐이면 서비스로 합친다.** `RankingFacade` 와 `RankingBoardService` 는 `RankingService` 로 합쳤다. Redis 보드와 집계 쿼리를 한 서비스가 조합하고, 그 메서드에는 `@Transactional` 을 두지 않는다.
- **교차 도메인 조합은 서비스가 한다.** 서비스는 다른 도메인의 리포지토리를 직접 주입해 한 트랜잭션 안에서 조합한다. 조합만 하던 파사드 17개(`RoutineFacade`·`CommentFacade`·`AdminContentFacade` 등)는 같은 이름의 서비스로 합쳤다.
- **유지하는 것**: 서비스는 다른 서비스나 파사드를 주입하지 않고, `service/` 에는 `@Service` 만 둔다(Reader·Remover 를 되살리지 않는다). 파사드는 서비스만 주입한다. 컨텍스트 사이 의존 방향(순환 금지, 트레이닝은 소셜을 모른다 등)은 `BoundedContextArchitectureTest` 가 계속 강제한다.
- **없앤 ArchUnit 규칙**: "서비스는 자기 도메인 리포지토리만 주입한다"(core·admin), "알림과 신고의 서비스·도메인은 트레이닝·카탈로그를 직접 읽지 않는다".

## 이유

- 조합만 하던 파사드는 메서드마다 `@Transactional` 을 달고 있어 서비스와 역할이 같았다. 계층만 하나 더 있어서 한 기능의 흐름을 파사드와 서비스 두 곳에서 따라가야 했다.
- 파사드가 부르기 위한 단순 조회·위임 메서드(`getById`·`countAll`·`verifyMyProfileExists` …)가 서비스에 늘어났다.
- 트랜잭션을 끊어야 한다는 이유가 있는 곳에만 파사드가 있으면, 파사드가 있다는 사실이 곧 "여기에 외부 I/O 가 섞여 있다"는 표시가 된다.

## 버린 안

- **서비스가 서비스를 주입**: 파사드를 이름만 서비스로 바꾸는 가장 작은 변경이지만, 서비스끼리 참조가 얽히면 순환 의존과 트랜잭션 경계 추적이 어려워진다(2026-12-04 에 버린 이유 그대로).
- **다른 서비스의 쓰기 절차를 재사용하는 파사드만 유지**: 연쇄 삭제·토큰 발급을 한 곳에만 둘 수 있지만, 파사드를 두는 기준이 둘로 늘어난다.

## 남긴 파사드를 서비스로 합치지 않은 이유

- 같은 클래스 안에서 부르는 `@Transactional` 메서드는 프록시를 거치지 않아 트랜잭션이 열리지 않는다. 그래서 외부 I/O 는 트랜잭션 밖에 두고 DB 쓰기만 트랜잭션으로 묶으려면 밖에서 불러 주는 클래스가 필요하다.
- `AccountFacade`·`ProfileFacade`: 가입·탈퇴·프로필 생성이 여러 테이블을 원자적으로 쓰면서 OAuth·Apple·Redis 호출과 섞인다.
- `PushFacade`: FCM 전송 뒤 무효 토큰을 지우는 파생 삭제 쿼리가 트랜잭션을 요구한다.
- `FeedFacade`·`WorkoutFacade`: 타임라인·반응 수·카드·작성자 캐시를 맡은 서비스 여럿을 조합한다. 서비스가 서비스를 주입하지 않으므로 합치려면 그 서비스들의 절차를 한 서비스로 몰거나 복제해야 하고, 지연 로딩 컬렉션(`Workout.exercises`·`sets`)을 읽으려면 트랜잭션이 있어야 해서 Redis 호출이 트랜잭션 안으로 들어온다.

## 비용

- 서비스가 서비스를 주입하지 않으므로, 다른 서비스의 쓰기 절차가 필요한 곳은 같은 순서를 리포지토리로 다시 적는다. 피드·댓글 연쇄 삭제는 `FeedService`·`CommentService` 와 `AdminContentService`·`AdminReportService` 에, refresh 토큰 발급은 `TokenService` 와 `TestLoginService` 에 각각 있다. 연쇄 삭제 순서는 외래 키가 정하므로 한쪽을 바꾸면 나머지도 함께 바꾸고, 각 서비스 테스트의 `InOrder` 로 순서를 잠근다.
- `RankingService` 의 내 순위 DB 폴백은 쿼리 세 개가 한 트랜잭션에 묶이지 않는다. 보드가 없을 때만 타는 경로이고 집계 사이에 기록이 바뀌면 순위가 한 칸 어긋날 수 있다.

## 상태

유지. `LayerArchitectureTest` 와 `BoundedContextArchitectureTest` 로 강제한다.
