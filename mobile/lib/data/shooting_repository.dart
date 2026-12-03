import 'package:dio/dio.dart';

import '../models.dart';

abstract class ShootingRepository {
  Future<List<Seance>> mesSeances();
  Future<List<PrisePhoto>> prises(String seanceId);
  Future<void> envoyerPhoto(
      {required PrisePhoto prise, required String cheminFichier});
}

/// Appels réels via la gateway. ROUTES HYPOTHÉTIQUES : à confirmer avec le backend.
class HttpShootingRepository implements ShootingRepository {
  HttpShootingRepository(this._dio);
  final Dio _dio;

  @override
  Future<List<Seance>> mesSeances() async {
    final r = await _dio.get<List<dynamic>>('/api/shooting/v1/seances/mes');
    return r.data!.map((e) => Seance.fromJson(e as Map<String, dynamic>)).toList();
  }

  @override
  Future<List<PrisePhoto>> prises(String seanceId) async {
    final r =
        await _dio.get<List<dynamic>>('/api/shooting/v1/seances/$seanceId/prises');
    return r.data!
        .map((e) => PrisePhoto.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  @override
  Future<void> envoyerPhoto(
      {required PrisePhoto prise, required String cheminFichier}) async {
    final form = FormData.fromMap({
      'eleveId': prise.eleveId,
      'seanceId': prise.seanceId,
      'fichier': await MultipartFile.fromFile(cheminFichier, filename: 'photo.jpg'),
    });
    await _dio.post('/api/image/v1/images', data: form);
  }
}

/// Données en mémoire pour développer sans backend.
class MockShootingRepository implements ShootingRepository {
  static const _noms = [
    'Nkoulou Paul',
    'Mbarga Esther',
    'Abena Clarisse',
    'Tchoumi Brice',
    'Fotso Linda',
    'Ndzana Cédric',
  ];

  final _seances = [
    Seance(
        id: 's1',
        etablissementId: 'e1',
        classeId: 'c1',
        classeLibelle: '6ème A',
        datePrevue: DateTime.now(),
        statut: StatutSeance.enCours),
    Seance(
        id: 's2',
        etablissementId: 'e1',
        classeId: 'c2',
        classeLibelle: '5ème B',
        datePrevue: DateTime.now().add(const Duration(days: 2)),
        statut: StatutSeance.planifiee),
  ];

  late final Map<String, List<PrisePhoto>> _prises = {
    for (final s in _seances)
      s.id: [
        for (var i = 0; i < _noms.length; i++)
          PrisePhoto(
            id: '${s.id}-p$i',
            seanceId: s.id,
            eleveId: '${s.id}-el$i',
            classeId: s.classeId,
            nomEleve: _noms[i],
            statut: i == 2 ? StatutPrise.rejetee : StatutPrise.enAttente,
            motifRejet: i == 2 ? 'Photo floue' : null,
          ),
      ],
  };

  Future<void> _latence() => Future<void>.delayed(const Duration(milliseconds: 500));

  @override
  Future<List<Seance>> mesSeances() async {
    await _latence();
    return List.of(_seances);
  }

  @override
  Future<List<PrisePhoto>> prises(String seanceId) async {
    await _latence();
    return List.of(_prises[seanceId] ?? []);
  }

  @override
  Future<void> envoyerPhoto(
      {required PrisePhoto prise, required String cheminFichier}) async {
    await _latence();
    final liste = _prises[prise.seanceId]!;
    final i = liste.indexWhere((p) => p.id == prise.id);
    liste[i] = prise.copyWith(statut: StatutPrise.chargee);
  }
}
