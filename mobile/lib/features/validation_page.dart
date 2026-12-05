import 'dart:math';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import 'widgets.dart';

/// Rôle OPERATEUR : valider ou rejeter les photos recadrées (publie `photo.validee`).
class ValidationPage extends ConsumerWidget {
  const ValidationPage({super.key});

  Future<String?> _motif(BuildContext c) {
    final s = c.s;
    final t = TextEditingController();
    return showDialog<String>(
      context: c,
      builder: (_) => AlertDialog(
        title: Text(s.rejectTitle),
        content: TextField(
            controller: t, autofocus: true, decoration: InputDecoration(hintText: s.rejectHint)),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: Text(s.cancel)),
          FilledButton(
              style: FilledButton.styleFrom(minimumSize: const Size(0, 44)),
              onPressed: () => Navigator.pop(c, t.text.trim()),
              child: Text(s.rejectConfirm)),
        ],
      ),
    );
  }

  Future<void> _decider(BuildContext context, WidgetRef ref, Future<void> Function() action,
      String succes) async {
    final messager = ScaffoldMessenger.of(context);
    final erreur = context.erreur;
    try {
      await action();
      messager.showSnackBar(SnackBar(content: Text(succes)));
    } catch (e) {
      // 409 : la photo n'est plus « à valider » ou a été modifiée par quelqu'un d'autre.
      messager.showSnackBar(SnackBar(content: Text(erreur(e))));
    }
    ref.invalidate(aValiderProvider);
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final repo = ref.watch(shootingRepoProvider);
    return ref.watch(aValiderProvider).when(
          loading: () => const SkeletonList(n: 2, hauteur: 300),
          error: (e, _) => ErreurVue(erreur: e, onRetry: () => ref.invalidate(aValiderProvider)),
          data: (liste) => RefreshIndicator(
            onRefresh: () async => ref.refresh(aValiderProvider.future),
            child: liste.isEmpty
                ? LayoutBuilder(
                    builder: (_, c) => ListView(children: [
                      SizedBox(
                        height: c.maxHeight,
                        child: EmptyState(
                            icone: Icons.task_alt,
                            titre: s.reviewEmptyTitle,
                            message: s.reviewEmpty),
                      )
                    ]),
                  )
                : ListView.builder(
                    padding: const EdgeInsets.only(bottom: 24),
                    itemCount: liste.length,
                    itemBuilder: (_, i) => FadeSlideIn(
                      delaiMs: min(i, 6) * 50,
                      child: _CartePhoto(
                        prise: liste[i],
                        onValider: () =>
                            _decider(context, ref, () => repo.valider(liste[i].id), s.approved),
                        onRejeter: () async {
                          final m = await _motif(context);
                          if (m == null || m.isEmpty || !context.mounted) return;
                          await _decider(context, ref, () => repo.rejeter(liste[i].id, m), s.rejected);
                        },
                      ),
                    ),
                  ),
          ),
        );
  }
}

class _CartePhoto extends ConsumerWidget {
  const _CartePhoto({required this.prise, required this.onValider, required this.onRejeter});
  final PrisePhoto prise;
  final VoidCallback onValider, onRejeter;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final id = prise.imageId;
    final score = id == null ? null : ref.watch(infoImageProvider(id)).valueOrNull?.scoreQualite;
    final pct = score == null ? null : (score * 100).round();
    final couleur = pct == null
        ? Colors.grey
        : pct >= 80
            ? Colors.green
            : pct >= 50
                ? Colors.orange
                : Colors.red;
    return AppCard(
      padding: EdgeInsets.zero,
      child: Column(children: [
        PhotoTraitee(imageId: id),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
          child: Row(children: [
            Expanded(
                child: Text(prise.nomEleve,
                    style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700))),
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
              decoration: BoxDecoration(
                  color: couleur.withOpacity(0.15), borderRadius: BorderRadius.circular(20)),
              child: Text(pct == null ? s.scoreUnknown : s.score(pct),
                  style: TextStyle(color: couleur, fontWeight: FontWeight.w700, fontSize: 12)),
            ),
          ]),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
          child: Row(children: [
            Expanded(
                child: OutlinedButton.icon(
                    style: OutlinedButton.styleFrom(foregroundColor: Colors.red),
                    onPressed: onRejeter,
                    icon: const Icon(Icons.close),
                    label: Text(s.reject))),
            const SizedBox(width: 12),
            Expanded(
                child: FilledButton.icon(
                    style: FilledButton.styleFrom(minimumSize: const Size.fromHeight(48)),
                    onPressed: onValider,
                    icon: const Icon(Icons.check),
                    label: Text(s.approve))),
          ]),
        ),
      ]),
    );
  }
}
