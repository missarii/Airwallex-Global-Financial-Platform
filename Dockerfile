# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
RUN groupadd --system airwallex && useradd --system --gid airwallex airwallex
USER airwallex
COPY --from=build /workspace/target/*.jar app.jar
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport"
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

LABEL org.opencontainers.image.title="Airwallex BIAN Payment Microservice"
LABEL org.opencontainers.image.version="2.0.0"

# Build:  docker build -t airwallex/payment-service:2.0.0 .
# Run:    docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=dev airwallex/payment-service:2.0.0
