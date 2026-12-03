# CartaScol : diagrammes de séquence

Trois scénarios : import des élèves, prise et retouche d'une photo, génération d'un lot de cartes.

## 1. Import d'une liste d'élèves

```mermaid
sequenceDiagram
    actor Admin as Administrateur
    participant Web as Application Vue.js
    participant GW as API Gateway
    participant KC as Keycloak
    participant ST as student-service
    participant DB as Base student

    Admin->>Web: Choisit un fichier CSV ou Excel
    Web->>GW: POST /students/import (jeton)
    GW->>KC: Vérifie le jeton
    KC-->>GW: Jeton valide
    GW->>ST: Transmet la requête
    ST->>ST: Valide les lignes
    ST->>DB: Enregistre les élèves valides
    DB-->>ST: OK
    ST-->>GW: Rapport (importés, erreurs)
    GW-->>Web: Rapport
    Web-->>Admin: Affiche le résultat
```

## 2. Prise et retouche d'une photo

```mermaid
sequenceDiagram
    actor Agent as Agent de terrain
    participant App as Application Flutter
    participant GW as API Gateway
    participant PH as photo-service
    participant OS as Stockage objet
    participant K as Kafka
    participant Q as RabbitMQ
    participant IP as image-processing-service

    Agent->>App: Photographie l'élève
    App->>GW: POST /photos (photo, élève, jeton)
    GW->>PH: Transmet la requête
    PH->>OS: Enregistre la photo originale
    OS-->>PH: Référence
    PH->>PH: Enregistre les métadonnées
    PH->>K: Publie PhotoReçue
    PH-->>App: Accusé de réception
    K-->>IP: PhotoReçue
    IP->>Q: Met la retouche en file
    Q-->>IP: Tâche de retouche
    IP->>OS: Lit l'original
    IP->>IP: Retouche l'image
    IP->>OS: Enregistre la version retouchée
    IP->>K: Publie PhotoPrête
    K-->>PH: PhotoPrête
    PH->>PH: Passe le statut à « prête »
```

## 3. Génération d'un lot de cartes et suivi d'impression

```mermaid
sequenceDiagram
    actor Admin as Administrateur
    participant Web as Application Vue.js
    participant GW as API Gateway
    participant CS as card-service
    participant Q as RabbitMQ
    participant W as Travailleur de génération
    participant OS as Stockage objet
    participant K as Kafka
    participant PR as print-service

    Admin->>Web: Demande les cartes d'une classe
    Web->>GW: POST /cards/batches (classe, modèle, format)
    GW->>CS: Transmet la requête
    CS->>CS: Crée le lot (statut « en cours »)
    CS->>Q: Met une tâche par élève en file
    CS-->>Web: Lot accepté (identifiant)
    loop Pour chaque élève
        Q-->>W: Tâche de génération
        W->>OS: Lit la photo retouchée
        W->>W: Construit la carte et l'exporte
        W->>OS: Enregistre la carte
        W->>CS: Mise à jour de l'avancement
    end
    CS->>K: Publie LotGénéré
    K-->>PR: LotGénéré
    PR->>PR: Crée le lot d'impression (statut « à imprimer »)
    Admin->>Web: Consulte l'avancement
    Web->>GW: GET /cards/batches/{id}
    GW->>CS: Transmet la requête
    CS-->>Web: État du lot
```

## Points à noter

- L'application ne reste jamais en attente d'un traitement long : elle reçoit un accusé, puis consulte l'avancement.
- Les échecs (photo illisible, élève sans photo) doivent être consignés dans le lot et non bloquer les autres cartes. Le détail de ce traitement est à définir.
