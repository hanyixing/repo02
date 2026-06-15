# ===================================
# NiterForum - Multi-stage Dockerfile
# ===================================

# Stage 1: Build
FROM maven:3.6-jdk-8 AS builder
WORKDIR /build

# Cache dependencies first
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source and build
COPY src ./src
RUN mvn package -Pprod -DskipTests -B

# Stage 2: Runtime
FROM openjdk:8-jre-slim
LABEL maintainer="NiterForum <admin@niter.cn>"
LABEL description="NiterForum - Community Platform"

# Create non-root user
RUN groupadd -r appuser && useradd -r -g appuser -d /app appuser

WORKDIR /app

# Copy jar from build stage
COPY --from=builder /build/target/NiterForum.jar app.jar

# Copy SQL init script if needed
COPY src/main/resources/niter.sql /app/niter.sql

# Create directories for logs and uploads
RUN mkdir -p /app/logs /app/upload && \
    chown -R appuser:appuser /app

USER appuser

# Expose ports
EXPOSE 8080 8443

# JVM options with sensible defaults
ENV JAVA_OPTS="-Xms256m -Xmx512m -XX:+UseG1GC"

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || curl -f http://localhost:8080/ || exit 1

# Entry point
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod}"]
