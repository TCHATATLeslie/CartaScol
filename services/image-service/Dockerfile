# syntax=docker/dockerfile:1
# Contexte de build : racine du dépôt (monorepo Maven)
# docker build -f services/image-service/Dockerfile -t cartascol/image-service .

# ---------- Étape 1 : compilation ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -pl services/image-service -am package -DskipTests

# ---------- Étape 2 : exécution (JRE seul, utilisateur non root) ----------
FROM eclipse-temurin:21-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig fonts-dejavu-core && rm -rf /var/lib/apt/lists/*
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/services/image-service/target/*.jar app.jar

USER app
EXPOSE 8083
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
