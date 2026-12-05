// Parcours complets de l'application en mode démonstration (dépôts simulés).
import 'dart:io';

import 'package:cartascol_mobile/config.dart';
import 'package:cartascol_mobile/data/auth_repository.dart';
import 'package:cartascol_mobile/data/etablissement_repository.dart';
import 'package:cartascol_mobile/data/image_repository.dart';
import 'package:cartascol_mobile/data/shooting_repository.dart';
import 'package:cartascol_mobile/main.dart';
import 'package:cartascol_mobile/providers.dart';
import 'package:cartascol_mobile/settings.dart';
import 'package:cartascol_mobile/upload_queue.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';

late Directory _dossier;

Widget appli({
  Settings initial = const Settings(onboarded: true),
  AuthRepository? auth,
  ShootingRepository? shooting,
}) {
  final partage = shooting ?? MockShootingRepository();
  return ProviderScope(
    overrides: [
      settingsProvider.overrideWith((ref) => SettingsNotifier(initial)),
      authRepoProvider.overrideWithValue(auth ?? MockAuthRepository()),
      shootingRepoProvider.overrideWithValue(partage),
      imageRepoProvider.overrideWithValue(MockImageRepository()),
      etablissementRepoProvider.overrideWithValue(MockEtablissementRepository()),
      lotRepoProvider.overrideWithValue(MockLotRepository(dossierTemp: () async => _dossier)),
      importRepoProvider.overrideWithValue(MockImportRepository()),
      uploadQueueProvider.overrideWith((ref) => UploadQueue(ref.watch(shootingRepoProvider),
          dossier: _dossier, surveillerReseau: false)),
    ],
    child: const CartaScolApp(),
  );
}

Future<void> attendreEcran(WidgetTester t, [int fois = 3]) async {
  for (var i = 0; i < fois; i++) {
    await t.pump(const Duration(milliseconds: 500));
  }
}

/// Écran de connexion (session non restaurée) puis accueil, avec le compte de démonstration.
Future<void> seConnecter(WidgetTester t) async {
  await t.pump();
  await t.pump(const Duration(milliseconds: 100));
  await t.tap(find.text('Se connecter'));
  await attendreEcran(t);
}

Finder onglet(String libelle) =>
    find.descendant(of: find.byType(NavigationBar), matching: find.text(libelle));

void main() {
  setUpAll(initialiserDates);
  setUp(() => _dossier = Directory.systemTemp.createTempSync('cartascol_app_'));
  tearDown(() => _dossier.deleteSync(recursive: true));

  group('premier lancement', () {
    testWidgets('onboarding en trois étapes, connexion, puis accueil personnalisé', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(initial: const Settings()));
      await t.pump();
      expect(find.text('Photographiez en un clin d\'œil'), findsOneWidget);

      await t.tap(find.text('Suivant'));
      await t.pump(const Duration(milliseconds: 500));
      expect(find.text('Validez en toute confiance'), findsOneWidget);

      await t.tap(find.text('Suivant'));
      await t.pump(const Duration(milliseconds: 500));
      expect(find.text('Des cartes prêtes à imprimer'), findsOneWidget);

      await t.tap(find.text('Commencer'));
      await attendreEcran(t, 2);
      expect(find.text('Bienvenue'), findsOneWidget);

      await seConnecter(t);
      expect(find.byType(NavigationBar), findsOneWidget);
      expect(find.textContaining('Démo'), findsWidgets); // « Bonjour, Démo »
    });

    testWidgets('« Passer » mène directement à la connexion', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(initial: const Settings()));
      await t.pump();
      await t.tap(find.text('Passer'));
      await attendreEcran(t, 2);
      expect(find.text('Bienvenue'), findsOneWidget);
    });

    testWidgets('la langue peut être changée dès l\'onboarding', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(initial: const Settings()));
      await t.pump();
      await t.tap(find.text('EN'));
      await t.pump(const Duration(milliseconds: 300));
      expect(find.text('Shoot in a snap'), findsOneWidget);
      expect(find.text('Next'), findsOneWidget);
    });

    testWidgets('onboarding déjà vu : on arrive sur la connexion', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await attendreEcran(t, 2);
      expect(find.text('Bienvenue'), findsOneWidget);
      expect(find.text('Photographiez en un clin d\'œil'), findsNothing);
    });
  });

  group('onglets selon les rôles Keycloak', () {
    testWidgets('démo (photographe + opérateur + gestionnaire) : cinq onglets', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      for (final nom in ['Accueil', 'Séances', 'Validation', 'Import', 'Suivi']) {
        expect(onglet(nom), findsOneWidget, reason: nom);
      }
    });

    testWidgets('opérateur seul : Accueil et Validation', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(auth: AuthFactice(roles: {Roles.operateur})));
      await seConnecter(t);
      expect(onglet('Validation'), findsOneWidget);
      expect(onglet('Séances'), findsNothing);
      expect(onglet('Import'), findsNothing);
      expect(onglet('Suivi'), findsNothing);
    });

    testWidgets('photographe seul : Accueil et Séances', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(auth: AuthFactice(roles: {Roles.photographe})));
      await seConnecter(t);
      expect(onglet('Séances'), findsOneWidget);
      expect(onglet('Validation'), findsNothing);
      expect(find.byIcon(Icons.cloud_upload_outlined), findsWidgets); // file d'envoi
    });

    testWidgets('gestionnaire : pas de file d\'envoi photo, mais Import et Suivi', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(auth: AuthFactice(roles: {Roles.gestionnaire})));
      await seConnecter(t);
      expect(onglet('Import'), findsOneWidget);
      expect(onglet('Suivi'), findsOneWidget);
      expect(onglet('Séances'), findsNothing);
    });

    testWidgets('administrateur : accès à tout', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(auth: AuthFactice(roles: {Roles.admin})));
      await seConnecter(t);
      for (final nom in ['Séances', 'Validation', 'Import', 'Suivi']) {
        expect(onglet(nom), findsOneWidget, reason: nom);
      }
    });

    testWidgets('imprimeur seul : pas de barre d\'onglets, accueil uniquement', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli(auth: AuthFactice(roles: {Roles.imprimeur})));
      await seConnecter(t);
      expect(find.byType(NavigationBar), findsNothing);
      expect(find.text('CartaScol'), findsWidgets);
    });
  });

  group('photographe', () {
    testWidgets('séances, détail d\'une séance et progression', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);

      await t.tap(onglet('Séances'));
      await attendreEcran(t);
      expect(find.text('Classe 6e A'), findsOneWidget);
      expect(find.text('Classe 5e B'), findsOneWidget);
      expect(find.text('Commencer'), findsOneWidget); // bouton flottant

      await t.tap(find.text('Classe 6e A'));
      await attendreEcran(t);
      expect(find.text('Nkoulou Paul'), findsOneWidget);
      expect(find.text('Mbarga Esther'), findsOneWidget);
      expect(find.text('1 / 6 élèves photographiés'), findsOneWidget);
      expect(find.text('À reprendre : photo floue'), findsOneWidget);
      expect(find.text('Photographier le suivant'), findsOneWidget);
    });

    testWidgets('la liste d\'une séance se filtre par nom', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      await t.tap(onglet('Séances'));
      await attendreEcran(t);
      await t.tap(find.text('Classe 6e A'));
      await attendreEcran(t);
      await t.enterText(find.byType(TextField), 'Fotso');
      await t.pump(const Duration(milliseconds: 300));
      expect(find.text('Fotso Linda'), findsOneWidget);
      expect(find.text('Nkoulou Paul'), findsNothing);
    });
  });

  group('opérateur', () {
    testWidgets('valider une photo la retire de la file', (t) async {
      grandEcran(t);
      final shooting = MockShootingRepository();
      await t.pumpWidget(appli(shooting: shooting));
      await seConnecter(t);

      await t.tap(onglet('Validation'));
      await attendreEcran(t);
      expect(find.text('Tchoumi Brice'), findsNWidgets(2)); // une par séance

      await t.tap(find.text('Valider').first);
      await attendreEcran(t);
      expect(find.text('Photo validée'), findsOneWidget);
      await attendreEcran(t); // rechargement de la file
      expect(find.text('Tchoumi Brice'), findsOneWidget);

      final restantes = await t.runAsync(() => shooting.aValider());
      expect(restantes, hasLength(1));
      await t.pump(const Duration(seconds: 6)); // laisse disparaître le message
    });

    testWidgets('rejeter demande un motif, puis remet l\'élève à reprendre', (t) async {
      grandEcran(t);
      final shooting = MockShootingRepository();
      await t.pumpWidget(appli(shooting: shooting));
      await seConnecter(t);
      await t.tap(onglet('Validation'));
      await attendreEcran(t);

      await t.tap(find.text('Rejeter').first);
      await t.pump(const Duration(milliseconds: 400));
      expect(find.text('Motif du rejet'), findsOneWidget);
      await t.enterText(find.byType(TextField), 'yeux fermés');
      await t.tap(find.text('Rejeter la photo'));
      await attendreEcran(t);

      final prises = await t.runAsync(() => shooting.prises('s1'));
      final rejetee = prises!.firstWhere((p) => p.id == 's1-p3');
      expect(rejetee.motifRejet, 'yeux fermés');
      await t.pump(const Duration(seconds: 6));
    });

    testWidgets('un rejet sans motif ne part pas', (t) async {
      grandEcran(t);
      final shooting = MockShootingRepository();
      await t.pumpWidget(appli(shooting: shooting));
      await seConnecter(t);
      await t.tap(onglet('Validation'));
      await attendreEcran(t);
      await t.tap(find.text('Rejeter').first);
      await t.pump(const Duration(milliseconds: 400));
      await t.tap(find.text('Rejeter la photo')); // motif vide
      await attendreEcran(t);
      final restantes = await t.runAsync(() => shooting.aValider());
      expect(restantes, hasLength(2));
    });
  });

  group('gestionnaire', () {
    testWidgets('import : établissement choisi automatiquement, bouton de fichier', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      await t.tap(onglet('Import'));
      await attendreEcran(t);
      expect(find.text('Choisir un fichier'), findsOneWidget);
      expect(find.text('Colonnes attendues'), findsOneWidget);
      expect(find.textContaining('Choisissez d\'abord'), findsNothing);
    });

    testWidgets('suivi : onglet Photos avec l\'avancement de chaque classe', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      await t.tap(onglet('Suivi'));
      await attendreEcran(t);
      expect(find.text('Classe 6e A'), findsOneWidget);
      expect(find.text('Classe 5e B'), findsOneWidget);
      expect(find.textContaining('% de photos validées'), findsWidgets);
      expect(find.text('Nouveau lot'), findsOneWidget); // bouton flottant
      // quitter l'écran avant la fin du test : arrête l'interrogation périodique des lots
      await t.tap(onglet('Accueil'));
      await attendreEcran(t, 8);
    });
  });

  group('réglages', () {
    testWidgets('langue anglaise puis retour : les onglets sont traduits', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      await t.tap(find.byIcon(Icons.settings_outlined));
      await attendreEcran(t, 2);
      expect(find.text('Réglages'), findsOneWidget);

      await t.tap(find.text('English'));
      await t.pump(const Duration(milliseconds: 300));
      expect(find.text('Settings'), findsOneWidget);

      await t.pageBack();
      await attendreEcran(t, 2);
      expect(onglet('Home'), findsOneWidget);
      expect(onglet('Sessions'), findsOneWidget);
    });

    testWidgets('thème sombre', (t) async {
      grandEcran(t);
      await t.pumpWidget(appli());
      await seConnecter(t);
      await t.tap(find.byIcon(Icons.settings_outlined));
      await attendreEcran(t, 2);
      await t.tap(find.text('Sombre'));
      await t.pump(const Duration(milliseconds: 400));
      expect(t.widget<MaterialApp>(find.byType(MaterialApp)).themeMode, ThemeMode.dark);
    });

    testWidgets('déconnexion : retour à l\'écran de connexion', (t) async {
      grandEcran(t);
      final auth = AuthFactice(roles: {Roles.photographe});
      await t.pumpWidget(appli(auth: auth));
      await seConnecter(t);
      await t.tap(find.byIcon(Icons.settings_outlined));
      await attendreEcran(t, 2);
      await t.ensureVisible(find.text('Se déconnecter'));
      await t.tap(find.text('Se déconnecter'));
      await attendreEcran(t);
      expect(auth.deconnexions, 1);
      expect(find.text('Bienvenue'), findsOneWidget);
    });
  });
}
