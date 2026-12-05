import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../providers.dart';
import '../theme.dart';

/// Couleurs conseillées en section 9.1 de API-front.md.
extension StatutPriseCouleur on StatutPrise {
  Color get couleur => switch (this) {
        StatutPrise.enAttente => Colors.blueGrey,
        StatutPrise.chargee => Colors.blue,
        StatutPrise.aValider => Colors.orange,
        StatutPrise.validee => Colors.green,
        StatutPrise.rejetee => Colors.red,
      };
}

Widget chipStatutPrise(BuildContext context, StatutPrise st, {int? nombre}) {
  final label = context.s.statutPrise(st);
  return Chip(
    avatar: Icon(Icons.circle, size: 12, color: st.couleur),
    label: Text(nombre == null ? label : '$label · $nombre'),
    visualDensity: VisualDensity.compact,
  );
}

/// Carte à coins arrondis, bord fin, sans ombre : base de tous les blocs de l'appli.
class AppCard extends StatelessWidget {
  const AppCard(
      {super.key, required this.child, this.padding = const EdgeInsets.all(16), this.onTap, this.margin});
  final Widget child;
  final EdgeInsets padding;
  final EdgeInsets? margin;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Padding(
      padding: margin ?? const EdgeInsets.fromLTRB(16, 6, 16, 6),
      child: Material(
        color: cs.surface,
        borderRadius: BorderRadius.circular(20),
        child: InkWell(
          borderRadius: BorderRadius.circular(20),
          onTap: onTap,
          child: Container(
            padding: padding,
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(20),
              border: Border.all(color: cs.outlineVariant.withOpacity(0.6)),
            ),
            child: child,
          ),
        ),
      ),
    );
  }
}

/// Logo : une petite carte d'identité (avatar + lignes).
class LogoCarta extends StatelessWidget {
  const LogoCarta({super.key, this.taille = 84, this.surFond = true});
  final double taille;
  final bool surFond; // true : carte blanche (sur dégradé) ; false : carte dégradée
  @override
  Widget build(BuildContext context) {
    final fond = surFond ? Colors.white : null;
    final trait = surFond ? Brand.prune : Colors.white;
    return Container(
      width: taille * 1.35,
      height: taille,
      padding: EdgeInsets.all(taille * 0.14),
      decoration: BoxDecoration(
        color: fond,
        gradient: surFond ? null : Brand.gradient,
        borderRadius: BorderRadius.circular(taille * 0.2),
        boxShadow: const [BoxShadow(color: Colors.black26, blurRadius: 16, offset: Offset(0, 6))],
      ),
      child: Row(children: [
        Container(
          width: taille * 0.38,
          height: taille * 0.38,
          decoration: BoxDecoration(color: trait.withOpacity(0.18), shape: BoxShape.circle),
          child: Icon(Icons.person, color: trait, size: taille * 0.26),
        ),
        SizedBox(width: taille * 0.1),
        Expanded(
          child: Column(mainAxisAlignment: MainAxisAlignment.center, crossAxisAlignment: CrossAxisAlignment.start, children: [
            Container(height: taille * 0.08, width: double.infinity, decoration: BoxDecoration(color: trait, borderRadius: BorderRadius.circular(4))),
            SizedBox(height: taille * 0.08),
            Container(height: taille * 0.07, width: taille * 0.4, decoration: BoxDecoration(color: trait.withOpacity(0.45), borderRadius: BorderRadius.circular(4))),
            SizedBox(height: taille * 0.07),
            Container(height: taille * 0.07, width: taille * 0.3, decoration: BoxDecoration(color: Brand.or, borderRadius: BorderRadius.circular(4))),
          ]),
        ),
      ]),
    );
  }
}

/// Apparition douce (fondu + léger glissement), pour les listes et cartes.
class FadeSlideIn extends StatelessWidget {
  const FadeSlideIn({super.key, required this.child, this.delaiMs = 0});
  final Widget child;
  final int delaiMs;
  @override
  Widget build(BuildContext context) => TweenAnimationBuilder<double>(
        tween: Tween(begin: 0, end: 1),
        duration: Duration(milliseconds: 380 + delaiMs),
        curve: Curves.easeOutCubic,
        builder: (_, v, c) => Opacity(
            opacity: v, child: Transform.translate(offset: Offset(0, 16 * (1 - v)), child: c)),
        child: child,
      );
}

/// Placeholder pulsant pendant le chargement (plus agréable qu'un cercle seul).
class SkeletonList extends StatefulWidget {
  const SkeletonList({super.key, this.n = 4, this.hauteur = 84});
  final int n;
  final double hauteur;
  @override
  State<SkeletonList> createState() => _SkeletonListState();
}

class _SkeletonListState extends State<SkeletonList> with SingleTickerProviderStateMixin {
  late final AnimationController _c =
      AnimationController(vsync: this, duration: const Duration(milliseconds: 900))..repeat(reverse: true);
  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return AnimatedBuilder(
      animation: _c,
      builder: (_, __) => ListView(
        physics: const NeverScrollableScrollPhysics(),
        children: [
          for (var i = 0; i < widget.n; i++)
            Container(
              height: widget.hauteur,
              margin: const EdgeInsets.fromLTRB(16, 6, 16, 6),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(20),
                color: Color.lerp(cs.surfaceContainerHighest, cs.surfaceContainerHigh, _c.value),
              ),
            ),
        ],
      ),
    );
  }
}

/// État vide illustré, avec action facultative.
class EmptyState extends StatelessWidget {
  const EmptyState(
      {super.key, required this.icone, required this.titre, required this.message, this.action});
  final IconData icone;
  final String titre, message;
  final Widget? action;
  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    return Center(
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(32),
        child: FadeSlideIn(
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            Container(
              width: 96,
              height: 96,
              decoration: BoxDecoration(color: cs.primaryContainer, shape: BoxShape.circle),
              child: Icon(icone, size: 44, color: cs.onPrimaryContainer),
            ),
            const SizedBox(height: 20),
            Text(titre, style: Theme.of(context).textTheme.titleLarge, textAlign: TextAlign.center),
            const SizedBox(height: 8),
            Text(message, textAlign: TextAlign.center, style: TextStyle(color: cs.onSurfaceVariant)),
            if (action != null) ...[const SizedBox(height: 16), action!],
          ]),
        ),
      ),
    );
  }
}

/// Message d'erreur API lisible, avec bouton « Réessayer ».
class ErreurVue extends StatelessWidget {
  const ErreurVue({super.key, required this.erreur, this.onRetry});
  final Object erreur;
  final VoidCallback? onRetry;

  @override
  Widget build(BuildContext context) => EmptyState(
        icone: Icons.cloud_off_outlined,
        titre: 'Oups',
        message: context.erreur(erreur),
        action: onRetry == null
            ? null
            : FilledButton.tonal(
                style: FilledButton.styleFrom(minimumSize: const Size(160, 44)),
                onPressed: onRetry,
                child: Text(context.s.retry)),
      );
}

/// Liste déroulante des établissements (rôles ADMIN et GESTIONNAIRE). Si l'utilisateur
/// n'en voit qu'un, il est sélectionné automatiquement.
class EtablissementPicker extends ConsumerWidget {
  const EtablissementPicker({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) => ref.watch(etablissementsProvider).when(
        loading: () => const Padding(
            padding: EdgeInsets.all(16), child: LinearProgressIndicator()),
        error: (e, _) =>
            ErreurVue(erreur: e, onRetry: () => ref.invalidate(etablissementsProvider)),
        data: (liste) {
          if (liste.isEmpty) {
            return Padding(
                padding: const EdgeInsets.all(16), child: Text(context.s.noSchool));
          }
          final choisi = ref.watch(etablissementChoisiProvider);
          final valeur = liste.any((e) => e.id == choisi) ? choisi : null;
          if (valeur == null && liste.length == 1) {
            WidgetsBinding.instance.addPostFrameCallback((_) =>
                ref.read(etablissementChoisiProvider.notifier).state = liste.first.id);
          }
          return Padding(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
            child: DropdownButtonFormField<String>(
              value: valeur,
              isExpanded: true,
              decoration: InputDecoration(
                labelText: context.s.school,
                prefixIcon: const Icon(Icons.apartment_outlined),
                filled: true,
                border: OutlineInputBorder(
                    borderRadius: BorderRadius.circular(16), borderSide: BorderSide.none),
              ),
              items: [
                for (final e in liste)
                  DropdownMenuItem(
                      value: e.id,
                      child: Text('${e.nom} (${e.codeUai})', overflow: TextOverflow.ellipsis))
              ],
              onChanged: (v) => ref.read(etablissementChoisiProvider.notifier).state = v,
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
    final cs = Theme.of(context).colorScheme;
    Widget vide(String texte) => Container(
          height: hauteur,
          width: double.infinity,
          color: cs.surfaceContainerHighest,
          child: Center(
              child: Column(mainAxisSize: MainAxisSize.min, children: [
            Icon(Icons.person, size: 72, color: cs.onSurfaceVariant),
            Text(texte, textAlign: TextAlign.center),
          ])),
        );
    final id = imageId;
    if (id == null) return vide(context.s.noPhotoYet);
    return ClipRRect(
      borderRadius: const BorderRadius.vertical(top: Radius.circular(20)),
      child: ref.watch(photoTraiteeProvider(id)).when(
            loading: () => SizedBox(
                height: hauteur, child: const Center(child: CircularProgressIndicator())),
            error: (e, _) => vide(context.erreur(e)),
            data: (octets) => octets == null
                ? vide(context.s.photoProcessing)
                : Container(
                    height: hauteur,
                    width: double.infinity,
                    color: Colors.black,
                    child: Image.memory(octets, fit: BoxFit.contain)),
          ),
    );
  }
}

/// Sélecteur de langue compact FR / EN (onboarding, connexion, réglages).
class LangueSwitch extends ConsumerWidget {
  const LangueSwitch({super.key, this.surFond = false});
  final bool surFond;
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final lang = context.s.lang;
    Widget puce(String code, String texte) {
      final actif = lang == code;
      return GestureDetector(
        onTap: () => ref.read(settingsNotifier).langue(Locale(code)),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 200),
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
          decoration: BoxDecoration(
            color: actif ? (surFond ? Colors.white : Brand.prune) : Colors.transparent,
            borderRadius: BorderRadius.circular(20),
          ),
          child: Text(texte,
              style: TextStyle(
                  fontWeight: FontWeight.w700,
                  color: actif
                      ? (surFond ? Brand.prune : Colors.white)
                      : (surFond ? Colors.white : Theme.of(context).colorScheme.onSurface))),
        ),
      );
    }

    return Container(
      padding: const EdgeInsets.all(3),
      decoration: BoxDecoration(
        border: Border.all(color: surFond ? Colors.white54 : Theme.of(context).colorScheme.outlineVariant),
        borderRadius: BorderRadius.circular(24),
      ),
      child: Row(mainAxisSize: MainAxisSize.min, children: [puce('fr', 'FR'), puce('en', 'EN')]),
    );
  }
}
