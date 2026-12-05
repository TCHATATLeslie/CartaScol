import 'dart:typed_data';

import 'package:cartascol_mobile/quality.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:image/image.dart' as img;

Uint8List _jpg(int w, int h, int Function(int x, int y) lum) {
  final im = img.Image(width: w, height: h);
  for (var y = 0; y < h; y++) {
    for (var x = 0; x < w; x++) {
      final v = lum(x, y);
      im.setPixelRgb(x, y, v, v, v);
    }
  }
  return Uint8List.fromList(img.encodeJpg(im));
}

void main() {
  test('image uniforme = floue', () {
    final r = analyserPhoto(_jpg(800, 800, (_, __) => 128));
    expect(r.ok, isFalse);
    expect(r.problemes.map((p) => p.type), contains(TypeProbleme.flou));
  });

  test('damier contrasté = acceptée', () {
    final r = analyserPhoto(_jpg(800, 800, (x, y) => ((x ~/ 8 + y ~/ 8) % 2 == 0) ? 40 : 215));
    expect(r.ok, isTrue);
  });

  test('résolution trop faible', () {
    final r = analyserPhoto(_jpg(280, 380, (x, y) => ((x ~/ 8 + y ~/ 8) % 2 == 0) ? 40 : 215));
    expect(r.problemes.map((p) => p.type), contains(TypeProbleme.resolution));
  });

  test('trop sombre', () {
    final r = analyserPhoto(_jpg(800, 800, (x, y) => ((x ~/ 8 + y ~/ 8) % 2 == 0) ? 5 : 40));
    expect(r.problemes.map((p) => p.type), contains(TypeProbleme.sombre));
  });
}
