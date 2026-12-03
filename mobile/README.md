# CartaScol – application mobile (Flutter)

Écrans selon le rôle Keycloak du jeton : **PHOTOGRAPHE** (séances, viseur guidé, file d'envoi hors-ligne), **OPERATEUR** (validation/rejet des photos), **GESTIONNAIRE** (import CSV/Excel, suivi des lots de cartes), **ADMIN** (tout).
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

## Keycloak
Le client public `cartascol-mobile` (PKCE, redirection `com.cartascol.mobile:/oauthredirect`) existe déjà dans `deploy/keycloak/realm-cartascol.json` : rien à créer. Comptes de test (mot de passe `test`) : `photographe1`, `operateur1`, `gestionnaire1`, `admin1`.

## Photos : ce qui est fait sur le téléphone
- Viseur avec gabarit ovale, puis **contrôle qualité local** (résolution ≥ 600 px, netteté, luminosité) : `lib/quality.dart`. Seuils heuristiques à calibrer.
- **File d'envoi persistante** (`lib/upload_queue.dart`) : la photo est copiée dans le stockage de l'app, envoyée en arrière-plan, relancée avec délai croissant et au retour du réseau. Chaque envoi porte un en-tête `Idempotency-Key` pour éviter les doublons.
- Le recadrage/normalisation reste **côté serveur** (image-service).

## Contrat d'API supposé (à valider avec le backend)
| Usage | Appel |
| --- | --- |
| Mes séances | `GET /api/shooting/v1/seances/mes` → liste de `{id, etablissementId, classeId, classeLibelle?, datePrevue, statut}` |
| Élèves d'une séance | `GET /api/shooting/v1/seances/{id}/prises` → liste de `{id, seanceId, eleveId, classeId, nomEleve, imageId?, statut, motifRejet?}` |
| Envoi photo | `POST /api/image/v1/images` (multipart : `eleveId`, `seanceId?`, `fichier`) + en-tête `Idempotency-Key` |
| Photos à valider | `GET /api/shooting/v1/prises?statut=A_VALIDER` (avec `urlTraitee`, `scoreQualite`) |
| Valider / rejeter | `POST /api/shooting/v1/prises/{id}/validation` ; `POST .../rejet` `{motif}` |
| Import élèves | `POST /api/etablissement/v1/imports` (multipart `fichier`, établissement déduit du jeton) ; `GET .../imports/{id}` → `{id, fichier, nbLignes, nbErreurs, statut, erreurs[]}` |
| Suivi des lots | `GET /api/generation/v1/lots` → liste de `{id, format, nbCartes, nbTachesTotal, nbTachesFinies, statut, creeLe}` |

Les statuts reprennent les CHECK SQL de `shooting-service` (`PLANIFIEE`, `EN_COURS`…, `EN_ATTENTE`, `CHARGEE`, `A_VALIDER`, `VALIDEE`, `REJETEE`).
Ces routes sont des hypothèses : la gateway ne route que les préfixes `/api/<service>/**`.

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

## Pas encore fait
- Écran imprimeur (ordres d'impression et leurs statuts) et création de lot depuis le mobile.
- Scan QR / matricule, détection de visage sur l'appareil.
- Notifications push (fin de lot, photo rejetée).
- Android : `camera` demande minSdk 21 ; iOS : `NSCameraUsageDescription` obligatoire.
