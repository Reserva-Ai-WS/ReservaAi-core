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

RUN useradd --system --uid 1001 spring
COPY --from=build /app/target/*.jar app.jar
USER spring

ENV TZ=America/Sao_Paulo
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
