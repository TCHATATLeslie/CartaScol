# CartaScol : architecture globale

## 1. Objectif du système

CartaScol automatise la production de cartes scolaires : un agent photographie les élèves avec son téléphone (shooting), l'administration importe les listes d'élèves, le système retouche les photos, génère les cartes en lot (PDF ou PNG) et suit leur impression.

## 2. Vue d'ensemble

| Couche | Choix | Rôle |
| --- | --- | --- |
| Clients | Vue.js (web), Flutter (mobile) | Back-office d'administration ; prise de photos sur le terrain |
| Entrée | API Gateway (Spring Cloud Gateway) | Point d'entrée unique, routage, validation du jeton |
| Identité | Keycloak | Authentification et rôles (OAuth2 / OpenID Connect) |
| Services métier | Spring Boot 3, Java 21 | Un service par domaine, chacun avec sa propre base |
| Communication synchrone | REST via la gateway | Requêtes et réponses immédiates |
| Communication asynchrone | Kafka et RabbitMQ | Événements métier (Kafka), tâches de traitement en lot (RabbitMQ) |
| Données | Une base par service, stockage objet pour les images | Isolation des données, photos et cartes hors des bases |
| Infrastructure Spring Cloud | Discovery, Config Server | Découverte des services, configuration centralisée |
| Exécution | Docker, puis Kubernetes ou Docker Swarm | Conteneurisation et orchestration |
| Chaîne de livraison | GitLab (CI principale), GitHub (miroir), Ansible | Intégration continue, déploiement automatisé |
| Qualité | TDD (couverture 80 % ou plus), SonarQube, OWASP ZAP | Tests, analyse statique, sécurité |

## 3. Principes directeurs

1. **Microservices autonomes.** Chaque service possède sa base et expose une API. Aucun service ne lit la base d'un autre.
2. **Architecture hexagonale dans chaque service.** Le domaine métier ne dépend d'aucune technologie. Les entrées (REST, messages) et les sorties (base, stockage, file de messages) passent par des ports et des adaptateurs.
3. **Asynchrone pour ce qui est long.** La retouche d'images et la génération de cartes en lot passent par des files de tâches, pas par une requête qui attend.
4. **Événements pour la cohérence entre services.** Un service publie ce qui s'est passé, les autres réagissent.
5. **Principes SOLID et patrons de conception.** Strategy pour les formats d'export, Builder pour la construction d'une carte.
6. **Sécurité par défaut.** Tout passe par la gateway et un jeton Keycloak. Les secrets ne sont pas dans le code.

## 4. Services métier (proposition de découpage)

| Service | Responsabilité | Base propre |
| --- | --- | --- |
| school-service | Établissements, classes, années scolaires | Oui |
| student-service | Élèves, import CSV et Excel | Oui |
| photo-service | Réception des photos du terrain, métadonnées, stockage objet | Oui |
| image-processing-service | Retouche des images (recadrage, luminosité, fond) | Oui |
| card-service | Modèles de cartes, génération en lot (PDF, PNG) | Oui |
| print-service | Suivi des impressions et des lots | Oui |

Services d'infrastructure : api-gateway, discovery-service, config-server. Un template-service sert de modèle pour créer les nouveaux services.

## 5. Flux principal

1. L'administrateur importe la liste des élèves.
2. L'agent de terrain photographie chaque élève depuis l'application mobile.
3. La photo est stockée, puis l'événement « photo reçue » est publié.
4. Le traitement d'image retouche la photo et publie « photo prête ».
5. L'administrateur lance la génération des cartes d'une classe ou d'un lot.
6. La génération produit les cartes, puis le suivi d'impression enregistre leur état.

## 6. Hypothèses à valider avec le groupe

- Le découpage en six services métier ci-dessus est une proposition. Il respecte le minimum de cinq services avec base propre, mais les noms et les frontières sont à confirmer.
- Le stockage objet est supposé compatible S3 (par exemple MinIO). Le produit exact est à choisir.
- Le service tiers de retouche d'image est à préciser : service externe ou bibliothèque embarquée.
- Le rôle exact de chaque broker est une proposition : Kafka pour les événements métier, RabbitMQ pour les files de tâches.
- La base de données de chaque service est supposée relationnelle (PostgreSQL). À confirmer.
