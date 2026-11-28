# FitSet API 기본 규약

> 참고: Confluence [01. API 설계 규약](https://asmhangang.atlassian.net/wiki/spaces/FIT/pages/11141148)
> 이 문서는 개발 시 참조용 요약본이다.

| 항목 | 내용 |
| --- | --- |
| API 버전 | `v1` (응답 모양을 바꾼 엔드포인트만 `v2`) |
| Base URL | 환경별 호스트 + `/api/v1` (버전은 매핑 경로에 직접 적는다) |
| 인증 | Bearer Token (로그인 엔드포인트만 Public) |
| Content-Type | `application/json; charset=utf-8` (성공·실패 공통) |

## 1. 공통 원칙

- **배포된 앱이 쓰는 엔드포인트의 응답 모양은 바꾸지 않는다**(2026-11-28 강인화 결정 — 실서비스 중이라 옛 버전 앱이 그대로 동작해야 한다). 필드를 빼거나 뜻을 바꿔야 하면 경로의 버전을 올린 엔드포인트를 새로 추가하고(`GET /api/v2/workouts/{workoutId}`) 기존 버전은 그대로 둔다. 새 리소스와 선택 필드 추가는 버전을 올리지 않는다. 새 버전이 원래 이름을 갖고(`WorkoutController.getWorkout`·`WorkoutDetailResponse`·`WorkoutDetailService`), 옛 버전의 컨트롤러·응답·서비스는 `legacy` 폴더(`api/legacy`·`domain/{컨텍스트}/…/legacy`)로 옮겨 `Legacy` 접두어를 붙인다(`LegacyWorkoutController`·`LegacyWorkoutDetailResponse`·`LegacyWorkoutDetailService`, 2026-11-28 강인화 결정). 테스트도 같은 폴더를 따른다. 옛 버전을 내릴 때는 `legacy` 폴더를 지운다.
- 성공 응답은 **응답 DTO 그 자체**다. 봉투로 감싸지 않는다.
- 목록은 **`items`**, 페이지네이션 목록은 **`items` + `hasNext`** 를 최상위에 둔다.
- 실패는 **`code`·`message`·`details`** 를 최상위에 둔다.
- 비즈니스 에러코드는 `자원_문제` 형식(예: `USER_NOT_FOUND`).
- 무게는 **kg 숫자**로만 저장·응답(단위 필드·변환 없음). 저장 타입 `DECIMAL(6,2)`.
- 리소스명·도메인·DB·에러코드는 **동일한 리소스 네이밍**을 공유하고 표기 형식만 다르다.

## 2. 데이터 표기 규칙

| 구분 | 규약 |
| --- | --- |
| JSON 키 | **camelCase** (DB의 snake_case와 표현 계층에서 분리) |
| 날짜/시각 | **ISO 8601 · UTC** 문자열. 예: `2026-07-10T06:30:00Z` |
| 날짜 단위 경계 | 저장·응답은 UTC지만, **'며칠·몇 월'로 끊는 조회는 KST(Asia/Seoul) 기준**이다. UTC 로 6월 30일 23시인 기록은 7월에 속한다. |
| 식별자 | 모든 리소스 `id`는 **UUID 문자열** |
| null 처리 | 값이 없어도 키를 **유지**하고 `null` 반환(키 생략 금지) |
| 단위 | 필드명에 **단위 접미사를 붙이지 않는다**. 시간은 초, 무게는 kg, 키는 cm 로 고정한다. 예: `activeDuration`·`weight`·`height` |
| 리소스 경로 | 복수형 **kebab-case** 명사 |

**표기 형식 매핑**: 리소스 `routines`(kebab 복수) / 도메인·DB `routine`(snake 단수) / 에러 `ROUTINE_*`(UPPER_SNAKE). UI 표시명(한글 "루틴")만 별도.

## 3. 리소스 URL 규칙

### 3.1 네이밍

- 리소스는 **복수형 kebab-case 명사**. 예: `/routines`, `/exercises`.
- URL에는 동사를 쓰지 않고 리소스(명사)로 표현한다. 동작은 HTTP 메서드로 구분한다.
- 단건은 식별자로 지정한다: `/routines/{routineId}`.

### 3.2 HTTP 메서드 사용 맥락

| 메서드 | 용도 | 예 |
| --- | --- | --- |
| `GET` | 조회(목록·단건). 서버 상태 변경 없음 | `GET /routines`, `GET /routines/{routineId}` |
| `POST` | 새 리소스 생성 | `POST /routines` |
| `PUT` | 리소스 전체 교체(모든 필드 전송) | `PUT /routines/{routineId}` |
| `PATCH` | 리소스 부분 수정(일부 필드만 전송) | `PATCH /routines/{routineId}` |
| `DELETE` | 리소스 삭제 | `DELETE /routines/{routineId}` |

## 4. HTTP 상태 코드

| 코드 | 사용 |
| --- | --- |
| 200 OK | 조회·수정 성공 |
| 201 Created | 리소스 생성 성공 |
| 204 No Content | 삭제 등 본문 없는 성공 |
| 400 Bad Request | 검증 실패 (`INVALID_REQUEST`) |
| 401 Unauthorized | 인증 실패·토큰 만료 |
| 403 Forbidden | 권한 없음·온보딩 미완료 |
| 404 Not Found | 리소스 없음 |
| 409 Conflict | 상태 충돌 |
| 500 Internal Server Error | 서버 내부 오류 |

## 5. 공통 응답 형식

### 단건 성공
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "status": "COMPLETED"
}
```

### 목록 성공
```json
{
  "items": [ { "id": "550e8400-..." } ]
}
```

### 목록 성공 (페이지네이션)
```json
{
  "items": [ { "id": "550e8400-..." } ],
  "hasNext": true
}
```

목록 요청은 쿼리 파라미터 `page`·`limit` 을 받는다.

| 파라미터 | 필수 | 설명 |
| --- | --- | --- |
| `page` | N | 0 부터 시작하는 페이지 번호. 기본 0. 음수면 `400 INVALID_REQUEST`. |
| `limit` | N | 페이지당 개수. 기본 20, 범위 1~100. 벗어나면 `400 INVALID_REQUEST`. |

`page` 를 하나씩 올려 다음 페이지를 잇고, 마지막 페이지면 `hasNext` 가 `false` 다. 전체 개수·전체 페이지 수는 내려주지 않는다 — 쓰는 곳이 없어 count 쿼리를 피한다.

### 오류
```json
{
  "code": "WORKOUT_NOT_FOUND",
  "message": "운동 기록을 찾을 수 없습니다.",
  "details": []
}
```

### 필드 오류 (검증 실패)
```json
{
  "code": "INVALID_REQUEST",
  "message": "요청값이 올바르지 않습니다.",
  "details": [
    { "field": "exercises[0].sets", "value": [], "reason": "세트는 1개 이상이어야 합니다." }
  ]
}
```

## 6. 요청 헤더

```http
Authorization: Bearer {accessToken}
Content-Type: application/json
```

| 헤더 | 필수 | 설명 |
| --- | --- | --- |
| `Authorization` | Y | Access Token |
