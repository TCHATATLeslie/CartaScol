import 'package:cartascol_mobile/models.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('wire() reproduit les valeurs SQL', () {
    expect(wire(StatutPrise.aValider), 'A_VALIDER');
    expect(wire(StatutSeance.enCours), 'EN_COURS');
    expect(wire(StatutPrise.validee), 'VALIDEE');
  });

  test('Seance.fromJson', () {
    final s = Seance.fromJson({
      'id': 's1',
      'etablissementId': 'e1',
      'classeId': 'c1',
      'datePrevue': '2026-12-10',
      'statut': 'PLANIFIEE',
    });
    expect(s.statut, StatutSeance.planifiee);
    expect(s.datePrevue.day, 10);
  });

  test('PrisePhoto.fromJson avec rejet', () {
    final p = PrisePhoto.fromJson({
      'id': 'p1',
      'eleveId': 'el1',
      'classeId': 'c1',
      'nomEleve': 'Test Eleve',
      'statut': 'REJETEE',
      'motifRejet': 'Photo floue',
    });
    expect(p.statut.peutPhotographier, isTrue);
    expect(p.motifRejet, 'Photo floue');
  });
  test('Lot.fromJson et progression', () {
    final l = Lot.fromJson({
      'id': 'l1', 'format': 'PDF', 'nbCartes': 10, 'nbTachesTotal': 10,
      'nbTachesFinies': 5, 'statut': 'EN_COURS', 'creeLe': '2026-12-03T10:00:00Z',
    });
    expect(l.statut, StatutLot.enCours);
    expect(l.progression, 0.5);
  });

  test('ImportEleves.fromJson avec erreurs', () {
    final i = ImportEleves.fromJson({
      'id': 'i1', 'fichier': 'a.csv', 'nbLignes': 3, 'nbErreurs': 1,
      'statut': 'TERMINE_AVEC_ERREURS',
      'erreurs': [{'numLigne': 2, 'champ': 'matricule', 'message': 'Doublon'}],
    });
    expect(i.statut, StatutImport.termineAvecErreurs);
    expect(i.erreurs.single.numLigne, 2);
  });
}
