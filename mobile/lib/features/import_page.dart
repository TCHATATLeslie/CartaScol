import 'package:file_picker/file_picker.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../providers.dart';

/// Rôle GESTIONNAIRE : envoyer un fichier CSV/Excel d'élèves et lire le rapport d'import.
class ImportPage extends ConsumerStatefulWidget {
  const ImportPage({super.key});
  @override
  ConsumerState<ImportPage> createState() => _ImportPageState();
}

class _ImportPageState extends ConsumerState<ImportPage> {
  ImportEleves? _imp;
  bool _occupe = false;
  String? _err;

  Future<void> _choisir() async {
    final r = await FilePicker.platform
        .pickFiles(type: FileType.custom, allowedExtensions: ['csv', 'xlsx', 'xls']);
    final chemin = r?.files.single.path;
    if (chemin == null) return;
    setState(() {
      _occupe = true;
      _err = null;
      _imp = null;
    });
    try {
      final repo = ref.read(importRepoProvider);
      var i = await repo.importer(chemin);
      while (mounted && i.statut == StatutImport.enCours) {
        setState(() => _imp = i);
        await Future<void>.delayed(const Duration(seconds: 2));
        i = await repo.statut(i.id);
      }
      if (mounted) setState(() => _imp = i);
    } catch (e) {
      if (mounted) setState(() => _err = '$e');
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final i = _imp;
    return ListView(padding: const EdgeInsets.all(16), children: [
      FilledButton.icon(
        onPressed: _occupe ? null : _choisir,
        icon: const Icon(Icons.upload_file),
        label: const Text('Choisir un fichier CSV / Excel'),
      ),
      if (_err != null) Padding(padding: const EdgeInsets.all(12), child: Text(_err!)),
      if (i != null) ...[
        Card(
          margin: const EdgeInsets.symmetric(vertical: 12),
          child: ListTile(
            title: Text(i.fichier),
            subtitle: Text('${i.statut.label} · ${i.nbLignes} lignes · ${i.nbErreurs} erreurs'),
            trailing: i.statut == StatutImport.enCours
                ? const SizedBox(width: 20, height: 20, child: CircularProgressIndicator(strokeWidth: 2))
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
