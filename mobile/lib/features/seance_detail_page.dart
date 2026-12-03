import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../providers.dart';
import 'capture_page.dart';

class SeanceDetailPage extends ConsumerWidget {
  const SeanceDetailPage({super.key, required this.seance});
  final Seance seance;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final prises = ref.watch(prisesProvider(seance.id));
    return Scaffold(
      appBar: AppBar(title: Text(seance.classeLibelle ?? 'Séance')),
      body: prises.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('Erreur : $e')),
        data: (liste) {
          final faites =
              liste.where((p) => p.statut != StatutPrise.enAttente).length;
          return Column(children: [
            LinearProgressIndicator(
                value: liste.isEmpty ? 0 : faites / liste.length),
            Padding(
              padding: const EdgeInsets.all(12),
              child: Text('$faites / ${liste.length} élèves traités'),
            ),
            Expanded(
              child: ListView.builder(
                itemCount: liste.length,
                itemBuilder: (_, i) {
                  final p = liste[i];
                  return ListTile(
                    leading: Icon(
                      p.statut.peutPhotographier
                          ? Icons.camera_alt_outlined
                          : Icons.check_circle_outline,
                    ),
                    title: Text(p.nomEleve),
                    subtitle: Text(p.statut == StatutPrise.rejetee
                        ? 'Rejetée : ${p.motifRejet ?? ''}'
                        : p.statut.label),
                    enabled: p.statut.peutPhotographier,
                    onTap: () async {
                      final envoye = await Navigator.push<bool>(
                          context,
                          MaterialPageRoute(
                              builder: (_) => CapturePage(prise: p)));
                      if (envoye == true) ref.invalidate(prisesProvider(seance.id));
                    },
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
