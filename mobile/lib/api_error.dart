import 'dart:convert';

import 'package:dio/dio.dart';

/// Erreur d'API décodée (ProblemDetail RFC 7807 de la gateway), indépendante de la langue.
/// Le texte affiché est produit par `S.erreurApi` (voir l10n/strings.dart).
class ErreurApi {
  /// Code HTTP, null si le serveur n'a pas répondu, -1 si l'erreur n'est pas réseau.
  final int? code;
  final String? detail;
  final bool delai; // délai dépassé
  const ErreurApi({this.code, this.detail, this.delai = false});

  Map<String, dynamic> toJson() => {'code': code, 'detail': detail, 'delai': delai};
  factory ErreurApi.fromJson(Map<String, dynamic> j) => ErreurApi(
      code: j['code'] as int?, detail: j['detail'] as String?, delai: j['delai'] as bool? ?? false);
}

ErreurApi analyserErreur(Object e) {
  if (e is! DioException) return const ErreurApi(code: -1);
  var data = e.response?.data;
  // Selon le type de contenu (application/problem+json), le corps peut arriver non décodé.
  if (data is String && data.isNotEmpty) {
    try {
      data = jsonDecode(data);
    } catch (_) {}
  }
  return ErreurApi(
    code: e.response?.statusCode,
    detail: data is Map && data['detail'] is String ? data['detail'] as String : null,
    delai: e.type == DioExceptionType.connectionTimeout ||
        e.type == DioExceptionType.sendTimeout ||
        e.type == DioExceptionType.receiveTimeout,
  );
}

/// Une photo refusée pour une raison propre au fichier ou aux droits (400, 403, 413)
/// ne sera jamais acceptée en la renvoyant telle quelle.
bool estRefusDefinitif(Object e) =>
    e is DioException && const {400, 403, 413}.contains(e.response?.statusCode);
