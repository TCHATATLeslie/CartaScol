import 'dart:typed_data';

import 'package:cartascol_mobile/config.dart';
import 'package:cartascol_mobile/data/auth_repository.dart';
import 'package:cartascol_mobile/data/etablissement_repository.dart';
import 'package:cartascol_mobile/data/image_repository.dart';
import 'package:cartascol_mobile/data/shooting_repository.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:intl/date_symbol_data_local.dart';

/// Les formats de date « fr » et « en » doivent être chargés (main() le fait en production).
Future<void> initialiserDates() async {
  await initializeDateFormatting('fr');
  await initializeDateFormatting('en');
}

/// Attend (en temps réel) qu'une condition devienne vraie : pour les tests de la file d'envoi.
Future<void> attendre(bool Function() condition, {int ms = 3000}) async {
  final fin = DateTime.now().add(Duration(milliseconds: ms));
  while (!condition()) {
    if (DateTime.now().isAfter(fin)) fail('Délai dépassé en attendant la condition');
    await Future<void>.delayed(const Duration(milliseconds: 20));
  }
}

/// Grand écran de test, pour que les listes affichent tous leurs éléments.
void grandEcran(WidgetTester t) {
  t.view.physicalSize = const Size(900, 1800);
  t.view.devicePixelRatio = 1.0;
  addTearDown(t.view.resetPhysicalSize);
  addTearDown(t.view.resetDevicePixelRatio);
}

/// Enveloppe minimale : fournisseurs, langues et thème.
Widget enveloppe(Widget enfant,
        {Locale locale = const Locale('fr'), List<Override> overrides = const []}) =>
    ProviderScope(
      overrides: overrides,
      child: MaterialApp(
        locale: locale,
        supportedLocales: const [Locale('fr'), Locale('en')],
        localizationsDelegates: const [
          GlobalMaterialLocalizations.delegate,
          GlobalWidgetsLocalizations.delegate,
          GlobalCupertinoLocalizations.delegate,
        ],
        home: Scaffold(body: enfant),
      ),
    );

class AuthFactice implements AuthRepository {
  AuthFactice(
      {this.jeton = 'jeton-123',
      this.roles = const {Roles.photographe},
      this.utilisateur = 'Paul'});
  String? jeton;
  int deconnexions = 0;
  @override
  final Set<String> roles;
  @override
  final String? utilisateur;

  @override
  Future<bool> restore() async => false;
  @override
  Future<void> login() async {}
  @override
  Future<void> logout() async {
    deconnexions++;
    jeton = null;
  }

  @override
  Future<String?> accessToken() async => jeton;
}

class ImagesFactices implements ImageRepository {
  ImagesFactices({this.octets, this.erreur});
  final Uint8List? octets;
  final Object? erreur;

  @override
  Future<InfoImage> info(String imageId) async =>
      InfoImage(id: imageId, statut: StatutImage.traite, scoreQualite: 0.9);

  @override
  Future<Uint8List?> traitee(String imageId) async {
    if (erreur != null) throw erreur!;
    return octets;
  }
}

class EtabsFactices implements EtablissementRepository {
  EtabsFactices(this.liste, [this.classesListe = const []]);
  final List<Etablissement> liste;
  final List<Classe> classesListe;

  @override
  Future<List<Etablissement>> etablissements() async => liste;
  @override
  Future<List<Classe>> classes(String etablissementId) async => classesListe;
}

/// Dépôt « shooting » où seuls les envois et l'avancement sont simulés.
class ShootingFactice implements ShootingRepository {
  ShootingFactice({this.validees = const {}});
  final Map<String, int> validees; // classeId -> nombre de photos validées
  Object? echec;
  int envois = 0;

  @override
  Future<Avancement> avancement(String classeId) async {
    final v = validees[classeId] ?? 0;
    return Avancement(classeId: classeId, total: v + 2, pourcentageValide: 0, parStatut: {
      for (final s in StatutPrise.values) s: s == StatutPrise.validee ? v : 0
    });
  }

  @override
  Future<void> envoyerPhoto({
    required String eleveId,
    required String etablissementId,
    String? seanceId,
    required String chemin,
  }) async {
    envois++;
    if (echec != null) throw echec!;
  }

  @override
  dynamic noSuchMethod(Invocation invocation) => super.noSuchMethod(invocation);
}

const classeA = Classe(id: 'a', libelle: '6e A', niveau: '6e', anneeScolaire: '2026-2027');
const classeB = Classe(id: 'b', libelle: '5e B', niveau: '5e', anneeScolaire: '2026-2027');
const classeAncienne = Classe(id: 'c', libelle: '3e C', niveau: '3e', anneeScolaire: '2025-2026');
const ecole = Etablissement(id: 'e1', nom: 'Lycée Bilingue de Bonamoussadi', codeUai: 'CM0012345');
const ecole2 = Etablissement(id: 'e2', nom: 'Collège Saint-Joseph', codeUai: 'CM0099999');
