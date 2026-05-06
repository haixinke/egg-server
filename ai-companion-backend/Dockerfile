# ========== 阶段1：Maven 构建 ==========
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# 先复制 pom 文件，利用 Docker 缓存层加速依赖下载
COPY pom.xml .
COPY api/pom.xml api/
COPY application/pom.xml application/
COPY domain/pom.xml domain/
COPY infrastructure/pom.xml infrastructure/
COPY tools/pom.xml tools/

RUN mvn dependency:go-offline -B -q

# 再复制源码（源码变更不会导致依赖重新下载）
COPY api/src api/src
COPY application/src application/src
COPY domain/src domain/src
COPY infrastructure/src infrastructure/src
COPY tools/src tools/src

RUN mvn package -DskipTests -q

# ========== 阶段2：运行 ==========
FROM eclipse-temurin:17-jre

LABEL maintainer="AI Companion Team"

# 时区设置（八字、星座计算依赖正确时间）
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

WORKDIR /app

# 从构建阶段复制 fat jar
COPY --from=builder /build/api/target/api-1.0.0.jar app.jar

# JVM 参数优化（容器环境）
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC -XX:+UseContainerSupport -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

# 健康检查
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/api/v1/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
