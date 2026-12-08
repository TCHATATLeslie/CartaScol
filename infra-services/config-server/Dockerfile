# syntax=docker/dockerfile:1
# Contexte de build : racine du dépôt (monorepo Maven)
# docker build -f infra-services/config-server/Dockerfile -t cartascol/config-server .

# ---------- Étape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl infra-services/config-server -am package -DskipTests

# ---------- Étape 2 : exécution (JRE seul, utilisateur non root) ----------
FROM eclipse-temurin:21-jre-jammy

RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/infra-services/config-server/target/*.jar app.jar
COPY --from=build --chown=app:app /workspace/config-repo ./config-repo
USER app
EXPOSE 8888
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
