# syntax=docker/dockerfile:1

# ---- Build stage: compile and package the Spring Boot fat jar ----
FROM maven:3.8-eclipse-temurin-8 AS build
WORKDIR /build

# Resolve dependencies first so they are cached when only source changes.
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Build with the prod profile; tests run in CI, not during the image build.
COPY src ./src
RUN mvn -B clean package -Pprod -DskipTests

# ---- Runtime stage: small JRE image with just the jar ----
FROM eclipse-temurin:8-jre
WORKDIR /app

COPY --from=build /build/target/NiterForum-*.jar app.jar

# Production profile by default; override at runtime with SPRING_PROFILES_ACTIVE.
ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_OPTS=""

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
