import 'dart:math';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'seance_detail_page.dart';
import 'widgets.dart';

/// Rôle PHOTOGRAPHE : mes séances, triées par date prévue.
class SeancesPage extends ConsumerWidget {
  const SeancesPage({super.key});

  void _ouvrir(BuildContext context, Seance s) => Navigator.push(
      context, MaterialPageRoute<void>(builder: (_) => SeanceDetailPage(seance: s)));

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final liste = ref.watch(seancesProvider).valueOrNull;
    final prochaine = liste
        ?.where((x) => x.statut == StatutSeance.planifiee || x.statut == StatutSeance.enCours)
        .firstOrNull;
    return Scaffold(
      backgroundColor: Colors.transparent,
      floatingActionButton: prochaine == null
          ? null
          : FloatingActionButton.extended(
              onPressed: () => _ouvrir(context, prochaine),
              icon: const Icon(Icons.photo_camera),
              label: Text(s.fabNextSession),
            ),
      body: ref.watch(seancesProvider).when(
            loading: () => const SkeletonList(),
            error: (e, _) => ErreurVue(erreur: e, onRetry: () => ref.invalidate(seancesProvider)),
            data: (liste) {
              // Calculé ici, pendant le build : ref.watch ne doit pas être appelé dans itemBuilder.
              final libelles = {
                for (final se in liste) se.id: libelleClasse(ref, se.etablissementId, se.classeId)
              };
              return RefreshIndicator(
              onRefresh: () async => ref.refresh(seancesProvider.future),
              child: liste.isEmpty
                  ? LayoutBuilder(
                      builder: (_, c) => ListView(children: [
                        SizedBox(
                          height: c.maxHeight,
                          child: EmptyState(
                              icone: Icons.event_busy_outlined,
                              titre: s.sessionsEmptyTitle,
                              message: s.sessionsEmpty),
                        )
                      ]),
                    )
                  : ListView.builder(
                      padding: const EdgeInsets.only(bottom: 96),
                      itemCount: liste.length,
                      itemBuilder: (_, i) {
                        final se = liste[i];
                        final classe = libelles[se.id];
                        return FadeSlideIn(
                          delaiMs: min(i, 8) * 40,
                          child: AppCard(
                            onTap: () => _ouvrir(context, se),
                            child: Row(children: [
                              Container(
                                width: 56,
                                padding: const EdgeInsets.symmetric(vertical: 8),
                                decoration: BoxDecoration(
                                    gradient: Brand.gradient, borderRadius: BorderRadius.circular(16)),
                                child: Column(children: [
                                  Text(DateFormat('d').format(se.datePrevue),
                                      style: const TextStyle(
                                          color: Colors.white, fontSize: 22, fontWeight: FontWeight.w800)),
                                  Text(DateFormat.MMM(s.lang).format(se.datePrevue).toUpperCase(),
                                      style: const TextStyle(color: Colors.white70, fontSize: 11)),
                                ]),
                              ),
                              const SizedBox(width: 14),
                              Expanded(
                                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                                  Text(s.classe(classe),
                                      style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700)),
                                  const SizedBox(height: 4),
                                  Text(s.statutSeance(se.statut),
                                      style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant)),
                                ]),
                              ),
                              const Icon(Icons.chevron_right),
                            ]),
                          ),
                        );
                      },
                    ),
            );
            },
          ),
    );
  }
}
