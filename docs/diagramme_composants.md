# CartaScol : diagramme de composants (C4, niveau 3 simplifié)

Les composants principaux et leurs liens.

```mermaid
flowchart TB
    subgraph Clients
        web["Web Vue.js<br/>back-office"]
        mob["Mobile Flutter<br/>shooting"]
    end

    gw["api-gateway"]
    kc["Keycloak"]

    subgraph Infra["Infrastructure Spring Cloud"]
        disc["discovery-service"]
        cfg["config-server"]
    end

    subgraph Metier["Services métier"]
        sch["school-service"]
        stu["student-service"]
        pho["photo-service"]
        img["image-processing-service"]
        crd["card-service"]
        prt["print-service"]
    end

    subgraph Msg["Messagerie"]
        kfk["Kafka<br/>événements"]
        rmq["RabbitMQ<br/>tâches"]
    end

    obj[("Stockage objet")]

    web --> gw
    mob --> gw
    gw --> kc
    gw --> sch
    gw --> stu
    gw --> pho
    gw --> crd
    gw --> prt

    gw -.-> disc
    Metier -.-> disc
    Metier -.-> cfg

    pho --> obj
    img --> obj
    crd --> obj

    pho --> kfk
    kfk --> img
    img --> kfk
    kfk --> pho
    crd --> kfk
    kfk --> prt

    img --> rmq
    crd --> rmq
```

## Composants

| Composant | Rôle |
| --- | --- |
| api-gateway | Point d'entrée unique, vérification du jeton, routage |
| discovery-service | Registre : les services s'y déclarent et s'y retrouvent |
| config-server | Configuration centralisée |
| school-service | Établissements, classes |
| student-service | Élèves et imports |
| photo-service | Photos et métadonnées |
| image-processing-service | Retouche des images |
| card-service | Modèles de cartes et génération |
| print-service | Suivi des impressions |
| Kafka | Événements métier entre services |
| RabbitMQ | Files de tâches de traitement en lot |
| Stockage objet | Photos et cartes |
| Keycloak | Identité |

Chaque service métier a sa propre base de données (non représentée pour garder le schéma lisible).
