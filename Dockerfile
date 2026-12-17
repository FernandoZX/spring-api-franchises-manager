# ---- Build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN chmod +x gradlew

# Dependencias en su propia capa: solo se invalida si cambian los archivos de build, no al editar src/
RUN ./gradlew resolveDependencies --no-daemon --quiet

COPY src src
RUN ./gradlew bootJar --no-daemon

# ---- Runtime ----
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --no-create-home app
COPY --from=build /workspace/build/libs/*.jar app.jar
USER app

EXPOSE 8080

# Sonda de readiness de Actuator: con ella `docker compose ps` muestra la aplicación como healthy.
# start-period cubre el arranque y las migraciones de Flamingock; durante él los fallos no cuentan.
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=5 \
  CMD curl -fsS http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
