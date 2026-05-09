# Multi-stage build for lean final image
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app

# Copy Gradle wrapper and config first (layer caching - only re-downloads if these change)
COPY gradlew .
COPY gradle gradle
COPY build.gradle .
COPY settings.gradle .

# Pre-fetch dependencies
RUN ./gradlew dependencies --no-daemon

# Copy source and build
COPY src src
RUN ./gradlew bootJar --no-daemon

# ---------------------------------------------------------------------------
# Final runtime image - much smaller than the builder
# ---------------------------------------------------------------------------
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Copy only the built JAR from the builder stage
COPY --from=builder /app/build/libs/*.jar app.jar

RUN mkdir -p /var/log/app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]