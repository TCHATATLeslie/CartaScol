import 'dart:convert';

import 'package:cartascol_mobile/config.dart';
import 'package:cartascol_mobile/data/auth_repository.dart';
import 'package:flutter_test/flutter_test.dart';

String jwt(Map<String, dynamic> claims) {
  String b64(Object o) => base64Url.encode(utf8.encode(jsonEncode(o))).replaceAll('=', '');
  return '${b64({'alg': 'none'})}.${b64(claims)}.signature';
}

void main() {
  test('rôles lus dans realm_access.roles', () {
    final t = jwt({
      'realm_access': {'roles': ['PHOTOGRAPHE', 'OPERATEUR', 'offline_access']}
    });
    expect(rolesJwt(t), {'PHOTOGRAPHE', 'OPERATEUR', 'offline_access'});
    expect(rolesJwt(t).contains(Roles.photographe), isTrue);
  });

  test('jeton absent, illisible ou sans rôles : aucun rôle, sans exception', () {
    expect(rolesJwt(null), isEmpty);
    expect(rolesJwt('pas-un-jeton'), isEmpty);
    expect(rolesJwt(jwt({'sub': 'x'})), isEmpty);
    expect(rolesJwt(jwt({'realm_access': 'bizarre'})), isEmpty);
    expect(rolesJwt(jwt({'realm_access': {'roles': [1, 'ADMIN', null]}})), {'ADMIN'});
  });

  test('nom affiché : given_name, sinon name, sinon preferred_username', () {
    expect(nomJwt(jwt({'given_name': 'Élise', 'name': 'Élise Ndzana', 'preferred_username': 'e'})), 'Élise');
    expect(nomJwt(jwt({'name': 'Paul Mbarga', 'preferred_username': 'p'})), 'Paul Mbarga');
    expect(nomJwt(jwt({'preferred_username': 'photographe1'})), 'photographe1');
    expect(nomJwt(jwt({})), isNull);
    expect(nomJwt(null), isNull);
  });

  test('le sub du jeton (identifiant du photographe) est lisible', () {
    expect(claimsJwt(jwt({'sub': 'uuid-123'}))['sub'], 'uuid-123');
  });

  test('MockAuthRepository : trois rôles et un nom', () async {
    final m = MockAuthRepository();
    expect(m.roles, {Roles.photographe, Roles.operateur, Roles.gestionnaire});
    expect(m.utilisateur, isNotNull);
    expect(await m.restore(), isFalse);
    expect(await m.accessToken(), isNotNull);
  });
}
