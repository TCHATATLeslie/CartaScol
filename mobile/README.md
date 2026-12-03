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

## Routes utilisées (API-front.md)
Toutes passent par la gateway `http://localhost:8080` (jamais les ports 8081-8087).
| Écran | Rôle | Appel |
| --- | --- | --- |
| Mes séances | PHOTOGRAPHE | `GET /api/shooting/v1/seances` |
| Classes (libellés) | tous | `GET /api/etablissement/v1/etablissements/{id}/classes` |
| Élèves d'une séance | PHOTOGRAPHE | `GET /api/shooting/v1/seances/{id}/prises` |
| Envoi photo | PHOTOGRAPHE | `POST /api/image/v1/photos` (multipart `fichier` + `eleveId`, `etablissementId`, `seanceId`) → 202 |
| Photos à valider | OPERATEUR | `GET /api/shooting/v1/prises?statut=A_VALIDER` |
| Photo normalisée / score | OPERATEUR | `GET /api/image/v1/images/{imageId}/traitee` et `/images/{imageId}` |
| Valider / rejeter | OPERATEUR | `POST /api/shooting/v1/prises/{id}/validation` `{decision: VALIDER|REJETER, motif?}` |
| Établissements | GESTIONNAIRE | `GET /api/etablissement/v1/etablissements` |
| Import élèves | GESTIONNAIRE | `POST /api/etablissement/v1/etablissements/{id}/imports` puis `GET /imports/{id}` |
| Avancement | GESTIONNAIRE | `GET /api/shooting/v1/classes/{id}/avancement` |
| Lots de cartes | GESTIONNAIRE | `GET /api/generation/v1/lots?etablissementId=…` (rappel toutes les 3 s si lot actif) |

Erreurs : format ProblemDetail, traduit en messages français dans `lib/api_error.dart` (400/401/403/404/409/413/5xx).
Un 401 de la gateway ramène à l'écran de connexion.

## Limites connues de l'API (section 10 d'API-front.md)
- Pas de liste de photographes ni de création de séance côté mobile : la planification se fait depuis le web.
- IMPRIMEUR : pas d'écran, car il ne peut pas lister les établissements (`etablissementId` obligatoire pour lister les lots).
- Téléchargement du fichier d'un lot (`/lots/{id}/fichier`) et création de lot : pas encore faits sur mobile.
- Pas d'en-tête `Idempotency-Key` : le serveur ne le gère pas, un renvoi après timeout peut créer un doublon d'image.

## Structure
```
lib/
  config.dart            URLs, flags (--dart-define)
  api_error.dart         ProblemDetail -> message lisible
  models.dart            modèles et statuts de l'API
  providers.dart         Riverpod : auth, Dio, dépôts
  data/                  auth, shooting, image, etablissement (mock + HTTP)
  features/              login, seances, capture, validation, import, avancement, lots
```
Passer du mock au réel = changer `USE_MOCK` ; l'UI ne change pas.

## Pas encore fait
- Scan QR / matricule, détection de visage sur l'appareil.
- Notifications push (fin de lot, photo rejetée).
- Android : `camera` demande minSdk 21 ; iOS : `NSCameraUsageDescription` obligatoire.
