# syntax=docker/dockerfile:1

# jar 는 CD 가 ./gradlew bootJar 로 먼저 만든다(테스트·API 스펙 생성 포함). 이미지는 그 jar 만 담는다.
FROM amazoncorretto:25
WORKDIR /app

COPY build/libs/*-SNAPSHOT.jar app.jar
# Datadog APM 트레이서. latest 가 아닌 고정 버전을 받아 이미지가 커밋마다 재현되게 한다.
ADD --chmod=644 https://repo1.maven.org/maven2/com/datadoghq/dd-java-agent/1.66.0/dd-java-agent-1.66.0.jar dd-java-agent.jar
# 비루트 실행 (별도 사용자 생성 없이 숫자 UID/GID 사용)
USER 1000:1000

# 최대 힙은 환경별로 Compose의 JAVA_TOOL_OPTIONS에서 정한다.
ENV JDK_JAVA_OPTIONS="-XX:+UseParallelGC -XX:+UseCompactObjectHeaders -XX:ReservedCodeCacheSize=384m"

EXPOSE 8080
ENTRYPOINT ["java", "-javaagent:/app/dd-java-agent.jar", "-jar", "/app/app.jar"]
