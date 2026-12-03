import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:math';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:path_provider/path_provider.dart';

import 'data/shooting_repository.dart';

class EnvoiEnAttente {
  final String id, eleveId, chemin;
  final String? seanceId, erreur;
  final int tentatives;
  const EnvoiEnAttente({
    required this.id,
    required this.eleveId,
    required this.chemin,
    this.seanceId,
    this.tentatives = 0,
    this.erreur,
  });

  EnvoiEnAttente echec(String e) => EnvoiEnAttente(
      id: id,
      eleveId: eleveId,
      chemin: chemin,
      seanceId: seanceId,
      tentatives: tentatives + 1,
      erreur: e);

  Map<String, dynamic> toJson() => {
        'id': id,
        'eleveId': eleveId,
        'chemin': chemin,
        'seanceId': seanceId,
        'tentatives': tentatives,
        'erreur': erreur,
      };

  factory EnvoiEnAttente.fromJson(Map<String, dynamic> j) => EnvoiEnAttente(
        id: j['id'] as String,
        eleveId: j['eleveId'] as String,
        chemin: j['chemin'] as String,
        seanceId: j['seanceId'] as String?,
        tentatives: j['tentatives'] as int? ?? 0,
        erreur: j['erreur'] as String?,
      );
}

/// File d'envoi persistante : la photo est copiée dans le stockage de l'app, puis envoyée
/// en arrière-plan (reprise au retour du réseau, relance avec délai croissant).
/// Chaque envoi porte une clé d'idempotence = id de l'entrée (évite les doublons en cas de retry).
class UploadQueue extends StateNotifier<List<EnvoiEnAttente>> {
  UploadQueue(this._repo, {this.onTermine}) : super(const []) {
    _init();
  }

  final ShootingRepository _repo;
  final void Function()? onTermine;
  Directory? _dir;
  bool _enCours = false;
  Timer? _timer;
  StreamSubscription<List<ConnectivityResult>>? _sub;

  File get _index => File('${_dir!.path}/queue.json');

  Future<void> _init() async {
    _dir = Directory('${(await getApplicationDocumentsDirectory()).path}/envois')
      ..createSync(recursive: true);
    if (_index.existsSync()) {
      final l = jsonDecode(await _index.readAsString()) as List;
      if (!mounted) return;
      state = [for (final e in l) EnvoiEnAttente.fromJson(e as Map<String, dynamic>)];
    }
    _sub = Connectivity().onConnectivityChanged.listen((r) {
      if (!r.contains(ConnectivityResult.none)) vider();
    });
    vider();
  }

  Future<void> _sauver() =>
      _index.writeAsString(jsonEncode(state.map((e) => e.toJson()).toList()));

  Future<void> ajouter(
      {required String eleveId, String? seanceId, required String cheminSource}) async {
    while (_dir == null) {
      await Future<void>.delayed(const Duration(milliseconds: 50));
    }
    final id = '${DateTime.now().microsecondsSinceEpoch}-${Random().nextInt(1 << 32)}';
    final copie = '${_dir!.path}/$id.jpg';
    await File(cheminSource).copy(copie);
    // Une nouvelle photo remplace une éventuelle photo en attente pour le même élève.
    for (final ancien in state.where((e) => e.eleveId == eleveId)) {
      final f = File(ancien.chemin);
      if (f.existsSync()) f.deleteSync();
    }
    state = [
      ...state.where((e) => e.eleveId != eleveId),
      EnvoiEnAttente(id: id, eleveId: eleveId, seanceId: seanceId, chemin: copie),
    ];
    await _sauver();
    vider();
  }

  Future<void> vider() async {
    if (_enCours || _dir == null) return;
    _enCours = true;
    _timer?.cancel();
    try {
      while (mounted && state.isNotEmpty) {
        final e = state.first;
        try {
          await _repo.envoyerPhoto(
              eleveId: e.eleveId, seanceId: e.seanceId, chemin: e.chemin, cle: e.id);
          final f = File(e.chemin);
          if (f.existsSync()) f.deleteSync();
          if (!mounted) return;
          state = state.sublist(1);
          await _sauver();
          onTermine?.call();
        } catch (err) {
          if (!mounted) return;
          state = [e.echec('$err'), ...state.sublist(1)];
          await _sauver();
          _timer = Timer(Duration(seconds: min(300, 5 << min(e.tentatives, 6))), vider);
          break;
        }
      }
    } finally {
      _enCours = false;
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    _sub?.cancel();
    super.dispose();
  }
}
