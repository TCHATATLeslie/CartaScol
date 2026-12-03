import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../providers.dart';

/// Rôle OPERATEUR : valider ou rejeter les photos recadrées (publie photo.validee côté backend).
class ValidationPage extends ConsumerWidget {
  const ValidationPage({super.key});

  Future<String?> _motif(BuildContext c) {
    final t = TextEditingController();
    return showDialog<String>(
      context: c,
      builder: (_) => AlertDialog(
        title: const Text('Motif du rejet'),
        content: TextField(controller: t, autofocus: true),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: const Text('Annuler')),
          FilledButton(
              onPressed: () => Navigator.pop(c, t.text.trim()), child: const Text('Rejeter')),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final repo = ref.watch(shootingRepoProvider);
    return ref.watch(aValiderProvider).when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) => Center(child: Text('Erreur : $e')),
          data: (liste) => RefreshIndicator(
            onRefresh: () async => ref.refresh(aValiderProvider.future),
            child: liste.isEmpty
                ? ListView(children: const [
                    SizedBox(height: 120),
                    Center(child: Text('Aucune photo à valider'))
                  ])
                : ListView.builder(
                    itemCount: liste.length,
                    itemBuilder: (_, i) {
                      final p = liste[i];
                      return Card(
                        margin: const EdgeInsets.all(12),
                        child: Column(children: [
                          SizedBox(
                            height: 220,
                            width: double.infinity,
                            child: p.urlTraitee != null
                                ? Image.network(p.urlTraitee!, fit: BoxFit.cover)
                                : const Icon(Icons.person, size: 96),
                          ),
                          ListTile(
                            title: Text(p.nomEleve),
                            subtitle: Text(p.scoreQualite == null
                                ? 'Score qualité inconnu'
                                : 'Score qualité ${(p.scoreQualite! * 100).round()} %'),
                          ),
                          Padding(
                            padding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
                            child: Row(children: [
                              Expanded(
                                child: OutlinedButton(
                                  child: const Text('Rejeter'),
                                  onPressed: () async {
                                    final m = await _motif(context);
                                    if (m == null || m.isEmpty) return;
                                    await repo.rejeter(p.id, m);
                                    ref.invalidate(aValiderProvider);
                                  },
                                ),
                              ),
                              const SizedBox(width: 12),
                              Expanded(
                                child: FilledButton(
                                  child: const Text('Valider'),
                                  onPressed: () async {
                                    await repo.valider(p.id);
                                    ref.invalidate(aValiderProvider);
                                  },
                                ),
                              ),
                            ]),
                          ),
                        ]),
                      );
                    },
                  ),
          ),
        );
  }
}
