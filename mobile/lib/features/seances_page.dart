import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../providers.dart';
import 'seance_detail_page.dart';

class SeancesPage extends ConsumerWidget {
  const SeancesPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final seances = ref.watch(seancesProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Mes séances'), actions: [
        IconButton(
          icon: const Icon(Icons.logout),
          tooltip: 'Déconnexion',
          onPressed: () async {
            await ref.read(authRepoProvider).logout();
            ref.read(connecteProvider.notifier).state = false;
          },
        ),
      ]),
      body: seances.when(
        loading: () => const Center(child: CircularProgressIndicator()),
        error: (e, _) => Center(child: Text('Erreur : $e')),
        data: (liste) => RefreshIndicator(
          onRefresh: () async => ref.refresh(seancesProvider.future),
          child: liste.isEmpty
              ? ListView(children: const [
                  SizedBox(height: 120),
                  Center(child: Text('Aucune séance planifiée'))
                ])
              : ListView.builder(
                  itemCount: liste.length,
                  itemBuilder: (_, i) {
                    final s = liste[i];
                    return ListTile(
                      leading: const Icon(Icons.groups_outlined),
                      title: Text(s.classeLibelle ?? 'Classe ${s.classeId}'),
                      subtitle: Text(DateFormat('dd/MM/yyyy').format(s.datePrevue)),
                      trailing: Chip(label: Text(s.statut.label)),
                      onTap: () => Navigator.push(
                          context,
                          MaterialPageRoute<void>(
                              builder: (_) => SeanceDetailPage(seance: s))),
                    );
                  },
                ),
        ),
      ),
    );
  }
}
