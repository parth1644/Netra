# ──────────────────────────────────────────────────────────────────────────────
# Dockerfile — Netra Spring Boot 3.x backend
# Multi-stage build: Maven build → slim JRE runtime image
# ──────────────────────────────────────────────────────────────────────────────

# ── Stage 1: Build ────────────────────────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

# Cache dependency downloads as a separate layer
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Build the fat JAR (skip tests in Docker — run them in CI)
COPY src ./src
RUN mvn package -DskipTests -q

# ── Stage 2: Runtime ──────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

# Copy only the built JAR
COPY --from=builder /build/target/visionaid-backend-*.jar app.jar

# Non-root user for security
RUN useradd -m netra
USER netra

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
