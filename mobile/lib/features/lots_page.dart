import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../providers.dart';

/// Suivi de la production en masse : progression de chaque lot (nb_taches_finies / nb_taches_total).
class LotsPage extends ConsumerWidget {
  const LotsPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => ref.watch(lotsProvider).when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('Erreur : $e')),
        data: (lots) => ListView(
          children: [
            for (final l in lots)
              Card(
                margin: const EdgeInsets.all(12),
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Row(children: [
                      Expanded(
                        child: Text('${l.nbCartes} cartes · ${l.format}',
                            style: Theme.of(context).textTheme.titleMedium),
                      ),
                      Chip(label: Text(l.statut.label)),
                    ]),
                    Text(DateFormat('dd/MM/yyyy HH:mm').format(l.creeLe)),
                    const SizedBox(height: 8),
                    LinearProgressIndicator(value: l.progression),
                    Text('${l.nbTachesFinies} / ${l.nbTachesTotal}'),
                  ]),
                ),
              ),
          ],
        ),
      );
}
