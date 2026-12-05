import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:intl/date_symbol_data_local.dart';

import 'features/home_page.dart';
import 'features/login_page.dart';
import 'features/onboarding_page.dart';
import 'providers.dart';
import 'settings.dart';
import 'theme.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await initializeDateFormatting('fr');
  await initializeDateFormatting('en');
  final initial = await Prefs.load();
  runApp(ProviderScope(
    overrides: [settingsProvider.overrideWith((ref) => SettingsNotifier(initial))],
    child: const CartaScolApp(),
  ));
}

class CartaScolApp extends ConsumerWidget {
  const CartaScolApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final connecte = ref.watch(connecteProvider);
    final st = ref.watch(settingsProvider);
    return MaterialApp(
      title: 'CartaScol',
      debugShowCheckedModeBanner: false,
      theme: AppTheme.light,
      darkTheme: AppTheme.dark,
      themeMode: st.theme,
      locale: st.locale, // null = langue du téléphone (français par défaut)
      supportedLocales: const [Locale('fr'), Locale('en')],
      localizationsDelegates: const [
        GlobalMaterialLocalizations.delegate,
        GlobalWidgetsLocalizations.delegate,
        GlobalCupertinoLocalizations.delegate,
      ],
      home: AnimatedSwitcher(
        duration: const Duration(milliseconds: 350),
        child: connecte
            ? const HomePage(key: ValueKey('home'))
            : st.onboarded
                ? const LoginPage(key: ValueKey('login'))
                : const OnboardingPage(key: ValueKey('onboarding')),
      ),
    );
  }
}
