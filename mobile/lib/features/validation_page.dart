import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api_error.dart';
import '../models.dart';
import '../providers.dart';
import 'widgets.dart';

/// Rôle OPERATEUR : valider ou rejeter les photos recadrées (publie `photo.validee`).
class ValidationPage extends ConsumerWidget {
  const ValidationPage({super.key});

  Future<String?> _motif(BuildContext c) {
    final t = TextEditingController();
    return showDialog<String>(
      context: c,
      builder: (_) => AlertDialog(
        title: const Text('Motif du rejet'),
        content: TextField(
            controller: t,
            autofocus: true,
            decoration: const InputDecoration(hintText: 'Ex. photo floue, yeux fermés…')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: const Text('Annuler')),
          FilledButton(
              onPressed: () => Navigator.pop(c, t.text.trim()),
              child: const Text('Rejeter la photo')),
        ],
      ),
    );
  }

  Future<void> _decider(BuildContext context, WidgetRef ref, Future<void> Function() action,
      String succes) async {
    final messager = ScaffoldMessenger.of(context);
    try {
      await action();
      messager.showSnackBar(SnackBar(content: Text(succes)));
    } catch (e) {
      // 409 : la photo n'est plus « à valider » ou a été modifiée par quelqu'un d'autre.
      messager.showSnackBar(SnackBar(content: Text(messageErreur(e))));
    }
    ref.invalidate(aValiderProvider);
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final repo = ref.watch(shootingRepoProvider);
    return ref.watch(aValiderProvider).when(
          loading: () => const Center(child: CircularProgressIndicator()),
          error: (e, _) =>
              ErreurVue(erreur: e, onRetry: () => ref.invalidate(aValiderProvider)),
          data: (liste) => RefreshIndicator(
            onRefresh: () async => ref.refresh(aValiderProvider.future),
            child: liste.isEmpty
                ? ListView(children: const [
                    SizedBox(height: 120),
                    Center(child: Text('Aucune photo en attente de validation'))
                  ])
                : ListView.builder(
                    itemCount: liste.length,
                    itemBuilder: (_, i) => _CartePhoto(
                      prise: liste[i],
                      onValider: () => _decider(context, ref,
                          () => repo.valider(liste[i].id), 'Photo validée'),
                      onRejeter: () async {
                        final m = await _motif(context);
                        if (m == null || m.isEmpty || !context.mounted) return;
                        await _decider(context, ref, () => repo.rejeter(liste[i].id, m),
                            'Photo rejetée : l\'élève sera à rephotographier');
                      },
                    ),
                  ),
          ),
        );
  }
}

class _CartePhoto extends ConsumerWidget {
  const _CartePhoto(
      {required this.prise, required this.onValider, required this.onRejeter});
  final PrisePhoto prise;
  final VoidCallback onValider, onRejeter;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final id = prise.imageId;
    final score = id == null ? null : ref.watch(infoImageProvider(id)).valueOrNull?.scoreQualite;
    return Card(
      margin: const EdgeInsets.all(12),
      child: Column(children: [
        PhotoTraitee(imageId: id),
        ListTile(
          title: Text(prise.nomEleve),
          subtitle: Text(score == null
              ? 'Score de qualité indisponible'
              : 'Score de qualité : ${(score * 100).round()} %'),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
          child: Row(children: [
            Expanded(child: OutlinedButton(onPressed: onRejeter, child: const Text('Rejeter'))),
            const SizedBox(width: 12),
            Expanded(child: FilledButton(onPressed: onValider, child: const Text('Valider'))),
          ]),
        ),
      ]),
    );
  }
}
