import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'config.dart';
import 'data/auth_repository.dart';
import 'data/shooting_repository.dart';
import 'models.dart';

final connecteProvider = StateProvider<bool>((_) => false);

final authRepoProvider = Provider<AuthRepository>((_) =>
    Config.useMock ? MockAuthRepository() : KeycloakAuthRepository());

final dioProvider = Provider<Dio>((ref) {
  final auth = ref.watch(authRepoProvider);
  final dio = Dio(BaseOptions(
      baseUrl: Config.apiBase, connectTimeout: const Duration(seconds: 10)));
  dio.interceptors.add(InterceptorsWrapper(onRequest: (o, h) async {
    final t = await auth.accessToken();
    if (t != null) o.headers['Authorization'] = 'Bearer $t';
    h.next(o);
  }));
  return dio;
});

final shootingRepoProvider = Provider<ShootingRepository>((ref) =>
    Config.useMock
        ? MockShootingRepository()
        : HttpShootingRepository(ref.watch(dioProvider)));

final seancesProvider = FutureProvider.autoDispose<List<Seance>>(
    (ref) => ref.watch(shootingRepoProvider).mesSeances());

final prisesProvider = FutureProvider.autoDispose
    .family<List<PrisePhoto>, String>(
        (ref, id) => ref.watch(shootingRepoProvider).prises(id));
