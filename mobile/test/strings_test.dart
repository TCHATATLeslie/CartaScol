// Textes FR/EN : rien de vide, rien d'oublié, pluriels corrects, erreurs d'API traduites.
import 'package:cartascol_mobile/api_error.dart';
import 'package:cartascol_mobile/config.dart';
import 'package:cartascol_mobile/l10n/strings.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:cartascol_mobile/quality.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';

const fr = S('fr');
const en = S('en');

Lot lot(StatutLot st) => Lot(
    id: 'l',
    etablissementId: 'e',
    format: 'PDF',
    nbCartes: 10,
    nbCartesTraitees: 4,
    pourcentage: 40,
    statut: st,
    creeLe: DateTime(2026, 12, 3));

/// Textes qui doivent être traduits : le français et l'anglais doivent différer.
List<String> traduits(S s) => [
      s.tagline, s.retry, s.cancel, s.close, s.next, s.skip, s.start, s.loading, s.settings,
      s.welcome, s.loginIntro, s.login, s.demoBanner, s.restoring, s.navHome, s.navSessions,
      s.navReview, s.quickActions, s.tipTitle, s.tipPhotographe, s.tipOperateur,
      s.tipGestionnaire, s.statSessionsLabel, s.statPending, s.statToReview, s.nextSession,
      s.noSessionYet, s.openSessions, s.openReview, s.openImport, s.openTracking,
      s.sessionsEmptyTitle, s.sessionsEmpty, s.fabNextSession, s.fabNextStudent,
      s.searchStudent, s.filterToShoot, s.allDone, s.waitingUpload, s.queueTitle, s.queueEmpty,
      s.queueRetryNow, s.delete, s.queueWaiting, s.cameraHint, s.retake, s.send, s.sendAnyway,
      s.qualityOk, s.reviewEmptyTitle, s.reviewEmpty, s.approve, s.reject, s.rejectTitle,
      s.rejectHint, s.rejectConfirm, s.approved, s.rejected, s.scoreUnknown, s.noPhotoYet,
      s.photoProcessing, s.importTitle, s.importIntro, s.importColumns, s.fabImport,
      s.pickEtablissementFirst, s.linesLabel, s.importedLabel, s.refusedLabel, s.importAllGood,
      s.trackCards, s.pickSchool, s.school, s.noSchool, s.noClass, s.loadFailedRetry, s.noLots,
      s.fabNewLot, s.newLotTitle, s.newLotIntro, s.noApprovedPhoto, s.formatLabel,
      s.formatPdfHelp, s.formatPngHelp, s.yearLabel, s.mixedYears, s.createLot, s.lotAccepted,
      s.download, s.downloading, s.fileHintPdf, s.fileHintZip, s.language, s.theme,
      s.themeLight, s.themeDark, s.account, s.roles, s.about, s.demoMode, s.liveMode, s.logout,
      s.noRole,
    ];

/// Textes identiques dans les deux langues (noms propres, termes techniques) : seulement non vides.
List<String> communs(S s) =>
    [s.appName, s.navImport, s.navTracking, s.trackPhotos, s.classesLabel, s.version, s.langSystem, s.themeSystem];

void main() {
  test('chaque texte traduit existe, est non vide et diffère entre FR et EN', () {
    final f = traduits(fr), e = traduits(en);
    expect(f.length, e.length);
    for (var i = 0; i < f.length; i++) {
      expect(f[i].trim(), isNotEmpty, reason: 'FR #$i');
      expect(e[i].trim(), isNotEmpty, reason: 'EN #$i');
      expect(e[i], isNot(f[i]), reason: 'non traduit : "${f[i]}"');
    }
  });

  test('textes communs non vides', () {
    for (final s in [fr, en]) {
      for (final t in communs(s)) {
        expect(t.trim(), isNotEmpty);
      }
    }
  });

  test('aucun texte ne contient de variable non résolue', () {
    for (final s in [fr, en]) {
      for (final t in [...traduits(s), ...communs(s)]) {
        expect(t, isNot(contains(r'$')));
        expect(t, isNot(contains('null')));
      }
    }
  });

  group('statuts et rôles', () {
    test('statuts de prise : libellés conseillés par API-front.md (9.1)', () {
      expect(fr.statutPrise(StatutPrise.enAttente), 'À photographier');
      expect(fr.statutPrise(StatutPrise.chargee), 'En traitement');
      expect(fr.statutPrise(StatutPrise.aValider), 'À valider');
      expect(fr.statutPrise(StatutPrise.rejetee), 'À reprendre');
    });

    test('tous les statuts sont traduits dans les deux langues', () {
      for (final v in StatutPrise.values) {
        expect(en.statutPrise(v), isNot(fr.statutPrise(v)), reason: '$v');
      }
      for (final v in StatutSeance.values) {
        expect(en.statutSeance(v), isNot(fr.statutSeance(v)), reason: '$v');
      }
      for (final v in StatutLot.values) {
        expect(en.statutLot(v), isNot(fr.statutLot(v)), reason: '$v');
        expect(fr.lotState(lot(v)), isNotEmpty);
        expect(en.lotState(lot(v)), isNotEmpty);
      }
      for (final v in StatutImport.values) {
        expect(en.statutImport(v), isNot(fr.statutImport(v)), reason: '$v');
      }
    });

    test('rôles : les cinq sont traduits, un rôle inconnu reste tel quel', () {
      for (final r in [Roles.admin, Roles.gestionnaire, Roles.photographe, Roles.operateur, Roles.imprimeur]) {
        expect(fr.role(r), isNot(r));
        expect(en.role(r), isNot(r));
      }
      expect(fr.role('AUTRE'), 'AUTRE');
    });

    test('problèmes de qualité photo : tous les types', () {
      for (final t in TypeProbleme.values) {
        final p = Probleme(t, '200×300');
        expect(fr.problemeTexte(p), isNotEmpty);
        expect(en.problemeTexte(p), isNot(fr.problemeTexte(p)), reason: '$t');
      }
      expect(fr.problemeTexte(const Probleme(TypeProbleme.resolution, '200×300')), contains('200×300'));
    });
  });

  group('messages avec paramètres', () {
    test('salutation selon l\'heure', () {
      expect(fr.greeting(0, 'Paul'), 'Bonjour, Paul');
      expect(fr.greeting(11, 'Paul'), 'Bonjour, Paul');
      expect(fr.greeting(12, 'Paul'), 'Bon après-midi, Paul');
      expect(fr.greeting(17, 'Paul'), 'Bon après-midi, Paul');
      expect(fr.greeting(18, 'Paul'), 'Bonsoir, Paul');
      expect(en.greeting(9, 'Paul'), 'Good morning, Paul');
      expect(en.greeting(20, 'Paul'), 'Good evening, Paul');
      expect(fr.greeting(9, null), 'Bonjour');
      expect(fr.greeting(9, ''), 'Bonjour');
    });

    test('sous-titre d\'accueil selon le rôle', () {
      expect(fr.homeSubtitle({Roles.photographe}), contains('photo'));
      expect(fr.homeSubtitle({Roles.operateur}), contains('photos'));
      expect(fr.homeSubtitle({Roles.gestionnaire}), isNotEmpty);
    });

    test('pluriels', () {
      expect(fr.approvedCount(1), '1 photo validée');
      expect(fr.approvedCount(2), '2 photos validées');
      expect(en.approvedCount(1), '1 approved photo');
      expect(en.approvedCount(2), '2 approved photos');
      expect(fr.cardsToProduce(1), '1 carte à produire');
      expect(fr.cardsToProduce(30), '30 cartes à produire');
      expect(en.cardsToProduce(30), '30 cards to produce');
      expect(fr.statSessions(1), '1 séance');
      expect(fr.statSessions(3), '3 séances');
    });

    test('valeurs insérées', () {
      expect(fr.classe('6e A'), 'Classe 6e A');
      expect(en.classe('6e A'), 'Class 6e A');
      expect(fr.classe(null), 'Classe…');
      expect(fr.shotCount(3, 6), '3 / 6 élèves photographiés');
      expect(fr.rejectedReason('photo floue'), 'À reprendre : photo floue');
      expect(fr.rejectedReason(null), contains('photo refusée'));
      expect(fr.score(87), contains('87'));
      expect(fr.validatedPct(47, 30), contains('47'));
      expect(en.lotTitle(25, 'PDF'), '25 cards · PDF');
      expect(fr.line(5, 'matricule'), 'Ligne 5 · matricule');
      expect(fr.line(5, null), 'Ligne 5');
      expect(en.line(5, null), 'Row 5');
      expect(fr.lotState(lot(StatutLot.enCours)), '4 / 10 cartes produites');
    });
  });

  group('erreurs d\'API (section 4 d\'API-front.md)', () {
    ErreurApi e(int? code, {String? detail, bool delai = false}) =>
        ErreurApi(code: code, detail: detail, delai: delai);

    test('400 et 409 affichent le détail du serveur quand il existe', () {
      expect(fr.erreurApi(e(400, detail: 'codeUai : must not be blank')), 'codeUai : must not be blank');
      expect(en.erreurApi(e(409, detail: 'doublon')), 'doublon');
      expect(fr.erreurApi(e(400)), isNotEmpty);
      expect(fr.erreurApi(e(409)), contains('Actualisez'));
      expect(en.erreurApi(e(409)), contains('Refresh'));
    });

    test('chaque code a un message dans les deux langues', () {
      for (final code in [400, 401, 403, 404, 409, 413, 500, 503, 418, -1, null]) {
        final f = fr.erreurApi(e(code)), a = en.erreurApi(e(code));
        expect(f, isNotEmpty, reason: '$code');
        expect(a, isNot(f), reason: '$code');
      }
      expect(fr.erreurApi(e(null, delai: true)), isNot(fr.erreurApi(e(null))));
      expect(fr.erreurApi(e(500)), contains('500'));
    });

    test('403 : rôle insuffisant', () {
      expect(fr.erreurApi(e(403)), contains('Accès refusé'));
      expect(en.erreurApi(e(403)), contains('Access denied'));
    });
  });

  group('onboarding', () {
    test('trois diapos complètes, dans chaque langue', () {
      for (final s in [fr, en]) {
        expect(s.slides, hasLength(3));
        for (final (titre, texte) in s.slides) {
          expect(titre, isNotEmpty);
          expect(texte.length, greaterThan(20));
        }
      }
      expect(en.slides.first.$1, 'Shoot in a snap');
    });
  });

  group('langue du contexte', () {
    Future<String> langueDe(WidgetTester t, Locale locale) async {
      late String lang;
      await t.pumpWidget(enveloppe(
          Builder(builder: (c) {
            lang = c.s.lang;
            return Text(c.s.retry);
          }),
          locale: locale));
      return lang;
    }

    testWidgets('français', (t) async {
      expect(await langueDe(t, const Locale('fr')), 'fr');
      expect(find.text('Réessayer'), findsOneWidget);
    });

    testWidgets('anglais', (t) async {
      expect(await langueDe(t, const Locale('en')), 'en');
      expect(find.text('Try again'), findsOneWidget);
    });
  });
}
