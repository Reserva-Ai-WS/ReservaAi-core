# ---------- build ----------
# O .jar não depende da arquitetura, então compila na plataforma da máquina de build (mais rápido)
FROM --platform=$BUILDPLATFORM maven:3.10.0-eclipse-temurin-27 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests -Djacoco.skip=true

# ---------- runtime ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# curl é usado só pelo healthcheck
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN useradd --system --uid 1001 spring
COPY --from=build /app/target/*.jar app.jar
USER spring

ENV TZ=America/Sao_Paulo
EXPOSE 8081

HEALTHCHECK --interval=10s --timeout=5s --start-period=90s --retries=5 \
    CMD curl -fsS http://localhost:8081/actuator/health/readiness || exit 1

# A JVM usa até 75% da memória do container
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
