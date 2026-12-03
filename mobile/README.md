# CartaScol – application mobile (Flutter)

Périmètre actuel : rôle **photographe** (séances, liste d'élèves, prise de photo, envoi).
Par défaut l'app tourne en **mode simulé** (`USE_MOCK=true`) : aucun backend nécessaire.

## Démarrage
```bash
cd mobile
flutter create --platforms=android,ios --org com.cartascol --project-name cartascol_mobile .
flutter pub get
flutter test
flutter run                         # mode simulé
flutter run --dart-define=USE_MOCK=false   # contre la gateway + Keycloak
```
`flutter create .` génère seulement les dossiers `android/` et `ios/` ; il ne touche pas à `lib/`.

## Réglages natifs à faire une fois
- **Android** `android/app/build.gradle(.kts)` : dans `defaultConfig`, ajouter
  `manifestPlaceholders["appAuthRedirectScheme"] = "com.cartascol.mobile"`.
- **Android** `AndroidManifest.xml` : ajouter `<uses-permission android:name="android.permission.INTERNET"/>`
  et, pour du HTTP en dev, `android:usesCleartextTraffic="true"` sur `<application>`.
- **iOS** `Info.plist` : ajouter `NSCameraUsageDescription` (ex. « Photographier les élèves »).
- Sur téléphone branché en dev : `adb reverse tcp:8080 tcp:8080 && adb reverse tcp:8180 tcp:8180`
  (garde `localhost` valide, donc l'issuer du jeton reste celui attendu par le backend).

## Client Keycloak à créer (realm `cartascol`)
Le realm fourni n'a que `cartascol-web`. Ajouter un client public pour le mobile :
```json
{ "clientId": "cartascol-mobile", "publicClient": true,
  "standardFlowEnabled": true, "directAccessGrantsEnabled": false,
  "redirectUris": ["com.cartascol.mobile:/oauthredirect"],
  "attributes": { "pkce.code.challenge.method": "S256" } }
```
Utilisateur de test : `photographe1` / `test`.

## Contrat d'API supposé (à valider avec le backend)
| Usage | Appel |
| --- | --- |
| Mes séances | `GET /api/shooting/v1/seances/mes` → liste de `{id, etablissementId, classeId, classeLibelle?, datePrevue, statut}` |
| Élèves d'une séance | `GET /api/shooting/v1/seances/{id}/prises` → liste de `{id, seanceId, eleveId, classeId, nomEleve, imageId?, statut, motifRejet?}` |
| Envoi photo | `POST /api/image/v1/images` (multipart : `eleveId`, `seanceId`, `fichier`) |

Les statuts reprennent les CHECK SQL de `shooting-service` (`PLANIFIEE`, `EN_COURS`…, `EN_ATTENTE`, `CHARGEE`, `A_VALIDER`, `VALIDEE`, `REJETEE`).
Les routes sont des hypothèses : seule la route `/api/shooting/**` et `/api/image/**` existe côté gateway.

## Structure
```
lib/
  config.dart            URLs, flags (--dart-define)
  models.dart            Seance, PrisePhoto, enums
  providers.dart         Riverpod : auth, Dio, dépôts
  data/                  auth_repository.dart (mock + Keycloak), shooting_repository.dart (mock + HTTP)
  features/              login, seances, seance_detail, capture
```
Passer du mock au réel = changer `USE_MOCK` ; l'UI ne change pas.

## Suite logique
1. File d'envoi hors-ligne (zone à réseau faible) avec relance automatique.
2. Écran opérateur (validation/rejet des photos) si c'est aussi votre périmètre.
3. Scan du QR / matricule pour retrouver un élève rapidement.
4. Intégration CI (`flutter analyze`, `flutter test`).
