# syntax=docker/dockerfile:1
# Contexte de build : racine du dépôt (monorepo Maven)
# docker build -f services/etablissement-service/Dockerfile -t cartascol/etablissement-service .

# ---------- Étape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl services/etablissement-service -am package -DskipTests

# ---------- Étape 2 : exécution (JRE seul, utilisateur non root) ----------
FROM eclipse-temurin:21-jre-jammy

RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/services/etablissement-service/target/*.jar app.jar

USER app
EXPOSE 8081
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
