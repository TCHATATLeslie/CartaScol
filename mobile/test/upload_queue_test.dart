// File d'envoi hors-ligne : envoi, reprise après échec réseau, refus définitifs du serveur,
// remplacement d'une photo, persistance entre deux lancements de l'appli.
import 'dart:convert';
import 'dart:io';

import 'package:cartascol_mobile/upload_queue.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';
import 'support/http_factice.dart';

void main() {
  late Directory tmp, dossierFile;
  late ShootingFactice repo;
  late File photo;
  var termines = 0;

  setUp(() {
    tmp = Directory.systemTemp.createTempSync('cartascol_q_');
    dossierFile = Directory('${tmp.path}/file');
    photo = File('${tmp.path}/source.jpg')..writeAsBytesSync([1, 2, 3, 4]);
    repo = ShootingFactice();
    termines = 0;
  });
  tearDown(() => tmp.deleteSync(recursive: true));

  UploadQueue nouvelleFile() {
    final q = UploadQueue(repo,
        onTermine: () => termines++, dossier: dossierFile, surveillerReseau: false);
    addTearDown(() {
      if (q.mounted) q.dispose();
    });
    return q;
  }

  Future<void> ajouter(UploadQueue q, {String eleve = 'el1'}) => q.ajouter(
      eleveId: eleve,
      etablissementId: 'e1',
      seanceId: 's1',
      nomEleve: 'Paul',
      cheminSource: photo.path);

  test('envoi réussi : la file se vide, la copie est supprimée, onTermine est appelé', () async {
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isEmpty && termines == 1);
    expect(repo.envois, 1);
    expect(termines, 1);
    expect(dossierFile.listSync().whereType<File>().where((f) => f.path.endsWith('.jpg')), isEmpty);
  });

  test('échec réseau : l\'envoi reste en file, non définitif, avec son erreur', () async {
    repo.echec = erreurReseau();
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isNotEmpty && q.state.single.erreur != null);
    final e = q.state.single;
    expect(e.definitif, isFalse);
    expect(e.tentatives, 1);
    expect(e.erreur!.code, isNull); // serveur injoignable
    expect(File(e.chemin).existsSync(), isTrue);
  });

  test('reprise : une fois le réseau revenu, la relance envoie la photo', () async {
    repo.echec = erreurReseau();
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isNotEmpty && q.state.single.erreur != null);
    repo.echec = null;
    await q.vider();
    expect(q.state, isEmpty);
    expect(termines, 1);
  });

  test('refus 400 : marqué définitif, jamais renvoyé automatiquement', () async {
    repo.echec = erreurHttp(400, detail: 'image trop petite');
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isNotEmpty && q.state.single.definitif);
    expect(q.state.single.erreur!.code, 400);
    expect(q.state.single.erreur!.detail, 'image trop petite');
    final appels = repo.envois;
    await q.vider();
    expect(repo.envois, appels); // pas de nouvelle tentative
  });

  test('refus 413 et 403 sont aussi définitifs, 500 ne l\'est pas', () async {
    for (final (code, definitif) in [(413, true), (403, true), (500, false)]) {
      repo.echec = erreurHttp(code);
      final q = nouvelleFile();
      await ajouter(q, eleve: 'el-$code');
      await attendre(() => q.state.isNotEmpty && q.state.single.erreur != null);
      expect(q.state.single.definitif, definitif, reason: 'code $code');
      q.dispose();
      dossierFile.deleteSync(recursive: true);
    }
  });

  test('supprimer retire l\'entrée refusée et sa copie', () async {
    repo.echec = erreurHttp(400);
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isNotEmpty && q.state.single.definitif);
    final e = q.state.single;
    await q.supprimer(e.id);
    expect(q.state, isEmpty);
    expect(File(e.chemin).existsSync(), isFalse);
  });

  test('une refus définitif ne bloque pas les photos suivantes', () async {
    final erreurs = <String, Object>{'el1': erreurHttp(400)};
    final q = UploadQueue(_RepoParEleve(erreurs),
        onTermine: () => termines++, dossier: dossierFile, surveillerReseau: false);
    addTearDown(() {
      if (q.mounted) q.dispose();
    });
    await ajouter(q, eleve: 'el1');
    await attendre(() => q.state.any((e) => e.definitif));
    await ajouter(q, eleve: 'el2');
    await attendre(() => termines == 1);
    expect(q.state.map((e) => e.eleveId), ['el1']);
  });

  test('une nouvelle photo remplace celle déjà en attente pour le même élève', () async {
    repo.echec = erreurReseau();
    final q = nouvelleFile();
    await ajouter(q);
    final premiere = q.state.single.chemin;
    await ajouter(q);
    expect(q.state, hasLength(1));
    expect(File(premiere).existsSync(), isFalse);
  });

  test('persistance : la file survit à un redémarrage de l\'appli', () async {
    repo.echec = erreurReseau();
    final q = nouvelleFile();
    await ajouter(q);
    await attendre(() => q.state.isNotEmpty && q.state.single.erreur != null);
    q.dispose();
    final q2 = nouvelleFile();
    expect(q2.state, hasLength(1));
    expect(q2.state.single.eleveId, 'el1');
    expect(q2.state.single.etablissementId, 'e1');
    expect(q2.state.single.nomEleve, 'Paul');
  });

  test('les anciennes entrées sans établissement sont ignorées', () {
    dossierFile.createSync(recursive: true);
    File('${dossierFile.path}/queue.json').writeAsStringSync(jsonEncode([
      {'id': 'x', 'eleveId': 'el1', 'chemin': '/tmp/x.jpg'}
    ]));
    expect(nouvelleFile().state, isEmpty);
  });

  test('EnvoiEnAttente : aller-retour JSON', () {
    final e = EnvoiEnAttente(
        id: 'i', eleveId: 'el', etablissementId: 'e', chemin: '/c.jpg', seanceId: 's', nomEleve: 'N');
    final copie = EnvoiEnAttente.fromJson(e.toJson());
    expect(copie.eleveId, 'el');
    expect(copie.seanceId, 's');
    expect(copie.definitif, isFalse);
  });
}

/// Dépôt dont l'échec dépend de l'élève.
class _RepoParEleve extends ShootingFactice {
  _RepoParEleve(this.erreurs);
  final Map<String, Object> erreurs;

  @override
  Future<void> envoyerPhoto({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    required String chemin,
  }) async {
    final e = erreurs[eleveId];
    if (e != null) throw e;
  }
}
