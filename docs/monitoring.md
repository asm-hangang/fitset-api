# 모니터링 연동

`fitset-api`는 Spring Boot Actuator와 Micrometer Prometheus 레지스트리를 사용해
Prometheus 형식의 애플리케이션 메트릭을 제공한다.

## 엔드포인트

| 용도 | 경로 |
| --- | --- |
| 애플리케이션 헬스체크 | `/actuator/health` |
| Prometheus 메트릭 | `/actuator/prometheus` |

웹으로 노출되는 Actuator 엔드포인트는 위 두 개로 제한한다. 헬스체크 응답에는
컴포넌트 상세 정보가 포함되지 않는다.

모든 메트릭에는 다음 공통 태그가 추가된다.

- `application`: `spring.application.name` 값 (`fitset-api`)
- `environment`: `SPRING_PROFILES_ACTIVE` 값 (미설정 시 `local`)

## 응답시간 분위수

`http.server.requests`는 히스토그램 버킷(`http_server_requests_seconds_bucket`)을
내보낸다. Grafana에서 `histogram_quantile`로 p50·p95·p99를 계산한다.

```promql
histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{...}[5m])))
```

Micrometer의 `percentiles`(인스턴스에서 미리 계산한 값) 대신 버킷을 쓰는 이유는
태스크를 여러 개로 늘려도 전체 분위수를 합산할 수 있기 때문이다. 사전 계산값은
인스턴스별 값이라 합칠 수 없다.

대신 버킷은 시리즈를 늘린다. 기본 범위(1ms~30s)에서는 엔드포인트 하나에 버킷이
69개 붙는다. 그래서 두 가지를 제한한다.

- **관측 범위를 10ms~10s로 좁힌다.** 엔드포인트당 버킷이 47개로 줄어든다.
- **`http.server.requests.active`의 히스토그램은 끈다.** 진행 중인 요청 수를 보는
  지표라 분포가 필요 없다.

### 톰캣 스레드 메트릭

`tomcat_threads_*`는 MBean 레지스트리를 켜야 나온다. Spring Boot는 이를 기본으로
꺼두므로 설정이 빠지면 패널이 조용히 비어 있게 된다.

```yaml
server:
  tomcat:
    mbeanregistry:
      enabled: true
```

Alloy 수집 설정에서는 `tomcat_sessions_*`만 버린다. JWT 기반이라 서버 세션을 쓰지
않아 항상 0이기 때문이다. 스레드 계열은 남긴다.

### 액추에이터 요청 제외

`/actuator/*` 요청은 응답시간 통계에서 제외한다(`MetricsConfig`). 수집기가 60초마다
호출하는 스크레이프와 ALB 헬스체크가 실사용 트래픽 분포를 왜곡하고, 히스토그램
버킷까지 붙어 시리즈만 늘리기 때문이다. 요청량·에러율 패널도 같은 이유로 실사용
트래픽만 집계한다.

## 로컬 확인

애플리케이션을 실행한 뒤 다음 요청으로 상태와 메트릭 노출 여부를 확인한다.

```shell
curl --fail http://localhost:8080/actuator/health
curl --fail http://localhost:8080/actuator/prometheus
```

## 수집 구조

운영 환경에서는 Grafana Alloy를 ECS 태스크의 사이드카로 띄워 메트릭을 수집하고
Grafana Cloud로 전송한다.

```
ECS Task (fitset-api)
├─ fitset-api : 8080          ──scrape(localhost)──┐
└─ alloy (essential: false)   ◀───────────────────┘
        └─ remote_write ─▶ Grafana Cloud (Prometheus)
```

Fargate에는 노드 단위 에이전트를 둘 곳이 없고, Grafana Cloud가 사설 서브넷의
태스크를 직접 스크레이프할 수도 없으므로 수집기가 VPC 안에 있어야 한다.
사이드카는 태스크가 하나뿐인 현 구성에서 가장 단순한 선택이다.

관련 파일은 `alloy/config.alloy`(수집 설정)와 `alloy/Dockerfile`(설정을 구운
이미지)이며, 태스크 정의는 `.aws/task-definition.json`에 있다.

### 이 구조에서 따라오는 것들

- **메트릭 포트를 외부에 열지 않는다.** `awsvpc` 모드에서 태스크 내 컨테이너는
  네트워크 네임스페이스를 공유하므로 Alloy가 `localhost:8080`으로 접근한다.
  수집기용 보안 그룹 인바운드 규칙이 필요 없다.
- **Alloy는 `essential: false`다.** 수집기가 죽어도 API 서비스는 재시작되지 않는다.
- **ALB는 `/actuator/*`를 라우팅하지 않는다.** 메트릭 엔드포인트는 인증이 없고
  애플리케이션 내부 상태를 노출하므로 인터넷에 공개하지 않는다.
- **태스크 메모리는 2048MB다.** Alloy에 256MB 하드 리밋을 두고, 남은 메모리를
  JVM이 쓴다. 사이드카를 추가하면서 1024MB에서 올렸다.

### 설정에서 하는 일

- `instance` 라벨을 태스크 호스트명으로 덮어쓴다. 태스크를 여러 개로 늘리면 모든
  사이드카의 타깃이 `localhost:8080`으로 같아져 시리즈가 충돌하기 때문이다.
- `jvm_buffer_*`, `jvm_classes_*`, `tomcat_*`를 버린다. Grafana Cloud 무료 티어의
  활성 시리즈 한도를 아끼기 위한 것이고, 필요해지면 `alloy/config.alloy`의 drop
  규칙에서 빼면 된다.

## 자격 증명

Grafana Cloud 접속 정보는 SSM Parameter Store에 두고 태스크 정의의 `secrets`로
주입한다. 코드나 이미지에 넣지 않는다.

| 파라미터 | 타입 | 주입되는 환경 변수 |
| --- | --- | --- |
| `/fitset/prod/grafana/prom-url` | String | `GRAFANA_PROM_URL` |
| `/fitset/prod/grafana/prom-user` | String | `GRAFANA_PROM_USER` |
| `/fitset/prod/grafana/api-token` | SecureString | `GRAFANA_API_TOKEN` |

토큰은 Grafana Cloud의 Access Policy(`metrics:write` 스코프)에서 발급한다.
`fitset-api-execution-role`이 위 경로를 읽을 수 있어야 한다.

## 로컬에서 사이드카 검증

ECS 로그로 디버깅하는 것보다 로컬에서 먼저 확인하는 편이 빠르다.

```shell
docker build -t fitset-alloy:local ./alloy
docker run --rm fitset-alloy:local validate /etc/alloy/config.alloy
```

## 배포 후 확인

1. ECS 태스크의 `alloy` 로그 스트림에 remote_write 오류가 없는지 확인한다.
2. Grafana Cloud의 Explore에서 `up{job="fitset-api"}`가 `1`인지 확인한다.
3. `docs/grafana-dashboard.json`을 Grafana Cloud에 import 한다.

## 대시보드

`docs/grafana-dashboard.json`을 **Dashboards → New → Import**에서 올린 뒤 Prometheus
데이터소스를 지정한다. `environment`(local·prod)와 `instance` 변수로 필터한다.

패널은 구글 SRE의 네 가지 골든 시그널로 묶여 있다.

| 시그널 | 패널 |
| --- | --- |
| 요약 | 가동 시간 · 요청량 · 에러율 · 응답시간 p95 · 응답시간 p99 · 힙 사용률 |
| Latency | 응답시간 분위수(p50·p95·p99) · 엔드포인트별 p95 · 응답시간 분포(히트맵) |
| Traffic | 엔드포인트별 요청량 |
| Errors | 상태 코드별 에러 · 엔드포인트별 에러율 |
| Saturation | 동시 처리 요청 · 톰캣 스레드 · DB 커넥션 풀 · JVM 메모리 · GC · CPU · JVM 스레드 |

읽는 법 네 가지.

- **분위수는 성공 요청만 계산한다.** 실패는 대체로 빨리 끝나므로 함께 섞으면 에러가
  늘 때 지연이 좋아 보이는 착시가 생긴다. 비교용으로 실패를 포함한 p95를 한 줄 더
  그려 두었고, 두 선이 벌어지면 실패가 늘고 있다는 신호다.
- **p50은 붙어 있는데 p95·p99만 치솟으면** 특정 요청만 느린 것이다. 엔드포인트별
  p95에서 어느 경로인지 좁힌다. 셋이 함께 오르면 서버 전체가 포화된 것이다.
- **요청량이 그대로인데 동시 처리 요청이 오르면** 요청이 안에서 밀리고 있다는 뜻이다.
  포화가 응답시간에 나타나기 전에 먼저 움직인다.
- **톰캣 스레드의 busy가 max(기본 200)에 접근하면** 요청이 큐에 쌓이기 시작한다.
  사용률 70%가 증설 검토선이다.
- **DB 커넥션 풀의 pending이 지속적으로 0보다 크면** 풀이 부족한 것이다. 이때
  CPU가 낮다면 스레드가 커넥션을 기다리며 놀고 있다는 뜻이므로, 풀 크기보다
  커넥션 점유 시간(쿼리 횟수)을 먼저 의심한다. 톰캣 스레드는 바쁜데 CPU가 낮은
  조합도 같은 신호다.

응답시간 분포 히트맵은 분위수 선이 감추는 다봉 분포를 드러낸다. 빠른 요청과 느린
요청이 두 덩어리로 갈리는 상태는 p95 하나로는 보이지 않는다.

### 동시 처리 요청을 재는 방법

`http_server_requests_active_seconds_gcount`(진행 중 요청 수)는 쓰지 않는다.
수집기가 60초마다 호출하는 스크레이프 요청 자신이 항상 1로 잡혀 바닥이 뜨고,
진행 중에는 `uri`가 `UNKNOWN`이라 액추에이터만 골라낼 수도 없다.

대신 완료된 요청 타이머에서 구한다. 처리시간 합의 변화율이 곧 평균 동시 요청
수다(리틀의 법칙). 액추에이터가 제외된 지표라 실사용 트래픽만 반영한다.

```promql
sum(rate(http_server_requests_seconds_sum{...}[5m]))
```
