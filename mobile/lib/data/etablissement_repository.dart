import 'dart:io';

import 'package:dio/dio.dart';
import 'package:path_provider/path_provider.dart';

import '../models.dart';

abstract class EtablissementRepository {
  /// ADMIN et GESTIONNAIRE seulement.
  Future<List<Etablissement>> etablissements();
  Future<List<Classe>> classes(String etablissementId);
}

abstract class ImportRepository {
  Future<ImportEleves> importer(String etablissementId, String chemin);
  Future<ImportEleves> statut(String id);
}

abstract class LotRepository {
  /// `etablissementId` est obligatoire côté API (400 sinon).
  Future<List<Lot>> lots(String etablissementId);

  /// POST /api/generation/v1/lots : 202, le lot est produit en arrière-plan.
  Future<Lot> creerLot({
    required String etablissementId,
    required String nomEtablissement,
    required List<String> classeIds,
    required String anneeScolaire,
    required String format,
  });

  /// GET /lots/{id}/fichier (404 tant que le lot n'est pas GENERE). Retourne le chemin local.
  Future<String> telecharger(Lot lot);
}

class HttpEtablissementRepository implements EtablissementRepository {
  HttpEtablissementRepository(this._dio);
  final Dio _dio;

  @override
  Future<List<Etablissement>> etablissements() async {
    final r = await _dio.get<List<dynamic>>('/api/etablissement/v1/etablissements');
    return [for (final e in r.data!) Etablissement.fromJson(e as Map<String, dynamic>)];
  }

  @override
  Future<List<Classe>> classes(String etablissementId) async {
    final r = await _dio
        .get<List<dynamic>>('/api/etablissement/v1/etablissements/$etablissementId/classes');
    return [for (final e in r.data!) Classe.fromJson(e as Map<String, dynamic>)];
  }
}

class HttpImportRepository implements ImportRepository {
  HttpImportRepository(this._dio);
  final Dio _dio;

  /// POST multipart, champ `fichier` (.csv avec « ; » ou .xlsx, 10 Mo max) : 201 + rapport.
  @override
  Future<ImportEleves> importer(String etablissementId, String chemin) async {
    final nom = chemin.split(RegExp(r'[/\\]')).last;
    final form = FormData.fromMap({
      'fichier': await MultipartFile.fromFile(chemin, filename: nom),
    });
    final r = await _dio.post<Map<String, dynamic>>(
        '/api/etablissement/v1/etablissements/$etablissementId/imports',
        data: form);
    return ImportEleves.fromJson(r.data!);
  }

  @override
  Future<ImportEleves> statut(String id) async {
    final r = await _dio.get<Map<String, dynamic>>('/api/etablissement/v1/imports/$id');
    return ImportEleves.fromJson(r.data!);
  }
}

class HttpLotRepository implements LotRepository {
  HttpLotRepository(this._dio, {Future<Directory> Function()? dossierTemp})
      : _dossierTemp = dossierTemp ?? getTemporaryDirectory;
  final Dio _dio;
  final Future<Directory> Function() _dossierTemp;

  @override
  Future<List<Lot>> lots(String etablissementId) async {
    final r = await _dio.get<List<dynamic>>('/api/generation/v1/lots',
        queryParameters: {'etablissementId': etablissementId});
    return [for (final e in r.data!) Lot.fromJson(e as Map<String, dynamic>)];
  }

  @override
  Future<Lot> creerLot({
    required String etablissementId,
    required String nomEtablissement,
    required List<String> classeIds,
    required String anneeScolaire,
    required String format,
  }) async {
    final r = await _dio.post<Map<String, dynamic>>('/api/generation/v1/lots', data: {
      'etablissementId': etablissementId,
      'nomEtablissement': nomEtablissement,
      'classeIds': classeIds,
      'anneeScolaire': anneeScolaire,
      'format': format,
    });
    return Lot.fromJson(r.data!);
  }

  @override
  Future<String> telecharger(Lot lot) async {
    final dir = await _dossierTemp();
    final ext = lot.format == 'PDF' ? 'pdf' : 'zip';
    final chemin = '${dir.path}/cartes-${lot.id}.$ext';
    await _dio.download('/api/generation/v1/lots/${lot.id}/fichier', chemin,
        options: Options(receiveTimeout: const Duration(minutes: 3)));
    return chemin;
  }
}

// --- Simulations ---

class MockEtablissementRepository implements EtablissementRepository {
  @override
  Future<List<Etablissement>> etablissements() async => const [
        Etablissement(
            id: 'e1',
            nom: 'Lycée Bilingue de Bonamoussadi',
            codeUai: 'CM0012345',
            adresse: 'Douala'),
      ];

  @override
  Future<List<Classe>> classes(String etablissementId) async => const [
        Classe(id: 'c1', libelle: '6e A', niveau: '6e', anneeScolaire: '2026-2027'),
        Classe(id: 'c2', libelle: '5e B', niveau: '5e', anneeScolaire: '2026-2027'),
      ];
}

class MockImportRepository implements ImportRepository {
  String _fichier = '';

  @override
  Future<ImportEleves> importer(String etablissementId, String chemin) async {
    _fichier = chemin.split(RegExp(r'[/\\]')).last;
    return ImportEleves(
        id: 'imp1',
        etablissementId: etablissementId,
        fichier: _fichier,
        nbLignes: 0,
        nbErreurs: 0,
        statut: StatutImport.enCours);
  }

  @override
  Future<ImportEleves> statut(String id) async => ImportEleves(
        id: id,
        fichier: _fichier,
        nbLignes: 30,
        nbImportes: 28,
        nbErreurs: 2,
        statut: StatutImport.termineAvecErreurs,
        erreurs: const [
          ImportErreur(14, 'date_naissance', 'date de naissance invalide'),
          ImportErreur(27, 'matricule', 'matricule en double dans le fichier : MAT0014'),
        ],
      );
}

class _LotMock {
  _LotMock(this.id, this.classeIds, this.format, this.total) : debut = DateTime.now();
  final String id, format;
  final List<String> classeIds;
  final int total;
  final DateTime debut;
}

class MockLotRepository implements LotRepository {
  MockLotRepository({Future<Directory> Function()? dossierTemp})
      : _dossierTemp = dossierTemp ?? getTemporaryDirectory;
  final Future<Directory> Function() _dossierTemp;
  final _crees = <_LotMock>[];

  Lot _vers(String etab, _LotMock m) {
    final f = (DateTime.now().difference(m.debut).inSeconds * 8).clamp(0, m.total).toInt();
    final fini = f >= m.total;
    return Lot(
        id: m.id,
        etablissementId: etab,
        classeIds: m.classeIds,
        format: m.format,
        nbCartes: m.total,
        nbCartesTraitees: f,
        pourcentage: m.total == 0 ? 0 : (f * 100 / m.total).round(),
        statut: f == 0 ? StatutLot.enAttente : fini ? StatutLot.genere : StatutLot.enCours,
        creeLe: m.debut,
        termineLe: fini ? DateTime.now() : null);
  }

  @override
  Future<List<Lot>> lots(String etablissementId) async => [
        for (final m in _crees.reversed) _vers(etablissementId, m),
        Lot(
            id: 'l1',
            etablissementId: etablissementId,
            classeIds: const ['c1'],
            format: 'PNG',
            nbCartes: 35,
            nbCartesTraitees: 35,
            pourcentage: 100,
            statut: StatutLot.genere,
            creeLe: DateTime.now().subtract(const Duration(days: 1)),
            termineLe: DateTime.now().subtract(const Duration(days: 1))),
      ];

  @override
  Future<Lot> creerLot({
    required String etablissementId,
    required String nomEtablissement,
    required List<String> classeIds,
    required String anneeScolaire,
    required String format,
  }) async {
    await Future<void>.delayed(const Duration(milliseconds: 500));
    final m = _LotMock('lot-${_crees.length + 2}', classeIds, format, 30 * classeIds.length);
    _crees.add(m);
    return _vers(etablissementId, m);
  }

  @override
  Future<String> telecharger(Lot lot) async {
    final dir = await _dossierTemp();
    final f = File('${dir.path}/cartes-${lot.id}.${lot.format == 'PDF' ? 'pdf' : 'zip'}');
    await f.writeAsString('Fichier de démonstration CartaScol');
    return f.path;
  }
}
