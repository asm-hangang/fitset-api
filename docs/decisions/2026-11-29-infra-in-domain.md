# 외부 연동은 쓰는 도메인의 `infra/` 에 둔다

- 날짜: 2026-11-29 · 결정: 강인화 · 이슈: #650

## 결정

도메인 아래 계층 폴더에 `infra/` 를 더한다. 한 도메인만 쓰는 외부 연동(SDK·외부 API 호출)과 그 설정·프로퍼티 record 는 그 도메인의 `infra/` 에 두고, 여러 도메인이 함께 쓰는 것만 `global/infra/<기술>/` 에 남긴다.

| 연동 | 위치 |
| --- | --- |
| 소셜 로그인 토큰 검증·연결 해제(`oauth`) | `core/auth/infra/` |
| FCM 푸시 | `core/notification/infra/` |
| 운동 인식 모델 배포 정보(`mlmodel`, `Platform` 은 `core/app/domain/`) | `core/app/infra/` |
| 홈 피드 fan-out 큐(SQS) | `core/social/infra/` |
| 앱 이용 지표(BigQuery) | `admin/metrics/infra/` |
| 신고·가입 Slack 알림 | `core/report/infra/`·`core/user/infra/` |
| 미디어·Firebase 자격증명·Slack 웹훅 전송과 오류 알림·외부 호출 로그 | `global/infra/`(여러 도메인이 함께 씀) |

Slack 알림 셋이 각자 복사해 갖던 웹훅 전송·비동기 실행·실패 로그는 `global/infra/slack/SlackWebhookClient` 하나로 모으고, 문구는 각 도메인의 알림이 만든다.

외부 SDK(firebase-admin·Google 인증·AWS SDK·Spring Cloud AWS)는 `infra/` 안에서만, jjwt 는 `global/security/` 와 `infra/` 안에서만 쓴다. `domain/` 은 `infra/` 를 모른다. 둘 다 `LayerArchitectureTest` 가 검사한다.

## 이유

- 외부 연동 대부분은 쓰는 도메인이 하나뿐인데 `global/infra/` 에 있어, 소셜 로그인·홈 피드 fan-out 같은 기능 하나를 보려면 도메인 폴더와 `global/` 을 함께 열어야 했다.
- `global` 이 도메인을 모른다는 전제가 깨져 있었다. `infra/oauth` 가 `core/auth/domain` 을, `infra/sqs/FeedFanOutListener` 가 `core/social/service` 를, `infra/slack/SlackReportNotifier` 가 `core/report/domain` 을 참조했다. 도메인 안으로 옮기면 모두 같은 컨텍스트 안의 의존이 된다.
- `global/infra/` 는 `BoundedContextArchitectureTest` 의 검사 대상(`com.fitset.core.{컨텍스트}`) 밖이었다. 옮긴 뒤에는 연동 코드도 컨텍스트 규칙의 검사를 받는다.
- Redis·QueryDSL 같은 저장 기술은 이미 도메인의 `repository/` 에 있었다. 외부 연동만 `global` 에 두는 것은 일관되지 않았다.

## 버린 안

- `global/infra/` 를 그대로 두고 역방향 의존만 고치는 안(`FeedFanOutListener` 를 `listener/` 로, Slack 문구를 도메인으로). 의존은 풀리지만 한 기능의 코드가 두 곳에 나뉘는 문제는 남아 버렸다.
- `FeedFanOutListener` 를 소셜의 `listener/` 로 옮기는 안. `@SqsListener` 를 단 큐 구성요소이고 도메인 이벤트를 받지 않으며, `listener/` 의 `EventListener` 접미어 규칙과도 맞지 않아 `infra/` 에 두었다.
- 도메인 아래 폴더 이름을 `client/` 로 하는 안. 클래스가 `Client`·`Verifier`·`Signer`·`Queue`·`Notifier`·`Config`·`Properties` 로 제각각이라 접미어 규칙을 걸 수 없어 `infra/` 로 했다.

## 상태

유지. 2026-11-28 [패키지 구조 결정](2026-11-28-package-structure.md)의 계층 폴더 일곱에 `infra/` 를 더한다.
