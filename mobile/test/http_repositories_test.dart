// Vérifie, avec un faux serveur, que chaque dépôt HTTP appelle bien les routes de
// API-front.md : méthode, chemin, paramètres et corps.
import 'dart:io';

import 'package:cartascol_mobile/api_error.dart';
import 'package:cartascol_mobile/data/etablissement_repository.dart';
import 'package:cartascol_mobile/data/image_repository.dart';
import 'package:cartascol_mobile/data/shooting_repository.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/http_factice.dart';

const _seance = {
  'id': 's1',
  'etablissementId': 'e1',
  'classeId': 'c1',
  'photographeId': 'ph1',
  'datePrevue': '2026-12-05',
  'statut': 'PLANIFIEE',
};
const _prise = {
  'id': 'p1',
  'eleveId': 'el1',
  'classeId': 'c1',
  'nomEleve': 'Mbarga Paul',
  'imageId': null,
  'statut': 'A_VALIDER',
  'motifRejet': null,
  'validePar': null,
  'valideLe': null,
};
const _lot = {
  'id': 'l1',
  'etablissementId': 'e1',
  'classeIds': ['c1'],
  'format': 'PDF',
  'statut': 'EN_ATTENTE',
  'nbCartes': 25,
  'nbCartesTraitees': 0,
  'pourcentage': 0,
  'creeLe': '2026-12-03T12:00:00Z',
  'termineLe': null,
};

void main() {
  late Directory tmp;
  setUp(() => tmp = Directory.systemTemp.createTempSync('cartascol_http_'));
  tearDown(() => tmp.deleteSync(recursive: true));

  group('shooting-service + image-service (photographe, opérateur)', () {
    test('mesSeances : GET /seances sans paramètre', () async {
      final srv = FauxServeur((_) => reponseJson([_seance]));
      final l = await HttpShootingRepository(dioDe(srv)).mesSeances();
      expect(srv.derniere.method, 'GET');
      expect(srv.derniere.uri.path, '/api/shooting/v1/seances');
      expect(srv.derniere.uri.queryParameters, isEmpty);
      expect(l.single.classeId, 'c1');
    });

    test('prises : GET /seances/{id}/prises', () async {
      final srv = FauxServeur((_) => reponseJson([_prise]));
      final l = await HttpShootingRepository(dioDe(srv)).prises('s1');
      expect(srv.derniere.uri.path, '/api/shooting/v1/seances/s1/prises');
      expect(l.single.nomEleve, 'Mbarga Paul');
    });

    test('aValider : statut=A_VALIDER, classeId facultatif', () async {
      final srv = FauxServeur((_) => reponseJson([_prise]));
      final repo = HttpShootingRepository(dioDe(srv));
      await repo.aValider();
      expect(srv.derniere.uri.path, '/api/shooting/v1/prises');
      expect(srv.derniere.uri.queryParameters, {'statut': 'A_VALIDER'});
      await repo.aValider(classeId: 'c9');
      expect(srv.derniere.uri.queryParameters, {'statut': 'A_VALIDER', 'classeId': 'c9'});
    });

    test('avancement : GET /classes/{id}/avancement', () async {
      final srv = FauxServeur((_) => reponseJson({
            'classeId': 'c1',
            'parStatut': {'EN_ATTENTE': 1, 'CHARGEE': 0, 'A_VALIDER': 0, 'VALIDEE': 1, 'REJETEE': 0},
            'total': 2,
            'pourcentageValide': 50,
          }));
      final a = await HttpShootingRepository(dioDe(srv)).avancement('c1');
      expect(srv.derniere.uri.path, '/api/shooting/v1/classes/c1/avancement');
      expect(a.pourcentageValide, 50);
    });

    test('envoyerPhoto : multipart « fichier » + eleveId, etablissementId, seanceId', () async {
      final photo = File('${tmp.path}/p.jpg')..writeAsBytesSync([1, 2, 3]);
      final srv = FauxServeur((_) => reponseJson({'id': 'i1', 'statut': 'RECU'}, statut: 202));
      await HttpShootingRepository(dioDe(srv)).envoyerPhoto(
          eleveId: 'el1', etablissementId: 'e1', seanceId: 's1', chemin: photo.path);
      expect(srv.derniere.method, 'POST');
      expect(srv.derniere.uri.path, '/api/image/v1/photos');
      final form = srv.derniere.data as FormData;
      expect(Map.fromEntries(form.fields),
          {'eleveId': 'el1', 'etablissementId': 'e1', 'seanceId': 's1'});
      expect(form.files.single.key, 'fichier');
      expect(form.files.single.value.filename, 'photo.jpg');
      expect(form.files.single.value.contentType.toString(), contains('image/jpeg'));
    });

    test('envoyerPhoto sans séance : le champ seanceId est omis', () async {
      final photo = File('${tmp.path}/p.jpg')..writeAsBytesSync([1]);
      final srv = FauxServeur((_) => reponseJson({'id': 'i1'}, statut: 202));
      await HttpShootingRepository(dioDe(srv))
          .envoyerPhoto(eleveId: 'el1', etablissementId: 'e1', chemin: photo.path);
      final form = srv.derniere.data as FormData;
      expect(form.fields.map((e) => e.key), isNot(contains('seanceId')));
    });

    test('valider : POST /prises/{id}/validation {decision: VALIDER}', () async {
      final srv = FauxServeur((_) => reponseJson({..._prise, 'statut': 'VALIDEE'}));
      await HttpShootingRepository(dioDe(srv)).valider('p1');
      expect(srv.derniere.method, 'POST');
      expect(srv.derniere.uri.path, '/api/shooting/v1/prises/p1/validation');
      expect(srv.derniere.data, {'decision': 'VALIDER'});
    });

    test('rejeter : {decision: REJETER, motif}', () async {
      final srv = FauxServeur((_) => reponseJson({..._prise, 'statut': 'REJETEE'}));
      await HttpShootingRepository(dioDe(srv)).rejeter('p1', 'photo floue');
      expect(srv.derniere.data, {'decision': 'REJETER', 'motif': 'photo floue'});
    });

    test('409 : le détail du ProblemDetail est conservé', () async {
      final srv = FauxServeur((_) =>
          reponseProbleme(409, detail: "La photo n'est pas à valider"));
      try {
        await HttpShootingRepository(dioDe(srv)).valider('p1');
        fail('une erreur 409 était attendue');
      } on DioException catch (e) {
        final err = analyserErreur(e);
        expect(err.code, 409);
        expect(err.detail, "La photo n'est pas à valider");
      }
    });
  });

  group('image-service : photos normalisées', () {
    test('info : GET /images/{id}', () async {
      final srv = FauxServeur((_) => reponseJson({'id': 'i1', 'statut': 'TRAITE', 'scoreQualite': 0.9}));
      final i = await HttpImageRepository(dioDe(srv)).info('i1');
      expect(srv.derniere.uri.path, '/api/image/v1/images/i1');
      expect(i.scoreQualite, 0.9);
    });

    test('traitee : octets du PNG', () async {
      final srv = FauxServeur((_) => reponseOctets([137, 80, 78, 71], type: 'image/png'));
      final octets = await HttpImageRepository(dioDe(srv)).traitee('i1');
      expect(srv.derniere.uri.path, '/api/image/v1/images/i1/traitee');
      expect(srv.derniere.responseType, ResponseType.bytes);
      expect(octets, [137, 80, 78, 71]);
    });

    test('traitee : 404 (pas encore traitée) donne null', () async {
      final srv = FauxServeur((_) => reponseOctets([], statut: 404));
      expect(await HttpImageRepository(dioDe(srv)).traitee('i1'), isNull);
    });

    test('traitee : une autre erreur est propagée', () async {
      final srv = FauxServeur((_) => reponseOctets([], statut: 500));
      await expectLater(HttpImageRepository(dioDe(srv)).traitee('i1'), throwsA(isA<DioException>()));
    });
  });

  group('etablissement-service', () {
    test('etablissements : GET /etablissements', () async {
      final srv = FauxServeur((_) => reponseJson([
            {'id': 'e1', 'nom': 'Lycée', 'codeUai': 'CM1', 'adresse': 'Douala'}
          ]));
      final l = await HttpEtablissementRepository(dioDe(srv)).etablissements();
      expect(srv.derniere.uri.path, '/api/etablissement/v1/etablissements');
      expect(l.single.nom, 'Lycée');
    });

    test('classes : GET /etablissements/{id}/classes', () async {
      final srv = FauxServeur((_) => reponseJson([
            {'id': 'c1', 'libelle': '6e A', 'niveau': '6e', 'anneeScolaire': '2026-2027'}
          ]));
      final l = await HttpEtablissementRepository(dioDe(srv)).classes('e1');
      expect(srv.derniere.uri.path, '/api/etablissement/v1/etablissements/e1/classes');
      expect(l.single.libelle, '6e A');
    });

    test('importer : multipart « fichier » vers /etablissements/{id}/imports', () async {
      final csv = File('${tmp.path}/eleves.csv')
        ..writeAsStringSync('matricule;nom;prenom;date_naissance;sexe;classe;niveau\n');
      final srv = FauxServeur((_) => reponseJson({
            'id': '9d0e',
            'etablissementId': 'e1',
            'fichier': 'eleves.csv',
            'statut': 'TERMINE',
            'nbLignes': 1,
            'nbImportes': 1,
            'nbErreurs': 0,
            'erreurs': [],
            'creeLe': '2026-12-03T10:15:30Z',
          }, statut: 201));
      final r = await HttpImportRepository(dioDe(srv)).importer('e1', csv.path);
      expect(srv.derniere.method, 'POST');
      expect(srv.derniere.uri.path, '/api/etablissement/v1/etablissements/e1/imports');
      final form = srv.derniere.data as FormData;
      expect(form.files.single.key, 'fichier');
      expect(form.files.single.value.filename, 'eleves.csv');
      expect(r.statut, StatutImport.termine);
    });

    test('statut : GET /imports/{id}', () async {
      final srv = FauxServeur((_) => reponseJson({
            'id': '9d0e',
            'fichier': 'a.csv',
            'statut': 'EN_COURS',
            'nbLignes': 0,
            'nbImportes': 0,
            'nbErreurs': 0,
            'erreurs': [],
          }));
      final r = await HttpImportRepository(dioDe(srv)).statut('9d0e');
      expect(srv.derniere.uri.path, '/api/etablissement/v1/imports/9d0e');
      expect(r.statut, StatutImport.enCours);
    });

    test('413 : fichier trop volumineux', () async {
      final csv = File('${tmp.path}/gros.csv')..writeAsStringSync('x');
      final srv = FauxServeur((_) => reponseProbleme(413));
      try {
        await HttpImportRepository(dioDe(srv)).importer('e1', csv.path);
        fail('413 attendu');
      } on DioException catch (e) {
        expect(analyserErreur(e).code, 413);
        expect(estRefusDefinitif(e), isTrue);
      }
    });
  });

  group('generation-service : lots de cartes', () {
    test('lots : etablissementId obligatoire en paramètre', () async {
      final srv = FauxServeur((_) => reponseJson([_lot]));
      final l = await HttpLotRepository(dioDe(srv)).lots('e1');
      expect(srv.derniere.method, 'GET');
      expect(srv.derniere.uri.path, '/api/generation/v1/lots');
      expect(srv.derniere.uri.queryParameters, {'etablissementId': 'e1'});
      expect(l.single.nbCartes, 25);
    });

    test('creerLot : corps de 8.1', () async {
      final srv = FauxServeur((_) => reponseJson(_lot, statut: 202));
      final lot = await HttpLotRepository(dioDe(srv)).creerLot(
        etablissementId: 'e1',
        nomEtablissement: 'Lycée Bilingue',
        classeIds: ['c1', 'c2'],
        anneeScolaire: '2026-2027',
        format: 'PDF',
      );
      expect(srv.derniere.method, 'POST');
      expect(srv.derniere.uri.path, '/api/generation/v1/lots');
      expect(srv.derniere.data, {
        'etablissementId': 'e1',
        'nomEtablissement': 'Lycée Bilingue',
        'classeIds': ['c1', 'c2'],
        'anneeScolaire': '2026-2027',
        'format': 'PDF',
      });
      expect(lot.statut, StatutLot.enAttente);
    });

    test('creerLot : 400 « aucun élève avec photo validée » (champ classeIds)', () async {
      final srv = FauxServeur((_) => reponseProbleme(400,
          detail: "aucun élève de ces classes n'a de photo validée", champ: 'classeIds'));
      try {
        await HttpLotRepository(dioDe(srv)).creerLot(
            etablissementId: 'e1',
            nomEtablissement: 'L',
            classeIds: ['c1'],
            anneeScolaire: '2026-2027',
            format: 'PNG');
        fail('400 attendu');
      } on DioException catch (e) {
        expect(analyserErreur(e).detail, contains('photo validée'));
      }
    });

    test('telecharger PDF : fichier cartes-<id>.pdf', () async {
      final srv = FauxServeur((_) => reponseOctets([37, 80, 68, 70], type: 'application/pdf'));
      final repo = HttpLotRepository(dioDe(srv), dossierTemp: () async => tmp);
      final lot = Lot.fromJson(_lot);
      final chemin = await repo.telecharger(lot);
      expect(srv.derniere.uri.path, '/api/generation/v1/lots/l1/fichier');
      expect(chemin, '${tmp.path}/cartes-l1.pdf');
      expect(File(chemin).readAsBytesSync(), [37, 80, 68, 70]);
    });

    test('telecharger PNG : archive cartes-<id>.zip', () async {
      final srv = FauxServeur((_) => reponseOctets([80, 75], type: 'application/zip'));
      final repo = HttpLotRepository(dioDe(srv), dossierTemp: () async => tmp);
      final chemin = await repo.telecharger(Lot.fromJson({..._lot, 'format': 'PNG'}));
      expect(chemin, endsWith('cartes-l1.zip'));
    });

    test('telecharger : 404 tant que le lot n\'est pas GENERE', () async {
      final srv = FauxServeur((_) => reponseOctets([], statut: 404));
      final repo = HttpLotRepository(dioDe(srv), dossierTemp: () async => tmp);
      try {
        await repo.telecharger(Lot.fromJson(_lot));
        fail('404 attendu');
      } on DioException catch (e) {
        expect(analyserErreur(e).code, 404);
      }
    });
  });
}
