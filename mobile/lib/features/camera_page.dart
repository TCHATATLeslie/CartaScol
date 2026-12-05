import 'dart:io';

import 'package:camera/camera.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';

import '../l10n/strings.dart';
import '../models.dart';
import '../quality.dart';
import '../theme.dart';

/// Viseur avec gabarit ovale + contrôle qualité sur l'appareil. Retourne le XFile retenu.
class CameraPage extends StatefulWidget {
  const CameraPage({super.key, required this.prise});
  final PrisePhoto prise;
  @override
  State<CameraPage> createState() => _CameraPageState();
}

class _CameraPageState extends State<CameraPage> {
  CameraController? _ctrl;
  XFile? _photo;
  QualiteResultat? _qualite;
  bool _occupe = false;
  bool _flash = false;
  Object? _erreur;

  @override
  void initState() {
    super.initState();
    _init();
  }

  Future<void> _init() async {
    try {
      final cams = await availableCameras();
      final desc = cams.firstWhere((d) => d.lensDirection == CameraLensDirection.back,
          orElse: () => cams.first);
      final c = CameraController(desc, ResolutionPreset.high, enableAudio: false);
      await c.initialize();
      try {
        await c.setFlashMode(FlashMode.off);
      } catch (_) {}
      if (!mounted) return c.dispose();
      setState(() => _ctrl = c);
    } catch (e) {
      if (mounted) setState(() => _erreur = e);
    }
  }

  @override
  void dispose() {
    _ctrl?.dispose();
    super.dispose();
  }

  Future<void> _basculerFlash() async {
    try {
      await _ctrl!.setFlashMode(_flash ? FlashMode.off : FlashMode.auto);
      setState(() => _flash = !_flash);
    } catch (_) {}
  }

  Future<void> _capturer() async {
    setState(() => _occupe = true);
    try {
      final f = await _ctrl!.takePicture();
      final q = await compute(analyserPhoto, await f.readAsBytes());
      if (mounted) setState(() => (_photo, _qualite) = (f, q));
    } finally {
      if (mounted) setState(() => _occupe = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final s = context.s;
    final c = _ctrl;
    return Scaffold(
      backgroundColor: Colors.black,
      appBar: AppBar(
        backgroundColor: Colors.black,
        foregroundColor: Colors.white,
        title: Text(widget.prise.nomEleve),
      ),
      body: _erreur != null
          ? Center(
              child: Padding(
                  padding: const EdgeInsets.all(24),
                  child: Text(s.cameraUnavailable(_erreur!),
                      textAlign: TextAlign.center, style: const TextStyle(color: Colors.white))))
          : c == null
              ? const Center(child: CircularProgressIndicator(color: Colors.white))
              : _photo == null
                  ? _viseur(s, c)
                  : _revue(s),
    );
  }

  Widget _viseur(S s, CameraController c) {
    final taille = c.value.previewSize;
    return Stack(children: [
      Positioned.fill(
        child: taille == null
            ? CameraPreview(c)
            : ClipRect(
                child: FittedBox(
                  fit: BoxFit.cover,
                  child: SizedBox(
                      width: taille.height, height: taille.width, child: CameraPreview(c)),
                ),
              ),
      ),
      const Positioned.fill(child: CustomPaint(painter: _Gabarit())),
      Positioned(
        top: 12,
        left: 24,
        right: 24,
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
          decoration: BoxDecoration(color: Colors.black54, borderRadius: BorderRadius.circular(20)),
          child: Text(s.cameraHint,
              textAlign: TextAlign.center, style: const TextStyle(color: Colors.white)),
        ),
      ),
      Positioned(
        bottom: 32,
        left: 0,
        right: 0,
        child: Row(mainAxisAlignment: MainAxisAlignment.spaceEvenly, children: [
          IconButton.filledTonal(
            onPressed: _basculerFlash,
            icon: Icon(_flash ? Icons.flash_auto : Icons.flash_off),
          ),
          GestureDetector(
            onTap: _occupe ? null : _capturer,
            child: Container(
              width: 80,
              height: 80,
              padding: const EdgeInsets.all(6),
              decoration: BoxDecoration(
                  shape: BoxShape.circle, border: Border.all(color: Colors.white, width: 4)),
              child: Container(
                decoration: BoxDecoration(
                    shape: BoxShape.circle, color: _occupe ? Colors.grey : Brand.or),
                child: _occupe
                    ? const Padding(
                        padding: EdgeInsets.all(20),
                        child: CircularProgressIndicator(strokeWidth: 3, color: Colors.white))
                    : null,
              ),
            ),
          ),
          const SizedBox(width: 48), // équilibre visuel avec le bouton flash
        ]),
      ),
    ]);
  }

  Widget _revue(S s) {
    final q = _qualite!;
    return Column(children: [
      Expanded(child: Image.file(File(_photo!.path))),
      Container(
        width: double.infinity,
        padding: const EdgeInsets.all(20),
        decoration: BoxDecoration(
          color: Theme.of(context).colorScheme.surface,
          borderRadius: const BorderRadius.vertical(top: Radius.circular(28)),
        ),
        child: SafeArea(
          top: false,
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            if (q.ok)
              Row(children: [
                const Icon(Icons.check_circle, color: Colors.green),
                const SizedBox(width: 8),
                Text(s.qualityOk, style: const TextStyle(fontWeight: FontWeight.w700)),
              ])
            else
              for (final p in q.problemes)
                Padding(
                  padding: const EdgeInsets.only(bottom: 4),
                  child: Row(children: [
                    const Icon(Icons.warning_amber_rounded, color: Colors.red),
                    const SizedBox(width: 8),
                    Expanded(
                        child: Text(s.problemeTexte(p),
                            style: const TextStyle(color: Colors.red, fontWeight: FontWeight.w700))),
                  ]),
                ),
            const SizedBox(height: 14),
            Row(children: [
              Expanded(
                  child: OutlinedButton(
                      onPressed: () => setState(() => _photo = null), child: Text(s.retake))),
              const SizedBox(width: 12),
              Expanded(
                  child: FilledButton(
                      onPressed: () => Navigator.pop(context, _photo),
                      child: Text(q.ok ? s.send : s.sendAnyway))),
            ]),
          ]),
        ),
      ),
    ]);
  }
}

class _Gabarit extends CustomPainter {
  const _Gabarit();
  @override
  void paint(Canvas canvas, Size s) {
    final ovale = Rect.fromCenter(
        center: Offset(s.width / 2, s.height * 0.42), width: s.width * 0.7, height: s.width * 0.9);
    final fond = Path.combine(PathOperation.difference, Path()..addRect(Offset.zero & s),
        Path()..addOval(ovale));
    canvas.drawPath(fond, Paint()..color = Colors.black54);
    canvas.drawOval(
        ovale,
        Paint()
          ..style = PaintingStyle.stroke
          ..strokeWidth = 3
          ..color = Colors.white);
  }

  @override
  bool shouldRepaint(_) => false;
}
