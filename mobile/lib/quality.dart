import 'dart:typed_data';

import 'package:image/image.dart' as img;

/// Contrôle rapide fait sur le téléphone AVANT l'envoi, pour éviter des allers-retours
/// avec le serveur (image-service). Les seuils sont heuristiques : à calibrer sur de vraies photos.
class QualiteResultat {
  final bool ok;
  final List<String> problemes;
  const QualiteResultat(this.ok, this.problemes);
}

QualiteResultat analyserPhoto(Uint8List octets) {
  final src = img.decodeImage(octets);
  if (src == null) return const QualiteResultat(false, ['Image illisible']);
  final pb = <String>[];
  // Exigences d'image-service : JPEG/PNG, 8 Mo max, au moins 300 × 400 px (portrait ou paysage).
  final court = src.width < src.height ? src.width : src.height;
  final long = src.width < src.height ? src.height : src.width;
  if (court < 300 || long < 400) {
    pb.add('Résolution trop faible (${src.width}×${src.height}, minimum 300×400)');
  }
  if (octets.length > 8 * 1000 * 1000) pb.add('Fichier trop lourd (8 Mo maximum)');
  final g = img.grayscale(img.copyResize(src, width: 160));
  var somme = 0.0, lap = 0.0, lap2 = 0.0;
  var n = 0;
  for (var y = 1; y < g.height - 1; y++) {
    for (var x = 1; x < g.width - 1; x++) {
      final c = g.getPixel(x, y).r.toDouble();
      somme += c;
      final l = 4 * c -
          g.getPixel(x - 1, y).r -
          g.getPixel(x + 1, y).r -
          g.getPixel(x, y - 1).r -
          g.getPixel(x, y + 1).r;
      lap += l;
      lap2 += l * l;
      n++;
    }
  }
  if (n > 0) {
    final moyenne = somme / n;
    final nettete = lap2 / n - (lap / n) * (lap / n); // variance du laplacien
    if (nettete < 60) pb.add('Photo floue');
    if (moyenne < 70) pb.add('Trop sombre');
    if (moyenne > 200) pb.add('Trop claire');
  }
  return QualiteResultat(pb.isEmpty, pb);
}
