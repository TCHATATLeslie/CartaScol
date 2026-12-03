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
}
