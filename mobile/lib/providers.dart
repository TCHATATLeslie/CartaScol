import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'config.dart';
import 'data/auth_repository.dart';
import 'data/etablissement_repository.dart';
import 'data/image_repository.dart';
import 'data/shooting_repository.dart';
import 'models.dart';
import 'settings.dart';
import 'upload_queue.dart';

final connecteProvider = StateProvider<bool>((_) => false);

final authRepoProvider = Provider<AuthRepository>(
    (_) => Config.useMock ? MockAuthRepository() : KeycloakAuthRepository());

final rolesProvider = Provider<Set<String>>((ref) {
  ref.watch(connecteProvider);
  return ref.read(authRepoProvider).roles;
});

/// Client HTTP vers la gateway uniquement (jamais directement vers les ports 8081-8087).
/// Un 401 renvoyé par la gateway (jeton expiré ou invalide) ramène à l'écran de connexion.
final dioProvider = Provider<Dio>((ref) {
  final auth = ref.watch(authRepoProvider);
  final dio = Dio(BaseOptions(
    baseUrl: Config.apiBase,
    connectTimeout: const Duration(seconds: 10),
    sendTimeout: const Duration(seconds: 60),
    receiveTimeout: const Duration(seconds: 30),
  ));
  dio.interceptors.add(InterceptorsWrapper(
    onRequest: (o, h) async {
      final t = await auth.accessToken();
      if (t != null) o.headers['Authorization'] = 'Bearer $t';
      h.next(o);
    },
    onError: (err, h) async {
      if (err.response?.statusCode == 401) {
        await auth.logout();
        ref.read(connecteProvider.notifier).state = false;
      }
      h.next(err);
    },
  ));
  return dio;
});

final shootingRepoProvider = Provider<ShootingRepository>((ref) => Config.useMock
    ? MockShootingRepository()
    : HttpShootingRepository(ref.watch(dioProvider)));

final imageRepoProvider = Provider<ImageRepository>((ref) =>
    Config.useMock ? MockImageRepository() : HttpImageRepository(ref.watch(dioProvider)));

final etablissementRepoProvider = Provider<EtablissementRepository>((ref) =>
    Config.useMock
        ? MockEtablissementRepository()
        : HttpEtablissementRepository(ref.watch(dioProvider)));

final lotRepoProvider = Provider<LotRepository>((ref) =>
    Config.useMock ? MockLotRepository() : HttpLotRepository(ref.watch(dioProvider)));

final importRepoProvider = Provider<ImportRepository>((ref) =>
    Config.useMock ? MockImportRepository() : HttpImportRepository(ref.watch(dioProvider)));

final uploadQueueProvider = StateNotifierProvider<UploadQueue, List<EnvoiEnAttente>>(
    (ref) => UploadQueue(ref.watch(shootingRepoProvider),
        onTermine: () => ref.invalidate(prisesProvider)));

// --- Établissements et classes ---

final etablissementsProvider = FutureProvider.autoDispose<List<Etablissement>>(
    (ref) => ref.watch(etablissementRepoProvider).etablissements());

final classesProvider = FutureProvider.autoDispose.family<List<Classe>, String>(
    (ref, etablissementId) => ref.watch(etablissementRepoProvider).classes(etablissementId));

/// Établissement choisi dans les écrans gestionnaire (Import, Avancement, Lots).
final etablissementChoisiProvider = StateProvider<String?>((_) => null);

/// Libellé de la classe (« 6e A »), ou null tant que les classes ne sont pas chargées.
String? libelleClasse(WidgetRef ref, String etablissementId, String classeId) {
  final classes = ref.watch(classesProvider(etablissementId)).valueOrNull;
  if (classes == null) return null;
  for (final c in classes) {
    if (c.id == classeId) return c.libelle;
  }
  return null;
}

// --- Séances et photos ---

final seancesProvider = FutureProvider.autoDispose<List<Seance>>(
    (ref) => ref.watch(shootingRepoProvider).mesSeances());

final prisesProvider = FutureProvider.autoDispose.family<List<PrisePhoto>, String>(
    (ref, id) => ref.watch(shootingRepoProvider).prises(id));

final aValiderProvider = FutureProvider.autoDispose<List<PrisePhoto>>(
    (ref) => ref.watch(shootingRepoProvider).aValider());

final avancementProvider = FutureProvider.autoDispose.family<Avancement, String>(
    (ref, classeId) => ref.watch(shootingRepoProvider).avancement(classeId));

final infoImageProvider = FutureProvider.autoDispose.family<InfoImage, String>(
    (ref, imageId) => ref.watch(imageRepoProvider).info(imageId));

final photoTraiteeProvider = FutureProvider.autoDispose.family<Uint8List?, String>(
    (ref, imageId) => ref.watch(imageRepoProvider).traitee(imageId));

/// Suivi des lots d'un établissement : rappel toutes les 3 s tant qu'un lot est
/// EN_ATTENTE ou EN_COURS (pas de notification temps réel), sinon toutes les 15 s.
final lotsProvider =
    StreamProvider.autoDispose.family<List<Lot>, String>((ref, etablissementId) async* {
  final repo = ref.watch(lotRepoProvider);
  while (true) {
    final lots = await repo.lots(etablissementId);
    yield lots;
    final actif = lots.any((l) => l.statut.actif);
    await Future<void>.delayed(Duration(seconds: actif ? 3 : 15));
  }
});

/// Accès au notifier des préférences (langue, thème, onboarding).
final settingsNotifier = Provider<SettingsNotifier>((ref) => ref.read(settingsProvider.notifier));
