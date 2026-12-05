import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

/// Préférences de l'utilisateur : langue (null = langue du téléphone), thème, onboarding vu.
class Settings {
  final Locale? locale;
  final ThemeMode theme;
  final bool onboarded;
  const Settings({this.locale, this.theme = ThemeMode.system, this.onboarded = false});

  Settings copyWith({Locale? locale, bool effacerLocale = false, ThemeMode? theme, bool? onboarded}) =>
      Settings(
        locale: effacerLocale ? null : (locale ?? this.locale),
        theme: theme ?? this.theme,
        onboarded: onboarded ?? this.onboarded,
      );
}

class Prefs {
  static const _s = FlutterSecureStorage();

  static Future<Settings> load() async {
    try {
      final lang = await _s.read(key: 'pref_lang');
      final theme = await _s.read(key: 'pref_theme');
      final onboarded = await _s.read(key: 'pref_onboarded');
      return Settings(
        locale: (lang == 'fr' || lang == 'en') ? Locale(lang!) : null,
        theme: switch (theme) {
          'light' => ThemeMode.light,
          'dark' => ThemeMode.dark,
          _ => ThemeMode.system,
        },
        onboarded: onboarded == '1',
      );
    } catch (_) {
      return const Settings();
    }
  }

  static Future<void> save(Settings st) async {
    try {
      final lang = st.locale?.languageCode;
      if (lang == null) {
        await _s.delete(key: 'pref_lang');
      } else {
        await _s.write(key: 'pref_lang', value: lang);
      }
      await _s.write(
          key: 'pref_theme',
          value: switch (st.theme) {
            ThemeMode.light => 'light',
            ThemeMode.dark => 'dark',
            ThemeMode.system => 'system',
          });
      await _s.write(key: 'pref_onboarded', value: st.onboarded ? '1' : '0');
    } catch (_) {}
  }
}

class SettingsNotifier extends StateNotifier<Settings> {
  SettingsNotifier(super.initial);

  void _maj(Settings s) {
    state = s;
    Prefs.save(s);
  }

  /// `null` = suivre la langue du téléphone.
  void langue(Locale? l) => _maj(l == null ? state.copyWith(effacerLocale: true) : state.copyWith(locale: l));
  void theme(ThemeMode m) => _maj(state.copyWith(theme: m));
  void terminerOnboarding() => _maj(state.copyWith(onboarded: true));
}

final settingsProvider = StateNotifierProvider<SettingsNotifier, Settings>(
    (_) => throw UnimplementedError('Surchargé dans main()'));
