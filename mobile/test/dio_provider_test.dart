// Le client HTTP partagé : jeton Bearer sur chaque appel, retour à la connexion sur 401,
// et uniquement la gateway (jamais les ports directs des services).
import 'package:cartascol_mobile/config.dart';
import 'package:cartascol_mobile/providers.dart';
import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';
import 'support/http_factice.dart';

void main() {
  ProviderContainer conteneur(AuthFactice auth) {
    final c = ProviderContainer(overrides: [authRepoProvider.overrideWithValue(auth)]);
    addTearDown(c.dispose);
    return c;
  }

  test('la base est la gateway (port 8080 par défaut), pas un service direct', () {
    final dio = conteneur(AuthFactice()).read(dioProvider);
    expect(dio.options.baseUrl, Config.apiBase);
    expect(Config.apiBase, isNot(matches(RegExp(r':808[1-7]'))));
  });

  test('chaque requête porte Authorization: Bearer <jeton>', () async {
    final srv = FauxServeur((_) => reponseJson([]));
    final dio = conteneur(AuthFactice(jeton: 'jeton-abc')).read(dioProvider)
      ..httpClientAdapter = srv;
    await dio.get<dynamic>('/api/shooting/v1/seances');
    expect(srv.derniere.headers['Authorization'], 'Bearer jeton-abc');
  });

  test('sans jeton, aucun en-tête Authorization', () async {
    final srv = FauxServeur((_) => reponseJson([]));
    final dio = conteneur(AuthFactice(jeton: null)).read(dioProvider)
      ..httpClientAdapter = srv;
    await dio.get<dynamic>('/x');
    expect(srv.derniere.headers.containsKey('Authorization'), isFalse);
  });

  test('401 de la gateway : déconnexion et retour à l\'écran de connexion', () async {
    final auth = AuthFactice();
    final c = conteneur(auth);
    c.read(connecteProvider.notifier).state = true;
    final dio = c.read(dioProvider)
      ..httpClientAdapter = FauxServeur((_) => ResponseBody.fromString('', 401));
    await expectLater(dio.get<dynamic>('/x'), throwsA(isA<DioException>()));
    expect(auth.deconnexions, 1);
    expect(c.read(connecteProvider), isFalse);
  });

  test('403 : pas de déconnexion (rôle insuffisant seulement)', () async {
    final auth = AuthFactice();
    final c = conteneur(auth);
    c.read(connecteProvider.notifier).state = true;
    final dio = c.read(dioProvider)
      ..httpClientAdapter = FauxServeur((_) => reponseProbleme(403));
    await expectLater(dio.get<dynamic>('/x'), throwsA(isA<DioException>()));
    expect(auth.deconnexions, 0);
    expect(c.read(connecteProvider), isTrue);
  });

  test('rolesProvider lit les rôles du dépôt d\'authentification', () {
    final c = conteneur(AuthFactice(roles: {Roles.operateur}));
    expect(c.read(rolesProvider), {Roles.operateur});
  });
}
