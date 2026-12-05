import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/intl.dart';
import 'package:share_plus/share_plus.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'nouveau_lot_page.dart';
import 'widgets.dart';

/// Rôles GESTIONNAIRE/ADMIN : suivi par établissement, onglet Photos (avancement par classe)
/// et onglet Cartes (lots de cartes en production).
class SuiviPage extends ConsumerWidget {
  const SuiviPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final etab = ref.watch(etablissementChoisiProvider);
    return DefaultTabController(
      length: 2,
      child: Scaffold(
        backgroundColor: Colors.transparent,
        floatingActionButton: etab == null
            ? null
            : Builder(
                builder: (ctx) => FloatingActionButton.extended(
                  icon: const Icon(Icons.add),
                  label: Text(s.fabNewLot),
                  onPressed: () async {
                    final tabs = DefaultTabController.of(ctx);
                    final cree = await Navigator.push<bool>(
                        ctx,
                        MaterialPageRoute(
                            builder: (_) => NouveauLotPage(etablissementId: etab)));
                    if (cree == true) {
                      tabs.animateTo(1); // on montre aussitôt la production du lot
                      if (ctx.mounted) {
                        ScaffoldMessenger.of(ctx)
                            .showSnackBar(SnackBar(content: Text(ctx.s.lotAccepted)));
                      }
                    }
                  },
                ),
              ),
        body: Column(children: [
          const EtablissementPicker(),
          TabBar(tabs: [Tab(text: s.trackPhotos), Tab(text: s.trackCards)]),
          Expanded(
            child: etab == null
                ? EmptyState(icone: Icons.apartment_outlined, titre: s.school, message: s.pickSchool)
                : TabBarView(children: [_Avancement(etab: etab), _Lots(etab: etab)]),
          ),
        ]),
      ),
    );
  }
}

class _Avancement extends ConsumerWidget {
  const _Avancement({required this.etab});
  final String etab;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    return ref.watch(classesProvider(etab)).when(
          loading: () => const SkeletonList(n: 3, hauteur: 110),
          error: (e, _) => ErreurVue(erreur: e, onRetry: () => ref.invalidate(classesProvider(etab))),
          data: (classes) => classes.isEmpty
              ? EmptyState(icone: Icons.groups_outlined, titre: s.navTracking, message: s.noClass)
              : RefreshIndicator(
                  onRefresh: () async {
                    for (final c in classes) {
                      ref.invalidate(avancementProvider(c.id));
                    }
                  },
                  child: ListView(
                    physics: const AlwaysScrollableScrollPhysics(),
                    padding: const EdgeInsets.only(top: 8, bottom: 24),
                    children: [for (final c in classes) _CarteClasse(classe: c)],
                  ),
                ),
        );
  }
}

class _CarteClasse extends ConsumerWidget {
  const _CarteClasse({required this.classe});
  final Classe classe;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final av = ref.watch(avancementProvider(classe.id));
    return FadeSlideIn(
      child: AppCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Text(s.classe(classe.libelle), style: Theme.of(context).textTheme.titleMedium),
          const SizedBox(height: 10),
          av.when(
            loading: () => const LinearProgressIndicator(),
            error: (e, _) => TextButton(
                onPressed: () => ref.invalidate(avancementProvider(classe.id)),
                child: Text(s.loadFailedRetry)),
            data: (a) => Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              ClipRRect(
                borderRadius: BorderRadius.circular(8),
                child: LinearProgressIndicator(
                    minHeight: 10, value: a.pourcentageValide / 100, color: Brand.rose),
              ),
              const SizedBox(height: 6),
              Text(s.validatedPct(a.pourcentageValide, a.total)),
              Wrap(spacing: 6, children: [
                for (final e in a.parStatut.entries)
                  if (e.value > 0) chipStatutPrise(context, e.key, nombre: e.value),
              ]),
            ]),
          ),
        ]),
      ),
    );
  }
}

class _Lots extends ConsumerWidget {
  const _Lots({required this.etab});
  final String etab;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    return ref.watch(lotsProvider(etab)).when(
          loading: () => const SkeletonList(n: 2, hauteur: 130),
          error: (e, _) => ErreurVue(erreur: e, onRetry: () => ref.invalidate(lotsProvider(etab))),
          data: (lots) => lots.isEmpty
              ? EmptyState(icone: Icons.style_outlined, titre: s.trackCards, message: s.noLots)
              : ListView(padding: const EdgeInsets.only(top: 8, bottom: 96), children: [
                  for (final l in lots) FadeSlideIn(child: _CarteLot(lot: l)),
                ]),
        );
  }
}

class _CarteLot extends ConsumerStatefulWidget {
  const _CarteLot({required this.lot});
  final Lot lot;
  @override
  ConsumerState<_CarteLot> createState() => _CarteLotState();
}

class _CarteLotState extends ConsumerState<_CarteLot> {
  bool _telechargement = false;

  /// Télécharge le PDF/ZIP (8.4) puis ouvre la feuille de partage du téléphone :
  /// enregistrer dans Fichiers, envoyer par WhatsApp/e-mail, imprimer…
  Future<void> _telecharger() async {
    final messager = ScaffoldMessenger.of(context);
    final erreur = context.erreur;
    setState(() => _telechargement = true);
    try {
      final chemin = await ref.read(lotRepoProvider).telecharger(widget.lot);
      await Share.shareXFiles([XFile(chemin)], subject: 'cartes-${widget.lot.id}');
    } catch (e) {
      messager.showSnackBar(SnackBar(content: Text(erreur(e))));
    } finally {
      if (mounted) setState(() => _telechargement = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final l = widget.lot;
    return AppCard(
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(children: [
          Expanded(
            child: Text(s.lotTitle(l.nbCartes, l.format),
                style: Theme.of(context).textTheme.titleMedium),
          ),
          Chip(
            label: Text(s.statutLot(l.statut)),
            backgroundColor: switch (l.statut) {
              StatutLot.genere => Colors.green.withOpacity(0.18),
              StatutLot.echec => Colors.red.withOpacity(0.18),
              _ => Brand.or.withOpacity(0.25),
            },
          ),
        ]),
        Text(s.requestedOn(DateFormat.yMMMd(s.lang).add_Hm().format(l.creeLe.toLocal()))),
        const SizedBox(height: 10),
        ClipRRect(
          borderRadius: BorderRadius.circular(8),
          child: LinearProgressIndicator(minHeight: 10, value: l.progression, color: Brand.or),
        ),
        const SizedBox(height: 6),
        Text(s.lotState(l)),
        if (l.statut == StatutLot.genere) ...[
          const SizedBox(height: 12),
          FilledButton.icon(
            style: FilledButton.styleFrom(backgroundColor: Brand.prune),
            onPressed: _telechargement ? null : _telecharger,
            icon: _telechargement
                ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                : const Icon(Icons.download),
            label: Text(_telechargement ? s.downloading : s.download),
          ),
          const SizedBox(height: 4),
          Text(l.format == 'PDF' ? s.fileHintPdf : s.fileHintZip,
              style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.onSurfaceVariant)),
        ],
      ]),
    );
  }
}
