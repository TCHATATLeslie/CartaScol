# Lancer l'environnement de développement

## 1. Démarrer l'infrastructure (depuis la racine du dépôt)

```bash
docker compose -f deploy/docker-compose.yml up -d
docker compose -f deploy/docker-compose.yml ps
```

Le premier démarrage télécharge les images (plusieurs Go) : comptez 5 à 15 minutes selon la connexion.

| Outil | Adresse | Identifiants |
| --- | --- | --- |
| PostgreSQL (5 bases) | localhost:5432 | cartascol / cartascol |
| MongoDB | localhost:27017 | aucun |
| Redis | localhost:6379 | aucun |
| Kafka | localhost:9092 | aucun |
| Kafka UI | http://localhost:8090 | aucun |
| RabbitMQ (console) | http://localhost:15672 | cartascol / cartascol |
| MinIO (console) | http://localhost:9001 | cartascol / cartascol123 |
| Keycloak (console) | http://localhost:8180 | admin / admin |
| Mailpit (mails reçus) | http://localhost:8025 | aucun |

Si le conteneur `mongo-cartascol` lancé à la main tourne encore, arrêtez-le d'abord (`docker rm -f mongo-cartascol`), sinon le port 27017 est déjà pris.

## 2. Lancer les services Spring Boot, dans cet ordre

```bash
mvn -q install -DskipTests                      # une fois, depuis la racine
mvn -pl infra-services/discovery spring-boot:run
mvn -pl infra-services/config-server spring-boot:run   # depuis la racine (lit config-repo/)
mvn -pl infra-services/gateway spring-boot:run
mvn -pl services/etablissement-service spring-boot:run  # puis les autres services
```

Dans IntelliJ : lancez les classes `*Application` dans le même ordre. Pour le config-server, mettez le « Working directory » sur la racine du dépôt.

Eureka (liste des services démarrés) : http://localhost:8761

## 3. Vérifier la sécurité (démo de l'itération 0)

Utilisateurs de test (mot de passe `test`) : `admin1`, `gestionnaire1`, `photographe1`, `operateur1`, `imprimeur1`.

```bash
# Obtenir un jeton pour gestionnaire1
TOKEN=$(curl -s -X POST http://localhost:8180/realms/cartascol/protocol/openid-connect/token \
  -d grant_type=password -d client_id=cartascol-web \
  -d username=gestionnaire1 -d password=test | python3 -c "import sys,json;print(json.load(sys.stdin)['access_token'])")

curl -i http://localhost:8080/api/etablissement/v1/ping -H "Authorization: Bearer $TOKEN"   # 200
curl -i http://localhost:8080/api/etablissement/v1/ping                                     # 401
```

Avec un jeton de `photographe1`, la même route répond 403 (le ping d'etablissement-service exige le rôle GESTIONNAIRE).

## 4. Tests et couverture

```bash
mvn verify
```

Le build échoue si un module passe sous 80 % de lignes couvertes (JaCoCo). Rapport : `<module>/target/site/jacoco/index.html`.
