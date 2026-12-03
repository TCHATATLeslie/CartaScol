import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import 'features/login_page.dart';
import 'features/seances_page.dart';
import 'providers.dart';

void main() => runApp(const ProviderScope(child: CartaScolApp()));

class CartaScolApp extends ConsumerWidget {
  const CartaScolApp({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final connecte = ref.watch(connecteProvider);
    return MaterialApp(
      title: 'CartaScol',
      debugShowCheckedModeBanner: false,
      theme: ThemeData(colorSchemeSeed: const Color(0xFF1B5E8C), useMaterial3: true),
      home: connecte ? const SeancesPage() : const LoginPage(),
    );
  }
}
