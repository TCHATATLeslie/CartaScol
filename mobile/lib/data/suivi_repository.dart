import 'package:dio/dio.dart';

import '../models.dart';

abstract class LotRepository {
  Future<List<Lot>> lots();
}

abstract class ImportRepository {
  Future<ImportEleves> importer(String chemin);
  Future<ImportEleves> statut(String id);
}

/// Routes hypothétiques (à confirmer avec le backend).
class HttpLotRepository implements LotRepository {
  HttpLotRepository(this._dio);
  final Dio _dio;
  @override
  Future<List<Lot>> lots() async {
    final r = await _dio.get<List<dynamic>>('/api/generation/v1/lots');
    return r.data!.map((e) => Lot.fromJson(e as Map<String, dynamic>)).toList();
  }
}

class HttpImportRepository implements ImportRepository {
  HttpImportRepository(this._dio);
  final Dio _dio;

  @override
  Future<ImportEleves> importer(String chemin) async {
    final form = FormData.fromMap({
      'fichier': await MultipartFile.fromFile(chemin, filename: chemin.split('/').last),
    });
    final r = await _dio.post<Map<String, dynamic>>('/api/etablissement/v1/imports', data: form);
    return ImportEleves.fromJson(r.data!);
  }

  @override
  Future<ImportEleves> statut(String id) async {
    final r = await _dio.get<Map<String, dynamic>>('/api/etablissement/v1/imports/$id');
    return ImportEleves.fromJson(r.data!);
  }
}

class MockLotRepository implements LotRepository {
  final _debut = DateTime.now();

  @override
  Future<List<Lot>> lots() async {
    final f = (DateTime.now().difference(_debut).inSeconds * 12).clamp(0, 240).toInt();
    return [
      Lot(
          id: 'l2',
          format: 'PDF',
          nbCartes: 240,
          nbTachesTotal: 240,
          nbTachesFinies: f,
          statut: f >= 240 ? StatutLot.genere : StatutLot.enCours,
          creeLe: _debut),
      Lot(
          id: 'l1',
          format: 'PNG',
          nbCartes: 35,
          nbTachesTotal: 35,
          nbTachesFinies: 35,
          statut: StatutLot.genere,
          creeLe: _debut.subtract(const Duration(days: 1))),
    ];
  }
}

class MockImportRepository implements ImportRepository {
  String _fichier = '';

  @override
  Future<ImportEleves> importer(String chemin) async {
    _fichier = chemin.split('/').last;
    return ImportEleves(
        id: 'imp1', fichier: _fichier, nbLignes: 0, nbErreurs: 0, statut: StatutImport.enCours);
  }

  @override
  Future<ImportEleves> statut(String id) async => ImportEleves(
        id: id,
        fichier: _fichier,
        nbLignes: 120,
        nbErreurs: 2,
        statut: StatutImport.termineAvecErreurs,
        erreurs: const [
          ImportErreur(14, 'date_naissance', 'Date invalide'),
          ImportErreur(57, 'matricule', 'Matricule déjà utilisé'),
        ],
      );
}
