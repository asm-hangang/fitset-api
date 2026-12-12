# 결정 기록

컨벤션 문서(`docs/*-conventions.md`)에는 지금 따르는 규칙만 적고, 그 규칙이 **왜** 그렇게 됐는지와 **무엇을 버렸는지**는 여기에 남긴다. 규칙을 바꾸고 싶으면 먼저 해당 기록을 읽고, 바꾸면 기록을 새로 쓴다. 옛 기록은 지우지 않고 "대체됨"을 적는다.

형식은 파일 하나에 결정 하나다: `YYYY-MM-DD-{영문 kebab-case}.md`, 본문은 `결정` · `이유` · `버린 안` · `상태`.

| 날짜 | 결정 | 상태 |
| --- | --- | --- |
| 2026-10-31 | [단일 모듈과 `{대상}Service` + `dto/` 구조](2026-10-31-single-module-service-dto.md) | 유지 |
| 2026-11-24 | [feature 마다 서비스 하나](2026-11-24-one-service-per-feature.md) | 유지(하위 패키지 부분은 2026-11-28 대체) |
| 2026-11-24 | [이벤트 리스너를 서비스에서 뗀다](2026-11-24-event-listeners.md) | 유지(위치는 2026-11-28 대체) |
| 2026-11-25 | [서비스가 함께 쓰는 단위는 Reader·Remover 뿐](2026-11-25-reader-remover.md) | 대체됨(2026-12-04) |
| 2026-11-28 | [패키지는 `core`·`admin`·`global` 아래 도메인 한 단계 + 계층 폴더](2026-11-28-package-structure.md) | 유지(계층 폴더에 `infra/` 추가) |
| 2026-11-28 | [규칙을 도구로 지킨다 — 계층 규칙 ArchUnit](2026-11-28-layer-rules-by-archunit.md) | 유지 |
| 2026-11-29 | [코드 모양은 Palantir Java Format 이 맞춘다](2026-11-29-palantir-java-format.md) | 유지 |
| 2026-11-29 | [외부 연동은 쓰는 도메인의 `infra/` 에 둔다](2026-11-29-infra-in-domain.md) | 유지 |
| 2026-11-29 | [예외 처리 코드는 `global/exception` 아래 예외·`code/`·`handler/` 로 나눈다](2026-11-29-exception-package.md) | 유지 |
| 2026-11-29 | [`global/security` 는 `token/`·`web/` 으로 나눈다](2026-11-29-security-subpackages.md) | 유지 |
| 2026-12-04 | [선택적 파사드와 도메인 리포지토리 소유권](2026-12-04-selective-facade.md) | 대체됨(2026-12-12) |
| 2026-12-10 | [파사드는 외부 I/O 분리에만 쓴다](2026-12-10-facade-only-for-io-separation.md) | 대체됨(2026-12-12) |
| 2026-12-12 | [서비스 조합과 순환 의존 검사](2026-12-12-service-dependencies.md) | 유지 |
