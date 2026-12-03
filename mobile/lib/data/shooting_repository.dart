import 'package:dio/dio.dart';

import '../models.dart';

abstract class ShootingRepository {
  Future<List<Seance>> mesSeances();
  Future<List<PrisePhoto>> prises(String seanceId);
  Future<List<PrisePhoto>> aValider();
  Future<void> envoyerPhoto(
      {required String eleveId, String? seanceId, required String chemin, required String cle});
  Future<void> valider(String priseId);
  Future<void> rejeter(String priseId, String motif);
}

/// Appels réels via la gateway. ROUTES HYPOTHÉTIQUES : à confirmer avec le backend.
class HttpShootingRepository implements ShootingRepository {
  HttpShootingRepository(this._dio);
  final Dio _dio;

  Future<List<T>> _liste<T>(String url, T Function(Map<String, dynamic>) f) async {
    final r = await _dio.get<List<dynamic>>(url);
    return r.data!.map((e) => f(e as Map<String, dynamic>)).toList();
  }

  @override
  Future<List<Seance>> mesSeances() => _liste('/api/shooting/v1/seances/mes', Seance.fromJson);

  @override
  Future<List<PrisePhoto>> prises(String seanceId) =>
      _liste('/api/shooting/v1/seances/$seanceId/prises', PrisePhoto.fromJson);

  @override
  Future<List<PrisePhoto>> aValider() =>
      _liste('/api/shooting/v1/prises?statut=A_VALIDER', PrisePhoto.fromJson);

  @override
  Future<void> envoyerPhoto(
      {required String eleveId, String? seanceId, required String chemin, required String cle}) async {
    final form = FormData.fromMap({
      'eleveId': eleveId,
      if (seanceId != null) 'seanceId': seanceId,
      'fichier': await MultipartFile.fromFile(chemin, filename: 'photo.jpg'),
    });
    await _dio.post('/api/image/v1/images',
        data: form, options: Options(headers: {'Idempotency-Key': cle}));
  }

  @override
  Future<void> valider(String priseId) =>
      _dio.post('/api/shooting/v1/prises/$priseId/validation');

  @override
  Future<void> rejeter(String priseId, String motif) =>
      _dio.post('/api/shooting/v1/prises/$priseId/rejet', data: {'motif': motif});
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
            statut: i == 2
                ? StatutPrise.rejetee
                : i == 3
                    ? StatutPrise.aValider
                    : StatutPrise.enAttente,
            motifRejet: i == 2 ? 'Photo floue' : null,
            scoreQualite: i == 3 ? 0.87 : null,
          ),
      ],
  };

  Future<void> _latence() => Future<void>.delayed(const Duration(milliseconds: 500));

  void _maj(bool Function(PrisePhoto) cible, PrisePhoto Function(PrisePhoto) f) {
    for (final l in _prises.values) {
      for (var i = 0; i < l.length; i++) {
        if (cible(l[i])) l[i] = f(l[i]);
      }
    }
  }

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
  Future<List<PrisePhoto>> aValider() async {
    await _latence();
    return [
      for (final l in _prises.values) ...l.where((p) => p.statut == StatutPrise.aValider)
    ];
  }

  @override
  Future<void> envoyerPhoto(
      {required String eleveId, String? seanceId, required String chemin, required String cle}) async {
    await _latence();
    _maj((p) => p.eleveId == eleveId, (p) => p.copyWith(statut: StatutPrise.aValider));
  }

  @override
  Future<void> valider(String priseId) async {
    await _latence();
    _maj((p) => p.id == priseId, (p) => p.copyWith(statut: StatutPrise.validee));
  }

  @override
  Future<void> rejeter(String priseId, String motif) async {
    await _latence();
    _maj((p) => p.id == priseId,
        (p) => p.copyWith(statut: StatutPrise.rejetee, motifRejet: motif));
  }
}
