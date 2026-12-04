import 'dart:async';

import 'package:camera/camera.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../providers.dart';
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

  @override
  Widget build(BuildContext context) {
    final s = widget.seance;
    final prises = ref.watch(prisesProvider(s.id));
    final file = ref.watch(uploadQueueProvider);
    final enFile = file.map((e) => e.eleveId).toSet();
    final classe = libelleClasse(ref, s.etablissementId, s.classeId);
    return Scaffold(
      appBar: AppBar(title: Text(classe == null ? 'Séance' : 'Classe $classe')),
      body: prises.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) =>
            ErreurVue(erreur: e, onRetry: () => ref.invalidate(prisesProvider(s.id))),
        data: (liste) {
          _suivre = enFile.isNotEmpty || liste.any((p) => p.statut == StatutPrise.chargee);
          final faites = liste
              .where((p) => !p.statut.peutPhotographier || enFile.contains(p.eleveId))
              .length;
          final comptes = {
            for (final st in StatutPrise.values)
              st: liste.where((p) => p.statut == st).length
          };
          final visibles = liste.where((p) {
            if (_seulementAFaire && !p.statut.peutPhotographier) return false;
            return p.nomEleve.toLowerCase().contains(_recherche.toLowerCase());
          }).toList();
          return Column(children: [
            LinearProgressIndicator(value: liste.isEmpty ? 0 : faites / liste.length),
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 8, 12, 0),
              child: Align(
                  alignment: Alignment.centerLeft,
                  child: Text('$faites / ${liste.length} élèves photographiés')),
            ),
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 4, 12, 0),
              child: Wrap(spacing: 6, children: [
                for (final e in comptes.entries)
                  if (e.value > 0) chipStatutPrise(e.key, nombre: e.value),
              ]),
            ),
            Padding(
              padding: const EdgeInsets.all(12),
              child: Row(children: [
                Expanded(
                  child: TextField(
                    decoration: const InputDecoration(
                        prefixIcon: Icon(Icons.search),
                        hintText: 'Rechercher un élève',
                        border: OutlineInputBorder()),
                    onChanged: (v) => setState(() => _recherche = v),
                  ),
                ),
                const SizedBox(width: 8),
                FilterChip(
                  label: const Text('À photographier'),
                  selected: _seulementAFaire,
                  onSelected: (v) => setState(() => _seulementAFaire = v),
                ),
              ]),
            ),
            Expanded(
              child: RefreshIndicator(
                onRefresh: () async => ref.refresh(prisesProvider(s.id).future),
                child: ListView.builder(
                  physics: const AlwaysScrollableScrollPhysics(),
                  itemCount: visibles.length,
                  itemBuilder: (_, i) {
                    final p = visibles[i];
                    final attente = enFile.contains(p.eleveId);
                    final refus = file.where((e) => e.eleveId == p.eleveId && e.definitif);
                    final peut = p.statut.peutPhotographier;
                    return ListTile(
                      leading: Icon(
                        attente
                            ? Icons.cloud_upload_outlined
                            : peut
                                ? Icons.camera_alt_outlined
                                : Icons.check_circle_outline,
                        color: attente ? null : p.statut.couleur,
                      ),
                      title: Text(p.nomEleve),
                      subtitle: Text(refus.isNotEmpty
                          ? 'Photo refusée : ${refus.first.erreur}'
                          : attente
                              ? "En attente d'envoi…"
                              : p.statut == StatutPrise.rejetee
                                  ? 'À reprendre : ${p.motifRejet ?? 'photo refusée'}'
                                  : p.statut.label),
                      enabled: peut,
                      onTap: peut ? () => _photographier(p) : null,
                    );
                  },
                ),
              ),
            ),
          ]);
        },
      ),
    );
  }
}
