import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../config.dart';
import '../l10n/strings.dart';
import '../providers.dart';
import 'dashboard_page.dart';
import 'import_page.dart';
import 'seances_page.dart';
import 'settings_page.dart';
import 'suivi_page.dart';
import 'validation_page.dart';

class _Item {
  final Dest id;
  final String titre;
  final IconData icone, iconeActive;
  final Widget page;
  const _Item(this.id, this.titre, this.icone, this.iconeActive, this.page);
}

/// Coque de l'application : les onglets dépendent des rôles Keycloak du jeton.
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
      showDragHandle: true,
      builder: (_) => Consumer(builder: (ctx, ref, __) {
        final s = ctx.s;
        final file = ref.watch(uploadQueueProvider);
        return ListView(padding: const EdgeInsets.fromLTRB(16, 0, 16, 24), shrinkWrap: true, children: [
          Text('${s.queueTitle} (${file.length})', style: Theme.of(ctx).textTheme.titleLarge),
          if (file.isEmpty)
            Padding(
                padding: const EdgeInsets.all(24),
                child: Row(children: [
                  const Icon(Icons.check_circle, color: Colors.green),
                  const SizedBox(width: 10),
                  Expanded(child: Text(s.queueEmpty)),
                ])),
          for (final e in file)
            ListTile(
              leading: Icon(e.definitif ? Icons.error_outline : Icons.cloud_upload_outlined,
                  color: e.definitif ? Colors.red : null),
              title: Text(e.nomEleve ?? e.eleveId),
              subtitle: Text(e.definitif
                  ? s.queueRefused(s.erreurApi(e.erreur!))
                  : e.erreur == null
                      ? s.queueWaiting
                      : s.queueRetrying(e.tentatives, s.erreurApi(e.erreur!))),
              trailing: e.definitif
                  ? IconButton(
                      tooltip: s.delete,
                      icon: const Icon(Icons.delete_outline),
                      onPressed: () => ref.read(uploadQueueProvider.notifier).supprimer(e.id))
                  : null,
            ),
          if (file.any((e) => !e.definitif))
            Padding(
              padding: const EdgeInsets.only(top: 12),
              child: FilledButton(
                  onPressed: () => ref.read(uploadQueueProvider.notifier).vider(),
                  child: Text(s.queueRetryNow)),
            ),
        ]);
      }),
    );
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final roles = ref.watch(rolesProvider);
    final file = ref.watch(uploadQueueProvider);
    bool a(String r) => roles.contains(Roles.admin) || roles.contains(r);
    void aller(Dest d) {
      // l'index est recalculé plus bas : on cherche la destination dans la liste courante
      final idx = _destinations(s, a, aller0: null).indexWhere((x) => x.id == d);
      if (idx >= 0) setState(() => _i = idx);
    }

    final dests = _destinations(s, a, aller0: aller);
    final i = _i.clamp(0, dests.length - 1);
    final courant = dests[i];

    return Scaffold(
      appBar: AppBar(
        backgroundColor: Colors.transparent,
        surfaceTintColor: Colors.transparent,
        scrolledUnderElevation: 0,
        title: Text(courant.id == Dest.accueil ? 'CartaScol' : courant.titre,
            style: const TextStyle(fontWeight: FontWeight.w800)),
        actions: [
          if (a(Roles.photographe))
            IconButton(
              tooltip: s.queueTitle,
              onPressed: () => _file(context),
              icon: Badge(
                  isLabelVisible: file.isNotEmpty,
                  label: Text('${file.length}'),
                  child: const Icon(Icons.cloud_upload_outlined)),
            ),
          IconButton(
            tooltip: s.settings,
            icon: const Icon(Icons.settings_outlined),
            onPressed: () => Navigator.push(
                context, MaterialPageRoute<void>(builder: (_) => const SettingsPage())),
          ),
        ],
      ),
      body: AnimatedSwitcher(
        duration: const Duration(milliseconds: 250),
        child: KeyedSubtree(key: ValueKey(courant.id), child: courant.page),
      ),
      bottomNavigationBar: dests.length > 1
          ? NavigationBar(
              selectedIndex: i,
              onDestinationSelected: (v) => setState(() => _i = v),
              destinations: [
                for (final d in dests)
                  NavigationDestination(
                      icon: Icon(d.icone), selectedIcon: Icon(d.iconeActive), label: d.titre)
              ],
            )
          : null,
    );
  }

  List<_Item> _destinations(S s, bool Function(String) a, {required void Function(Dest)? aller0}) => [
        _Item(Dest.accueil, s.navHome, Icons.home_outlined, Icons.home,
            DashboardPage(onGo: aller0 ?? (_) {})),
        if (a(Roles.photographe))
          _Item(Dest.seances, s.navSessions, Icons.photo_camera_outlined, Icons.photo_camera,
              const SeancesPage()),
        if (a(Roles.operateur))
          _Item(Dest.validation, s.navReview, Icons.fact_check_outlined, Icons.fact_check,
              const ValidationPage()),
        if (a(Roles.gestionnaire))
          _Item(Dest.importer, s.navImport, Icons.upload_file_outlined, Icons.upload_file,
              const ImportPage()),
        if (a(Roles.gestionnaire))
          _Item(Dest.suivi, s.navTracking, Icons.insights_outlined, Icons.insights, const SuiviPage()),
      ];
}
