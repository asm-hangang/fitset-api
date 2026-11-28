# 단일 모듈과 `{대상}Service` + `dto/` 구조

- 날짜: 2026-10-31 · 결정: 강인화

## 결정

Gradle 멀티모듈(`fitset-core:domain`·`fitset-core:infra`·`fitset-api`·`fitset-admin`)을 단일 모듈로 합치고, 앱·관리자 모두 `{대상}Controller` → `{대상}Service` → 리포지토리 구조와 진입점의 `dto/` 로 쓴다.

## 이유

- 2026-10-25 에 옮겼던 유스케이스 구조(`XxxUseCase` 의 `Input`·`Output`·`execute()`, `controller/`·`mapper/` 하위 폴더)는 응집도가 낮았다. 흐름 한 줄에 유스케이스 클래스·`Input`·`Output`·매퍼·`Request` 다섯 파일이 걸렸다.
- 멀티모듈은 기능 하나를 고치려고 모듈을 오가게 했다. 모듈 경계가 막던 의존은 ArchUnit 테스트(`BoundedContextArchitectureTest`)가 대신 막는다.

## 버린 안

- 유스케이스 + 매퍼 구조(위 이유).

## 상태

유지. 기준 구현은 앱 `RoutineService`·관리자 `AdminAppConfigService` 다.
