import 'dart:async';
import 'dart:convert';
import 'dart:io';
import 'dart:math';

import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:path_provider/path_provider.dart';

import 'api_error.dart';
import 'data/shooting_repository.dart';

class EnvoiEnAttente {
  final String id, eleveId, etablissementId, chemin;
  final String? seanceId, nomEleve;
  final ErreurApi? erreur;
  final int tentatives;

  /// Refusé par le serveur (400, 403, 413) : inutile de réessayer, la photo est à reprendre.
  final bool definitif;

  const EnvoiEnAttente({
    required this.id,
    required this.eleveId,
    required this.etablissementId,
    required this.chemin,
    this.seanceId,
    this.nomEleve,
    this.tentatives = 0,
    this.erreur,
    this.definitif = false,
  });

  EnvoiEnAttente echec(ErreurApi e, {bool definitif = false}) => EnvoiEnAttente(
      id: id,
      eleveId: eleveId,
      etablissementId: etablissementId,
      chemin: chemin,
      seanceId: seanceId,
      nomEleve: nomEleve,
      tentatives: tentatives + 1,
      erreur: e,
      definitif: definitif);

  Map<String, dynamic> toJson() => {
        'id': id,
        'eleveId': eleveId,
        'etablissementId': etablissementId,
        'chemin': chemin,
        'seanceId': seanceId,
        'nomEleve': nomEleve,
        'tentatives': tentatives,
        'erreur': erreur?.toJson(),
        'definitif': definitif,
      };

  factory EnvoiEnAttente.fromJson(Map<String, dynamic> j) => EnvoiEnAttente(
        id: j['id'] as String,
        eleveId: j['eleveId'] as String,
        etablissementId: j['etablissementId'] as String? ?? '',
        chemin: j['chemin'] as String,
        seanceId: j['seanceId'] as String?,
        nomEleve: j['nomEleve'] as String?,
        tentatives: j['tentatives'] as int? ?? 0,
        erreur: j['erreur'] is Map<String, dynamic>
            ? ErreurApi.fromJson(j['erreur'] as Map<String, dynamic>)
            : null,
        definitif: j['definitif'] as bool? ?? false,
      );
}

/// File d'envoi persistante : la photo est copiée dans le stockage de l'app, puis envoyée
/// en arrière-plan à POST /api/image/v1/photos (reprise au retour du réseau, relance avec
/// délai croissant). Les refus définitifs du serveur restent visibles dans la file.
class UploadQueue extends StateNotifier<List<EnvoiEnAttente>> {
  /// `dossier` et `surveillerReseau` servent aux tests ; en production, la file vit dans le
  /// dossier de l'application et reprend les envois au retour du réseau.
  UploadQueue(this._repo, {this.onTermine, Directory? dossier, bool surveillerReseau = true})
      : _dossierInjecte = dossier,
        _surveiller = surveillerReseau,
        super(const []) {
    _init();
  }

  final ShootingRepository _repo;
  final Directory? _dossierInjecte;
  final bool _surveiller;
  final void Function()? onTermine;
  Directory? _dir;
  bool _enCours = false;
  Timer? _timer;
  StreamSubscription<List<ConnectivityResult>>? _sub;

  File get _index => File('${_dir!.path}/queue.json');

  Future<void> _init() async {
    final base = _dossierInjecte ??
        Directory('${(await getApplicationDocumentsDirectory()).path}/envois');
    base.createSync(recursive: true);
    _dir = base;
    if (_index.existsSync()) {
      final l = jsonDecode(_index.readAsStringSync()) as List;
      if (!mounted) return;
      // Les anciennes entrées sans établissement ne peuvent plus être envoyées.
      state = [
        for (final e in l) EnvoiEnAttente.fromJson(e as Map<String, dynamic>)
      ].where((e) => e.etablissementId.isNotEmpty).toList();
    }
    if (_surveiller) {
      _sub = Connectivity().onConnectivityChanged.listen((r) {
        if (!r.contains(ConnectivityResult.none)) vider();
      });
    }
    vider();
  }

  Future<void> _sauver() async =>
      _index.writeAsStringSync(jsonEncode(state.map((e) => e.toJson()).toList()));

  void _supprimerFichier(String chemin) {
    final f = File(chemin);
    if (f.existsSync()) f.deleteSync();
  }

  Future<void> ajouter({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    String? nomEleve,
    required String cheminSource,
  }) async {
    while (_dir == null) {
      await Future<void>.delayed(const Duration(milliseconds: 50));
    }
    final id = '${DateTime.now().microsecondsSinceEpoch}-${Random().nextInt(1 << 32)}';
    final copie = '${_dir!.path}/$id.jpg';
    await File(cheminSource).copy(copie);
    // Une nouvelle photo remplace une éventuelle photo en attente pour le même élève.
    for (final ancien in state.where((e) => e.eleveId == eleveId)) {
      _supprimerFichier(ancien.chemin);
    }
    state = [
      ...state.where((e) => e.eleveId != eleveId),
      EnvoiEnAttente(
          id: id,
          eleveId: eleveId,
          etablissementId: etablissementId,
          seanceId: seanceId,
          nomEleve: nomEleve,
          chemin: copie),
    ];
    await _sauver();
    vider();
  }

  /// Retire une entrée (typiquement un refus définitif) et sa photo.
  Future<void> supprimer(String id) async {
    for (final e in state.where((e) => e.id == id)) {
      _supprimerFichier(e.chemin);
    }
    state = state.where((e) => e.id != id).toList();
    await _sauver();
  }

  Future<void> vider() async {
    if (_enCours || _dir == null) return;
    _enCours = true;
    _timer?.cancel();
    try {
      while (mounted) {
        final i = state.indexWhere((e) => !e.definitif);
        if (i < 0) break;
        final e = state[i];
        try {
          await _repo.envoyerPhoto(
              eleveId: e.eleveId,
              etablissementId: e.etablissementId,
              seanceId: e.seanceId,
              chemin: e.chemin);
          _supprimerFichier(e.chemin);
          if (!mounted) return;
          state = [
            for (var k = 0; k < state.length; k++)
              if (state[k].id != e.id) state[k]
          ];
          await _sauver();
          onTermine?.call();
        } catch (err) {
          if (!mounted) return;
          final definitif = estRefusDefinitif(err);
          state = [
            for (final x in state)
              if (x.id == e.id) x.echec(analyserErreur(err), definitif: definitif) else x
          ];
          await _sauver();
          if (definitif) continue; // on passe à la photo suivante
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
