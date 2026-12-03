# CartaScol : diagramme de contexte (C4, niveau 1)

Le système vu de l'extérieur : qui l'utilise et avec quoi il communique.

```mermaid
flowchart LR
    admin["Administrateur<br/>(établissement)"]
    agent["Agent de terrain<br/>(photographe)"]
    op["Opérateur d'impression"]

    sys(["CartaScol<br/>Production automatisée<br/>de cartes scolaires"])

    kc["Keycloak<br/>Identité et rôles"]
    store["Stockage objet<br/>Photos et cartes"]
    imp["Imprimante / prestataire<br/>d'impression"]
    tiers["Service tiers<br/>de retouche d'image<br/>(à préciser)"]

    admin -->|"Importe les élèves,<br/>lance la génération"| sys
    agent -->|"Photographie<br/>les élèves"| sys
    op -->|"Suit et valide<br/>les impressions"| sys

    sys -->|"Authentifie"| kc
    sys -->|"Enregistre et lit<br/>les images"| store
    sys -.->|"Retouche (optionnel)"| tiers
    sys -->|"Envoie les lots<br/>à imprimer"| imp
```

## Acteurs

| Acteur | Rôle |
| --- | --- |
| Administrateur | Gère établissements, classes, listes d'élèves ; lance les générations |
| Agent de terrain | Prend les photos avec l'application mobile |
| Opérateur d'impression | Suit l'état des lots et confirme les impressions |

## Systèmes externes

| Système | Rôle |
| --- | --- |
| Keycloak | Authentification, jetons, rôles |
| Stockage objet | Conservation des photos originales, retouchées et des cartes |
| Imprimante ou prestataire | Reçoit les fichiers à imprimer (le mode d'échange reste à définir) |
| Service tiers de retouche | Facultatif, selon le choix technique |
