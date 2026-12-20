# 신뢰성 검사 실행과 복구

[측정 결과](README.md) · [Gradle 설정](../../tools/reliability/checks.gradle) · [격리 실행기](../../tools/reliability/lab.py)

## 로컬 실행

저장소 루트에서 JDK 25, Python 3.10 이상, 로컬 Docker로 실행한다. 부하 측정에는 k6와 JDK의 jcmd가 필요하다. 처음에는 Gradle 의존성과 컨테이너 이미지를 다운로드한다.

```sh
./gradlew spotlessCheck test bootJar labClasspath runtimeInventory mutationTest
python3 -u tools/reliability/lab.py --database-only
python3 -u tools/reliability/lab.py
tools/reliability/dependencies.sh
LAB_RPS=100 LAB_DURATION=45s python3 -u tools/reliability/lab.py --load
LAB_RPS=30 LAB_DURATION=30s tools/reliability/profile.sh
```

- 실행할 때마다 Docker 네트워크와 MySQL을 새로 만든다. 기본 실행은 Redis, Toxiproxy, LocalStack, 로컬 OAuth 모의 서버와 전용 API 프로세스까지 시작한다. 종료 시 이번 실행에서 만든 자원만 정리한다. 실행 중 다른 검증과 같은 파일을 쓰지 않도록 한 작업 폴더에서 한 번씩 실행한다.
- `--database-only`는 DB 검증과 복원만 실행한다. `--load`는 장애 복구 후 같은 격리 환경에서 부하를 추가한다. 호스트와 포트는 실행기가 정한다. 부하 스크립트는 127.0.0.1 주소만 허용한다. 기본값은 초당 30건, 30초다.
- 부하 시험마다 JDK Flight Recorder로 기록한다. Java 빌드 결과가 바뀌면 `./gradlew labClasspath`를 다시 실행한다.
- `profile.sh`는 macOS와 Linux(x64, arm64)에서 async-profiler 4.6을 임시 폴더에 받아 SHA-256을 검증하고 부하 시험을 실행한다. Python 실행 파일은 `PYTHON=python3.13`처럼 지정할 수 있다. 이미 설치했다면 같은 폴더에 `jfrconv`가 있는 `asprof`의 절대 경로를 `ASPROF`로 지정해 `lab.py --load`를 실행한다.
- GitHub Actions의 Reliability를 수동으로 실행하거나 주간 실행이 끝나면 `reliability` 아티팩트에서 HTML 세 개를 내려받아 브라우저에서 연다. 보관 기간은 7일이다. JVM 속성이 포함될 수 있는 원본 JFR은 업로드하지 않는다.
- 부하 검사 기준은 요청 실패와 누락 0건, 응답 검사 100%, p95 500ms 미만이다. 공유 CI 러너용 회귀 검사 기준이다. 운영 목표는 실제 트래픽과 사용자 경험으로 별도 결정한다.

| 산출물 | 확인할 내용 |
|---|---|
| `build/reports/tests/test/index.html` | 실패한 테스트, 원인과 실행 시간 |
| `build/reports/pit/index.html` | 살아남은 변이와 테스트 누락 |
| `build/reliability/migration.log`, `api.log` | 이력 검증과 API 로그. 장애 주입 중 예상한 5xx와 잘못된 큐 메시지 예외 포함 |
| `build/reliability/k6.json`, `plans.txt` | 요청 수, p95, 실패와 누락, 세 쿼리의 실제 실행 계획 |
| `build/reliability/load.jfr` | JDK Mission Control 또는 `jfr view hot-methods build/reliability/load.jfr`로 볼 실행 표본 |
| `build/reliability/async.jfr`, `cpu.html`, `alloc.html`, `lock.html` | async-profiler 기록과 CPU, 객체 할당, 락 경합 표본별 플레임 그래프 |
| `build/reliability/runtime.cdx.json`, `trivy.json` | 실행 의존성 목록과 HIGH·CRITICAL 매칭. 새 항목은 버전과 사용 경로를 확인한다. |

## 배포 이미지의 JVM 설정

[Dockerfile](../../deploy/Dockerfile)의 `JDK_JAVA_OPTIONS`로 Parallel GC와 Java 25의 압축 객체 헤더를 켠다. 기본 설정에서 `CodeCache GC Threshold`로 인한 Full GC가 관찰돼 JIT 코드 캐시 예약 크기를 240MiB에서 384MiB로 늘렸다. 실제 사용량은 컴파일된 코드가 쌓이면서 달라진다. 힙과 별도로 컨테이너 메모리를 사용하므로 장시간 관찰이 필요하다.

최대 힙은 `fitset-platform`의 Compose가 `JAVA_TOOL_OPTIONS`로 지정한다. prod는 1GiB의 60%, dev는 896MiB의 45%다. 초기 힙은 JVM이 결정한다.

아래 명령은 API를 시작하지 않고 이미지에 적용된 수집기와 힙 크기를 확인한다. dev는 `--memory=896m`과 `-XX:MaxRAMPercentage=45`로 바꿔 실행한다.

```sh
./gradlew bootJar
docker build -f deploy/Dockerfile -t fitset-api:jvm-check .
docker run --rm --cpus=2 --memory=1g --entrypoint java \
  -e JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=60 fitset-api:jvm-check \
  -XX:+PrintFlagsFinal -version 2>&1 | grep -E 'UseParallelGC|UseCompactObjectHeaders|ReservedCodeCacheSize| MaxHeapSize '
```

배포 전후 같은 요청량에서 HTTP p95·p99, GC 정지 시간, 컨테이너 메모리를 함께 비교한다. 특히 교체 중에는 두 JVM이 동시에 실행된다. 지연이나 메모리 압박이 커지면 이전 이미지로 복구한다. 같은 이미지에서 기존 JVM 기본값을 비교할 때는 `JDK_JAVA_OPTIONS`만 빈 문자열로 덮어쓴다.

### 로컬 컨테이너 비교 (2026-12-15)

동일한 JAR과 Datadog 에이전트 1.66.0이 담긴 Linux arm64 이미지에서 기존 기본값(Serial GC)과 변경 설정을 비교했다. Corretto 25.0.5.1, CPU 2개 고정, 스왑 없이 위 메모리 한도를 적용했다. Spring 프로필은 lab이며 MySQL·Redis·LocalStack SQS와 합성 계정을 사용했다. 위의 `lab.py --load`는 호스트 JVM에서 동작하므로 이 이미지 설정을 적용하지 않는다.

[혼합 요청](../../tools/reliability/load.js)으로 40 RPS에서 25초간 예열한 뒤 200 RPS로 30초씩 한 번 측정했다. 측정 시작 4초 후 랭킹을 재구축했다. 응답 시간과 GC 정지는 본 측정 구간만, 컨테이너 메모리 최댓값은 기동부터 측정 종료까지 집계했다.

| 메모리 조건 | 요청 수 | p95 (ms) | p99 (ms) | GC 정지 합계 (ms) | 최장 정지 (ms) | Full GC 횟수 | 최대 메모리 (MiB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| prod 기존 | 6,001 | 14.72 | 32.29 | 308.7 | 118.0 | 1 | 645.4 |
| prod 변경 후 | 6,001 | 11.30 | 20.87 | 123.8 | 3.5 | 0 | 697.1 |
| dev 기존 | 6,001 | 12.22 | 23.04 | 294.0 | 124.2 | 1 | 634.4 |
| dev 변경 후 | 6,000 | 11.24 | 17.35 | 215.4 | 3.2 | 0 | 629.4 |

네 번 모두 요청 실패와 누락이 없었다. 변경 후에도 기동·예열 중에는 Full GC가 발생했다. 짧은 로컬 시험이라 운영 환경의 장기 메모리 사용량과 최대 처리량은 확인하지 못했다.

## DB 변경과 복원

1. `src/main/resources/db/migration/V1__baseline.sql`은 기준 커밋의 스냅샷으로 유지한다. 이후 변경은 버전이 증가하는 별도 파일에 적고 최종 `db/schema.sql`도 갱신한다.
2. `lab.py --database-only`로 빈 DB와 기준 스키마에서 각각 전환한다. 뷰의 동일한 INVOKER 정의에서 로컬 root 호스트 표기만 맞추고 나머지 DDL을 비교한다. 시드와 합성 계정을 추가한 후 mysqldump를 새 DB에 복구한다. 재덤프 시 명시적인 utf8mb4 표기 차이를 정규화하고 행은 기본 키 순으로 대조한다.
3. 실제 DB 전환 전에는 별도 복제본에서 기준 버전의 테이블·뷰·인덱스·외래 키를 대조한다. 이미 수동 변경한 환경에서 차이가 나면 이력을 먼저 맞춘다. baseline은 적용 SQL을 실행하지 않고 그 버전까지 처리한 것으로 표시한다. 자동 baseline과 clean은 꺼 두었다.
4. 실제 배포에 연결할 때는 DB 전용 작업에서 준비한 환경변수 `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`를 사용한다. 전용 도구는 `java -cp "$(cat build/reliability/classpath)" Lab validate` 형식이다. 기존 V1과 일치하고 이력이 없는 DB만 최초에 `baseline`을 사용한다. 이후 `migrate`와 `validate`를 실행한다. 서비스 기동은 기존대로 `ddl-auto=validate`를 유지한다.
5. 기존 앱과 신규 앱이 동시에 동작할 수 있도록 컬럼 추가와 제거를 분리한다. 문제가 있으면 배포를 중단하고 호환되는 이전 앱을 유지한다. 이력 테이블을 임의로 수정하지 않는다. 대상 백업은 격리된 새 DB에 복원해 주요 행 수·참조·읽기 API를 확인한 뒤 전환 여부를 결정한다. 운영 백업의 복구 시간과 손실 구간은 직접 측정해야 한다.

## 운영 관찰

[Datadog 대시보드 초안](dashboard.json)은 dev 환경을 기본값으로 사용한다. 운영 계정에 업로드하지 않았다. 각 이름은 애플리케이션이 등록하는 Micrometer 이름이다. Datadog에서는 서비스와 환경을 먼저 선택하고 실제 DogStatsD 집계 이름과 단위를 확인한다. 사용자·피드 ID는 메트릭 태그에 포함하지 않는다.

| 지표 | 해석과 대응 |
|---|---|
| POST /api/v1/workouts의 HTTP 상태별 요청 수, `fitset.workout.create.duplicate` | 기존 APM에서 201 비율과 5xx를 확인한다. 중복 반환 증가는 앱 동기화, 재전송 또는 유일 제약 충돌 재시도를 함께 확인한다. |
| `fitset.feed.delivery` | 피드 생성부터 Redis 추가 완료까지의 시간이다. 재처리된 메시지도 포함한다. 지연되면 SQS 대기 시간과 Redis 처리 시간을 확인한다. |
| `fitset.feed.outbox.oldest.seconds` | 재전송 시작 시 10초가 지난 가장 오래된 행의 나이. 대상이 없으면 0이다. 세 번 연속 증가하면 크론 실행 결과, SQS 발행 오류, 잔여 행을 확인한다. 수집 공백과 0을 구분한다. |
| `fitset.feed.outbox.retry.failure`, `fitset.feed.outbox.retry.repeated` | 재전송 실패와 동일 행 3회 이상 실패를 구분한다. 재시도 간격은 1·2·4·8·16분이며 16분으로 제한한다. 프로세스별 최근 최대 1,000건만 기억하고 재시작 시 대기 상태는 초기화된다. 원본 행은 성공까지 MySQL에 남는다. |
| `fitset.feed.timeline.read`, `.rebuild`, `.fallback` | 전체 조회 대비 재구축과 DB 대체 조회를 각각 본다. 캐시 범위를 벗어난 페이지도 fallback에 포함되고 두 지표가 겹칠 수 있다. |
| `fitset.reaction.flush.batch`, `fitset.ranking.rebuild` | 분당 반응 수 반영 대상 건수와 보드 재생성 시간이다. 실행 실패는 내부 API 상태와 함께 확인한다. |
| `fitset.push.delivery.failure` | FCM의 개별 실패 응답 수와 일괄 발송 예외의 대상 수다. FCM 설정이 비어 있으면 전송을 생략한다. |

아웃박스에 남은 행은 SQS 발행 이전에 문제가 생긴 경우다. 우선 발행 경로를 복구하고 다음 크론에서 줄어드는지 확인한다. DLQ는 소비자가 실패한 메시지이므로 원인 수정 후 기존 관리자 재처리 기능을 사용한다. 재전송은 같은 피드 ID와 생성 시각을 사용한다.

## 자동 실행

PR에서는 CI가 기준 SHA로 문서 테스트를 다시 돌리고 변경본과 OpenAPI를 비교한다. 로컬에서는 기준 체크아웃에서 `./gradlew test --tests '*DocumentTest' openapi3`를 실행한 뒤 변경본에서 `tools/reliability/compatibility.sh /경로/openapi3.yaml`로 비교한다. ERR 수준의 변경은 실패로 처리한다.

Reliability 워크플로는 PR에서 의존성·동시성·장애·복원을 검사한다. 의존성 보고서는 검토용이며 실행 자체가 실패하거나 읽은 결과가 없으면 작업이 실패한다. 매주 월요일 04:17 KST와 수동 실행에는 PIT와 k6가 추가된다. 합성 데이터로 생성한 검사 결과를 7일간 보관한다.
