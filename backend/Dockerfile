# syntax=docker/dockerfile:1

# 阶段一：使用 maven 基础镜像编译 jar
FROM maven:3.9-eclipse-temurin-25-alpine AS builder

WORKDIR /build

COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn dependency:go-offline -q || true

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests -q

RUN cp /build/target/backend-*.jar /app.jar

# 阶段二：仅保留产物，导出体积极小
FROM scratch
COPY --from=builder /app.jar /app.jar