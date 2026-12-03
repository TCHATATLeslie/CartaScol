import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../providers.dart';

class LoginPage extends ConsumerStatefulWidget {
  const LoginPage({super.key});
  @override
  ConsumerState<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends ConsumerState<LoginPage> {
  bool _occupe = false;

  @override
  void initState() {
    super.initState();
    // Reprise de session si un refresh token est stocké.
    WidgetsBinding.instance.addPostFrameCallback((_) async {
      if (await ref.read(authRepoProvider).restore()) {
        ref.read(connecteProvider.notifier).state = true;
      }
    });
  }

  Future<void> _connexion() async {
    setState(() => _occupe = true);
    try {
      await ref.read(authRepoProvider).login();
      ref.read(connecteProvider.notifier).state = true;
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context)
            .showSnackBar(SnackBar(content: Text('Connexion impossible : $e')));
      }
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        body: Center(
          child: Padding(
            padding: const EdgeInsets.all(32),
            child: Column(mainAxisSize: MainAxisSize.min, children: [
              const Icon(Icons.badge_outlined, size: 72),
              const SizedBox(height: 12),
              Text('CartaScol', style: Theme.of(context).textTheme.headlineMedium),
              const SizedBox(height: 32),
              FilledButton(
                onPressed: _occupe ? null : _connexion,
                child: _occupe
                    ? const SizedBox(
                        width: 20,
                        height: 20,
                        child: CircularProgressIndicator(strokeWidth: 2))
                    : const Text('Se connecter'),
              ),
            ]),
          ),
        ),
      );
}
