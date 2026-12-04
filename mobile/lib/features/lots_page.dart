import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../models.dart';
import '../providers.dart';
import 'widgets.dart';

/// Suivi de la production des cartes : progression de chaque lot d'un établissement.
class LotsPage extends ConsumerWidget {
  const LotsPage({super.key});

  String _etat(Lot l) => switch (l.statut) {
        StatutLot.enAttente => 'Lot accepté, en file de production',
        StatutLot.enCours => '${l.nbCartesTraitees} / ${l.nbCartes} cartes produites',
        StatutLot.genere => 'Fichier prêt (${l.nbCartes} cartes)',
        StatutLot.echec => "Aucune carte n'a pu être produite",
      };

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final etab = ref.watch(etablissementChoisiProvider);
    return Column(children: [
      const EtablissementPicker(),
      Expanded(
        child: etab == null
            ? const Center(child: Text('Choisissez un établissement.'))
            : ref.watch(lotsProvider(etab)).when(
                  loading: () => const Center(child: CircularProgressIndicator()),
                  error: (e, _) => ErreurVue(
                      erreur: e, onRetry: () => ref.invalidate(lotsProvider(etab))),
                  data: (lots) => lots.isEmpty
                      ? const Center(
                          child: Padding(
                              padding: EdgeInsets.all(24),
                              child: Text("Aucun lot de cartes pour cet établissement.",
                                  textAlign: TextAlign.center)))
                      : ListView(children: [
                          for (final l in lots)
                            Card(
                              margin: const EdgeInsets.fromLTRB(12, 6, 12, 6),
                              child: Padding(
                                padding: const EdgeInsets.all(16),
                                child: Column(
                                    crossAxisAlignment: CrossAxisAlignment.start,
                                    children: [
                                      Row(children: [
                                        Expanded(
                                          child: Text('${l.nbCartes} cartes · ${l.format}',
                                              style: Theme.of(context).textTheme.titleMedium),
                                        ),
                                        Chip(label: Text(l.statut.label)),
                                      ]),
                                      Text(
                                          'Demandé le ${DateFormat('dd/MM/yyyy HH:mm').format(l.creeLe.toLocal())}'),
                                      const SizedBox(height: 8),
                                      LinearProgressIndicator(value: l.progression),
                                      const SizedBox(height: 4),
                                      Text(_etat(l)),
                                    ]),
                              ),
                            ),
                        ]),
                ),
      ),
    ]);
  }
}
