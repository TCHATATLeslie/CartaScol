# CartaScol : diagramme de déploiement

Chaque service tourne dans un conteneur Docker, orchestré par Kubernetes ou Docker Swarm (choix à confirmer).

```mermaid
flowchart TB
    subgraph Postes["Postes et téléphones"]
        nav["Navigateur<br/>Vue.js"]
        tel["Téléphone<br/>Flutter"]
    end

    subgraph Cluster["Cluster (Kubernetes ou Docker Swarm)"]
        subgraph Entree["Entrée"]
            gw["api-gateway<br/>port 8090"]
        end
        subgraph Infra["Infrastructure"]
            disc["discovery-service"]
            cfg["config-server"]
            kc["Keycloak"]
        end
        subgraph Svc["Services métier (1 conteneur ou plus chacun)"]
            sch["school-service"]
            stu["student-service"]
            pho["photo-service"]
            img["image-processing-service"]
            crd["card-service"]
            prt["print-service"]
        end
        subgraph Donnees["Données et messages"]
            db[("Bases PostgreSQL<br/>une par service")]
            obj[("Stockage objet")]
            kfk["Kafka"]
            rmq["RabbitMQ"]
        end
    end

    subgraph Livraison["Chaîne de livraison"]
        gl["GitLab CI<br/>(miroir GitHub)"]
        reg["Registre d'images Docker"]
        ans["Ansible"]
        qa["SonarQube / OWASP ZAP"]
    end

    nav --> gw
    tel --> gw
    gw --> Svc
    Svc --> db
    Svc --> obj
    Svc --> kfk
    Svc --> rmq

    gl --> qa
    gl --> reg
    gl --> ans
    ans --> Cluster
    reg --> Cluster
```

## Éléments

| Élément | Remarque |
| --- | --- |
| api-gateway | Seul service exposé à l'extérieur, sur le port 8090 pendant le développement |
| Services métier | Un conteneur par service, nombre d'instances ajustable |
| Bases | Une base par service, sans accès croisé |
| Stockage objet | Volume persistant, sauvegardé |
| Kafka et RabbitMQ | Dans le cluster ; la haute disponibilité est à étudier |
| GitLab CI | Compile, teste, mesure la qualité, construit et publie les images |
| Ansible | Déploie et configure les environnements |

## Environnements

- **Local** : Docker Compose sur la machine du développeur.
- **Test** : cluster d'intégration, cible des scans de sécurité.
- **Démonstration** : cluster utilisé pour la soutenance.

## À confirmer

- Choix de l'orchestrateur et de l'hébergement (machine du groupe, serveur de l'école, cloud).
- Présence ou non d'un équilibreur de charge devant la gateway.
