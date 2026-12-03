/// Paramètres surchargeables : flutter run --dart-define=USE_MOCK=false
/// Avec `adb reverse tcp:8080 tcp:8080` et `tcp:8180 tcp:8180`, localhost
/// fonctionne sur le téléphone et l'issuer Keycloak reste identique à celui du backend.
class Config {
  static const useMock = bool.fromEnvironment('USE_MOCK', defaultValue: true);
  static const apiBase =
      String.fromEnvironment('API_BASE', defaultValue: 'http://localhost:8080');
  static const keycloakIssuer = String.fromEnvironment('KEYCLOAK_ISSUER',
      defaultValue: 'http://localhost:8180/realms/cartascol');
  static const allowInsecure =
      bool.fromEnvironment('ALLOW_INSECURE', defaultValue: true);
  static const clientId = 'cartascol-mobile';
  static const redirectUri = 'com.cartascol.mobile:/oauthredirect';
}

/// Rôles du realm cartascol (realm_access.roles).
class Roles {
  static const admin = 'ADMIN';
  static const gestionnaire = 'GESTIONNAIRE';
  static const photographe = 'PHOTOGRAPHE';
  static const operateur = 'OPERATEUR';
  static const imprimeur = 'IMPRIMEUR';
}
