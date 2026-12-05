import 'dart:convert';
import 'dart:typed_data';

import 'package:dio/dio.dart';

/// Faux serveur : enregistre les requêtes envoyées par Dio et renvoie la réponse fournie.
/// Permet de vérifier, sans réseau, que chaque appel respecte API-front.md
/// (méthode, chemin, paramètres, corps).
class FauxServeur implements HttpClientAdapter {
  FauxServeur(this._repondre);
  final ResponseBody Function(RequestOptions) _repondre;
  final List<RequestOptions> requetes = [];

  RequestOptions get derniere => requetes.last;

  @override
  Future<ResponseBody> fetch(RequestOptions options, Stream<Uint8List>? requestStream,
      Future<void>? cancelFuture) async {
    requetes.add(options);
    return _repondre(options);
  }

  @override
  void close({bool force = false}) {}
}

Dio dioDe(FauxServeur serveur) =>
    Dio(BaseOptions(baseUrl: 'http://gateway.test'))..httpClientAdapter = serveur;

ResponseBody reponseJson(Object? corps, {int statut = 200}) =>
    ResponseBody.fromString(jsonEncode(corps), statut, headers: {
      Headers.contentTypeHeader: ['application/json'],
    });

/// Erreur au format ProblemDetail (RFC 7807), comme la gateway la renvoie.
ResponseBody reponseProbleme(int statut, {String? detail, String? champ}) =>
    ResponseBody.fromString(
        jsonEncode({
          'type': 'about:blank',
          'status': statut,
          'detail': detail,
          if (champ != null) 'champ': champ,
        }),
        statut,
        headers: {
          Headers.contentTypeHeader: ['application/problem+json'],
        });

ResponseBody reponseOctets(List<int> octets, {int statut = 200, String type = 'application/octet-stream'}) =>
    ResponseBody.fromBytes(octets, statut, headers: {
      Headers.contentTypeHeader: [type],
    });

DioException erreurHttp(int code, {String? detail}) {
  final ro = RequestOptions(path: '/x');
  return DioException(
      requestOptions: ro,
      type: DioExceptionType.badResponse,
      response: Response(
          requestOptions: ro,
          statusCode: code,
          data: detail == null ? null : {'detail': detail}));
}

DioException erreurReseau() => DioException(
    requestOptions: RequestOptions(path: '/x'), type: DioExceptionType.connectionError);
