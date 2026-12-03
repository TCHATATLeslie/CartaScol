# CartaScol : architecture logicielle

Ce document décrit comment le code est organisé : à l'intérieur d'un service, puis entre les services.

## 1. Architecture hexagonale d'un service

Chaque service suit le même schéma. Le cœur métier ne connaît aucune technologie. Il parle avec l'extérieur par des **ports** (interfaces), implémentés par des **adaptateurs**.

```
src/main/java/.../<service>/
  domain/            entités, objets valeur, règles métier, exceptions
  application/
    port/in/         cas d'utilisation (interfaces appelées par l'extérieur)
    port/out/        interfaces vers l'extérieur (base, stockage, messages)
    service/         implémentation des cas d'utilisation
  infrastructure/
    in/rest/         contrôleurs REST, DTO
    in/messaging/    consommateurs Kafka et RabbitMQ
    out/persistence/ adaptateurs base de données (JPA)
    out/storage/     adaptateur stockage objet
    out/messaging/   publication d'événements
    config/          configuration Spring
```

Règle de dépendance : `infrastructure` dépend de `application`, qui dépend de `domain`. Jamais l'inverse.

## 2. Découpage en services

| Service | Cas d'utilisation principaux |
| --- | --- |
| school-service | Créer un établissement, gérer classes et années scolaires |
| student-service | Importer un fichier CSV ou Excel, valider, consulter les élèves |
| photo-service | Recevoir une photo, l'associer à un élève, la stocker |
| image-processing-service | Retoucher une photo, publier le résultat |
| card-service | Gérer les modèles, générer une carte, générer un lot |
| print-service | Créer un lot d'impression, suivre son état |

## 3. Communication

| Besoin | Mécanisme | Exemple |
| --- | --- | --- |
| Requête avec réponse immédiate | REST via la gateway | Lister les élèves d'une classe |
| Fait métier à diffuser | Événement Kafka | `PhotoReçue`, `PhotoPrête`, `CarteGénérée` |
| Tâche longue à exécuter | File RabbitMQ | Retoucher une photo, générer un lot de cartes |

Les événements portent des identifiants, pas des données volumineuses : une photo est dans le stockage objet, le message contient seulement sa référence.

## 4. Patrons de conception

| Patron | Où | Pourquoi |
| --- | --- | --- |
| Strategy | Export des cartes (`ExportStrategy` : PDF, PNG) | Ajouter un format sans modifier le code existant |
| Builder | Construction d'une carte (`CarteBuilder`) | Une carte a beaucoup d'éléments optionnels (photo, logo, code-barres, couleurs) |
| Adapter | Ports de sortie (stockage, messages, service tiers) | Remplacer une technologie sans toucher au métier |
| Repository | Accès aux données | Isoler le domaine de la base |

## 5. Principes SOLID appliqués

- **S** : un cas d'utilisation par classe de service applicatif.
- **O** : nouveaux formats d'export par ajout d'une classe `ExportStrategy`.
- **L** : toutes les stratégies d'export respectent le même contrat.
- **I** : ports étroits (un port d'écriture de photo distinct du port de lecture).
- **D** : le domaine dépend d'interfaces, pas d'implémentations.

## 6. Qualité et tests

- Développement guidé par les tests (TDD), couverture de 80 % ou plus.
- Tests unitaires sur le domaine et les cas d'utilisation, sans Spring.
- Tests d'intégration sur les adaptateurs (base, messages), avec conteneurs de test.
- Analyse SonarQube et scan de sécurité OWASP ZAP dans la chaîne GitLab CI.

## 7. Conventions

- Java 21, Spring Boot 3.
- Un dépôt Git, un dossier par service, un README par service.
- Gestion des erreurs : exceptions du domaine traduites en réponses HTTP par l'adaptateur REST.
- Journalisation structurée et identifiant de corrélation transmis entre services.
