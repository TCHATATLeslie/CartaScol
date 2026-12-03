import 'dart:math';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../config.dart';
import '../providers.dart';
import 'avancement_page.dart';
import 'import_page.dart';
import 'lots_page.dart';
import 'seances_page.dart';
import 'validation_page.dart';

class _Dest {
  final String titre;
  final IconData icone;
  final Widget page;
  const _Dest(this.titre, this.icone, this.page);
}

/// Les onglets dépendent des rôles Keycloak du jeton.
class HomePage extends ConsumerStatefulWidget {
  const HomePage({super.key});
  @override
  ConsumerState<HomePage> createState() => _HomePageState();
}

class _HomePageState extends ConsumerState<HomePage> {
  int _i = 0;

  void _file(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      builder: (_) => Consumer(builder: (_, ref, __) {
        final file = ref.watch(uploadQueueProvider);
        return ListView(padding: const EdgeInsets.all(16), shrinkWrap: true, children: [
          Text('File d\'envoi (${file.length})', style: Theme.of(context).textTheme.titleMedium),
          if (file.isEmpty) const Padding(padding: EdgeInsets.all(16), child: Text('Toutes les photos sont envoyées.')),
          for (final e in file)
            ListTile(
              leading: Icon(e.definitif ? Icons.error_outline : Icons.cloud_upload_outlined,
                  color: e.definitif ? Colors.red : null),
              title: Text(e.nomEleve ?? 'Élève ${e.eleveId}'),
              subtitle: Text(e.definitif
                  ? 'Refusée par le serveur : ${e.erreur}. Reprenez la photo.'
                  : e.erreur == null
                      ? "En attente d'envoi"
                      : 'Nouvelle tentative (échec n°${e.tentatives}) : ${e.erreur}'),
              trailing: e.definitif
                  ? IconButton(
                      tooltip: 'Supprimer',
                      icon: const Icon(Icons.delete_outline),
                      onPressed: () => ref.read(uploadQueueProvider.notifier).supprimer(e.id))
                  : null,
            ),
          if (file.any((e) => !e.definitif))
            FilledButton(
                onPressed: () => ref.read(uploadQueueProvider.notifier).vider(),
                child: const Text('Relancer maintenant')),
        ]);
      }),
    );
  }

  @override
  Widget build(BuildContext context) {
    final roles = ref.watch(rolesProvider);
    final file = ref.watch(uploadQueueProvider);
    bool a(String r) => roles.contains(Roles.admin) || roles.contains(r);
    final dests = [
      if (a(Roles.photographe)) const _Dest('Séances', Icons.photo_camera_outlined, SeancesPage()),
      if (a(Roles.operateur)) const _Dest('Validation', Icons.fact_check_outlined, ValidationPage()),
      if (a(Roles.gestionnaire)) const _Dest('Import', Icons.upload_file, ImportPage()),
      if (a(Roles.gestionnaire))
        const _Dest('Avancement', Icons.insights_outlined, AvancementPage()),
      if (a(Roles.gestionnaire)) const _Dest('Cartes', Icons.style_outlined, LotsPage()),
    ];
    final i = dests.isEmpty ? 0 : min(_i, dests.length - 1);
    return Scaffold(
      appBar: AppBar(
        title: Text(dests.isEmpty ? 'CartaScol' : dests[i].titre),
        actions: [
          IconButton(
            tooltip: "File d'envoi",
            onPressed: () => _file(context),
            icon: Badge(
                isLabelVisible: file.isNotEmpty,
                label: Text('${file.length}'),
                child: const Icon(Icons.cloud_upload_outlined)),
          ),
          IconButton(
            icon: const Icon(Icons.logout),
            tooltip: 'Déconnexion',
            onPressed: () async {
              await ref.read(authRepoProvider).logout();
              ref.read(connecteProvider.notifier).state = false;
            },
          ),
        ],
      ),
      body: dests.isEmpty
          ? const Center(child: Text('Aucun écran mobile pour les rôles de ce compte (photographe, opérateur ou gestionnaire attendus).'))
          : dests[i].page,
      bottomNavigationBar: dests.length > 1
          ? NavigationBar(
              selectedIndex: i,
              onDestinationSelected: (v) => setState(() => _i = v),
              destinations: [
                for (final d in dests) NavigationDestination(icon: Icon(d.icone), label: d.titre)
              ],
            )
          : null,
    );
  }
}
