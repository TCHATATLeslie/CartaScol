import 'package:cartascol_mobile/features/widgets.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:cartascol_mobile/providers.dart';
import 'package:cartascol_mobile/settings.dart';
import 'package:cartascol_mobile/theme.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';
import 'support/http_factice.dart';

void main() {
  setUpAll(initialiserDates);

  group('EmptyState et ErreurVue', () {
    testWidgets('EmptyState affiche titre, message et action', (t) async {
      await t.pumpWidget(enveloppe(const EmptyState(
          icone: Icons.event_busy_outlined,
          titre: 'Aucune séance',
          message: 'Rien pour l\'instant',
          action: Text('Action'))));
      await t.pump(const Duration(milliseconds: 600));
      expect(find.text('Aucune séance'), findsOneWidget);
      expect(find.text('Rien pour l\'instant'), findsOneWidget);
      expect(find.text('Action'), findsOneWidget);
    });

    testWidgets('ErreurVue traduit une erreur 403 et propose « Réessayer »', (t) async {
      var relances = 0;
      await t.pumpWidget(enveloppe(ErreurVue(erreur: erreurHttp(403), onRetry: () => relances++)));
      await t.pump(const Duration(milliseconds: 600));
      expect(find.textContaining('Accès refusé'), findsOneWidget);
      await t.tap(find.text('Réessayer'));
      expect(relances, 1);
    });

    testWidgets('ErreurVue en anglais', (t) async {
      await t.pumpWidget(enveloppe(ErreurVue(erreur: erreurHttp(403), onRetry: () {}),
          locale: const Locale('en')));
      await t.pump(const Duration(milliseconds: 600));
      expect(find.textContaining('Access denied'), findsOneWidget);
      expect(find.text('Try again'), findsOneWidget);
    });

    testWidgets('ErreurVue sans action n\'affiche pas de bouton', (t) async {
      await t.pumpWidget(enveloppe(ErreurVue(erreur: erreurReseau())));
      await t.pump(const Duration(milliseconds: 600));
      expect(find.textContaining('injoignable'), findsOneWidget);
      expect(find.text('Réessayer'), findsNothing);
    });
  });

  group('statuts', () {
    test('couleurs conseillées (9.1)', () {
      expect(StatutPrise.enAttente.couleur, Colors.blueGrey);
      expect(StatutPrise.chargee.couleur, Colors.blue);
      expect(StatutPrise.aValider.couleur, Colors.orange);
      expect(StatutPrise.validee.couleur, Colors.green);
      expect(StatutPrise.rejetee.couleur, Colors.red);
    });

    testWidgets('chip de statut avec nombre, en français et en anglais', (t) async {
      await t.pumpWidget(enveloppe(Builder(
          builder: (c) => chipStatutPrise(c, StatutPrise.aValider, nombre: 5))));
      expect(find.text('À valider · 5'), findsOneWidget);
      await t.pumpWidget(enveloppe(
          Builder(builder: (c) => chipStatutPrise(c, StatutPrise.aValider, nombre: 5)),
          locale: const Locale('en')));
      expect(find.text('To review · 5'), findsOneWidget);
    });
  });

  group('PhotoTraitee', () {
    testWidgets('sans imageId : « Pas encore de photo »', (t) async {
      await t.pumpWidget(enveloppe(const PhotoTraitee(imageId: null)));
      expect(find.text('Pas encore de photo'), findsOneWidget);
    });

    testWidgets('photo pas encore traitée (404) : message d\'attente', (t) async {
      await t.pumpWidget(enveloppe(const PhotoTraitee(imageId: 'i1'),
          overrides: [imageRepoProvider.overrideWithValue(ImagesFactices())]));
      await t.pump();
      await t.pump();
      expect(find.text('Photo en cours de traitement…'), findsOneWidget);
    });

    testWidgets('erreur serveur : message lisible', (t) async {
      await t.pumpWidget(enveloppe(const PhotoTraitee(imageId: 'i1'),
          overrides: [imageRepoProvider.overrideWithValue(ImagesFactices(erreur: erreurHttp(500)))]));
      await t.pump();
      await t.pump();
      expect(find.textContaining('Erreur du serveur'), findsOneWidget);
    });
  });

  group('LangueSwitch', () {
    testWidgets('EN puis FR changent la langue des réglages', (t) async {
      await t.pumpWidget(enveloppe(const LangueSwitch(), overrides: [
        settingsProvider.overrideWith((ref) => SettingsNotifier(const Settings())),
      ]));
      final c = ProviderScope.containerOf(t.element(find.byType(LangueSwitch)));
      await t.tap(find.text('EN'));
      expect(c.read(settingsProvider).locale, const Locale('en'));
      await t.tap(find.text('FR'));
      expect(c.read(settingsProvider).locale, const Locale('fr'));
    });
  });

  group('EtablissementPicker', () {
    testWidgets('un seul établissement : sélectionné automatiquement', (t) async {
      await t.pumpWidget(enveloppe(const EtablissementPicker(),
          overrides: [etablissementRepoProvider.overrideWithValue(EtabsFactices([ecole]))]));
      await t.pump();
      await t.pump();
      final c = ProviderScope.containerOf(t.element(find.byType(EtablissementPicker)));
      expect(c.read(etablissementChoisiProvider), 'e1');
    });

    testWidgets('plusieurs établissements : choix à faire, rien de présélectionné', (t) async {
      await t.pumpWidget(enveloppe(const EtablissementPicker(),
          overrides: [etablissementRepoProvider.overrideWithValue(EtabsFactices([ecole, ecole2]))]));
      await t.pump();
      await t.pump();
      final c = ProviderScope.containerOf(t.element(find.byType(EtablissementPicker)));
      expect(c.read(etablissementChoisiProvider), isNull);
      expect(find.text('Établissement'), findsOneWidget);
    });

    testWidgets('aucun établissement : message explicatif', (t) async {
      await t.pumpWidget(enveloppe(const EtablissementPicker(),
          overrides: [etablissementRepoProvider.overrideWithValue(EtabsFactices([]))]));
      await t.pump();
      await t.pump();
      expect(find.textContaining('Aucun établissement'), findsOneWidget);
    });
  });

  group('éléments d\'identité visuelle', () {
    testWidgets('LogoCarta et AppCard se dessinent, AppCard réagit au toucher', (t) async {
      var touche = 0;
      await t.pumpWidget(enveloppe(Column(children: [
        const LogoCarta(),
        AppCard(onTap: () => touche++, child: const Text('Carte')),
      ])));
      await t.tap(find.text('Carte'));
      expect(touche, 1);
      expect(find.byType(LogoCarta), findsOneWidget);
    });

    testWidgets('FadeSlideIn finit complètement visible', (t) async {
      await t.pumpWidget(enveloppe(const FadeSlideIn(child: Text('Salut'))));
      await t.pump(const Duration(seconds: 1));
      final o = t.widget<Opacity>(find.ancestor(of: find.text('Salut'), matching: find.byType(Opacity)).first);
      expect(o.opacity, 1.0);
    });

    test('palette Prune & Or', () {
      expect(Brand.prune, const Color(0xFF4A1D5E));
      expect(Brand.or, const Color(0xFFF2B632));
      expect(Brand.gradient.colors, hasLength(3));
    });

    test('thèmes clair et sombre utilisent Material 3', () {
      expect(AppTheme.light.useMaterial3, isTrue);
      expect(AppTheme.dark.colorScheme.brightness, Brightness.dark);
      expect(AppTheme.light.scaffoldBackgroundColor, Brand.creme);
    });
  });
}
