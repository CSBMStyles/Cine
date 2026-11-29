# syntax=docker/dockerfile:1

# SECTION: Build
FROM eclipse-temurin:21-jdk AS build

WORKDIR /workspace

# Cache Gradle wrapper and build files before copying the source.
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
COPY negocio/build.gradle ./negocio/build.gradle

RUN chmod +x gradlew \
    && ./gradlew :negocio:dependencies --no-daemon

COPY negocio/src ./negocio/src

RUN ./gradlew :negocio:bootJar -x test --no-daemon

# !SECTION
# SECTION: Runtime
FROM eclipse-temurin:21-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 1001 --create-home app

WORKDIR /app

COPY --from=build /workspace/negocio/build/libs/app.jar /app/app.jar

ENV TZ=America/Bogota \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"

USER app

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=5 \
    CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
# !SECTION
