import 'package:cartascol_mobile/api_error.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';

DioException _http(int code, [Object? data]) {
  final ro = RequestOptions(path: '/x');
  return DioException(
      requestOptions: ro,
      type: DioExceptionType.badResponse,
      response: Response(requestOptions: ro, statusCode: code, data: data));
}

void main() {
  test('wire() reproduit les valeurs de l\'API', () {
    expect(wire(StatutPrise.aValider), 'A_VALIDER');
    expect(wire(StatutSeance.enCours), 'EN_COURS');
    expect(wire(StatutImport.termineAvecErreurs), 'TERMINE_AVEC_ERREURS');
  });

  test('Seance.fromJson', () {
    final s = Seance.fromJson({
      'id': 's1',
      'etablissementId': 'e1',
      'classeId': 'c1',
      'photographeId': 'ph1',
      'datePrevue': '2026-12-10',
      'statut': 'PLANIFIEE',
    });
    expect(s.statut, StatutSeance.planifiee);
    expect(s.datePrevue.day, 10);
    expect(s.photographeId, 'ph1');
  });

  test('PrisePhoto.fromJson avec rejet', () {
    final p = PrisePhoto.fromJson({
      'id': 'p1',
      'eleveId': 'el1',
      'classeId': 'c1',
      'nomEleve': 'Mbarga Paul',
      'imageId': null,
      'statut': 'REJETEE',
      'motifRejet': 'photo floue',
      'validePar': 'op1',
      'valideLe': '2026-12-03T11:02:00Z',
    });
    expect(p.statut.peutPhotographier, isTrue);
    expect(p.statut.label, 'À reprendre');
    expect(p.motifRejet, 'photo floue');
    expect(p.valideLe!.isUtc, isTrue);
  });

  test('Avancement.fromJson', () {
    final a = Avancement.fromJson({
      'classeId': 'c1',
      'parStatut': {'EN_ATTENTE': 10, 'CHARGEE': 0, 'A_VALIDER': 5, 'VALIDEE': 14, 'REJETEE': 1},
      'total': 30,
      'pourcentageValide': 47,
    });
    expect(a.parStatut[StatutPrise.aValider], 5);
    expect(a.pourcentageValide, 47);
  });

  test('InfoImage.fromJson', () {
    final i = InfoImage.fromJson({
      'id': 'i1', 'statut': 'TRAITE', 'scoreQualite': 0.9, 'largeur': 3024, 'hauteur': 4032,
    });
    expect(i.statut, StatutImage.traite);
    expect(i.scoreQualite, 0.9);
  });

  test('Lot.fromJson et progression', () {
    final l = Lot.fromJson({
      'id': 'l1', 'etablissementId': 'e1', 'classeIds': ['c1', 'c2'], 'format': 'PDF',
      'statut': 'EN_COURS', 'nbCartes': 10, 'nbCartesTraitees': 5, 'pourcentage': 50,
      'creeLe': '2026-12-03T12:00:00Z', 'termineLe': null,
    });
    expect(l.statut, StatutLot.enCours);
    expect(l.statut.actif, isTrue);
    expect(l.progression, 0.5);
    expect(l.classeIds.length, 2);
  });

  test('ImportEleves.fromJson avec erreurs', () {
    final i = ImportEleves.fromJson({
      'id': 'i1', 'etablissementId': 'e1', 'fichier': 'a.csv', 'nbLignes': 30,
      'nbImportes': 25, 'nbErreurs': 5, 'statut': 'TERMINE_AVEC_ERREURS',
      'erreurs': [{'numLigne': 5, 'champ': 'matricule', 'message': 'matricule en double'}],
      'creeLe': '2026-12-03T10:15:30Z',
    });
    expect(i.statut, StatutImport.termineAvecErreurs);
    expect(i.nbImportes, 25);
    expect(i.erreurs.single.numLigne, 5);
  });

  test('messageErreur : ProblemDetail et codes HTTP', () {
    expect(messageErreur(_http(400, {'detail': 'codeUai : must not be blank', 'champ': 'codeUai'})),
        'codeUai : must not be blank');
    expect(messageErreur(_http(403)), contains('Accès refusé'));
    expect(messageErreur(_http(409)), contains('Actualisez'));
    expect(messageErreur(_http(413)), contains('volumineux'));
    expect(messageErreur(_http(500)), contains('Erreur du serveur'));
  });

  test('estRefusDefinitif', () {
    expect(estRefusDefinitif(_http(400)), isTrue);
    expect(estRefusDefinitif(_http(413)), isTrue);
    expect(estRefusDefinitif(_http(500)), isFalse);
    expect(estRefusDefinitif(_http(401)), isFalse);
  });
}
