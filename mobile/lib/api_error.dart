import 'package:dio/dio.dart';

/// Transforme une erreur réseau/API (ProblemDetail RFC 7807 de la gateway) en message
/// lisible pour l'utilisateur. Codes : voir section 4 de API-front.md.
String messageErreur(Object e) {
  if (e is! DioException) return 'Une erreur inattendue est survenue.';
  final code = e.response?.statusCode;
  final data = e.response?.data;
  final detail = data is Map ? data['detail'] as String? : null;
  switch (code) {
    case 400:
      return detail ?? 'Donnée invalide. Vérifiez les informations saisies.';
    case 401:
      return 'Session expirée. Veuillez vous reconnecter.';
    case 403:
      return "Accès refusé : votre rôle ne permet pas cette action.";
    case 404:
      return detail ?? 'Élément introuvable, ou fichier pas encore prêt.';
    case 409:
      return detail ??
          "Action impossible dans l'état actuel. Actualisez la liste puis réessayez.";
    case 413:
      return 'Fichier trop volumineux.';
    case null:
      return switch (e.type) {
        DioExceptionType.connectionTimeout ||
        DioExceptionType.sendTimeout ||
        DioExceptionType.receiveTimeout =>
          'Le serveur met trop de temps à répondre. Réessayez.',
        _ => 'Serveur injoignable. Vérifiez votre connexion réseau.',
      };
    default:
      return code >= 500
          ? 'Erreur du serveur (code $code). Réessayez dans un instant.'
          : 'Erreur inattendue (code $code).';
  }
}

/// Une photo refusée par le serveur pour une raison propre au fichier ou aux droits
/// (400, 403, 413) ne sera jamais acceptée en la renvoyant telle quelle.
bool estRefusDefinitif(Object e) =>
    e is DioException && const {400, 403, 413}.contains(e.response?.statusCode);
