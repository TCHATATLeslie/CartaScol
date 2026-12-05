import 'package:cartascol_mobile/settings.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('valeurs par défaut : langue du téléphone, thème automatique, onboarding à faire', () {
    const s = Settings();
    expect(s.locale, isNull);
    expect(s.theme, ThemeMode.system);
    expect(s.onboarded, isFalse);
  });

  test('changer de langue, puis revenir à la langue du téléphone', () {
    final n = SettingsNotifier(const Settings());
    n.langue(const Locale('en'));
    expect(n.state.locale, const Locale('en'));
    n.langue(const Locale('fr'));
    expect(n.state.locale, const Locale('fr'));
    n.langue(null);
    expect(n.state.locale, isNull);
  });

  test('thème et onboarding', () {
    final n = SettingsNotifier(const Settings());
    n.theme(ThemeMode.dark);
    n.terminerOnboarding();
    expect(n.state.theme, ThemeMode.dark);
    expect(n.state.onboarded, isTrue);
    n.langue(const Locale('en'));
    expect(n.state.theme, ThemeMode.dark); // un réglage ne réinitialise pas les autres
    expect(n.state.onboarded, isTrue);
  });

  test('copyWith conserve les valeurs non modifiées', () {
    const s = Settings(locale: Locale('en'), theme: ThemeMode.light, onboarded: true);
    final c = s.copyWith(theme: ThemeMode.dark);
    expect(c.locale, const Locale('en'));
    expect(c.onboarded, isTrue);
    expect(c.theme, ThemeMode.dark);
  });

  test('lecture des préférences sans stockage disponible : valeurs par défaut, sans exception', () async {
    final s = await Prefs.load();
    expect(s.onboarded, isFalse);
    expect(s.locale, isNull);
  });
}
