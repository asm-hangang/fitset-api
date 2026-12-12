# 운동 스키마 전환 리허설

대상은 develop의 5cb462a7과 이 실험 브랜치다. 서비스 중인 DB에 바로 적용하지 않는다. 이전 앱과 새 앱이 각자 요구하는 테이블명이 다르므로 기존 자동 배포만으로는 전환과 원복을 처리할 수 없다.

## 재현 방법

저장소 루트에서 Docker가 실행 중일 때 아래 명령을 사용한다. 첫 번째 명령은 네트워크를 차단한 일회용 MySQL 8.4에서만 실행되며 서비스 DB에 연결하지 않는다. Git 이력에 기준 커밋이 있어야 한다.

```sh
deploy/sql/rehearsal/verify.sh
./gradlew spotlessCheck test bootJar
SPRING_JPA_HIBERNATE_DDL_AUTO=validate SPRING_SQL_INIT_MODE=always \
SPRING_SQL_INIT_SCHEMA_LOCATIONS=classpath:db/schema.sql \
./gradlew cleanTest test --tests '*WithdrawalAcceptanceTest' -x jacocoTestReport
```

verify.sh는 기준 스키마에서 dev에 없던 인덱스 세 개를 제외한 후 합성 데이터를 생성한다. 개인 최고 기록 쿼리 두 개의 실행 계획을 출력하고 708-indexes.sql을 먼저 적용한다. up.sql 실행 후 신규 스냅샷과 컬럼, 인덱스, 외래 키 및 참조 동작을 비교한다. down.sql 실행 후 원래 7개 테이블의 체크섬을 비교한다. 인덱스 세 개는 이전 버전과 호환되므로 원복 후에도 유지한다.

## 2026-12-12 측정 결과

| 범위 | 조건 | 전환 | 원복 |
|---|---|---:|---:|
| 로컬 SQL | MySQL 8.4, 운동 5만 건, 세트 100만 건, 심박 24건 | 0.176초 | 0.169초 |
| 로컬 앱 포함 | dev 이미지, 새 jar 교체, 2 CPU, 메모리 896MiB | 9.63초 | 9.70초 |
| dev 서버의 임시 DB | dev 스키마 복제, 합성 세트 2만 건, 심박 24건 | 0.409초 | 0.413초 |

앱 전환은 로컬에서 별도로 측정했다. 미리 내려받은 ARM64 dev 이미지와 격리된 MySQL·Redis를 사용했다. Spring dev 프로필과 ddl-auto=validate를 적용하고 테스트용 키를 주입했다. 기존 컨테이너 중지부터 SQL 실행, 새 컨테이너 준비 상태 UP, API 문서 HTTP 200까지 측정했다. 이미지 빌드와 전송, 프록시 교체, 외부 연동 및 요청 부하는 포함하지 않았다. 실제 dev의 직전 앱 기동 기록은 33.797초였다.

- 개인 최고 기록 단일 종목 조회의 캐시가 채워진 두 실행에서 세트의 user_id와 exercise_id로 필터링하면 각각 0.566ms, 0.537ms였고 부모에서 필터링하면 3.34ms, 3.36ms였다. 두 컬럼과 인덱스를 유지한다.
- 양방향 OneToOne 실험은 20건 목록에 SQL 21개가 발생했다. 심박 PK를 workout_id로 바꾸고 MapsId와 기존 컬렉션 배치 로딩을 함께 적용하니 같은 목록에서 SQL 1개가 실행됐다. 목록 테스트는 심박 상세를 열지 않는다.

## 실제 전환 전 주의점

1. 별도 백업과 복구 검증, 이전 및 신규 이미지 확보, 인덱스·FK 이름 확인과 장기 트랜잭션 점검이 필요하다. 708-indexes.sql은 기존 인덱스가 없는 경우에만 전환 전 실행한다.
2. 모든 쓰기와 작업자를 중지하고 연결을 비운 후 한 전용 세션에서 up.sql을 실행한다. FK 이름을 바꾸는 동안에만 해당 세션에서 FK 검사를 끈다. 다시 켜도 기존 행은 재검사되지 않는다. 사전에 참조 정합성을 확인한다.
3. MySQL DDL은 문장별로 커밋된다. 중간 실패 시 실행된 문장을 확인한 뒤 대응한다. down.sql은 up.sql 전체 성공 후에만 사용한다. rehearsal_hr_ids에는 기존 심박 ID와 운동 ID만 보존한다. 원복 시 새로 추가된 심박에는 새 UUID를 할당한다.
4. 새 앱 기동과 조회·수정·삭제, 심박과 피드 연동을 확인한 후 트래픽을 재개한다. 원복할 때는 새 앱부터 중지하고 down.sql 성공 후 이전 앱을 시작한다. 원복 기간이 끝날 때까지 ID 매핑 테이블을 유지하고 이후 삭제한다.

## AI 조회 호환성

fitset-ai의 workouts/models.py가 사용하는 기존 운동 테이블 세 개는 SQL SECURITY INVOKER 뷰로 유지한다. 읽기 계정의 기존 SELECT 권한을 사용한다. 구버전 API의 쓰기 동작은 지원하지 않는다. AI 모델 전환 후 뷰 삭제와 down.sql 변경을 함께 진행한다.
