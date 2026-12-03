import 'dart:io';

import 'package:camera/camera.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';

import '../models.dart';
import '../quality.dart';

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
  String? _erreur;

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
      if (!mounted) return c.dispose();
      setState(() => _ctrl = c);
    } catch (e) {
      if (mounted) setState(() => _erreur = 'Caméra indisponible : $e');
    }
  }

  @override
  void dispose() {
    _ctrl?.dispose();
    super.dispose();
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
    final c = _ctrl;
    return Scaffold(
      backgroundColor: Colors.black,
      appBar: AppBar(title: Text(widget.prise.nomEleve)),
      body: _erreur != null
          ? Center(child: Text(_erreur!, style: const TextStyle(color: Colors.white)))
          : c == null
              ? const Center(child: CircularProgressIndicator())
              : _photo == null
                  ? _viseur(c)
                  : _revue(),
    );
  }

  Widget _viseur(CameraController c) => Stack(children: [
        Center(child: CameraPreview(c)),
        const Positioned.fill(child: CustomPaint(painter: _Gabarit())),
        const Positioned(
          top: 12,
          left: 0,
          right: 0,
          child: Text('Visage centré dans l\'ovale, épaules visibles',
              textAlign: TextAlign.center, style: TextStyle(color: Colors.white)),
        ),
        Positioned(
          bottom: 32,
          left: 0,
          right: 0,
          child: Center(
            child: FloatingActionButton.large(
                onPressed: _occupe ? null : _capturer, child: const Icon(Icons.camera_alt)),
          ),
        ),
      ]);

  Widget _revue() {
    final q = _qualite!;
    return Column(children: [
      Expanded(child: Image.file(File(_photo!.path))),
      Container(
        color: Colors.white,
        width: double.infinity,
        padding: const EdgeInsets.all(16),
        child: Column(children: [
          if (q.ok)
            const Text('Qualité correcte')
          else
            for (final p in q.problemes)
              Text(p, style: const TextStyle(color: Colors.red, fontWeight: FontWeight.bold)),
          const SizedBox(height: 12),
          Row(children: [
            Expanded(
                child: OutlinedButton(
                    onPressed: () => setState(() => _photo = null),
                    child: const Text('Reprendre'))),
            const SizedBox(width: 12),
            Expanded(
                child: FilledButton(
                    onPressed: () => Navigator.pop(context, _photo),
                    child: Text(q.ok ? 'Envoyer' : 'Envoyer quand même'))),
          ]),
        ]),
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
