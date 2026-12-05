import 'package:dio/dio.dart';

import '../models.dart';

abstract class ShootingRepository {
  /// Séances du photographe connecté (GET /seances sans paramètre).
  Future<List<Seance>> mesSeances();
  Future<List<PrisePhoto>> prises(String seanceId);
  Future<List<PrisePhoto>> aValider({String? classeId});
  Future<Avancement> avancement(String classeId);
  Future<void> envoyerPhoto({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    required String chemin,
  });
  Future<void> valider(String priseId);
  Future<void> rejeter(String priseId, String motif);
}

/// Appels réels via la gateway (routes de API-front.md, sections 6 et 7).
class HttpShootingRepository implements ShootingRepository {
  HttpShootingRepository(this._dio);
  final Dio _dio;

  Future<List<T>> _liste<T>(String url, T Function(Map<String, dynamic>) f,
      {Map<String, dynamic>? params}) async {
    final r = await _dio.get<List<dynamic>>(url, queryParameters: params);
    return r.data!.map((e) => f(e as Map<String, dynamic>)).toList();
  }

  @override
  Future<List<Seance>> mesSeances() =>
      _liste('/api/shooting/v1/seances', Seance.fromJson);

  @override
  Future<List<PrisePhoto>> prises(String seanceId) =>
      _liste('/api/shooting/v1/seances/$seanceId/prises', PrisePhoto.fromJson);

  @override
  Future<List<PrisePhoto>> aValider({String? classeId}) =>
      _liste('/api/shooting/v1/prises', PrisePhoto.fromJson,
          params: {'statut': 'A_VALIDER', if (classeId != null) 'classeId': classeId});

  @override
  Future<Avancement> avancement(String classeId) async {
    final r = await _dio
        .get<Map<String, dynamic>>('/api/shooting/v1/classes/$classeId/avancement');
    return Avancement.fromJson(r.data!);
  }

  /// POST /api/image/v1/photos : 202 attendu, recadrage 3:4 fait ensuite côté serveur.
  @override
  Future<void> envoyerPhoto({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    required String chemin,
  }) async {
    final form = FormData.fromMap({
      'eleveId': eleveId,
      'etablissementId': etablissementId,
      if (seanceId != null) 'seanceId': seanceId,
      'fichier': await MultipartFile.fromFile(chemin,
          filename: 'photo.jpg', contentType: DioMediaType('image', 'jpeg')),
    });
    await _dio.post('/api/image/v1/photos', data: form);
  }

  @override
  Future<void> valider(String priseId) => _dio.post(
      '/api/shooting/v1/prises/$priseId/validation',
      data: {'decision': 'VALIDER'});

  @override
  Future<void> rejeter(String priseId, String motif) => _dio.post(
      '/api/shooting/v1/prises/$priseId/validation',
      data: {'decision': 'REJETER', 'motif': motif});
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
        photographeId: 'ph1',
        datePrevue: DateTime.now(),
        statut: StatutSeance.planifiee),
    Seance(
        id: 's2',
        etablissementId: 'e1',
        classeId: 'c2',
        photographeId: 'ph1',
        datePrevue: DateTime.now().add(const Duration(days: 2)),
        statut: StatutSeance.planifiee),
  ];

  late final Map<String, List<PrisePhoto>> _prises = {
    for (final s in _seances)
      s.id: [
        for (var i = 0; i < _noms.length; i++)
          PrisePhoto(
            id: '${s.id}-p$i',
            eleveId: '${s.id}-el$i',
            classeId: s.classeId,
            nomEleve: _noms[i],
            imageId: i == 3 ? 'img-${s.id}-el$i' : null,
            statut: i == 2
                ? StatutPrise.rejetee
                : i == 3
                    ? StatutPrise.aValider
                    : StatutPrise.enAttente,
            motifRejet: i == 2 ? 'photo floue' : null,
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
  Future<List<PrisePhoto>> aValider({String? classeId}) async {
    await _latence();
    return [
      for (final l in _prises.values)
        ...l.where((p) =>
            p.statut == StatutPrise.aValider && (classeId == null || p.classeId == classeId))
    ];
  }

  @override
  Future<Avancement> avancement(String classeId) async {
    await _latence();
    final l = [
      for (final v in _prises.values) ...v.where((p) => p.classeId == classeId)
    ];
    final par = {
      for (final s in StatutPrise.values) s: l.where((p) => p.statut == s).length
    };
    final valides = par[StatutPrise.validee]!;
    return Avancement(
        classeId: classeId,
        parStatut: par,
        total: l.length,
        pourcentageValide: l.isEmpty ? 0 : (valides * 100 / l.length).round());
  }

  @override
  Future<void> envoyerPhoto({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    required String chemin,
  }) async {
    await _latence();
    _maj((p) => p.eleveId == eleveId,
        (p) => p.copyWith(statut: StatutPrise.aValider, imageId: 'img-$eleveId'));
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
