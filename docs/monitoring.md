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

응답시간 패널이 p95 대신 평균과 최댓값을 쓰는 이유는 Spring Boot가 히스토그램
버킷을 기본으로 내보내지 않기 때문이다. `http_server_requests_seconds`에는
`_count`·`_sum`·`_max`만 있어 `histogram_quantile`이 빈 결과를 낸다. 퍼센타일이
필요해지면 아래를 켠다.

```yaml
management:
  metrics:
    distribution:
      percentiles:
        http.server.requests: 0.95, 0.99
```

인스턴스에서 미리 계산한 값이라 여러 태스크의 값을 합산할 수 없다. 태스크를
여러 개로 늘린 뒤 전체 p95가 필요해지면 `percentiles-histogram`으로 바꾼다.
대신 uri 조합마다 버킷 시리즈가 20~30개씩 늘어난다.
