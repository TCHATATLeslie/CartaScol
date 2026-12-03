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
  final String? seanceId, imageId, motifRejet;
  final StatutPrise statut;

  const PrisePhoto({
    required this.id,
    required this.eleveId,
    required this.classeId,
    required this.nomEleve,
    this.seanceId,
    this.imageId,
    this.motifRejet,
    required this.statut,
  });

  PrisePhoto copyWith({StatutPrise? statut}) => PrisePhoto(
        id: id,
        eleveId: eleveId,
        classeId: classeId,
        nomEleve: nomEleve,
        seanceId: seanceId,
        imageId: imageId,
        motifRejet: motifRejet,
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
        statut: parseEnum(StatutPrise.values, j['statut'] as String),
      );
}
