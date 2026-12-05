import 'dart:async';
import 'dart:math';

import 'package:camera/camera.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'camera_page.dart';
import 'widgets.dart';

class SeanceDetailPage extends ConsumerStatefulWidget {
  const SeanceDetailPage({super.key, required this.seance});
  final Seance seance;
  @override
  ConsumerState<SeanceDetailPage> createState() => _SeanceDetailPageState();
}

class _SeanceDetailPageState extends ConsumerState<SeanceDetailPage> {
  String _recherche = '';
  bool _seulementAFaire = false;
  bool _suivre = false;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    // Le recadrage est fait en arrière-plan : on recharge les prises (6.3) tant qu'une
    // photo est « en traitement » ou en attente d'envoi.
    _timer = Timer.periodic(const Duration(seconds: 4), (_) {
      if (_suivre && mounted) ref.invalidate(prisesProvider(widget.seance.id));
    });
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> _photographier(PrisePhoto p) async {
    final XFile? photo = await Navigator.push<XFile>(
        context, MaterialPageRoute(builder: (_) => CameraPage(prise: p)));
    if (photo == null) return;
    await ref.read(uploadQueueProvider.notifier).ajouter(
        eleveId: p.eleveId,
        etablissementId: widget.seance.etablissementId,
        seanceId: widget.seance.id,
        nomEleve: p.nomEleve,
        cheminSource: photo.path);
  }

  String _initiales(String nom) {
    final mots = nom.trim().split(RegExp(r'\s+')).where((m) => m.isNotEmpty).toList();
    if (mots.isEmpty) return '?';
    return (mots.first[0] + (mots.length > 1 ? mots.last[0] : '')).toUpperCase();
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final se = widget.seance;
    final prises = ref.watch(prisesProvider(se.id));
    final file = ref.watch(uploadQueueProvider);
    final enFile = file.map((e) => e.eleveId).toSet();
    final classe = libelleClasse(ref, se.etablissementId, se.classeId);
    final suivant = prises.valueOrNull
        ?.where((p) => p.statut.peutPhotographier && !enFile.contains(p.eleveId))
        .firstOrNull;

    return Scaffold(
      appBar: AppBar(title: Text(s.classe(classe))),
      floatingActionButton: suivant == null
          ? null
          : FloatingActionButton.extended(
              onPressed: () => _photographier(suivant),
              icon: const Icon(Icons.photo_camera),
              label: Text(s.fabNextStudent),
            ),
      body: prises.when(
        loading: () => const SkeletonList(),
        error: (e, _) => ErreurVue(erreur: e, onRetry: () => ref.invalidate(prisesProvider(se.id))),
        data: (liste) {
          _suivre = enFile.isNotEmpty || liste.any((p) => p.statut == StatutPrise.chargee);
          final faites = liste
              .where((p) => !p.statut.peutPhotographier || enFile.contains(p.eleveId))
              .length;
          final fini = liste.isNotEmpty && faites == liste.length;
          final comptes = {
            for (final st in StatutPrise.values) st: liste.where((p) => p.statut == st).length
          };
          final visibles = liste.where((p) {
            if (_seulementAFaire && !p.statut.peutPhotographier) return false;
            return p.nomEleve.toLowerCase().contains(_recherche.toLowerCase());
          }).toList();
          return RefreshIndicator(
            onRefresh: () async => ref.refresh(prisesProvider(se.id).future),
            child: ListView(
              physics: const AlwaysScrollableScrollPhysics(),
              padding: const EdgeInsets.only(bottom: 96),
              children: [
                Container(
                  margin: const EdgeInsets.fromLTRB(16, 4, 16, 8),
                  padding: const EdgeInsets.all(18),
                  decoration: BoxDecoration(
                      gradient: Brand.gradient, borderRadius: BorderRadius.circular(24)),
                  child: Row(children: [
                    SizedBox(
                      width: 72,
                      height: 72,
                      child: Stack(alignment: Alignment.center, children: [
                        SizedBox.expand(
                          child: TweenAnimationBuilder<double>(
                            tween: Tween(begin: 0, end: liste.isEmpty ? 0 : faites / liste.length),
                            duration: const Duration(milliseconds: 600),
                            builder: (_, v, __) => CircularProgressIndicator(
                                value: v,
                                strokeWidth: 8,
                                color: Brand.or,
                                backgroundColor: Colors.white24),
                          ),
                        ),
                        Text(liste.isEmpty ? '0%' : '${(faites * 100 / liste.length).round()}%',
                            style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w800)),
                      ]),
                    ),
                    const SizedBox(width: 18),
                    Expanded(
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text(fini ? s.allDone : s.shotCount(faites, liste.length),
                            style: const TextStyle(
                                color: Colors.white, fontSize: 16, fontWeight: FontWeight.w700)),
                        const SizedBox(height: 8),
                        Wrap(spacing: 6, runSpacing: 0, children: [
                          for (final e in comptes.entries)
                            if (e.value > 0) chipStatutPrise(context, e.key, nombre: e.value),
                        ]),
                      ]),
                    ),
                  ]),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(16, 4, 16, 8),
                  child: Row(children: [
                    Expanded(
                      child: TextField(
                        decoration: InputDecoration(
                          prefixIcon: const Icon(Icons.search),
                          hintText: s.searchStudent,
                          filled: true,
                          contentPadding: EdgeInsets.zero,
                          border: OutlineInputBorder(
                              borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
                        ),
                        onChanged: (v) => setState(() => _recherche = v),
                      ),
                    ),
                    const SizedBox(width: 8),
                    FilterChip(
                      label: Text(s.filterToShoot),
                      selected: _seulementAFaire,
                      onSelected: (v) => setState(() => _seulementAFaire = v),
                    ),
                  ]),
                ),
                for (var i = 0; i < visibles.length; i++)
                  Builder(builder: (_) {
                    final p = visibles[i];
                    final attente = enFile.contains(p.eleveId);
                    final refus = file.where((e) => e.eleveId == p.eleveId && e.definitif);
                    final peut = p.statut.peutPhotographier;
                    final couleur = attente ? Brand.prune : p.statut.couleur;
                    return FadeSlideIn(
                      delaiMs: min(i, 8) * 30,
                      child: AppCard(
                        margin: const EdgeInsets.fromLTRB(16, 4, 16, 4),
                        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
                        onTap: peut ? () => _photographier(p) : null,
                        child: Row(children: [
                          CircleAvatar(
                            backgroundColor: couleur.withOpacity(0.15),
                            child: Text(_initiales(p.nomEleve),
                                style: TextStyle(color: couleur, fontWeight: FontWeight.w700)),
                          ),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                              Text(p.nomEleve, style: const TextStyle(fontWeight: FontWeight.w600)),
                              Text(
                                refus.isNotEmpty
                                    ? s.photoRefused(s.erreurApi(refus.first.erreur!))
                                    : attente
                                        ? s.waitingUpload
                                        : p.statut == StatutPrise.rejetee
                                            ? s.rejectedReason(p.motifRejet)
                                            : s.statutPrise(p.statut),
                                style: TextStyle(color: couleur, fontSize: 13),
                              ),
                            ]),
                          ),
                          Icon(
                            attente
                                ? Icons.cloud_upload_outlined
                                : peut
                                    ? Icons.photo_camera_outlined
                                    : Icons.check_circle,
                            color: couleur,
                          ),
                        ]),
                      ),
                    );
                  }),
              ],
            ),
          );
        },
      ),
    );
  }
}
