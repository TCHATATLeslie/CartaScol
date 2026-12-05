import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../providers.dart';
import 'seance_detail_page.dart';
import 'widgets.dart';

/// Rôle PHOTOGRAPHE : mes séances, triées par date prévue.
class SeancesPage extends ConsumerWidget {
  const SeancesPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => ref.watch(seancesProvider).when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) =>
            ErreurVue(erreur: e, onRetry: () => ref.invalidate(seancesProvider)),
        data: (liste) => RefreshIndicator(
          onRefresh: () async => ref.refresh(seancesProvider.future),
          child: liste.isEmpty
              ? ListView(children: const [
                  SizedBox(height: 120),
                  Center(
                      child: Padding(
                          padding: EdgeInsets.all(24),
                          child: Text(
                              "Aucune séance ne vous est assignée pour l'instant. "
                              'Votre gestionnaire doit en planifier une.',
                              textAlign: TextAlign.center)))
                ])
              : ListView.builder(
                  itemCount: liste.length,
                  itemBuilder: (_, i) {
                    final s = liste[i];
                    final classe = libelleClasse(ref, s.etablissementId, s.classeId);
                    return ListTile(
                      leading: const Icon(Icons.groups_outlined),
                      title: Text(classe == null ? 'Classe…' : 'Classe $classe'),
                      subtitle: Text(
                          'Prévue le ${DateFormat('dd/MM/yyyy').format(s.datePrevue)}'),
                      trailing: Chip(label: Text(s.statut.label)),
                      onTap: () => Navigator.push(
                          context,
                          MaterialPageRoute<void>(
                              builder: (_) => SeanceDetailPage(seance: s))),
                    );
                  },
                ),
        ),
      );
}
