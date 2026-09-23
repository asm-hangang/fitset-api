# syntax=docker/dockerfile:1

### 빌드 스테이지 — Gradle 로 bootJar 생성
FROM amazoncorretto:25 AS build
WORKDIR /app

# gradlew 실행에 필요한 xargs(findutils) 설치
RUN dnf install -y findutils && dnf clean all

# 의존성 레이어 캐싱: 래퍼·빌드 스크립트를 먼저 복사해 소스 변경과 분리
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null 2>&1 || true

# 소스 복사 후 실행 가능한 jar 빌드 (테스트는 CI 에서 별도 수행)
COPY src ./src
RUN ./gradlew --no-daemon clean bootJar -x test

### 런타임 스테이지 — jar 만 담은 슬림 이미지
FROM amazoncorretto:25 AS runtime
WORKDIR /app

COPY --from=build /app/build/libs/*-SNAPSHOT.jar app.jar
# Datadog APM 트레이서. latest 가 아닌 고정 버전을 받아 이미지가 커밋마다 재현되게 한다.
ADD --chmod=644 https://repo1.maven.org/maven2/com/datadoghq/dd-java-agent/1.66.0/dd-java-agent-1.66.0.jar dd-java-agent.jar
# 비루트 실행 (별도 사용자 생성 없이 숫자 UID/GID 사용)
USER 1000:1000

EXPOSE 8080
ENTRYPOINT ["java", "-javaagent:/app/dd-java-agent.jar", "-jar", "/app/app.jar"]
