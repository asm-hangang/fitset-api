# FitSet API

갤럭시·애플 워치 IMU 센서로 운동을 자동 기록·코칭하는 AI 운동 코칭 앱의 백엔드.
스택: Spring Boot 4.1 · Java 25 · JPA · base package `com.fitset`.

## 규약 문서

작업 전 해당 규약을 따른다.

- [API 기본 규약](docs/api-conventions.md) — 응답 포맷·데이터 표기·리소스 URL·HTTP 메서드/상태 코드·오류 응답
- [코드 컨벤션](docs/code-conventions.md) — Controller/Service/Domain/Repository 계층별 규칙, 예외·에러코드, DTO, 공통 응답 래퍼
- [테스트 컨벤션](docs/test-conventions.md) — 단위·통합 테스트 전략, `@Nested` 유저스토리 구조, 한글 메서드명
- [Git 컨벤션](docs/git-conventions.md) — 브랜치 전략(main 단일)·커밋 메시지·PR 규칙

## 핵심 요약

- 응답은 `traceId` + `data`(목록은 `data.items`+`data.page{hasNext,lastCursor}`) / 실패는 `error`.
- 식별자는 시퀀셜 UUID(`@UuidGenerator` TIME), JSON 키는 camelCase.
- 계층 의존은 안쪽으로만. 엔티티를 응답에 노출하지 않고 DTO로 변환.
- 예외는 `BusinessException(ErrorCode)`로 통일, 변환은 `@RestControllerAdvice`.
- 커밋: `{영문 type}: {한글 설명} (FIT-xx)`. main 단일 브랜치 + Squash merge.
- 주석은 코드로 설명이 안 되는 '왜'에만 단다. 코드가 드러내는 '무엇'을 반복하지 않는다.
