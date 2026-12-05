import 'package:flutter/material.dart';

/// Identité visuelle « Prune & Or » : la prune profonde évoque la toge et le sérieux d'une
/// institution scolaire, l'or celui d'un blason ; le rose apporte une touche vivante.
/// Fond crème côté clair pour une impression papier/carton, plutôt que le blanc froid.
/// Pour changer de palette, il suffit de modifier ces constantes.
class Brand {
  static const prune = Color(0xFF4A1D5E);
  static const pruneProfond = Color(0xFF2A0F3A);
  static const orchidee = Color(0xFF8E3FA8);
  static const rose = Color(0xFFE8648B);
  static const or = Color(0xFFF2B632);
  static const creme = Color(0xFFFAF5EE);

  static const gradient = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [pruneProfond, prune, orchidee],
  );
}

class AppTheme {
  static ThemeData get light => _build(Brightness.light);
  static ThemeData get dark => _build(Brightness.dark);

  static ThemeData _build(Brightness b) {
    final clair = b == Brightness.light;
    final scheme = ColorScheme.fromSeed(
      seedColor: Brand.prune,
      secondary: Brand.rose,
      tertiary: Brand.or,
      brightness: b,
    ).copyWith(surface: clair ? const Color(0xFFFFFDF9) : const Color(0xFF1F1626));
    return ThemeData(
      useMaterial3: true,
      colorScheme: scheme,
      scaffoldBackgroundColor:
          clair ? Brand.creme : const Color(0xFF150E1B),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          minimumSize: const Size.fromHeight(52),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
          textStyle: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
        ),
      ),
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          minimumSize: const Size.fromHeight(48),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
        ),
      ),
      navigationBarTheme: NavigationBarThemeData(
        height: 68,
        indicatorColor: scheme.primaryContainer,
        labelTextStyle: WidgetStateProperty.all(
            const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
      ),
      floatingActionButtonTheme: FloatingActionButtonThemeData(
        backgroundColor: Brand.or,
        foregroundColor: const Color(0xFF2A0F3A),
        extendedTextStyle: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
      ),
      snackBarTheme: SnackBarThemeData(
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
      ),
      chipTheme: ChipThemeData(
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
        side: BorderSide.none,
      ),
    );
  }
}
