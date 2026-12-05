import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';
import 'widgets.dart';

/// Rôles GESTIONNAIRE/ADMIN : importer les élèves d'un établissement (CSV « ; » ou Excel
/// .xlsx, 10 Mo max) et lire le rapport d'import. Les classes sont créées par l'import.
class ImportPage extends ConsumerStatefulWidget {
  const ImportPage({super.key});
  @override
  ConsumerState<ImportPage> createState() => _ImportPageState();
}

class _ImportPageState extends ConsumerState<ImportPage> {
  ImportEleves? _imp;
  bool _occupe = false;
  Object? _err;

  Future<void> _choisir(String etablissementId) async {
    final r = await FilePicker.platform
        .pickFiles(type: FileType.custom, allowedExtensions: ['csv', 'xlsx']);
    final chemin = r?.files.single.path;
    if (chemin == null) return;
    setState(() {
      _occupe = true;
      _err = null;
      _imp = null;
    });
    try {
      final repo = ref.read(importRepoProvider);
      var i = await repo.importer(etablissementId, chemin);
      while (mounted && i.statut == StatutImport.enCours) {
        setState(() => _imp = i);
        await Future<void>.delayed(const Duration(seconds: 2));
        i = await repo.statut(i.id);
      }
      if (mounted) setState(() => _imp = i);
    } catch (e) {
      if (mounted) setState(() => _err = e);
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  Widget _chiffre(String valeur, String libelle, Color c) => Expanded(
        child: Column(children: [
          Text(valeur, style: TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: c)),
          Text(libelle, style: const TextStyle(fontSize: 12)),
        ]),
      );

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final etab = ref.watch(etablissementChoisiProvider);
    final i = _imp;
    return Scaffold(
      backgroundColor: Colors.transparent,
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _occupe || etab == null ? null : () => _choisir(etab),
        backgroundColor: etab == null ? Colors.grey.shade400 : null,
        icon: _occupe
            ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
            : const Icon(Icons.upload_file),
        label: Text(s.fabImport),
      ),
      body: ListView(padding: const EdgeInsets.only(bottom: 96), children: [
        const EtablissementPicker(),
        FadeSlideIn(
          child: AppCard(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Row(children: [
                const Icon(Icons.table_chart_outlined, color: Brand.rose),
                const SizedBox(width: 10),
                Text(s.importTitle, style: Theme.of(context).textTheme.titleMedium),
              ]),
              const SizedBox(height: 8),
              Text(s.importIntro),
              const SizedBox(height: 12),
              Text(s.importColumns, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 12)),
              const SizedBox(height: 4),
              Text(s.importColumnsList, style: const TextStyle(fontFamily: 'monospace', fontSize: 12)),
              if (etab == null)
                Padding(
                  padding: const EdgeInsets.only(top: 10),
                  child: Text(s.pickEtablissementFirst,
                      style: const TextStyle(color: Brand.or, fontWeight: FontWeight.w600)),
                ),
            ]),
          ),
        ),
        if (_err != null)
          AppCard(
            child: Row(children: [
              const Icon(Icons.error_outline, color: Colors.red),
              const SizedBox(width: 10),
              Expanded(child: Text(context.erreur(_err!), style: const TextStyle(color: Colors.red))),
            ]),
          ),
        if (i != null) ...[
          FadeSlideIn(
            child: AppCard(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  Icon(
                      i.statut == StatutImport.termine
                          ? Icons.check_circle
                          : i.statut == StatutImport.echec
                              ? Icons.cancel
                              : i.statut == StatutImport.enCours
                                  ? Icons.hourglass_top
                                  : Icons.warning_amber_rounded,
                      color: i.statut == StatutImport.termine
                          ? Colors.green
                          : i.statut == StatutImport.echec
                              ? Colors.red
                              : Colors.orange),
                  const SizedBox(width: 10),
                  Expanded(
                      child: Text(i.fichier,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(fontWeight: FontWeight.w700))),
                ]),
                const SizedBox(height: 4),
                Text(s.statutImport(i.statut)),
                if (i.statut == StatutImport.enCours)
                  const Padding(padding: EdgeInsets.only(top: 10), child: LinearProgressIndicator()),
                const SizedBox(height: 14),
                Row(children: [
                  _chiffre('${i.nbLignes}', s.linesLabel, Brand.prune),
                  _chiffre('${i.nbImportes}', s.importedLabel, Colors.green),
                  _chiffre('${i.nbErreurs}', s.refusedLabel, i.nbErreurs > 0 ? Colors.red : Colors.grey),
                ]),
                if (i.statut == StatutImport.termine)
                  Padding(padding: const EdgeInsets.only(top: 10), child: Text(s.importAllGood)),
              ]),
            ),
          ),
          for (final e in i.erreurs)
            AppCard(
              margin: const EdgeInsets.fromLTRB(16, 3, 16, 3),
              padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
              child: Row(children: [
                const Icon(Icons.error_outline, color: Colors.red, size: 20),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(s.line(e.numLigne, e.champ), style: const TextStyle(fontWeight: FontWeight.w600)),
                    Text(e.message, style: const TextStyle(fontSize: 13)),
                  ]),
                ),
              ]),
            ),
        ],
      ]),
    );
  }
}
