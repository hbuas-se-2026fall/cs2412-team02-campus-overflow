# 多阶段构建：第一阶段编译（利用依赖缓存层），第二阶段只保留 JRE 与 jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# 只复制 POM 先解析依赖，源码变更时可复用依赖层缓存
COPY backend/pom.xml ./pom.xml
COPY backend/co-shared-kernel/pom.xml ./co-shared-kernel/pom.xml
COPY backend/co-identity/pom.xml ./co-identity/pom.xml
COPY backend/co-qa/pom.xml ./co-qa/pom.xml
COPY backend/co-reputation/pom.xml ./co-reputation/pom.xml
COPY backend/co-discovery/pom.xml ./co-discovery/pom.xml
COPY backend/co-bootstrap/pom.xml ./co-bootstrap/pom.xml
RUN mvn -B -q -DskipTests dependency:go-offline || true
COPY backend/ ./ 
RUN mvn -B -DskipTests clean package

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app && apk add --no-cache wget
WORKDIR /app
# co-bootstrap 的 finalName 是 campus-overflow（见 co-bootstrap/pom.xml）
COPY --from=build /src/co-bootstrap/target/campus-overflow.jar app.jar
USER app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=UTC"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]