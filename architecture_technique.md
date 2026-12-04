# CartaScol : architecture technique

## 1. Pile technologique

| Domaine | Technologie | Rôle |
| --- | --- | --- |
| Services | Java 21, Spring Boot 3 | Sept services métier |
| Passerelle | Spring Cloud Gateway | Point d'entrée unique, routage, contrôle du jeton |
| Découverte | Eureka (discovery-service) | Annuaire des services |
| Configuration | Spring Cloud Config (config-server) | Configuration centralisée |
| Web | Vue.js | Gestionnaire, opérateur qualité, imprimeur, administrateur |
| Mobile | Flutter | Photographe : file locale hors ligne |
| Identité | Keycloak | OAuth2 / OpenID Connect, rôles |
| Événements | Kafka | `photo.chargee`, `photo.traitee`, `photo.validee`… |
| Tâches | RabbitMQ | Recadrage des photos, génération des lots |
| Fichiers | MinIO (compatible S3) | Buckets `photos-brutes`, `photos-traitees`, cartes générées |
| Données | PostgreSQL, une base par service | Isolation des données |
| Conteneurs | Docker | Un conteneur par service |
| Orchestration | Kubernetes | Déploiement, santé, mise à l'échelle |
| Intégration continue | GitLab CI (principal), miroir GitHub | `.gitlab-ci.yml` |
| Déploiement | Ansible | Playbooks par environnement |
| Qualité | SonarQube, OWASP ZAP | Analyse statique, tests de sécurité |

## 2. Déploiement

```mermaid
flowchart TB
    U[Utilisateurs<br/>navigateur, téléphone] --> ING[Ingress]
    subgraph K8S[Cluster Kubernetes]
        ING --> GW[api-gateway]
        subgraph Plateforme
            DISC[discovery-service]
            CFG[config-server]
            KC[Keycloak]
        end
        subgraph Métier
            S1[etablissement-service]
            S2[shooting-service]
            S3[image-service<br/>API + workers]
            S4[template-service]
            S5[generation-service<br/>API + workers]
            S6[impression-service]
            S7[notification-service]
        end
        subgraph Données et messages
            PG[(PostgreSQL)]
            MINIO[(MinIO)]
            KAFKA[[Kafka]]
            RABBIT[[RabbitMQ]]
        end
        GW --> Métier
        Métier --> PG
        S3 --> MINIO
        S5 --> MINIO
        Métier --- KAFKA
        S3 --- RABBIT
        S5 --- RABBIT
    end
    S7 --> SMTP[Serveur mail / SMS]
```

L'image-service et le generation-service sont séparés en deux déploiements : une API qui répond vite, et des workers qui consomment les tâches RabbitMQ. On augmente le nombre de workers pour absorber un gros lot sans ralentir l'API.

## 3. Sécurité

1. L'utilisateur s'authentifie auprès de Keycloak et reçoit un jeton JWT.
2. La gateway vérifie la signature et l'expiration du jeton avant de router.
3. Chaque service contrôle le rôle exigé par l'opération : gestionnaire, photographe, opérateur qualité, imprimeur ou administrateur. Un photographe ne peut pas valider une photo, un imprimeur ne voit que les lots à imprimer.
4. Les services ne sont pas exposés à l'extérieur : seule la gateway est joignable.
5. Les secrets (mots de passe des bases, clés MinIO) sont fournis par l'orchestrateur, jamais commités.
6. Les photos d'élèves sont des données personnelles, souvent de mineurs. Les buckets sont privés, l'accès se fait par URL signée de courte durée, et chaque téléchargement est limité au rôle concerné.
7. Les rejets, validations et changements de statut d'impression sont horodatés et attribués à leur auteur (`validePar`, `valideLe`, `HistoriqueStatut`).

## 4. Données

- Une base PostgreSQL par service, avec ses propres migrations versionnées (Flyway).
- Les clés étrangères entre services n'existent pas : on stocke l'identifiant de l'objet distant.
- MinIO contient les fichiers. Une `Image` garde `cleBrute` et `cleTraitee`, les clés des deux versions de la photo.
- Les échanges Kafka sont conservés assez longtemps pour rejouer un consommateur en retard.

## 5. Traitement en lot

Le service qui reçoit la demande crée une tâche dans RabbitMQ et répond tout de suite. Les workers la consomment en parallèle. Pour la génération, un `Lot` connaît `nbTachesTotal` et `nbTachesFinies` : chaque worker appelle `terminerTache()` en fin de tâche, et le lot passe à l'état terminé quand le dernier compteur est atteint. Le gestionnaire suit la progression et est notifié à la fin.

## 6. Mode hors ligne du shooting

Sur le terrain, le réseau est souvent absent. L'application Flutter enregistre la photo et l'identifiant de l'élève dans une file locale, puis la renvoie automatiquement au retour du réseau. L'envoi est idempotent : si une photo arrive deux fois, la seconde n'écrase pas une photo déjà validée.

## 7. Observabilité

- Spring Boot Actuator expose l'état de santé ; Kubernetes s'en sert pour redémarrer un service défaillant.
- Journaux structurés au format JSON, avec identifiant de corrélation.
- Métriques de chaque service via Micrometer.

## 8. Chaîne de livraison

1. Un développeur travaille sur une branche `feature/…` et ouvre une pull request vers `develop`.
2. La CI GitLab compile, exécute les tests, mesure la couverture et lance SonarQube.
3. Elle construit les images Docker et les publie dans le registre.
4. Un scan OWASP ZAP vise l'environnement de test.
5. Les playbooks Ansible déploient sur l'environnement cible.

## 9. Environnements

| Environnement | Usage | Mise en place |
| --- | --- | --- |
| Local | Développement | Docker Compose |
| Test | Intégration et sécurité | Kubernetes, déployé par Ansible |
| Démonstration | Soutenance | Kubernetes |
