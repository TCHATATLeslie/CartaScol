import 'package:flutter_appauth/flutter_appauth.dart';
import 'package:flutter_secure_storage/flutter_secure_storage.dart';

import '../config.dart';

abstract class AuthRepository {
  Future<bool> restore();
  Future<void> login();
  Future<void> logout();
  Future<String?> accessToken();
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
}

/// Keycloak (realm cartascol) via OIDC + PKCE. Voir README pour le client `cartascol-mobile`.
class KeycloakAuthRepository implements AuthRepository {
  static const _scopes = ['openid', 'profile', 'offline_access'];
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
}
