# 阶段一：Maven 构建
FROM maven:3.9-eclipse-temurin-25-alpine AS builder

WORKDIR /build

# 复制 pom 并下载依赖，提高缓存命中率
COPY ../a/pom.xml ./
RUN mvn dependency:go-offline -q || true

# 复制源码并打包
COPY ../a/src ./src
RUN mvn clean package -DskipTests -q

# 阶段二：运行镜像
FROM eclipse-temurin:25-jre-alpine

WORKDIR /app

# 创建非 root 用户
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

# 复制 jar 包并设置权限
COPY --from=builder /build/target/backend-*.jar app.jar
RUN chown appuser:appgroup app.jar

USER appuser

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -jar -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE} app.jar"]
