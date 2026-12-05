import 'package:cartascol_mobile/api_error.dart';
import 'package:cartascol_mobile/l10n/strings.dart';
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
    expect(const S('fr').statutPrise(p.statut), 'À reprendre');
    expect(const S('en').statutPrise(p.statut), 'To retake');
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

  test('Messages d\'erreur API en français et en anglais', () {
    final e400 = analyserErreur(_http(400, {'detail': 'codeUai : must not be blank', 'champ': 'codeUai'}));
    expect(const S('fr').erreurApi(e400), 'codeUai : must not be blank');
    expect(const S('fr').erreurApi(analyserErreur(_http(403))), contains('Accès refusé'));
    expect(const S('en').erreurApi(analyserErreur(_http(403))), contains('Access denied'));
    expect(const S('en').erreurApi(analyserErreur(_http(409))), contains('Refresh'));
    expect(const S('fr').erreurApi(analyserErreur(_http(413))), contains('volumineux'));
    expect(const S('en').erreurApi(analyserErreur(_http(500))), contains('Server error'));
  });

  test('ErreurApi survit à la sérialisation (file d\'envoi)', () {
    final e = ErreurApi.fromJson(const ErreurApi(code: 413, detail: null).toJson());
    expect(e.code, 413);
  });

  test('Salutation selon l\'heure', () {
    expect(const S('fr').greeting(9, 'Paul'), 'Bonjour, Paul');
    expect(const S('fr').greeting(20, null), 'Bonsoir');
    expect(const S('en').greeting(15, 'Paul'), 'Good afternoon, Paul');
  });

  test('Chaque diapo d\'onboarding existe dans les deux langues', () {
    expect(const S('fr').slides.length, 3);
    expect(const S('en').slides.length, 3);
    expect(const S('en').slides.first.$1, isNot(const S('fr').slides.first.$1));
  });

  test('Année scolaire AAAA-AAAA (de septembre à juillet)', () {
    expect(anneeScolaireCourante(DateTime(2026, 12, 4)), '2026-2027');
    expect(anneeScolaireCourante(DateTime(2027, 3, 1)), '2026-2027');
    expect(anneeScolaireCourante(DateTime(2027, 9, 1)), '2027-2028');
  });

  test('estRefusDefinitif', () {
    expect(estRefusDefinitif(_http(400)), isTrue);
    expect(estRefusDefinitif(_http(413)), isTrue);
    expect(estRefusDefinitif(_http(500)), isFalse);
    expect(estRefusDefinitif(_http(401)), isFalse);
  });
}
