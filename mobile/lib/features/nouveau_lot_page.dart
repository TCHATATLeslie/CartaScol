import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'widgets.dart';

/// Rôles GESTIONNAIRE/ADMIN : demander un lot de cartes (POST /api/generation/v1/lots).
/// Les classes et leur année viennent de 5.3, le nom de l'établissement de 5.2 (il est
/// imprimé sur la carte), et le nombre de photos validées de 6.6.
class NouveauLotPage extends ConsumerStatefulWidget {
  const NouveauLotPage({super.key, required this.etablissementId});
  final String etablissementId;
  @override
  ConsumerState<NouveauLotPage> createState() => _NouveauLotPageState();
}

class _NouveauLotPageState extends ConsumerState<NouveauLotPage> {
  final _choisies = <String>{};
  String _format = 'PDF';
  bool _envoi = false;

  int _validees(String classeId) =>
      ref.watch(avancementProvider(classeId)).valueOrNull?.parStatut[StatutPrise.validee] ?? 0;

  Future<void> _lancer(String nomEtablissement, String annee) async {
    setState(() => _envoi = true);
    try {
      await ref.read(lotRepoProvider).creerLot(
            etablissementId: widget.etablissementId,
            nomEtablissement: nomEtablissement,
            classeIds: _choisies.toList(),
            anneeScolaire: annee,
            format: _format,
          );
      ref.invalidate(lotsProvider(widget.etablissementId));
      if (mounted) Navigator.pop(context, true);
    } catch (e) {
      // 400 : p. ex. « aucun élève de ces classes n'a de photo validée » (champ classeIds)
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(context.erreur(e))));
      }
    } finally {
      if (mounted) setState(() => _envoi = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final etabs = ref.watch(etablissementsProvider).valueOrNull;
    final nom = etabs
        ?.where((e) => e.id == widget.etablissementId)
        .map((e) => e.nom)
        .firstOrNull;
    final classes = ref.watch(classesProvider(widget.etablissementId));

    return Scaffold(
      appBar: AppBar(title: Text(s.newLotTitle)),
      body: classes.when(
        loading: () => const SkeletonList(n: 3, hauteur: 70),
        error: (e, _) => ErreurVue(
            erreur: e, onRetry: () => ref.invalidate(classesProvider(widget.etablissementId))),
        data: (liste) {
          final choisies = liste.where((c) => _choisies.contains(c.id)).toList();
          final annees = choisies.map((c) => c.anneeScolaire ?? anneeScolaireCourante()).toSet();
          // Calculé ici, pendant le build : ref.watch ne doit pas être appelé dans un Builder.
          final valides = {for (final c in liste) c.id: _validees(c.id)};
          final total = choisies.fold<int>(0, (n, c) => n + (valides[c.id] ?? 0));
          final annee = annees.isEmpty ? anneeScolaireCourante() : annees.first;
          final pret = choisies.isNotEmpty && annees.length == 1 && total > 0 && nom != null && !_envoi;

          return Column(children: [
            Expanded(
              child: ListView(padding: const EdgeInsets.only(bottom: 16), children: [
                Padding(
                    padding: const EdgeInsets.fromLTRB(20, 8, 20, 8), child: Text(s.newLotIntro)),
                for (final c in liste)
                  Builder(builder: (_) {
                    final n = valides[c.id] ?? 0;
                    final actif = n > 0;
                    return AppCard(
                      margin: const EdgeInsets.fromLTRB(16, 4, 16, 4),
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
                      child: CheckboxListTile(
                        contentPadding: const EdgeInsets.symmetric(horizontal: 8),
                        value: _choisies.contains(c.id),
                        onChanged: actif
                            ? (v) => setState(() => v == true ? _choisies.add(c.id) : _choisies.remove(c.id))
                            : null,
                        title: Text(s.classe(c.libelle), style: const TextStyle(fontWeight: FontWeight.w700)),
                        subtitle: Text(actif ? s.approvedCount(n) : s.noApprovedPhoto),
                        secondary: Text(c.anneeScolaire ?? '', style: const TextStyle(fontSize: 12)),
                      ),
                    );
                  }),
                Padding(
                  padding: const EdgeInsets.fromLTRB(20, 16, 20, 8),
                  child: Text(s.formatLabel, style: Theme.of(context).textTheme.titleMedium),
                ),
                Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  child: SizedBox(
                    width: double.infinity,
                    child: SegmentedButton<String>(
                      showSelectedIcon: false,
                      segments: const [
                        ButtonSegment(value: 'PDF', icon: Icon(Icons.picture_as_pdf_outlined), label: Text('PDF')),
                        ButtonSegment(value: 'PNG', icon: Icon(Icons.folder_zip_outlined), label: Text('PNG')),
                      ],
                      selected: {_format},
                      onSelectionChanged: (v) => setState(() => _format = v.first),
                    ),
                  ),
                ),
                Padding(
                  padding: const EdgeInsets.fromLTRB(20, 8, 20, 0),
                  child: Text(_format == 'PDF' ? s.formatPdfHelp : s.formatPngHelp,
                      style: TextStyle(color: Theme.of(context).colorScheme.onSurfaceVariant)),
                ),
                if (annees.length > 1)
                  Padding(
                    padding: const EdgeInsets.fromLTRB(20, 12, 20, 0),
                    child: Text(s.mixedYears, style: const TextStyle(color: Colors.red)),
                  ),
              ]),
            ),
            SafeArea(
              top: false,
              child: Padding(
                padding: const EdgeInsets.fromLTRB(20, 8, 20, 12),
                child: Column(mainAxisSize: MainAxisSize.min, children: [
                  Text('${s.cardsToProduce(total)} · ${s.yearLabel} $annee',
                      style: const TextStyle(fontWeight: FontWeight.w700)),
                  const SizedBox(height: 10),
                  FilledButton.icon(
                    style: FilledButton.styleFrom(backgroundColor: Brand.prune),
                    onPressed: pret ? () => _lancer(nom, annee) : null,
                    icon: _envoi
                        ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                        : const Icon(Icons.style_outlined),
                    label: Text(s.createLot),
                  ),
                ]),
              ),
            ),
          ]);
        },
      ),
    );
  }
}
