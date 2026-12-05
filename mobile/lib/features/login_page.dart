import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../config.dart';
import '../l10n/strings.dart';
import '../providers.dart';
import '../theme.dart';
import 'widgets.dart';

class LoginPage extends ConsumerStatefulWidget {
  const LoginPage({super.key});
  @override
  ConsumerState<LoginPage> createState() => _LoginPageState();
}

class _LoginPageState extends ConsumerState<LoginPage> {
  bool _occupe = false;
  bool _restauration = true; // écran de reprise de session tant qu'on ne sait pas

  @override
  void initState() {
    super.initState();
    // Reprise de session si un refresh token est stocké.
    WidgetsBinding.instance.addPostFrameCallback((_) async {
      final ok = await ref.read(authRepoProvider).restore();
      if (ok) {
        ref.read(connecteProvider.notifier).state = true;
      } else if (mounted) {
        setState(() => _restauration = false);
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
            .showSnackBar(SnackBar(content: Text(context.s.loginFailed(e))));
      }
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final cs = Theme.of(context).colorScheme;
    if (_restauration) {
      return Scaffold(
        body: Container(
          decoration: const BoxDecoration(gradient: Brand.gradient),
          child: Center(
            child: Column(mainAxisSize: MainAxisSize.min, children: [
              const LogoCarta(taille: 88),
              const SizedBox(height: 28),
              const CircularProgressIndicator(color: Colors.white),
              const SizedBox(height: 16),
              Text(s.restoring, style: const TextStyle(color: Colors.white70)),
            ]),
          ),
        ),
      );
    }
    return Scaffold(
      body: Column(children: [
        Expanded(
          flex: 5,
          child: Container(
            width: double.infinity,
            decoration: const BoxDecoration(gradient: Brand.gradient),
            child: SafeArea(
              bottom: false,
              child: Stack(children: [
                const Positioned(right: 16, top: 8, child: LangueSwitch(surFond: true)),
                Center(
                  child: FadeSlideIn(
                    child: Column(mainAxisSize: MainAxisSize.min, children: [
                      const LogoCarta(taille: 96),
                      const SizedBox(height: 24),
                      const Text('CartaScol',
                          style: TextStyle(
                              color: Colors.white, fontSize: 34, fontWeight: FontWeight.w800, letterSpacing: 0.5)),
                      const SizedBox(height: 6),
                      Text(s.tagline, style: const TextStyle(color: Colors.white70, fontSize: 15)),
                    ]),
                  ),
                ),
              ]),
            ),
          ),
        ),
        Expanded(
          flex: 4,
          child: Container(
            width: double.infinity,
            transform: Matrix4.translationValues(0, -24, 0),
            padding: const EdgeInsets.fromLTRB(28, 32, 28, 24),
            decoration: BoxDecoration(
              color: Theme.of(context).scaffoldBackgroundColor,
              borderRadius: const BorderRadius.vertical(top: Radius.circular(32)),
            ),
            child: SafeArea(
              top: false,
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(s.welcome, style: Theme.of(context).textTheme.headlineMedium?.copyWith(fontWeight: FontWeight.w800)),
                const SizedBox(height: 8),
                Text(s.loginIntro, style: TextStyle(color: cs.onSurfaceVariant, height: 1.4)),
                const Spacer(),
                if (Config.useMock)
                  Container(
                    margin: const EdgeInsets.only(bottom: 12),
                    padding: const EdgeInsets.all(12),
                    decoration: BoxDecoration(
                        color: Brand.or.withOpacity(0.18), borderRadius: BorderRadius.circular(12)),
                    child: Row(children: [
                      const Icon(Icons.science_outlined, size: 20),
                      const SizedBox(width: 8),
                      Expanded(child: Text(s.demoBanner, style: const TextStyle(fontSize: 13))),
                    ]),
                  ),
                FilledButton.icon(
                  onPressed: _occupe ? null : _connexion,
                  icon: _occupe
                      ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2))
                      : const Icon(Icons.login),
                  label: Text(s.login),
                ),
              ]),
            ),
          ),
        ),
      ]),
    );
  }
}
