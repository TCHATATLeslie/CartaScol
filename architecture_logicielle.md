# CartaScol : architecture logicielle

Ce document explique comment le code est organisé : à l'intérieur d'un service d'abord, puis la façon dont les services se répartissent le domaine et communiquent.

## 1. Organisation interne d'un service

Tous les services suivent l'architecture hexagonale. Le cœur métier ne connaît ni Spring, ni la base, ni les brokers. Il communique avec l'extérieur par des ports (interfaces), que des adaptateurs implémentent.

```
src/main/java/.../<service>/
  domain/             entités, règles métier, exceptions
  application/
    port/in/          cas d'utilisation exposés
    port/out/         besoins vis-à-vis de l'extérieur (base, stockage, messages)
    service/          implémentation des cas d'utilisation
  infrastructure/
    in/rest/          contrôleurs et DTO
    in/messaging/     consommateurs Kafka et RabbitMQ
    out/persistence/  adaptateurs JPA
    out/storage/      adaptateur MinIO
    out/messaging/    publication d'événements
    config/           configuration Spring
```

La dépendance va toujours dans le même sens : `infrastructure` dépend de `application`, qui dépend de `domain`. Le domaine se teste donc sans démarrer Spring.

## 2. Modèle du domaine par service

Le diagramme de classes (`classes-cartascol`) découpe le domaine en sept services. Chaque classe appartient à un seul service.

| Service | Classes | Comportements clés |
| --- | --- | --- |
| etablissement-service | Etablissement, Classe, Eleve, ImportEleves | `ImportEleves.valider()` produit un rapport d'import |
| shooting-service | Seance, PrisePhoto, StatutPhoto | `marquerChargee`, `marquerATraiter`, `valider`, `rejeter` |
| image-service | Image | `traiter(profil)` recadre et normalise |
| template-service | Template, ChampTemplate | position et style de chaque champ de la carte |
| generation-service | Lot, Carte, CarteBuilder, ExportStrategy | `terminerTache()` détecte la fin d'un lot |
| impression-service | OrdreImpression, HistoriqueStatut | `changerStatut(statut, auteur)` |
| notification-service | Notification | canal, sujet et statut d'envoi |

Les références entre services ne sont pas des associations d'objets mais de simples identifiants : une `PrisePhoto` garde l'`eleveId` et l'`imageId`, un `Lot` garde le `templateId`. À l'intérieur d'un service, les relations sont des compositions classiques (une classe contient des élèves, un modèle contient des champs, un ordre d'impression contient son historique).

### Cycle de vie d'une photo

`PrisePhoto` porte une machine à états, le cœur du shooting-service.

```
EN_ATTENTE → CHARGEE → A_VALIDER → VALIDEE
     ↑                     │
     └──── REJETEE ←───────┘ (rejet avec motif)
     ↑
     └── échec du traitement (aucun visage détecté)
```

Les transitions sont des méthodes du domaine. Un état interdit (valider une photo encore `EN_ATTENTE`) lève une exception du domaine. L'adaptateur REST la traduit en réponse HTTP.

## 3. Communication entre services

| Besoin | Mécanisme | Exemple |
| --- | --- | --- |
| Réponse immédiate | REST via la gateway | `GET /seances/{id}/prises`, `POST /prises/{id}/validation` |
| Fait métier à diffuser | Événement Kafka | `photo.chargee`, `photo.traitee`, `photo.validee` |
| Travail long à exécuter | Tâche RabbitMQ | `image.traitement` (recadrage), génération d'un lot |

Un événement transporte des identifiants, jamais de fichiers. La photo est dans MinIO ; le message contient sa clé. Les noms d'événements et leurs champs forment un contrat entre services : `photo.traitee` porte par exemple `imageId` et `succes` (vrai ou faux).

### Fiabilité de la publication

Un service qui modifie sa base puis publie un événement risque de faire l'un sans l'autre. Le shooting-service utilise le patron **outbox** : le nouveau statut et l'événement à publier sont écrits dans la même transaction, et un relais publie ensuite l'événement sur Kafka. Le message n'est donc jamais perdu si la base a validé le changement.

Les consommateurs sont **idempotents** : traiter deux fois le même événement donne le même résultat. Le worker d'image accuse réception de la tâche (`ack`) seulement après avoir déposé la photo traitée.

## 4. Patrons de conception

| Patron | Où | Raison |
| --- | --- | --- |
| Strategy | `ExportStrategy` avec `PdfExportStrategy` et `PngExportStrategy`, choisies par `ExportStrategyFactory` | Ajouter un format d'export sans modifier le code existant |
| Builder | `CarteBuilder` (`eleve()`, `photo()`, `build()`) | Une carte se construit à partir d'un modèle, d'un élève et d'une photo, avec des éléments optionnels |
| Factory | `ExportStrategyFactory.pour(format)` | Une seule classe connaît la correspondance format → stratégie |
| Adapter | Ports de sortie (stockage, messages) | Changer de technologie sans toucher au domaine |
| Repository | Accès aux données | Isoler le domaine de la persistance |
| Outbox | shooting-service | Cohérence entre base et événements |

## 5. Principes SOLID

- **S** : un cas d'utilisation par classe applicative ; `Lot` ne s'occupe que du suivi du lot, pas du dessin des cartes.
- **O** : un nouveau format d'export s'ajoute par une nouvelle classe, sans modifier l'existant.
- **L** : toute `ExportStrategy` peut remplacer une autre, car elles respectent le même contrat `exporter(cartes)`.
- **I** : ports étroits, par exemple un port de lecture des prises distinct du port de validation.
- **D** : le domaine dépend d'interfaces ; les implémentations sont injectées par Spring.

## 6. Tests

- Développement guidé par les tests (TDD), couverture de 80 % minimum, mesurée dans la CI.
- Tests unitaires du domaine et des cas d'utilisation, sans Spring (machine à états de `PrisePhoto`, validation d'import, construction d'une carte).
- Tests d'intégration des adaptateurs (base, Kafka, RabbitMQ, MinIO) avec Testcontainers.
- Tests de contrat sur les événements échangés entre services.

## 7. Conventions

- Java 21, Spring Boot 3, Maven.
- Un dossier par service, un README par service.
- Exceptions du domaine traduites en codes HTTP par l'adaptateur REST ; format d'erreur identique dans tous les services.
- Journaux structurés avec un identifiant de corrélation propagé de la gateway jusqu'aux messages.
