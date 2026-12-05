// Modèles alignés sur API-front.md (etablissement, shooting, image et generation-service).

enum StatutSeance { planifiee, enCours, terminee, annulee }

enum StatutPrise { enAttente, chargee, aValider, validee, rejetee }

enum StatutImage { recu, enCours, traite, echec }

enum StatutLot { enAttente, enCours, genere, echec }

enum StatutImport { enCours, termine, termineAvecErreurs, echec }

/// enCours -> EN_COURS, aValider -> A_VALIDER (valeurs renvoyées par l'API).
String wire(Enum e) => e.name
    .replaceAllMapped(RegExp(r'[A-Z]'), (m) => '_${m[0]}')
    .toUpperCase();

T parseEnum<T extends Enum>(List<T> values, String raw) =>
    values.firstWhere((e) => wire(e) == raw);

extension StatutPriseLabel on StatutPrise {
  /// Libellés conseillés en section 9.1.
  String get label => switch (this) {
        StatutPrise.enAttente => 'À photographier',
        StatutPrise.chargee => 'En traitement',
        StatutPrise.aValider => 'À valider',
        StatutPrise.validee => 'Validée',
        StatutPrise.rejetee => 'À reprendre',
      };

  /// Un élève peut être (re)photographié s'il n'a pas de photo ou si elle a été refusée.
  bool get peutPhotographier =>
      this == StatutPrise.enAttente || this == StatutPrise.rejetee;
}

extension StatutSeanceLabel on StatutSeance {
  String get label => switch (this) {
        StatutSeance.planifiee => 'Planifiée',
        StatutSeance.enCours => 'En cours',
        StatutSeance.terminee => 'Terminée',
        StatutSeance.annulee => 'Annulée',
      };
}

// --- etablissement-service ---

class Etablissement {
  final String id, nom, codeUai;
  final String? adresse;
  const Etablissement(
      {required this.id, required this.nom, required this.codeUai, this.adresse});
  factory Etablissement.fromJson(Map<String, dynamic> j) => Etablissement(
        id: j['id'] as String,
        nom: j['nom'] as String,
        codeUai: j['codeUai'] as String,
        adresse: j['adresse'] as String?,
      );
}

class Classe {
  final String id, libelle;
  final String? niveau, anneeScolaire;
  const Classe(
      {required this.id, required this.libelle, this.niveau, this.anneeScolaire});
  factory Classe.fromJson(Map<String, dynamic> j) => Classe(
        id: j['id'] as String,
        libelle: j['libelle'] as String,
        niveau: j['niveau'] as String?,
        anneeScolaire: j['anneeScolaire'] as String?,
      );
}

extension StatutImportLabel on StatutImport {
  String get label => switch (this) {
        StatutImport.enCours => 'Import en cours…',
        StatutImport.termine => 'Import terminé',
        StatutImport.termineAvecErreurs => 'Terminé avec des lignes refusées',
        StatutImport.echec => "Échec de l'import",
      };
}

class ImportErreur {
  final int numLigne;
  final String? champ;
  final String message;
  const ImportErreur(this.numLigne, this.champ, this.message);
  factory ImportErreur.fromJson(Map<String, dynamic> j) => ImportErreur(
      j['numLigne'] as int, j['champ'] as String?, j['message'] as String);
}

/// Rapport d'import (POST /etablissements/{id}/imports et GET /imports/{id}).
class ImportEleves {
  final String id, fichier;
  final String? etablissementId;
  final int nbLignes, nbImportes, nbErreurs;
  final StatutImport statut;
  final List<ImportErreur> erreurs;

  const ImportEleves({
    required this.id,
    required this.fichier,
    this.etablissementId,
    required this.nbLignes,
    this.nbImportes = 0,
    required this.nbErreurs,
    required this.statut,
    this.erreurs = const [],
  });

  factory ImportEleves.fromJson(Map<String, dynamic> j) => ImportEleves(
        id: j['id'] as String,
        etablissementId: j['etablissementId'] as String?,
        fichier: j['fichier'] as String,
        nbLignes: j['nbLignes'] as int,
        nbImportes: (j['nbImportes'] as num?)?.toInt() ?? 0,
        nbErreurs: j['nbErreurs'] as int,
        statut: parseEnum(StatutImport.values, j['statut'] as String),
        erreurs: [
          for (final e in (j['erreurs'] as List? ?? []))
            ImportErreur.fromJson(e as Map<String, dynamic>)
        ],
      );
}

// --- shooting-service ---

class Seance {
  final String id, etablissementId, classeId;
  final String? photographeId;
  final DateTime datePrevue;
  final StatutSeance statut;

  const Seance({
    required this.id,
    required this.etablissementId,
    required this.classeId,
    this.photographeId,
    required this.datePrevue,
    required this.statut,
  });

  factory Seance.fromJson(Map<String, dynamic> j) => Seance(
        id: j['id'] as String,
        etablissementId: j['etablissementId'] as String,
        classeId: j['classeId'] as String,
        photographeId: j['photographeId'] as String?,
        datePrevue: DateTime.parse(j['datePrevue'] as String),
        statut: parseEnum(StatutSeance.values, j['statut'] as String),
      );
}

/// « Prise de photo » d'un élève (GET /seances/{id}/prises et /prises).
class PrisePhoto {
  final String id, eleveId, classeId, nomEleve;
  final String? imageId, motifRejet, validePar;
  final DateTime? valideLe;
  final StatutPrise statut;

  const PrisePhoto({
    required this.id,
    required this.eleveId,
    required this.classeId,
    required this.nomEleve,
    this.imageId,
    this.motifRejet,
    this.validePar,
    this.valideLe,
    required this.statut,
  });

  PrisePhoto copyWith(
          {StatutPrise? statut, String? motifRejet, String? imageId, String? validePar}) =>
      PrisePhoto(
        id: id,
        eleveId: eleveId,
        classeId: classeId,
        nomEleve: nomEleve,
        imageId: imageId ?? this.imageId,
        motifRejet: motifRejet ?? this.motifRejet,
        validePar: validePar ?? this.validePar,
        valideLe: valideLe,
        statut: statut ?? this.statut,
      );

  factory PrisePhoto.fromJson(Map<String, dynamic> j) => PrisePhoto(
        id: j['id'] as String,
        eleveId: j['eleveId'] as String,
        classeId: j['classeId'] as String,
        nomEleve: j['nomEleve'] as String,
        imageId: j['imageId'] as String?,
        motifRejet: j['motifRejet'] as String?,
        validePar: j['validePar'] as String?,
        valideLe:
            j['valideLe'] == null ? null : DateTime.parse(j['valideLe'] as String),
        statut: parseEnum(StatutPrise.values, j['statut'] as String),
      );
}

/// GET /classes/{id}/avancement : les cinq statuts sont toujours présents.
class Avancement {
  final String classeId;
  final Map<StatutPrise, int> parStatut;
  final int total, pourcentageValide;
  const Avancement(
      {required this.classeId,
      required this.parStatut,
      required this.total,
      required this.pourcentageValide});

  factory Avancement.fromJson(Map<String, dynamic> j) => Avancement(
        classeId: j['classeId'] as String,
        parStatut: {
          for (final e in (j['parStatut'] as Map<String, dynamic>).entries)
            parseEnum(StatutPrise.values, e.key): (e.value as num).toInt()
        },
        total: j['total'] as int,
        pourcentageValide: (j['pourcentageValide'] as num).toInt(),
      );
}

// --- image-service ---

/// État d'une image envoyée (GET /images/{id}).
class InfoImage {
  final String id;
  final StatutImage statut;
  final double? scoreQualite; // entre 0 et 1, une fois l'image traitée
  final String? erreur;
  final int? largeur, hauteur;

  const InfoImage({
    required this.id,
    required this.statut,
    this.scoreQualite,
    this.erreur,
    this.largeur,
    this.hauteur,
  });

  factory InfoImage.fromJson(Map<String, dynamic> j) => InfoImage(
        id: j['id'] as String,
        statut: parseEnum(StatutImage.values, j['statut'] as String),
        scoreQualite: (j['scoreQualite'] as num?)?.toDouble(),
        erreur: j['erreur'] as String?,
        largeur: j['largeur'] as int?,
        hauteur: j['hauteur'] as int?,
      );
}

// --- generation-service : lots de cartes ---

extension StatutLotLabel on StatutLot {
  String get label => switch (this) {
        StatutLot.enAttente => 'En attente',
        StatutLot.enCours => 'En production',
        StatutLot.genere => 'Fichier prêt',
        StatutLot.echec => 'Échec',
      };
  bool get actif => this == StatutLot.enAttente || this == StatutLot.enCours;
}

class Lot {
  final String id, etablissementId, format; // format : PDF | PNG
  final List<String> classeIds;
  final int nbCartes, nbCartesTraitees, pourcentage;
  final StatutLot statut;
  final DateTime creeLe;
  final DateTime? termineLe;

  const Lot({
    required this.id,
    required this.etablissementId,
    required this.format,
    this.classeIds = const [],
    required this.nbCartes,
    required this.nbCartesTraitees,
    required this.pourcentage,
    required this.statut,
    required this.creeLe,
    this.termineLe,
  });

  double get progression => (pourcentage / 100).clamp(0.0, 1.0);

  factory Lot.fromJson(Map<String, dynamic> j) => Lot(
        id: j['id'] as String,
        etablissementId: j['etablissementId'] as String,
        format: j['format'] as String,
        classeIds: [for (final c in (j['classeIds'] as List? ?? [])) c as String],
        nbCartes: j['nbCartes'] as int,
        nbCartesTraitees: j['nbCartesTraitees'] as int,
        pourcentage: (j['pourcentage'] as num).toInt(),
        statut: parseEnum(StatutLot.values, j['statut'] as String),
        creeLe: DateTime.parse(j['creeLe'] as String),
        termineLe:
            j['termineLe'] == null ? null : DateTime.parse(j['termineLe'] as String),
      );
}
