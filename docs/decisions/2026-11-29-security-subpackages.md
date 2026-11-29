# `global/security` 는 `token/`·`web/` 으로 나눈다

- 날짜: 2026-11-29 · 결정: 강인화 · 이슈: #660

## 결정

- `global/security/token/`: 토큰을 만들고 검증하는 기술(`JwtConfig`·`TokenProperties`·`RsaKeyProvider`·`JwtProvider`·`RefreshTokenGenerator`)
- `global/security/web/`: 요청에 인증을 세우고 꺼내 쓰는 장치(`AuthConfig`·`JwtAuthenticationFilter`·`LoginUser`·`LoginUserArgumentResolver`·`LoginAdmin`·`LoginAdminArgumentResolver`·`AdminAuthInterceptor`·`AdminAccessLogInterceptor`)

jjwt 는 `global/security/token` 과 `infra` 에서만 쓴다(`LayerArchitectureTest`).

## 이유

- 13개 파일이 한 폴더에 평평하게 있어 토큰 기술과 웹 요청 처리의 경계가 보이지 않았다. 쓰는 쪽도 다르다 — `token/` 은 `core/auth`·`admin/auth` 의 서비스가, `web/` 은 컨트롤러가 쓴다.
- jjwt 를 쓰는 파일은 `JwtProvider` 하나인데 규칙은 `global/security` 전체에 허용하고 있었다.

## 버린 안

- 구현 방식별(`filter/`·`resolver/`·`interceptor/`·`token/`)로 나누는 안. `filter/` 에 파일이 하나뿐이고, 필터·리졸버·인터셉터가 요청 속성 이름(`JwtAuthenticationFilter.USER_ID_ATTRIBUTE`·`ADMIN_ID_ATTRIBUTE`)을 함께 써 패키지 사이 참조만 늘어난다.
- 액터별(사용자·관리자)로 나누는 안. 필터 하나가 두 액터를 함께 처리한다.

## 상태

유지.
