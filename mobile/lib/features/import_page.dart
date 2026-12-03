import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api_error.dart';
import '../models.dart';
import '../providers.dart';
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
  String? _err;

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
      if (mounted) setState(() => _err = messageErreur(e));
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final etab = ref.watch(etablissementChoisiProvider);
    final i = _imp;
    return ListView(children: [
      const EtablissementPicker(),
      Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          FilledButton.icon(
            onPressed: _occupe || etab == null ? null : () => _choisir(etab),
            icon: const Icon(Icons.upload_file),
            label: const Text('Choisir un fichier CSV ou Excel (.xlsx)'),
          ),
          const SizedBox(height: 8),
          const Text(
            'Colonnes attendues : matricule, nom, prenom, date_naissance (jj/mm/aaaa), '
            'sexe, classe, et niveau (facultatif). Séparateur « ; » pour le CSV.',
            style: TextStyle(fontSize: 12),
          ),
          if (_err != null)
            Padding(
                padding: const EdgeInsets.symmetric(vertical: 12),
                child: Text(_err!, style: const TextStyle(color: Colors.red))),
        ]),
      ),
      if (i != null) ...[
        Card(
          margin: const EdgeInsets.all(16),
          child: ListTile(
            title: Text(i.fichier),
            subtitle: Text('${i.statut.label}\n'
                '${i.nbLignes} lignes · ${i.nbImportes} élèves importés · '
                '${i.nbErreurs} refusées'),
            isThreeLine: true,
            trailing: i.statut == StatutImport.enCours
                ? const SizedBox(
                    width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
                : null,
          ),
        ),
        for (final e in i.erreurs)
          ListTile(
            dense: true,
            leading: const Icon(Icons.error_outline, color: Colors.red),
            title: Text('Ligne ${e.numLigne}${e.champ == null ? '' : ' · ${e.champ}'}'),
            subtitle: Text(e.message),
          ),
      ],
    ]);
  }
}
