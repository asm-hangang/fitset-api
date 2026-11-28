# 예외 처리 코드는 `global/exception` 아래 예외·`code/`·`handler/` 로 나눈다

- 날짜: 2026-11-29 · 결정: 강인화 · 이슈: #654

## 결정

`global/error/` 를 `global/exception/` 으로 바꾸고 역할에 따라 나눈다.

- `global/exception/`: 도메인이 던지는 예외(`FitsetErrorResponseException`·`FitsetClientErrorException`·`FitsetServerErrorException`·`FitsetInitializationException`)
- `global/exception/code/`: 에러 정의(`ErrorType`·`ErrorCode`·`ClientErrorCode`·`ServerErrorCode`·`InitializationErrorCode`)
- `global/exception/handler/`: HTTP 변환과 응답 본문(`GlobalExceptionHandler`·`ApiError`·`FieldErrorDetail`)

`core`·`admin` 은 `exception.handler` 를 모른다(`LayerArchitectureTest`).

## 이유

- 한 폴더에 에러 코드·던지는 예외·HTTP 변환이 평평하게 12개 섞여, 도메인이 쓰는 것(예외·코드)과 웹 계층만 쓰는 것(핸들러·응답 본문)이 구분되지 않았다.
- 폴더 안의 것은 대부분 예외인데 이름이 `error` 라, 예외를 찾을 때 이름으로 바로 떠올리기 어려웠다.

## 버린 안

- 예외도 `exception/type/` 같은 하위 폴더로 내리는 안. 도메인 코드가 가장 많이 import 하는 것이 예외라, 바로 아래에 두는 편이 import 경로가 짧고 패키지 이름과도 맞는다.

## 대체한 결정

- "`global/error` 는 에러 정의·던질 예외·HTTP 변환을 한 폴더에 평평하게 둔다"(코드 컨벤션 §6)

## 상태

유지.
