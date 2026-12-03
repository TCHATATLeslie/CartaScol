import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:image_picker/image_picker.dart';

import '../models.dart';
import '../providers.dart';

class CapturePage extends ConsumerStatefulWidget {
  const CapturePage({super.key, required this.prise});
  final PrisePhoto prise;
  @override
  ConsumerState<CapturePage> createState() => _CapturePageState();
}

class _CapturePageState extends ConsumerState<CapturePage> {
  XFile? _photo;
  bool _envoi = false;

  Future<void> _prendre() async {
    final p = await ImagePicker().pickImage(
        source: ImageSource.camera,
        maxWidth: 1600,
        imageQuality: 85,
        preferredCameraDevice: CameraDevice.rear);
    if (p != null) setState(() => _photo = p);
  }

  Future<void> _envoyer() async {
    setState(() => _envoi = true);
    try {
      await ref
          .read(shootingRepoProvider)
          .envoyerPhoto(prise: widget.prise, cheminFichier: _photo!.path);
      if (mounted) Navigator.pop(context, true);
    } catch (e) {
      if (!mounted) return;
      setState(() => _envoi = false);
      ScaffoldMessenger.of(context)
          .showSnackBar(SnackBar(content: Text("Échec de l'envoi : $e")));
    }
  }

  @override
  Widget build(BuildContext context) => Scaffold(
        appBar: AppBar(title: Text(widget.prise.nomEleve)),
        body: Padding(
          padding: const EdgeInsets.all(16),
          child: Column(children: [
            Expanded(
              child: _photo == null
                  ? const Center(child: Text('Aucune photo prise'))
                  : Image.file(File(_photo!.path)),
            ),
            const SizedBox(height: 16),
            Row(children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: _envoi ? null : _prendre,
                  icon: const Icon(Icons.camera_alt),
                  label: Text(_photo == null ? 'Prendre la photo' : 'Reprendre'),
                ),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: FilledButton.icon(
                  onPressed: _photo == null || _envoi ? null : _envoyer,
                  icon: const Icon(Icons.upload),
                  label: const Text('Envoyer'),
                ),
              ),
            ]),
          ]),
        ),
      );
}
