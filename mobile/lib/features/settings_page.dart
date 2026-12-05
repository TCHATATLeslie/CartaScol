import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../config.dart';
import '../l10n/strings.dart';
import '../providers.dart';
import '../settings.dart';
import 'widgets.dart';

class SettingsPage extends ConsumerWidget {
  const SettingsPage({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final s = context.s;
    final st = ref.watch(settingsProvider);
    final notifier = ref.read(settingsProvider.notifier);
    final roles = ref.watch(rolesProvider);
    final nom = ref.read(authRepoProvider).utilisateur;
    final titre = Theme.of(context).textTheme.titleMedium;
    final code = st.locale?.languageCode ?? 'system';

    return Scaffold(
      appBar: AppBar(title: Text(s.settings)),
      body: ListView(padding: const EdgeInsets.symmetric(vertical: 8), children: [
        AppCard(
          child: Row(children: [
            CircleAvatar(
              radius: 26,
              child: Text((nom == null || nom.isEmpty ? '?' : nom[0]).toUpperCase(),
                  style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w700)),
            ),
            const SizedBox(width: 14),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(nom ?? s.account, style: titre),
                const SizedBox(height: 2),
                Text(roles.map(s.role).join(' · '), style: const TextStyle(fontSize: 13)),
              ]),
            ),
          ]),
        ),
        AppCard(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(s.language, style: titre),
            const SizedBox(height: 10),
            SizedBox(
              width: double.infinity,
              child: SegmentedButton<String>(
                showSelectedIcon: false,
                segments: [
                  ButtonSegment(value: 'system', label: Text(s.langSystem)),
                  const ButtonSegment(value: 'fr', label: Text('Français')),
                  const ButtonSegment(value: 'en', label: Text('English')),
                ],
                selected: {code},
                onSelectionChanged: (v) =>
                    notifier.langue(v.first == 'system' ? null : Locale(v.first)),
              ),
            ),
            const SizedBox(height: 18),
            Text(s.theme, style: titre),
            const SizedBox(height: 10),
            SizedBox(
              width: double.infinity,
              child: SegmentedButton<ThemeMode>(
                showSelectedIcon: false,
                segments: [
                  ButtonSegment(value: ThemeMode.system, icon: const Icon(Icons.brightness_auto), label: Text(s.themeSystem)),
                  ButtonSegment(value: ThemeMode.light, icon: const Icon(Icons.light_mode_outlined), label: Text(s.themeLight)),
                  ButtonSegment(value: ThemeMode.dark, icon: const Icon(Icons.dark_mode_outlined), label: Text(s.themeDark)),
                ],
                selected: {st.theme},
                onSelectionChanged: (v) => notifier.theme(v.first),
              ),
            ),
          ]),
        ),
        AppCard(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(s.about, style: titre),
            const SizedBox(height: 10),
            Row(children: [
              const LogoCarta(taille: 40, surFond: false),
              const SizedBox(width: 12),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('CartaScol', style: TextStyle(fontWeight: FontWeight.w700)),
                  Text('${s.version} 0.2.0', style: const TextStyle(fontSize: 12)),
                  Text(Config.useMock ? s.demoMode : s.liveMode, style: const TextStyle(fontSize: 12)),
                ]),
              ),
            ]),
          ]),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
          child: OutlinedButton.icon(
            style: OutlinedButton.styleFrom(foregroundColor: Colors.red),
            icon: const Icon(Icons.logout),
            label: Text(s.logout),
            onPressed: () async {
              // On ferme d'abord cette page, sinon elle resterait affichée au-dessus de la connexion.
              Navigator.of(context).pop();
              await ref.read(authRepoProvider).logout();
              ref.read(connecteProvider.notifier).state = false;
            },
          ),
        ),
      ]),
    );
  }
}
