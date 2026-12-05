import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../api_error.dart';
import '../models.dart';
import '../providers.dart';

/// Couleurs conseillées en section 9.1 de API-front.md.
extension StatutPriseCouleur on StatutPrise {
  Color get couleur => switch (this) {
        StatutPrise.enAttente => Colors.grey,
        StatutPrise.chargee => Colors.blue,
        StatutPrise.aValider => Colors.orange,
        StatutPrise.validee => Colors.green,
        StatutPrise.rejetee => Colors.red,
      };
}

Chip chipStatutPrise(StatutPrise s, {int? nombre}) => Chip(
      avatar: Icon(Icons.circle, size: 12, color: s.couleur),
      label: Text(nombre == null ? s.label : '${s.label} · $nombre'),
    );

/// Message d'erreur API lisible, avec bouton « Réessayer ».
class ErreurVue extends StatelessWidget {
  const ErreurVue({super.key, required this.erreur, this.onRetry});
  final Object erreur;
  final VoidCallback? onRetry;

  @override
  Widget build(BuildContext context) => Center(
        child: Padding(
          padding: const EdgeInsets.all(24),
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            const Icon(Icons.error_outline, size: 48, color: Colors.red),
            const SizedBox(height: 12),
            Text(messageErreur(erreur), textAlign: TextAlign.center),
            if (onRetry != null)
              TextButton(onPressed: onRetry, child: const Text('Réessayer')),
          ]),
        ),
      );
}

/// Liste déroulante des établissements (rôles ADMIN et GESTIONNAIRE). Si l'utilisateur
/// n'en voit qu'un, il est sélectionné automatiquement.
class EtablissementPicker extends ConsumerWidget {
  const EtablissementPicker({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) =>
      ref.watch(etablissementsProvider).when(
            loading: () => const Padding(
                padding: EdgeInsets.all(16),
                child: Center(child: CircularProgressIndicator())),
            error: (e, _) => ErreurVue(
                erreur: e, onRetry: () => ref.invalidate(etablissementsProvider)),
            data: (liste) {
              if (liste.isEmpty) {
                return const Padding(
                    padding: EdgeInsets.all(16),
                    child: Text("Aucun établissement. Un administrateur doit d'abord en créer un."));
              }
              final choisi = ref.watch(etablissementChoisiProvider);
              final valeur = liste.any((e) => e.id == choisi) ? choisi : null;
              if (valeur == null && liste.length == 1) {
                WidgetsBinding.instance.addPostFrameCallback((_) =>
                    ref.read(etablissementChoisiProvider.notifier).state = liste.first.id);
              }
              return Padding(
                padding: const EdgeInsets.all(12),
                child: DropdownButtonFormField<String>(
                  value: valeur,
                  isExpanded: true,
                  decoration: const InputDecoration(
                      labelText: 'Établissement', border: OutlineInputBorder()),
                  items: [
                    for (final e in liste)
                      DropdownMenuItem(
                          value: e.id, child: Text('${e.nom} (${e.codeUai})', overflow: TextOverflow.ellipsis))
                  ],
                  onChanged: (v) =>
                      ref.read(etablissementChoisiProvider.notifier).state = v,
                ),
              );
            },
          );
}

/// Photo normalisée (PNG 600 × 800) d'une prise, téléchargée avec le jeton.
class PhotoTraitee extends ConsumerWidget {
  const PhotoTraitee({super.key, required this.imageId, this.hauteur = 320});
  final String? imageId;
  final double hauteur;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    Widget vide(String texte) => SizedBox(
          height: hauteur,
          child: Center(
              child: Column(mainAxisSize: MainAxisSize.min, children: [
            const Icon(Icons.person, size: 72, color: Colors.grey),
            Text(texte, textAlign: TextAlign.center),
          ])),
        );
    final id = imageId;
    if (id == null) return vide('Pas encore de photo');
    return ref.watch(photoTraiteeProvider(id)).when(
          loading: () => SizedBox(
              height: hauteur, child: const Center(child: CircularProgressIndicator())),
          error: (e, _) => vide(messageErreur(e)),
          data: (octets) => octets == null
              ? vide('Photo en cours de traitement…')
              : SizedBox(
                  height: hauteur,
                  width: double.infinity,
                  child: Image.memory(octets, fit: BoxFit.contain)),
        );
  }
}
