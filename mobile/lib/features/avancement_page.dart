import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../providers.dart';
import 'widgets.dart';

/// Rôles GESTIONNAIRE/ADMIN : avancement des photos classe par classe (GET /classes/{id}/avancement).
class AvancementPage extends ConsumerWidget {
  const AvancementPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final etab = ref.watch(etablissementChoisiProvider);
    return Column(children: [
      const EtablissementPicker(),
      Expanded(
        child: etab == null
            ? const Center(child: Text('Choisissez un établissement.'))
            : ref.watch(classesProvider(etab)).when(
                  loading: () => const Center(child: CircularProgressIndicator()),
                  error: (e, _) => ErreurVue(
                      erreur: e, onRetry: () => ref.invalidate(classesProvider(etab))),
                  data: (classes) => classes.isEmpty
                      ? const Center(
                          child: Padding(
                              padding: EdgeInsets.all(24),
                              child: Text(
                                  "Aucune classe : importez d'abord la liste des élèves.",
                                  textAlign: TextAlign.center)))
                      : RefreshIndicator(
                          onRefresh: () async {
                            for (final c in classes) {
                              ref.invalidate(avancementProvider(c.id));
                            }
                          },
                          child: ListView(
                              physics: const AlwaysScrollableScrollPhysics(),
                              children: [for (final c in classes) _CarteClasse(classe: c)]),
                        ),
                ),
      ),
    ]);
  }
}

class _CarteClasse extends ConsumerWidget {
  const _CarteClasse({required this.classe});
  final Classe classe;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final av = ref.watch(avancementProvider(classe.id));
    return Card(
      margin: const EdgeInsets.fromLTRB(12, 6, 12, 6),
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text('Classe ${classe.libelle}', style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 8),
          av.when(
            loading: () => const LinearProgressIndicator(),
            error: (e, _) => TextButton(
                onPressed: () => ref.invalidate(avancementProvider(classe.id)),
                child: const Text('Chargement impossible, réessayer')),
            data: (a) => Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              LinearProgressIndicator(value: a.pourcentageValide / 100),
              const SizedBox(height: 4),
              Text('${a.pourcentageValide} % de photos validées · ${a.total} élèves'),
              Wrap(spacing: 6, children: [
                for (final e in a.parStatut.entries)
                  if (e.value > 0) chipStatutPrise(e.key, nombre: e.value),
              ]),
            ]),
          ),
        ]),
      ),
    );
  }
}
