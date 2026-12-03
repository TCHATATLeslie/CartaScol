# CartaScol : diagramme de classes

Deux ensembles : le modèle métier commun, puis le cœur de la génération de cartes avec les patrons Strategy et Builder.

## 1. Modèle métier

```mermaid
classDiagram
    class Etablissement {
        +UUID id
        +String nom
        +String adresse
    }
    class Classe {
        +UUID id
        +String libelle
        +String anneeScolaire
    }
    class Eleve {
        +UUID id
        +String matricule
        +String nom
        +String prenom
        +Date dateNaissance
    }
    class Photo {
        +UUID id
        +String refOriginale
        +String refRetouchee
        +StatutPhoto statut
        +Date priseLe
    }
    class ModeleCarte {
        +UUID id
        +String nom
        +String couleurPrincipale
        +String refLogo
    }
    class Carte {
        +UUID id
        +String refFichier
        +FormatExport format
        +Date generee
    }
    class LotImpression {
        +UUID id
        +StatutImpression statut
        +Date creeLe
    }

    Etablissement "1" --> "*" Classe
    Classe "1" --> "*" Eleve
    Eleve "1" --> "*" Photo
    Eleve "1" --> "*" Carte
    ModeleCarte "1" --> "*" Carte
    LotImpression "1" --> "*" Carte
```

## 2. Génération de cartes : Strategy et Builder

```mermaid
classDiagram
    class GenererCarteUseCase {
        <<interface>>
        +generer(eleveId, modeleId, format) Carte
    }
    class GenererCarteService {
        -ExportStrategyFactory factory
        -CartePort cartePort
        +generer(eleveId, modeleId, format) Carte
    }
    class CarteBuilder {
        +avecEleve(Eleve) CarteBuilder
        +avecPhoto(Photo) CarteBuilder
        +avecModele(ModeleCarte) CarteBuilder
        +avecCodeBarres(String) CarteBuilder
        +construire() CarteAExporter
    }
    class CarteAExporter {
        +Eleve eleve
        +Photo photo
        +ModeleCarte modele
        +String codeBarres
    }
    class ExportStrategy {
        <<interface>>
        +exporter(CarteAExporter) byte[]
    }
    class ExportPdf {
        +exporter(CarteAExporter) byte[]
    }
    class ExportPng {
        +exporter(CarteAExporter) byte[]
    }
    class ExportStrategyFactory {
        +pour(FormatExport) ExportStrategy
    }

    GenererCarteUseCase <|.. GenererCarteService
    GenererCarteService --> CarteBuilder : utilise
    CarteBuilder --> CarteAExporter : produit
    GenererCarteService --> ExportStrategyFactory
    ExportStrategyFactory --> ExportStrategy
    ExportStrategy <|.. ExportPdf
    ExportStrategy <|.. ExportPng
```

## Lecture

- **Builder** : `CarteBuilder` assemble une carte pas à pas. Les éléments optionnels (code-barres, logo) ne compliquent pas le constructeur.
- **Strategy** : `ExportStrategy` fixe le contrat d'export. Ajouter un format revient à ajouter une classe, sans modifier `GenererCarteService`.
- Les entités sont réparties entre les services : `Etablissement` et `Classe` dans school-service, `Eleve` dans student-service, `Photo` dans photo-service, `ModeleCarte` et `Carte` dans card-service, `LotImpression` dans print-service. Elles se référencent par identifiant, pas par objet.
- Les noms d'attributs sont une proposition à ajuster avec le groupe.
