// Modèles alignés sur shooting-service (tables seance et prise_photo).

enum StatutSeance { planifiee, enCours, terminee, annulee }

enum StatutPrise { enAttente, chargee, aValider, validee, rejetee }

/// enCours -> EN_COURS, aValider -> A_VALIDER (valeurs des CHECK SQL).
String wire(Enum e) => e.name
    .replaceAllMapped(RegExp(r'[A-Z]'), (m) => '_${m[0]}')
    .toUpperCase();

T parseEnum<T extends Enum>(List<T> values, String raw) =>
    values.firstWhere((e) => wire(e) == raw);

extension StatutPriseLabel on StatutPrise {
  String get label => switch (this) {
        StatutPrise.enAttente => 'À photographier',
        StatutPrise.chargee => 'Envoyée',
        StatutPrise.aValider => 'À valider',
        StatutPrise.validee => 'Validée',
        StatutPrise.rejetee => 'Rejetée',
      };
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

class Seance {
  final String id, etablissementId, classeId;
  final String? classeLibelle; // pas encore fourni par le backend (hypothèse)
  final DateTime datePrevue;
  final StatutSeance statut;

  const Seance({
    required this.id,
    required this.etablissementId,
    required this.classeId,
    this.classeLibelle,
    required this.datePrevue,
    required this.statut,
  });

  factory Seance.fromJson(Map<String, dynamic> j) => Seance(
        id: j['id'] as String,
        etablissementId: j['etablissementId'] as String,
        classeId: j['classeId'] as String,
        classeLibelle: j['classeLibelle'] as String?,
        datePrevue: DateTime.parse(j['datePrevue'] as String),
        statut: parseEnum(StatutSeance.values, j['statut'] as String),
      );
}

class PrisePhoto {
  final String id, eleveId, classeId, nomEleve;
  final String? seanceId, imageId, motifRejet, urlTraitee;
  final double? scoreQualite; // fourni par image-service après recadrage (hypothèse)
  final StatutPrise statut;

  const PrisePhoto({
    required this.id,
    required this.eleveId,
    required this.classeId,
    required this.nomEleve,
    this.seanceId,
    this.imageId,
    this.motifRejet,
    this.urlTraitee,
    this.scoreQualite,
    required this.statut,
  });

  PrisePhoto copyWith({StatutPrise? statut, String? motifRejet}) => PrisePhoto(
        id: id,
        eleveId: eleveId,
        classeId: classeId,
        nomEleve: nomEleve,
        seanceId: seanceId,
        imageId: imageId,
        motifRejet: motifRejet ?? this.motifRejet,
        urlTraitee: urlTraitee,
        scoreQualite: scoreQualite,
        statut: statut ?? this.statut,
      );

  factory PrisePhoto.fromJson(Map<String, dynamic> j) => PrisePhoto(
        id: j['id'] as String,
        eleveId: j['eleveId'] as String,
        classeId: j['classeId'] as String,
        nomEleve: j['nomEleve'] as String,
        seanceId: j['seanceId'] as String?,
        imageId: j['imageId'] as String?,
        motifRejet: j['motifRejet'] as String?,
        urlTraitee: j['urlTraitee'] as String?,
        scoreQualite: (j['scoreQualite'] as num?)?.toDouble(),
        statut: parseEnum(StatutPrise.values, j['statut'] as String),
      );
}

// --- generation-service : lots de cartes (table lot) ---
enum StatutLot { enAttente, enCours, genere, echec }

extension StatutLotLabel on StatutLot {
  String get label => switch (this) {
        StatutLot.enAttente => 'En attente',
        StatutLot.enCours => 'En cours',
        StatutLot.genere => 'Généré',
        StatutLot.echec => 'Échec',
      };
}

class Lot {
  final String id, format; // PDF | PNG
  final int nbCartes, nbTachesTotal, nbTachesFinies;
  final StatutLot statut;
  final DateTime creeLe;

  const Lot({
    required this.id,
    required this.format,
    required this.nbCartes,
    required this.nbTachesTotal,
    required this.nbTachesFinies,
    required this.statut,
    required this.creeLe,
  });

  double get progression => nbTachesTotal == 0 ? 0 : nbTachesFinies / nbTachesTotal;

  factory Lot.fromJson(Map<String, dynamic> j) => Lot(
        id: j['id'] as String,
        format: j['format'] as String,
        nbCartes: j['nbCartes'] as int,
        nbTachesTotal: j['nbTachesTotal'] as int,
        nbTachesFinies: j['nbTachesFinies'] as int,
        statut: parseEnum(StatutLot.values, j['statut'] as String),
        creeLe: DateTime.parse(j['creeLe'] as String),
      );
}

// --- etablissement-service : import CSV/Excel (tables import_eleves, import_erreur) ---
enum StatutImport { enCours, termine, termineAvecErreurs, echec }

extension StatutImportLabel on StatutImport {
  String get label => switch (this) {
        StatutImport.enCours => 'Import en cours…',
        StatutImport.termine => 'Terminé',
        StatutImport.termineAvecErreurs => 'Terminé avec erreurs',
        StatutImport.echec => 'Échec',
      };
}

class ImportErreur {
  final int numLigne;
  final String? champ;
  final String message;
  const ImportErreur(this.numLigne, this.champ, this.message);
  factory ImportErreur.fromJson(Map<String, dynamic> j) =>
      ImportErreur(j['numLigne'] as int, j['champ'] as String?, j['message'] as String);
}

class ImportEleves {
  final String id, fichier;
  final int nbLignes, nbErreurs;
  final StatutImport statut;
  final List<ImportErreur> erreurs;

  const ImportEleves({
    required this.id,
    required this.fichier,
    required this.nbLignes,
    required this.nbErreurs,
    required this.statut,
    this.erreurs = const [],
  });

  factory ImportEleves.fromJson(Map<String, dynamic> j) => ImportEleves(
        id: j['id'] as String,
        fichier: j['fichier'] as String,
        nbLignes: j['nbLignes'] as int,
        nbErreurs: j['nbErreurs'] as int,
        statut: parseEnum(StatutImport.values, j['statut'] as String),
        erreurs: [
          for (final e in (j['erreurs'] as List? ?? []))
            ImportErreur.fromJson(e as Map<String, dynamic>)
        ],
      );
}
