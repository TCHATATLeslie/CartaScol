import 'package:dio/dio.dart';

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
  HttpLotRepository(this._dio);
  final Dio _dio;

  @override
  Future<List<Lot>> lots(String etablissementId) async {
    final r = await _dio.get<List<dynamic>>('/api/generation/v1/lots',
        queryParameters: {'etablissementId': etablissementId});
    return [for (final e in r.data!) Lot.fromJson(e as Map<String, dynamic>)];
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

class MockLotRepository implements LotRepository {
  final _debut = DateTime.now();

  @override
  Future<List<Lot>> lots(String etablissementId) async {
    final f = (DateTime.now().difference(_debut).inSeconds * 12).clamp(0, 240).toInt();
    final fini = f >= 240;
    return [
      Lot(
          id: 'l2',
          etablissementId: etablissementId,
          classeIds: const ['c1', 'c2'],
          format: 'PDF',
          nbCartes: 240,
          nbCartesTraitees: f,
          pourcentage: (f * 100 / 240).round(),
          statut: fini ? StatutLot.genere : StatutLot.enCours,
          creeLe: _debut),
      Lot(
          id: 'l1',
          etablissementId: etablissementId,
          classeIds: const ['c1'],
          format: 'PNG',
          nbCartes: 35,
          nbCartesTraitees: 35,
          pourcentage: 100,
          statut: StatutLot.genere,
          creeLe: _debut.subtract(const Duration(days: 1)),
          termineLe: _debut.subtract(const Duration(days: 1))),
    ];
  }
}
