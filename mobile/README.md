# CartaScol – application mobile (Flutter)

Écrans selon le rôle Keycloak du jeton : **PHOTOGRAPHE** (séances, viseur guidé, file d'envoi hors-ligne), **OPERATEUR** (validation/rejet des photos), **GESTIONNAIRE** (import CSV/Excel, suivi des photos et des cartes), **ADMIN** (tout).
Par défaut l'app tourne en **mode simulé** (`USE_MOCK=true`) : aucun backend nécessaire.

## Design et langues
- **Parcours** : onboarding (3 diapos, premier lancement) → connexion → Accueil personnalisé (« Bonjour, Paul », chiffres clés et astuce selon le rôle) → onglets selon les rôles Keycloak.
- **Boutons flottants** : « Commencer » (séances), « Photographier le suivant » (détail d'une séance), « Choisir un fichier » (import).
- **Langues** : français et anglais (`lib/l10n/strings.dart`), choix dans Réglages ou sur l'écran d'accueil/connexion ; par défaut, la langue du téléphone. Pour ajouter une langue : ajouter son code dans `S.t` et `supportedLocales`.
- **Thème** : clair, sombre ou automatique (Réglages), palette « Prune & Or » dans `lib/theme.dart` (classe `Brand`, modifiable en un seul endroit).
- Préférences (langue, thème, onboarding vu) enregistrées sur l'appareil.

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
| Nouveau lot | GESTIONNAIRE | `POST /api/generation/v1/lots` (classes à photo validée, année `AAAA-AAAA`, `PDF` ou `PNG`) → 202 |
| Fichier du lot | GESTIONNAIRE | `GET /api/generation/v1/lots/{id}/fichier` puis feuille de partage du téléphone |

Erreurs : format ProblemDetail, traduit en messages français dans `lib/api_error.dart` (400/401/403/404/409/413/5xx).
Un 401 de la gateway ramène à l'écran de connexion.

## Limites connues de l'API (section 10 d'API-front.md)
- Pas de liste de photographes ni de création de séance côté mobile : la planification se fait depuis le web.
- IMPRIMEUR : pas d'écran, car il ne peut pas lister les établissements (`etablissementId` obligatoire pour lister les lots).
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

## Tests
`flutter pub get && flutter analyze && flutter test`

| Fichier | Ce qu'il vérifie |
| --- | --- |
| `api_contract_test` | les exemples JSON d'API-front.md sont lus par les modèles, tous les statuts de la section 9 sont reconnus |
| `http_repositories_test` | chaque appel HTTP (méthode, chemin, paramètres, corps multipart/JSON) correspond aux routes de l'API, via un faux serveur |
| `dio_provider_test` | jeton Bearer, gateway uniquement, retour à la connexion sur 401 |
| `mock_repositories_test` | le mode démo se comporte comme l'API |
| `upload_queue_test` | file d'envoi : reprise, refus définitifs, remplacement, persistance |
| `auth_jwt_test` | rôles et nom lus dans le jeton Keycloak |
| `strings_test` | textes FR/EN complets, pluriels, messages d'erreur d'API |
| `settings_test`, `widgets_test` | préférences, composants communs |
| `app_flow_test`, `nouveau_lot_test` | parcours complets : onboarding, connexion, onglets par rôle, séances, validation, réglages, création de lot |
| `quality_test` | contrôle qualité photo |

Non testé automatiquement : la caméra, le sélecteur de fichier, la connexion Keycloak réelle (AppAuth), le partage du fichier d'un lot. À essayer sur téléphone avec `--dart-define=USE_MOCK=false`.
