// Le mode démo (sans backend) doit se comporter comme l'API : mêmes statuts, mêmes formes.
import 'dart:io';

import 'package:cartascol_mobile/data/etablissement_repository.dart';
import 'package:cartascol_mobile/data/image_repository.dart';
import 'package:cartascol_mobile/data/shooting_repository.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  group('MockShootingRepository', () {
    test('deux séances, six élèves chacune, états de départ variés', () async {
      final r = MockShootingRepository();
      final seances = await r.mesSeances();
      expect(seances.map((s) => s.id), ['s1', 's2']);
      final prises = await r.prises('s1');
      expect(prises, hasLength(6));
      expect(prises.where((p) => p.statut == StatutPrise.rejetee).single.motifRejet, isNotNull);
      expect(prises.where((p) => p.statut == StatutPrise.aValider), hasLength(1));
    });

    test('envoi d\'une photo : l\'élève passe À_VALIDER avec une image', () async {
      final r = MockShootingRepository();
      await r.envoyerPhoto(eleveId: 's1-el0', etablissementId: 'e1', seanceId: 's1', chemin: 'x');
      final p = (await r.prises('s1')).firstWhere((p) => p.eleveId == 's1-el0');
      expect(p.statut, StatutPrise.aValider);
      expect(p.imageId, isNotNull);
    });

    test('valider puis rejeter mettent à jour la file de validation', () async {
      final r = MockShootingRepository();
      expect(await r.aValider(), hasLength(2)); // une par séance
      await r.valider('s1-p3');
      expect(await r.aValider(), hasLength(1));
      await r.rejeter('s2-p3', 'yeux fermés');
      expect(await r.aValider(), isEmpty);
      final rejetee = (await r.prises('s2')).firstWhere((p) => p.id == 's2-p3');
      expect(rejetee.statut, StatutPrise.rejetee);
      expect(rejetee.motifRejet, 'yeux fermés');
      expect(rejetee.statut.peutPhotographier, isTrue);
    });

    test('aValider filtre par classe', () async {
      final r = MockShootingRepository();
      expect(await r.aValider(classeId: 'c1'), hasLength(1));
      expect(await r.aValider(classeId: 'inconnue'), isEmpty);
    });

    test('avancement : cinq statuts, total et pourcentage cohérents', () async {
      final r = MockShootingRepository();
      var a = await r.avancement('c1');
      expect(a.parStatut.keys.toSet(), StatutPrise.values.toSet());
      expect(a.total, 6);
      expect(a.parStatut.values.reduce((x, y) => x + y), a.total);
      expect(a.pourcentageValide, 0);
      await r.valider('s1-p3');
      a = await r.avancement('c1');
      expect(a.parStatut[StatutPrise.validee], 1);
      expect(a.pourcentageValide, 17); // 1 / 6
    });
  });

  group('autres dépôts de démonstration', () {
    test('établissement et classes', () async {
      final r = MockEtablissementRepository();
      expect((await r.etablissements()).single.id, 'e1');
      final classes = await r.classes('e1');
      expect(classes.map((c) => c.id), ['c1', 'c2']);
      expect(classes.every((c) => c.anneeScolaire != null), isTrue);
    });

    test('import : démarre EN_COURS puis rapporte les lignes refusées', () async {
      final r = MockImportRepository();
      final debut = await r.importer('e1', '/tmp/eleves.csv');
      expect(debut.statut, StatutImport.enCours);
      final fin = await r.statut(debut.id);
      expect(fin.statut, StatutImport.termineAvecErreurs);
      expect(fin.nbLignes, fin.nbImportes + fin.nbErreurs);
      expect(fin.erreurs, hasLength(fin.nbErreurs));
      expect(fin.fichier, 'eleves.csv');
    });

    test('images : score de qualité, photo pas encore disponible', () async {
      final r = MockImageRepository();
      expect((await r.info('i1')).scoreQualite, inInclusiveRange(0, 1));
      expect(await r.traitee('i1'), isNull);
    });
  });

  group('MockLotRepository', () {
    late Directory tmp;
    setUp(() => tmp = Directory.systemTemp.createTempSync('cartascol_lots_'));
    tearDown(() => tmp.deleteSync(recursive: true));

    test('un lot déjà généré est proposé au départ', () async {
      final l = await MockLotRepository(dossierTemp: () async => tmp).lots('e1');
      expect(l.single.statut, StatutLot.genere);
      expect(l.single.pourcentage, 100);
    });

    test('un lot créé apparaît en tête, avec le bon nombre de cartes', () async {
      final r = MockLotRepository(dossierTemp: () async => tmp);
      final lot = await r.creerLot(
          etablissementId: 'e1',
          nomEtablissement: 'Lycée',
          classeIds: ['c1', 'c2'],
          anneeScolaire: '2026-2027',
          format: 'PNG');
      expect(lot.format, 'PNG');
      expect(lot.nbCartes, 60);
      expect(lot.statut.actif, isTrue);
      final liste = await r.lots('e1');
      expect(liste.first.id, lot.id);
      expect(liste, hasLength(2));
    });

    test('téléchargement : un fichier cartes-<id>.<ext> est écrit', () async {
      final r = MockLotRepository(dossierTemp: () async => tmp);
      final lot = (await r.lots('e1')).single;
      final chemin = await r.telecharger(lot);
      expect(File(chemin).existsSync(), isTrue);
      expect(chemin, endsWith('cartes-${lot.id}.zip')); // le lot de départ est au format PNG
    });
  });
}
