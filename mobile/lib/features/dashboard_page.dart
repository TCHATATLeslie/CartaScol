import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';

import '../config.dart';
import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'widgets.dart';

enum Dest { accueil, seances, validation, importer, suivi }

/// Onglet Accueil : message de bienvenue, chiffres clés selon le rôle, actions rapides.
class DashboardPage extends ConsumerWidget {
  const DashboardPage({super.key, required this.onGo});
  final void Function(Dest) onGo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final roles = ref.watch(rolesProvider);
    bool a(String r) => roles.contains(Roles.admin) || roles.contains(r);
    final nom = ref.read(authRepoProvider).utilisateur;
    final connus = [
      Roles.admin,
      Roles.gestionnaire,
      Roles.photographe,
      Roles.operateur,
      Roles.imprimeur
    ].where(roles.contains);
    final astuce = a(Roles.photographe)
        ? s.tipPhotographe
        : a(Roles.operateur)
            ? s.tipOperateur
            : s.tipGestionnaire;

    return ListView(padding: const EdgeInsets.only(bottom: 24), children: [
      FadeSlideIn(
        child: Container(
          margin: const EdgeInsets.fromLTRB(16, 8, 16, 12),
          padding: const EdgeInsets.all(22),
          decoration: BoxDecoration(
            gradient: Brand.gradient,
            borderRadius: BorderRadius.circular(28),
            boxShadow: [BoxShadow(color: Brand.prune.withOpacity(0.3), blurRadius: 18, offset: const Offset(0, 8))],
          ),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(s.greeting(DateTime.now().hour, nom),
                style: const TextStyle(color: Colors.white, fontSize: 26, fontWeight: FontWeight.w800)),
            const SizedBox(height: 6),
            Text(s.homeSubtitle(roles), style: const TextStyle(color: Colors.white70, fontSize: 15)),
            const SizedBox(height: 14),
            Wrap(spacing: 8, runSpacing: 6, children: [
              for (final r in connus)
                Container(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 5),
                  decoration: BoxDecoration(
                      color: Colors.white.withOpacity(0.18), borderRadius: BorderRadius.circular(20)),
                  child: Text(s.role(r), style: const TextStyle(color: Colors.white, fontSize: 12, fontWeight: FontWeight.w600)),
                ),
            ]),
          ]),
        ),
      ),
      if (a(Roles.photographe)) _BlocPhotographe(onGo: onGo),
      if (a(Roles.operateur)) _BlocOperateur(onGo: onGo),
      if (a(Roles.gestionnaire)) ...[
        Padding(
          padding: const EdgeInsets.fromLTRB(20, 16, 20, 4),
          child: Text(s.quickActions, style: Theme.of(context).textTheme.titleMedium),
        ),
        FadeSlideIn(
          delaiMs: 120,
          child: _Action(
              icone: Icons.upload_file, couleur: Brand.prune, titre: s.openImport, onTap: () => onGo(Dest.importer)),
        ),
        FadeSlideIn(
          delaiMs: 180,
          child: _Action(
              icone: Icons.insights_outlined, couleur: Brand.rose, titre: s.openTracking, onTap: () => onGo(Dest.suivi)),
        ),
      ],
      FadeSlideIn(
        delaiMs: 240,
        child: AppCard(
          margin: const EdgeInsets.fromLTRB(16, 16, 16, 0),
          child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Icon(Icons.lightbulb_outline, color: Brand.or),
            const SizedBox(width: 12),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(s.tipTitle, style: const TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 4),
                Text(astuce),
              ]),
            ),
          ]),
        ),
      ),
    ]);
  }
}

class _Action extends StatelessWidget {
  const _Action({required this.icone, required this.couleur, required this.titre, required this.onTap});
  final IconData icone;
  final Color couleur;
  final String titre;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) => AppCard(
        onTap: onTap,
        child: Row(children: [
          Container(
            padding: const EdgeInsets.all(10),
            decoration: BoxDecoration(color: couleur.withOpacity(0.15), borderRadius: BorderRadius.circular(14)),
            child: Icon(icone, color: couleur),
          ),
          const SizedBox(width: 14),
          Expanded(child: Text(titre, style: const TextStyle(fontWeight: FontWeight.w600, fontSize: 16))),
          const Icon(Icons.chevron_right),
        ]),
      );
}

class _Stat extends StatelessWidget {
  const _Stat({required this.icone, required this.couleur, required this.valeur, required this.libelle});
  final IconData icone;
  final Color couleur;
  final String valeur, libelle;
  @override
  Widget build(BuildContext context) => Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Icon(icone, color: couleur),
        const SizedBox(height: 10),
        Text(valeur, style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w800)),
        Text(libelle, style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant, fontSize: 13)),
      ]);
}

class _BlocPhotographe extends ConsumerWidget {
  const _BlocPhotographe({required this.onGo});
  final void Function(Dest) onGo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final seances = ref.watch(seancesProvider);
    final enFile = ref.watch(uploadQueueProvider).length;
    final nb = seances.valueOrNull?.length;
    final prochaine = seances.valueOrNull
        ?.where((x) => x.statut == StatutSeance.planifiee || x.statut == StatutSeance.enCours)
        .firstOrNull;
    return Column(children: [
      FadeSlideIn(
        delaiMs: 60,
        child: Row(children: [
          Expanded(
            child: AppCard(
              margin: const EdgeInsets.fromLTRB(16, 4, 6, 4),
              onTap: () => onGo(Dest.seances),
              child: _Stat(
                  icone: Icons.event_note_outlined,
                  couleur: Brand.prune,
                  valeur: nb == null ? '–' : '$nb',
                  libelle: s.statSessionsLabel),
            ),
          ),
          Expanded(
            child: AppCard(
              margin: const EdgeInsets.fromLTRB(6, 4, 16, 4),
              child: _Stat(
                  icone: Icons.cloud_upload_outlined,
                  couleur: Brand.or,
                  valeur: '$enFile',
                  libelle: s.statPending),
            ),
          ),
        ]),
      ),
      FadeSlideIn(
        delaiMs: 120,
        child: AppCard(
          onTap: () => onGo(Dest.seances),
          child: Row(children: [
            const Icon(Icons.photo_camera_outlined, size: 32, color: Brand.rose),
            const SizedBox(width: 14),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(s.nextSession, style: const TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 2),
                Text(prochaine == null
                    ? (seances.isLoading ? s.loading : s.noSessionYet)
                    : '${s.classe(libelleClasse(ref, prochaine.etablissementId, prochaine.classeId))}'
                        ' · ${DateFormat.yMMMd(s.lang).format(prochaine.datePrevue)}'),
              ]),
            ),
            const Icon(Icons.chevron_right),
          ]),
        ),
      ),
    ]);
  }
}

class _BlocOperateur extends ConsumerWidget {
  const _BlocOperateur({required this.onGo});
  final void Function(Dest) onGo;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final n = ref.watch(aValiderProvider).valueOrNull?.length;
    return FadeSlideIn(
      delaiMs: 100,
      child: AppCard(
        onTap: () => onGo(Dest.validation),
        child: Row(children: [
          Expanded(
              child: _Stat(
                  icone: Icons.fact_check_outlined,
                  couleur: Colors.orange,
                  valeur: n == null ? '–' : '$n',
                  libelle: s.statToReview)),
          FilledButton.tonal(
            style: FilledButton.styleFrom(minimumSize: const Size(0, 44)),
            onPressed: () => onGo(Dest.validation),
            child: Text(s.openReview),
          ),
        ]),
      ),
    );
  }
}
