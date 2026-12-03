import 'package:camera/camera.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../providers.dart';
import 'camera_page.dart';

class SeanceDetailPage extends ConsumerStatefulWidget {
  const SeanceDetailPage({super.key, required this.seance});
  final Seance seance;
  @override
  ConsumerState<SeanceDetailPage> createState() => _SeanceDetailPageState();
}

class _SeanceDetailPageState extends ConsumerState<SeanceDetailPage> {
  String _recherche = '';
  bool _seulementAFaire = false;

  Future<void> _photographier(PrisePhoto p) async {
    final XFile? photo = await Navigator.push<XFile>(
        context, MaterialPageRoute(builder: (_) => CameraPage(prise: p)));
    if (photo == null) return;
    await ref.read(uploadQueueProvider.notifier).ajouter(
        eleveId: p.eleveId, seanceId: p.seanceId, cheminSource: photo.path);
  }

  @override
  Widget build(BuildContext context) {
    final prises = ref.watch(prisesProvider(widget.seance.id));
    final enFile = ref.watch(uploadQueueProvider).map((e) => e.eleveId).toSet();
    return Scaffold(
      appBar: AppBar(title: Text(widget.seance.classeLibelle ?? 'Séance')),
      body: prises.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('Erreur : $e')),
        data: (liste) {
          final faites = liste
              .where((p) => p.statut != StatutPrise.enAttente || enFile.contains(p.eleveId))
              .length;
          final comptes = {
            for (final s in StatutPrise.values) s: liste.where((p) => p.statut == s).length
          };
          final visibles = liste.where((p) {
            if (_seulementAFaire && !p.statut.peutPhotographier) return false;
            return p.nomEleve.toLowerCase().contains(_recherche.toLowerCase());
          }).toList();
          return Column(children: [
            LinearProgressIndicator(value: liste.isEmpty ? 0 : faites / liste.length),
            Padding(
              padding: const EdgeInsets.fromLTRB(12, 8, 12, 0),
              child: Wrap(spacing: 6, children: [
                for (final e in comptes.entries)
                  if (e.value > 0) Chip(label: Text('${e.key.label} ${e.value}')),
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
                  label: const Text('À faire'),
                  selected: _seulementAFaire,
                  onSelected: (v) => setState(() => _seulementAFaire = v),
                ),
              ]),
            ),
            Expanded(
              child: ListView.builder(
                itemCount: visibles.length,
                itemBuilder: (_, i) {
                  final p = visibles[i];
                  final attente = enFile.contains(p.eleveId);
                  return ListTile(
                    leading: Icon(attente
                        ? Icons.cloud_upload_outlined
                        : p.statut.peutPhotographier
                            ? Icons.camera_alt_outlined
                            : Icons.check_circle_outline),
                    title: Text(p.nomEleve),
                    subtitle: Text(attente
                        ? "En attente d'envoi…"
                        : p.statut == StatutPrise.rejetee
                            ? 'Rejetée : ${p.motifRejet ?? ''}'
                            : p.statut.label),
                    enabled: p.statut.peutPhotographier,
                    onTap: () => _photographier(p),
                  );
                },
              ),
            ),
          ]);
        },
      ),
    );
  }
}
