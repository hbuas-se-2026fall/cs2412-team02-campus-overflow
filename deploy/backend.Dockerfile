# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY deploy/maven-settings.xml /root/.m2/settings.xml

COPY backend/pom.xml                                    ./pom.xml
COPY backend/co-shared-kernel/pom.xml                   ./co-shared-kernel/pom.xml
COPY backend/co-identity/pom.xml                        ./co-identity/pom.xml
COPY backend/co-qa/pom.xml                              ./co-qa/pom.xml
COPY backend/co-reputation/pom.xml                      ./co-reputation/pom.xml
COPY backend/co-discovery/pom.xml                       ./co-discovery/pom.xml
COPY backend/co-bootstrap/pom.xml                       ./co-bootstrap/pom.xml
COPY backend/co-coverage/pom.xml                        ./co-coverage/pom.xml
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -q -DskipTests dependency:go-offline || true

COPY backend/ ./
RUN --mount=type=cache,target=/root/.m2/repository \
    mvn -B -DskipTests -Dmaven.wagon.http.retryHandler.count=5 package

RUN jlink \
      --add-modules java.base,java.compiler,java.desktop,java.instrument,java.logging,java.management,java.naming,java.net.http,java.prefs,java.rmi,java.scripting,java.security.jgss,java.security.sasl,java.sql,java.transaction.xa,java.xml,jdk.charsets,jdk.crypto.ec,jdk.crypto.cryptoki,jdk.jfr,jdk.localedata,jdk.management,jdk.naming.dns,jdk.unsupported,jdk.zipfs \
      --include-locales=en,zh \
      --strip-debug \
      --strip-java-debug-attributes \
      --no-header-files \
      --no-man-pages \
      --compress=zip-6 \
      --output /opt/jre \
 && du -sh /opt/jre

FROM debian:bookworm-slim AS runtime

RUN apt-get update \
 && apt-get install -y --no-install-recommends curl ca-certificates \
 && rm -rf /var/lib/apt/lists/*

RUN groupadd -g 10001 app \
 && useradd -u 10001 -g app -d /app -M -s /usr/sbin/nologin app

WORKDIR /app

COPY --from=builder /opt/jre /opt/jre
COPY --from=builder --chown=10001:10001 /build/co-bootstrap/target/campus-overflow.jar /app/app.jar

ENV TZ=UTC \
    JAVA_HOME=/opt/jre \
    PATH=/opt/jre/bin:$PATH \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:InitialRAMPercentage=40 -XX:+ExitOnOutOfMemoryError -Duser.timezone=UTC -Dfile.encoding=UTF-8"

USER 10001:10001

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
