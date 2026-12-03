import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'config.dart';
import 'data/auth_repository.dart';
import 'data/shooting_repository.dart';
import 'data/suivi_repository.dart';
import 'models.dart';
import 'upload_queue.dart';

final connecteProvider = StateProvider<bool>((_) => false);

final authRepoProvider = Provider<AuthRepository>(
    (_) => Config.useMock ? MockAuthRepository() : KeycloakAuthRepository());

final rolesProvider = Provider<Set<String>>((ref) {
  ref.watch(connecteProvider);
  return ref.read(authRepoProvider).roles;
});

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

final shootingRepoProvider = Provider<ShootingRepository>((ref) => Config.useMock
    ? MockShootingRepository()
    : HttpShootingRepository(ref.watch(dioProvider)));

final lotRepoProvider = Provider<LotRepository>((ref) =>
    Config.useMock ? MockLotRepository() : HttpLotRepository(ref.watch(dioProvider)));

final importRepoProvider = Provider<ImportRepository>((ref) =>
    Config.useMock ? MockImportRepository() : HttpImportRepository(ref.watch(dioProvider)));

final uploadQueueProvider = StateNotifierProvider<UploadQueue, List<EnvoiEnAttente>>(
    (ref) => UploadQueue(ref.watch(shootingRepoProvider),
        onTermine: () => ref.invalidate(prisesProvider)));

final seancesProvider = FutureProvider.autoDispose<List<Seance>>(
    (ref) => ref.watch(shootingRepoProvider).mesSeances());

final prisesProvider = FutureProvider.autoDispose.family<List<PrisePhoto>, String>(
    (ref, id) => ref.watch(shootingRepoProvider).prises(id));

final aValiderProvider = FutureProvider.autoDispose<List<PrisePhoto>>(
    (ref) => ref.watch(shootingRepoProvider).aValider());

/// Suivi des lots : rafraîchi toutes les 5 s tant que l'écran est visible.
final lotsProvider = StreamProvider.autoDispose<List<Lot>>((ref) async* {
  final repo = ref.watch(lotRepoProvider);
  while (true) {
    yield await repo.lots();
    await Future<void>.delayed(const Duration(seconds: 5));
  }
});
