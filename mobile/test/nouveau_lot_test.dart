// Écran « Nouveau lot de cartes » (POST /api/generation/v1/lots).
import 'dart:io';

import 'package:cartascol_mobile/data/etablissement_repository.dart';
import 'package:cartascol_mobile/data/shooting_repository.dart';
import 'package:cartascol_mobile/features/nouveau_lot_page.dart';
import 'package:cartascol_mobile/models.dart';
import 'package:cartascol_mobile/providers.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';

import 'support/faux.dart';

/// Page d'appel : ouvre le formulaire et affiche son résultat (true = lot demandé).
class _Appelant extends StatefulWidget {
  const _Appelant();
  @override
  State<_Appelant> createState() => _AppelantState();
}

class _AppelantState extends State<_Appelant> {
  bool? resultat;
  @override
  Widget build(BuildContext context) => Column(children: [
        TextButton(
          onPressed: () async {
            final r = await Navigator.push<bool>(context,
                MaterialPageRoute(builder: (_) => const NouveauLotPage(etablissementId: 'e1')));
            setState(() => resultat = r);
          },
          child: const Text('Ouvrir'),
        ),
        Text(resultat == true ? 'Lot créé' : 'Rien'),
      ]);
}

class _LotsEspion extends MockLotRepository {
  _LotsEspion(Directory d) : super(dossierTemp: () async => d);
  final demandes = <Map<String, Object>>[];

  @override
  Future<Lot> creerLot({
    required String etablissementId,
    required String nomEtablissement,
    required List<String> classeIds,
    required String anneeScolaire,
    required String format,
  }) {
    demandes.add({
      'etablissementId': etablissementId,
      'nomEtablissement': nomEtablissement,
      'classeIds': classeIds,
      'anneeScolaire': anneeScolaire,
      'format': format,
    });
    return super.creerLot(
        etablissementId: etablissementId,
        nomEtablissement: nomEtablissement,
        classeIds: classeIds,
        anneeScolaire: anneeScolaire,
        format: format);
  }
}

void main() {
  late Directory tmp;
  setUpAll(initialiserDates);
  setUp(() => tmp = Directory.systemTemp.createTempSync('cartascol_nl_'));
  tearDown(() => tmp.deleteSync(recursive: true));

  List<Override> depots({
    required ShootingRepository shooting,
    required LotRepository lots,
    required EtablissementRepository etabs,
  }) =>
      [
        shootingRepoProvider.overrideWithValue(shooting),
        lotRepoProvider.overrideWithValue(lots),
        etablissementRepoProvider.overrideWithValue(etabs),
      ];

  Future<void> ouvrir(WidgetTester t) async {
    await t.tap(find.text('Ouvrir'));
    await t.pump(const Duration(milliseconds: 500));
    await t.pump(const Duration(milliseconds: 500));
  }

  Finder bouton() => find.ancestor(
      of: find.text('Lancer la production'), matching: find.bySubtype<FilledButton>());

  testWidgets('une classe sans photo validée ne peut pas être cochée', (t) async {
    grandEcran(t);
    await t.pumpWidget(enveloppe(const _Appelant(),
        overrides: depots(
            shooting: ShootingFactice(validees: {'a': 0, 'b': 0}),
            lots: _LotsEspion(tmp),
            etabs: EtabsFactices([ecole], [classeA, classeB]))));
    await ouvrir(t);
    expect(find.text('Aucune photo validée pour l\'instant'), findsNWidgets(2));
    expect(t.widget<FilledButton>(bouton()).onPressed, isNull);
    final cases = t.widgetList<CheckboxListTile>(find.byType(CheckboxListTile));
    expect(cases.every((c) => c.onChanged == null), isTrue);
  });

  testWidgets('choisir une classe active le bouton et affiche le nombre de cartes', (t) async {
    grandEcran(t);
    await t.pumpWidget(enveloppe(const _Appelant(),
        overrides: depots(
            shooting: ShootingFactice(validees: {'a': 12, 'b': 0}),
            lots: _LotsEspion(tmp),
            etabs: EtabsFactices([ecole], [classeA, classeB]))));
    await ouvrir(t);
    expect(find.text('12 photos validées'), findsOneWidget);
    expect(find.textContaining('0 carte'), findsOneWidget);

    await t.tap(find.byType(CheckboxListTile).first);
    await t.pump();
    expect(find.textContaining('12 cartes à produire'), findsOneWidget);
    expect(find.textContaining('2026-2027'), findsWidgets);
    expect(t.widget<FilledButton>(bouton()).onPressed, isNotNull);
  });

  testWidgets('lancer : envoie la demande de l\'API (8.1) et revient avec succès', (t) async {
    grandEcran(t);
    final lots = _LotsEspion(tmp);
    await t.pumpWidget(enveloppe(const _Appelant(),
        overrides: depots(
            shooting: ShootingFactice(validees: {'a': 12, 'b': 5}),
            lots: lots,
            etabs: EtabsFactices([ecole], [classeA, classeB]))));
    await ouvrir(t);
    await t.tap(find.byType(CheckboxListTile).at(0));
    await t.tap(find.byType(CheckboxListTile).at(1));
    await t.pump();
    expect(find.textContaining('17 cartes à produire'), findsOneWidget);
    await t.tap(find.text('PNG'));
    await t.pump();

    await t.tap(find.text('Lancer la production'));
    await t.pump(const Duration(milliseconds: 600));
    await t.pump(const Duration(milliseconds: 600));

    expect(lots.demandes, hasLength(1));
    expect(lots.demandes.single, {
      'etablissementId': 'e1',
      'nomEtablissement': 'Lycée Bilingue de Bonamoussadi',
      'classeIds': ['a', 'b'],
      'anneeScolaire': '2026-2027',
      'format': 'PNG',
    });
    expect(find.text('Lot créé'), findsOneWidget); // le formulaire s'est refermé
  });

  testWidgets('classes d\'années différentes : message et bouton bloqué', (t) async {
    grandEcran(t);
    await t.pumpWidget(enveloppe(const _Appelant(),
        overrides: depots(
            shooting: ShootingFactice(validees: {'a': 3, 'c': 3}),
            lots: _LotsEspion(tmp),
            etabs: EtabsFactices([ecole], [classeA, classeAncienne]))));
    await ouvrir(t);
    await t.tap(find.byType(CheckboxListTile).at(0));
    await t.tap(find.byType(CheckboxListTile).at(1));
    await t.pump();
    expect(find.textContaining('pas la même année scolaire'), findsOneWidget);
    expect(t.widget<FilledButton>(bouton()).onPressed, isNull);
  });

  testWidgets('en anglais', (t) async {
    grandEcran(t);
    await t.pumpWidget(enveloppe(const _Appelant(),
        locale: const Locale('en'),
        overrides: depots(
            shooting: ShootingFactice(validees: {'a': 1, 'b': 0}),
            lots: _LotsEspion(tmp),
            etabs: EtabsFactices([ecole], [classeA, classeB]))));
    await t.tap(find.text('Ouvrir'));
    await t.pump(const Duration(milliseconds: 500));
    await t.pump(const Duration(milliseconds: 500));
    expect(find.text('New card batch'), findsOneWidget);
    expect(find.text('1 approved photo'), findsOneWidget);
    expect(find.text('Start production'), findsOneWidget);
  });
}
