import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../l10n/strings.dart';
import '../providers.dart';
import '../theme.dart';
import 'widgets.dart';

/// Premier lancement : trois écrans de présentation, puis la connexion.
class OnboardingPage extends ConsumerStatefulWidget {
  const OnboardingPage({super.key});
  @override
  ConsumerState<OnboardingPage> createState() => _OnboardingPageState();
}

class _OnboardingPageState extends ConsumerState<OnboardingPage> {
  final _ctrl = PageController();
  int _i = 0;

  static const _icones = [Icons.photo_camera_outlined, Icons.fact_check_outlined, Icons.style_outlined];

  void _terminer() => ref.read(settingsNotifier).terminerOnboarding();

  @override
  void dispose() {
    _ctrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final slides = s.slides;
    final dernier = _i == slides.length - 1;
    return Scaffold(
      body: Container(
        decoration: const BoxDecoration(gradient: Brand.gradient),
        child: SafeArea(
          child: Column(children: [
            Padding(
              padding: const EdgeInsets.fromLTRB(20, 8, 12, 0),
              child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
                const LangueSwitch(surFond: true),
                TextButton(
                    onPressed: _terminer,
                    child: Text(s.skip, style: const TextStyle(color: Colors.white))),
              ]),
            ),
            Expanded(
              child: PageView.builder(
                controller: _ctrl,
                itemCount: slides.length,
                onPageChanged: (v) => setState(() => _i = v),
                itemBuilder: (_, k) => Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 32),
                  child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
                    if (k == 0) ...[
                      const LogoCarta(taille: 72),
                      const SizedBox(height: 28),
                    ],
                    Container(
                      width: 150,
                      height: 150,
                      decoration: BoxDecoration(
                        color: Colors.white.withOpacity(0.16),
                        shape: BoxShape.circle,
                        border: Border.all(color: Colors.white38, width: 2),
                      ),
                      child: Icon(_icones[k], size: 72, color: Colors.white),
                    ),
                    const SizedBox(height: 36),
                    Text(slides[k].$1,
                        textAlign: TextAlign.center,
                        style: const TextStyle(
                            color: Colors.white, fontSize: 26, fontWeight: FontWeight.w800)),
                    const SizedBox(height: 14),
                    Text(slides[k].$2,
                        textAlign: TextAlign.center,
                        style: const TextStyle(color: Colors.white70, fontSize: 16, height: 1.4)),
                  ]),
                ),
              ),
            ),
            Row(mainAxisAlignment: MainAxisAlignment.center, children: [
              for (var k = 0; k < slides.length; k++)
                AnimatedContainer(
                  duration: const Duration(milliseconds: 250),
                  margin: const EdgeInsets.all(4),
                  width: k == _i ? 28 : 8,
                  height: 8,
                  decoration: BoxDecoration(
                      color: k == _i ? Brand.or : Colors.white54,
                      borderRadius: BorderRadius.circular(8)),
                ),
            ]),
            Padding(
              padding: const EdgeInsets.fromLTRB(28, 24, 28, 28),
              child: FilledButton(
                style: FilledButton.styleFrom(backgroundColor: Colors.white, foregroundColor: Brand.pruneProfond),
                onPressed: dernier
                    ? _terminer
                    : () => _ctrl.nextPage(
                        duration: const Duration(milliseconds: 350), curve: Curves.easeOut),
                child: Text(dernier ? s.start : s.next),
              ),
            ),
          ]),
        ),
      ),
    );
  }
}
