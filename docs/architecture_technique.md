# CartaScol : architecture technique

## 1. Pile technologique

| Domaine | Technologie | Remarque |
| --- | --- | --- |
| Langage et framework serveur | Java 21, Spring Boot 3 | Imposés |
| Passerelle | Spring Cloud Gateway | api-gateway, publié sur le port 8090 (le 8080 est occupé sur la machine de développement) |
| Découverte | Spring Cloud (Eureka) | discovery-service |
| Configuration | Spring Cloud Config | config-server |
| Web | Vue.js | Back-office |
| Mobile | Flutter | Application de shooting |
| Identité | Keycloak | OAuth2 et OpenID Connect |
| Événements | Kafka | Événements métier |
| Files de tâches | RabbitMQ | Retouche et génération en lot |
| Stockage objet | Compatible S3 (proposition : MinIO) | Photos et cartes générées |
| Bases | Une par service (proposition : PostgreSQL) | Isolation des données |
| Conteneurs | Docker | Un conteneur par service |
| Orchestration | Kubernetes ou Docker Swarm | À choisir |
| CI/CD | GitLab CI (principal), GitHub (miroir) | `.gitlab-ci.yml` |
| Déploiement automatisé | Ansible | Playbooks |
| Qualité | SonarQube, OWASP ZAP | Rapports demandés |

## 2. Sécurité

1. L'utilisateur s'authentifie auprès de Keycloak et reçoit un jeton.
2. La gateway vérifie le jeton avant de router la requête.
3. Chaque service vérifie les rôles (administrateur, agent de terrain, opérateur d'impression).
4. Les communications entre services restent dans le réseau interne.
5. Les secrets (mots de passe de base, clés de stockage) viennent de la configuration sécurisée ou de l'orchestrateur, pas du dépôt.
6. Les photos d'élèves sont des données personnelles, souvent de mineurs : accès restreint aux rôles autorisés et à ceux qui en ont besoin.

## 3. Données

- Chaque service a sa base. Les relations entre services se font par identifiant (par exemple l'identifiant d'un élève), jamais par jointure entre bases.
- Les images (originales, retouchées, cartes générées) sont dans le stockage objet. Les bases ne gardent que la référence et les métadonnées.
- Les migrations de schéma sont versionnées dans chaque service.

## 4. Traitement en lot

La retouche et la génération de cartes sont des tâches longues. Le service qui reçoit la demande la met dans une file RabbitMQ. Des travailleurs la consomment en parallèle, enregistrent l'avancement et publient un événement à la fin. On peut ajouter des instances de travailleurs pour traiter plus vite un gros lot.

## 5. Observabilité

- Journaux structurés avec un identifiant de corrélation.
- Points de santé exposés par chaque service (Spring Boot Actuator), utilisés par l'orchestrateur.
- Les outils de métriques et de traces sont à choisir.

## 6. Chaîne de livraison

1. Le code est poussé sur GitLab (miroir sur GitHub).
2. La CI compile, exécute les tests, mesure la couverture et lance SonarQube.
3. Elle construit les images Docker.
4. Un scan de sécurité OWASP ZAP vise l'environnement de test.
5. Les playbooks Ansible déploient sur l'environnement cible.

## 7. Environnements

| Environnement | Usage |
| --- | --- |
| Local | Développement, Docker Compose |
| Test | Intégration, tests de sécurité |
| Démonstration | Soutenance |

## 8. Points techniques à trancher

- Choix entre Kubernetes et Docker Swarm.
- Produit de stockage objet.
- Bibliothèque ou service tiers pour la retouche d'image.
- Format et taille des photos acceptées par l'application mobile.
- Gestion du mode hors ligne du shooting (photos prises sans réseau, envoyées ensuite).
