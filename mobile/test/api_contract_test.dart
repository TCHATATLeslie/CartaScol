// Contrat avec API-front.md : les exemples JSON du document doivent être lus sans erreur
// par les modèles, et toutes les valeurs de statut du document doivent être reconnues.
import 'dart:convert';

import 'package:cartascol_mobile/models.dart';
import 'package:flutter_test/flutter_test.dart';

Map<String, dynamic> obj(String json) => jsonDecode(json) as Map<String, dynamic>;
List<dynamic> liste(String json) => jsonDecode(json) as List<dynamic>;

void main() {
  test('5.2 établissement', () {
    final e = Etablissement.fromJson(liste('''[
      { "id": "6f1c2a4e-1", "nom": "Lycée Bilingue de Bonamoussadi", "codeUai": "CM0012345", "adresse": "Douala" }
    ]''').first as Map<String, dynamic>);
    expect(e.nom, 'Lycée Bilingue de Bonamoussadi');
    expect(e.codeUai, 'CM0012345');
    expect(e.adresse, 'Douala');
  });

  test('5.1 établissement sans adresse (facultative)', () {
    final e = Etablissement.fromJson(obj('{"id":"1","nom":"N","codeUai":"U"}'));
    expect(e.adresse, isNull);
  });

  test('5.3 classes', () {
    final c = Classe.fromJson(liste('''[
      { "id": "a3b4", "libelle": "6e A", "niveau": "6e", "anneeScolaire": "2026-2027" }
    ]''').first as Map<String, dynamic>);
    expect(c.libelle, '6e A');
    expect(c.anneeScolaire, '2026-2027');
  });

  test('5.5 rapport d\'import avec erreurs', () {
    final i = ImportEleves.fromJson(obj('''{
      "id": "9d0e", "etablissementId": "6f1c2a4e", "fichier": "eleves-30-avec-5-erreurs.csv",
      "statut": "TERMINE_AVEC_ERREURS", "nbLignes": 30, "nbImportes": 25, "nbErreurs": 5,
      "erreurs": [ { "numLigne": 5, "champ": "matricule", "message": "matricule en double dans le fichier : ERR0002" } ],
      "creeLe": "2026-12-03T10:15:30Z"
    }'''));
    expect(i.statut, StatutImport.termineAvecErreurs);
    expect(i.nbLignes - i.nbImportes, i.nbErreurs);
    expect(i.erreurs.single.champ, 'matricule');
  });

  test('6.1 séance', () {
    final s = Seance.fromJson(obj('''{
      "id": "5c7d", "etablissementId": "6f1c2a4e", "classeId": "a3b4",
      "photographeId": "sub-123", "datePrevue": "2026-12-05", "statut": "PLANIFIEE"
    }'''));
    expect(s.datePrevue, DateTime(2026, 12, 5));
    expect(s.statut, StatutSeance.planifiee);
  });

  test('6.3 prise sans photo', () {
    final p = PrisePhoto.fromJson(obj('''{
      "id": "p1", "eleveId": "e1", "classeId": "a3b4", "nomEleve": "Mbarga Paul",
      "imageId": null, "statut": "EN_ATTENTE", "motifRejet": null, "validePar": null, "valideLe": null
    }'''));
    expect(p.imageId, isNull);
    expect(p.statut.peutPhotographier, isTrue);
  });

  test('6.5 prise validée par un opérateur', () {
    final p = PrisePhoto.fromJson(obj('''{
      "id": "p1", "eleveId": "e1", "classeId": "a3b4", "nomEleve": "Mbarga Paul",
      "imageId": "i1", "statut": "VALIDEE", "motifRejet": null,
      "validePar": "sub-operateur", "valideLe": "2026-12-03T11:02:00Z"
    }'''));
    expect(p.statut, StatutPrise.validee);
    expect(p.statut.peutPhotographier, isFalse);
    expect(p.validePar, 'sub-operateur');
    expect(p.valideLe, DateTime.utc(2026, 12, 3, 11, 2));
  });

  test('6.6 avancement : les cinq statuts', () {
    final a = Avancement.fromJson(obj('''{
      "classeId": "a3b4",
      "parStatut": { "EN_ATTENTE": 10, "CHARGEE": 0, "A_VALIDER": 5, "VALIDEE": 14, "REJETEE": 1 },
      "total": 30, "pourcentageValide": 47
    }'''));
    expect(a.parStatut.keys.toSet(), StatutPrise.values.toSet());
    expect(a.parStatut.values.reduce((x, y) => x + y), a.total);
  });

  test('7.1 / 7.2 image reçue puis traitée', () {
    final recu = InfoImage.fromJson(obj('''{
      "id": "i1", "eleveId": "e1", "seanceId": "5c7d", "statut": "RECU", "largeur": 3024,
      "hauteur": 4032, "scoreQualite": null, "erreur": null,
      "recuLe": "2026-12-03T10:20:00Z", "traiteLe": null
    }'''));
    expect(recu.statut, StatutImage.recu);
    expect(recu.scoreQualite, isNull);
    final traite = InfoImage.fromJson(obj('{"id":"i1","statut":"TRAITE","scoreQualite":0.87}'));
    expect(traite.scoreQualite, closeTo(0.87, 1e-9));
    final echec = InfoImage.fromJson(obj('{"id":"i1","statut":"ECHEC","erreur":"illisible"}'));
    expect(echec.erreur, 'illisible');
  });

  test('8.1 lot accepté (202)', () {
    final l = Lot.fromJson(obj('''{
      "id": "l1", "etablissementId": "6f1c2a4e", "classeIds": ["a3b4", "b5c6"], "format": "PDF",
      "statut": "EN_ATTENTE", "nbCartes": 25, "nbCartesTraitees": 0, "pourcentage": 0,
      "creeLe": "2026-12-03T12:00:00Z", "termineLe": null
    }'''));
    expect(l.statut, StatutLot.enAttente);
    expect(l.statut.actif, isTrue);
    expect(l.classeIds, ['a3b4', 'b5c6']);
    expect(l.termineLe, isNull);
  });

  group('section 9 : toutes les valeurs de statut sont reconnues', () {
    test('9.1 prises', () {
      const brut = ['EN_ATTENTE', 'CHARGEE', 'A_VALIDER', 'VALIDEE', 'REJETEE'];
      expect([for (final r in brut) wire(parseEnum(StatutPrise.values, r))], brut);
    });
    test('9.2 séances', () {
      const brut = ['PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'];
      expect([for (final r in brut) wire(parseEnum(StatutSeance.values, r))], brut);
    });
    test('9.3 images', () {
      const brut = ['RECU', 'EN_COURS', 'TRAITE', 'ECHEC'];
      expect([for (final r in brut) wire(parseEnum(StatutImage.values, r))], brut);
    });
    test('9.4 lots', () {
      const brut = ['EN_ATTENTE', 'EN_COURS', 'GENERE', 'ECHEC'];
      expect([for (final r in brut) wire(parseEnum(StatutLot.values, r))], brut);
      expect(StatutLot.genere.actif, isFalse);
      expect(StatutLot.enCours.actif, isTrue);
    });
    test('9.5 imports', () {
      const brut = ['EN_COURS', 'TERMINE', 'TERMINE_AVEC_ERREURS', 'ECHEC'];
      expect([for (final r in brut) wire(parseEnum(StatutImport.values, r))], brut);
    });
  });

  test('seuls EN_ATTENTE et REJETEE permettent de photographier', () {
    expect({for (final s in StatutPrise.values) if (s.peutPhotographier) s},
        {StatutPrise.enAttente, StatutPrise.rejetee});
  });
}
