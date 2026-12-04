# CartaScol : architecture globale

## 1. Ce que fait le système

CartaScol produit des cartes scolaires de bout en bout. Le gestionnaire d'un établissement importe ses listes d'élèves. Un photographe se rend sur place avec l'application mobile et photographie chaque élève. Les photos sont recadrées automatiquement, vérifiées par un opérateur qualité, puis injectées dans un modèle de carte. Les cartes sont générées par lot en PDF ou en PNG, téléchargées par l'imprimeur, et le statut d'impression est suivi jusqu'à la remise.

Cinq profils utilisent la plateforme : gestionnaire d'établissement, photographe, opérateur qualité, imprimeur et administrateur. Keycloak gère leur authentification, et un serveur mail/SMS envoie les notifications.

## 2. Vue d'ensemble

```mermaid
flowchart LR
    subgraph Clients
        WEB[Application web Vue.js<br/>gestionnaire, qualité, imprimeur, admin]
        MOB[Application mobile Flutter<br/>photographe]
    end
    KC[Keycloak]
    GW[API Gateway]
    subgraph Services
        ETAB[etablissement-service]
        SHOOT[shooting-service]
        IMG[image-service]
        TPL[template-service]
        GEN[generation-service]
        IMP[impression-service]
        NOTIF[notification-service]
    end
    subgraph Communication
        KAFKA[[Kafka<br/>événements]]
        RABBIT[[RabbitMQ<br/>tâches]]
    end
    MINIO[(MinIO<br/>photos et cartes)]
    DB[(Une base PostgreSQL<br/>par service)]
    MAIL[Serveur mail / SMS]

    WEB --> GW
    MOB --> GW
    WEB -.-> KC
    MOB -.-> KC
    GW --> ETAB & SHOOT & IMG & TPL & GEN & IMP
    SHOOT <--> KAFKA
    IMG <--> KAFKA
    GEN <--> KAFKA
    NOTIF <--> KAFKA
    IMG --> RABBIT
    GEN --> RABBIT
    IMG --> MINIO
    GEN --> MINIO
    Services --> DB
    NOTIF --> MAIL
```

Deux modes de communication coexistent. Les appels REST passent par la gateway quand le client attend une réponse immédiate (lister les élèves, consulter les photos à valider). Les traitements longs et les réactions entre services passent par des messages : Kafka pour les événements métier, RabbitMQ pour les tâches de traitement.

## 3. Les sept services métier

| Service | Responsabilité | Données principales |
| --- | --- | --- |
| etablissement-service | Établissements, classes, élèves, import CSV/Excel avec rapport d'erreurs | Etablissement, Classe, Eleve, ImportEleves |
| shooting-service | Séances de shooting et suivi de la photo de chaque élève | Seance, PrisePhoto |
| image-service | Réception des fichiers, stockage, recadrage et normalisation | Image |
| template-service | Modèles de cartes et position des champs | Template, ChampTemplate |
| generation-service | Génération des cartes par lot, exports PDF et PNG | Lot, Carte |
| impression-service | Ordres d'impression et historique des statuts | OrdreImpression, HistoriqueStatut |
| notification-service | Envoi des notifications par mail ou SMS | Notification |

Autour d'eux, quatre composants d'infrastructure : api-gateway, discovery-service, config-server et Keycloak.

## 4. Principes retenus

1. **Un service, une base.** Aucun service ne lit la base d'un autre. Les liens entre services se font par identifiant (`eleveId`, `imageId`, `templateId`, `lotId`), sans jointure.
2. **Architecture hexagonale dans chaque service.** Le domaine métier ne dépend d'aucune technologie.
3. **Le long passe par une file.** Le recadrage d'une photo et la génération d'un lot ne bloquent jamais une requête : la demande est acceptée (`202 Accepted`), puis traitée par un worker.
4. **Les événements assurent la cohérence entre services.** Quand un service change d'état, il publie un événement, et les autres y réagissent.
5. **Tout passe par la gateway.** Elle vérifie le jeton Keycloak avant de router la requête.
6. **Les fichiers restent hors des bases.** Les photos et les cartes sont dans MinIO ; les bases ne gardent que la clé et les métadonnées.

## 5. Le cycle d'une photo

C'est le flux qui structure toute l'architecture (diagrammes `activite-photo` et `sequence-shooting-validation`).

1. Le photographe choisit la séance du jour dans l'application mobile. Le système renvoie les élèves au statut `EN_ATTENTE`.
2. Il photographie un élève. Si le réseau est absent, la photo est mise en file locale sur le téléphone, puis envoyée au retour du réseau.
3. La photo est envoyée à l'image-service, qui la dépose dans MinIO (`photos-brutes`), publie une tâche de traitement sur RabbitMQ et répond `202 Accepted`. L'événement `photo.chargee` fait passer la prise à `CHARGEE`.
4. Un worker récupère la photo, détecte le visage, recadre au format 35×45 et normalise le fond, puis dépose le résultat dans `photos-traitees`. Il publie `photo.traitee`.
5. Si un visage est détecté, la prise passe à `A_VALIDER`. Sinon elle retourne à `EN_ATTENTE` et l'élève réapparaît dans l'application pour être repris.
6. L'opérateur qualité consulte les photos à valider. Il valide ou rejette avec un motif. Un rejet remet l'élève en attente.
7. À la validation, le shooting-service enregistre le nouveau statut et l'événement dans la même transaction (patron outbox), puis publie `photo.validee`. Ce message déclenche la génération de la carte et la notification.

## 6. Flux d'établissement

Le gestionnaire téléverse un fichier d'élèves. Le système contrôle le format et les doublons, produit un rapport d'import, et le gestionnaire corrige les lignes en erreur. Il planifie ensuite une séance de shooting, suit l'avancement des photos, choisit un modèle et un format (PDF ou PNG), lance la génération d'un lot, puis télécharge les cartes une fois le lot terminé. Une notification l'avertit à la fin.
