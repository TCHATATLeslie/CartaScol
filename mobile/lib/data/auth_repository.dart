import 'dart:convert';

import 'package:flutter_appauth/flutter_appauth.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../config.dart';

/// Contenu (claims) d'un jeton JWT, ou une table vide si le jeton est absent ou illisible.
Map<String, dynamic> claimsJwt(String? jwt) {
  if (jwt == null) return {};
  try {
    return jsonDecode(utf8.decode(base64Url.decode(base64Url.normalize(jwt.split('.')[1]))))
        as Map<String, dynamic>;
  } catch (_) {
    return {};
  }
}

/// Rôles du realm : `realm_access.roles`.
Set<String> rolesJwt(String? jwt) {
  final r = claimsJwt(jwt)['realm_access'];
  final roles = r is Map ? r['roles'] : null;
  return roles is List ? roles.whereType<String>().toSet() : <String>{};
}

/// Nom affichable : `given_name`, sinon `name`, sinon `preferred_username`.
String? nomJwt(String? jwt) {
  final c = claimsJwt(jwt);
  return (c['given_name'] ?? c['name'] ?? c['preferred_username']) as String?;
}

abstract class AuthRepository {
  Future<bool> restore();
  Future<void> login();
  Future<void> logout();
  Future<String?> accessToken();
  Set<String> get roles;

  /// Prénom ou nom affichable, lu dans le jeton (given_name, name ou preferred_username).
  String? get utilisateur;
}

/// Sans Keycloak : accepte tout.
class MockAuthRepository implements AuthRepository {
  @override
  Future<bool> restore() async => false;
  @override
  Future<void> login() async =>
      Future<void>.delayed(const Duration(milliseconds: 400));
  @override
  Future<void> logout() async {}
  @override
  Future<String?> accessToken() async => 'mock-token';
  @override
  Set<String> get roles => {Roles.photographe, Roles.operateur, Roles.gestionnaire};
  @override
  String? get utilisateur => 'Démo';
}

/// Keycloak (realm cartascol) via OIDC + PKCE. Voir README pour le client `cartascol-mobile`.
class KeycloakAuthRepository implements AuthRepository {
  static const _scopes = ['openid', 'profile'];
  final _appAuth = const FlutterAppAuth();
  final _store = const FlutterSecureStorage();
  String? _access, _refresh;
  DateTime? _exp;

  Future<void> _save(String? a, String? r, DateTime? e) async {
    _access = a;
    _refresh = r;
    _exp = e;
    if (r == null) {
      await _store.delete(key: 'refresh');
    } else {
      await _store.write(key: 'refresh', value: r);
    }
  }

  @override
  Future<bool> restore() async {
    _refresh = await _store.read(key: 'refresh');
    return _refresh != null && await _refreshTokens();
  }

  Future<bool> _refreshTokens() async {
    try {
      final r = await _appAuth.token(TokenRequest(
        Config.clientId,
        Config.redirectUri,
        issuer: Config.keycloakIssuer,
        refreshToken: _refresh,
        scopes: _scopes,
        allowInsecureConnections: Config.allowInsecure,
      ));
      await _save(
          r.accessToken, r.refreshToken ?? _refresh, r.accessTokenExpirationDateTime);
      return r.accessToken != null;
    } catch (_) {
      await logout();
      return false;
    }
  }

  @override
  Future<void> login() async {
    final r = await _appAuth.authorizeAndExchangeCode(AuthorizationTokenRequest(
      Config.clientId,
      Config.redirectUri,
      issuer: Config.keycloakIssuer,
      scopes: _scopes,
      allowInsecureConnections: Config.allowInsecure,
    ));
    await _save(r.accessToken, r.refreshToken, r.accessTokenExpirationDateTime);
  }

  @override
  Future<void> logout() => _save(null, null, null);

  @override
  Future<String?> accessToken() async {
    final exp = _exp;
    if (exp != null &&
        exp.isBefore(DateTime.now().add(const Duration(seconds: 30)))) {
      await _refreshTokens();
    }
    return _access;
  }

  @override
  Set<String> get roles => rolesJwt(_access);

  @override
  String? get utilisateur => nomJwt(_access);
}
