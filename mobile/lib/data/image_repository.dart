import 'dart:typed_data';

import 'package:dio/dio.dart';

import '../models.dart';

abstract class ImageRepository {
  /// GET /api/image/v1/images/{id} : statut et score qualité (0 à 1).
  Future<InfoImage> info(String imageId);

  /// GET /api/image/v1/images/{id}/traitee : PNG 600 × 800, ou null tant que le
  /// traitement n'est pas terminé (404). Téléchargé avec le jeton, car Image.network
  /// ne gère pas le rafraîchissement du jeton.
  Future<Uint8List?> traitee(String imageId);
}

class HttpImageRepository implements ImageRepository {
  HttpImageRepository(this._dio);
  final Dio _dio;

  @override
  Future<InfoImage> info(String imageId) async {
    final r = await _dio.get<Map<String, dynamic>>('/api/image/v1/images/$imageId');
    return InfoImage.fromJson(r.data!);
  }

  @override
  Future<Uint8List?> traitee(String imageId) async {
    try {
      final r = await _dio.get<List<int>>('/api/image/v1/images/$imageId/traitee',
          options: Options(responseType: ResponseType.bytes));
      return Uint8List.fromList(r.data!);
    } on DioException catch (e) {
      if (e.response?.statusCode == 404) return null;
      rethrow;
    }
  }
}

class MockImageRepository implements ImageRepository {
  @override
  Future<InfoImage> info(String imageId) async => InfoImage(
      id: imageId, statut: StatutImage.traite, scoreQualite: 0.87, largeur: 600, hauteur: 800);

  @override
  Future<Uint8List?> traitee(String imageId) async => null;
}
