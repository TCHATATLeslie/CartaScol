import 'package:flutter/widgets.dart';

import '../api_error.dart';
import '../config.dart';
import '../models.dart';
import '../quality.dart';

/// Textes de l'application en français et en anglais (sans génération de code).
/// Usage : `context.s.accueil`. La langue vient de `MaterialApp.locale` (réglage de
/// l'utilisateur) ou, à défaut, de la langue du téléphone ; le français est le défaut.
class S {
  const S(this.lang);
  final String lang;
  bool get en => lang == 'en';
  String t(String fr, String en) => this.en ? en : fr;

  static S of(BuildContext c) =>
      S(Localizations.localeOf(c).languageCode == 'en' ? 'en' : 'fr');

  // --- Général ---
  String get appName => 'CartaScol';
  String get tagline => t('La carte scolaire, simplement.', 'School ID cards, made simple.');
  String get retry => t('Réessayer', 'Try again');
  String get cancel => t('Annuler', 'Cancel');
  String get close => t('Fermer', 'Close');
  String get next => t('Suivant', 'Next');
  String get skip => t('Passer', 'Skip');
  String get start => t('Commencer', 'Get started');
  String get loading => t('Chargement…', 'Loading…');
  String get settings => t('Réglages', 'Settings');

  // --- Onboarding ---
  List<(String, String)> get slides => [
        (
          t('Photographiez en un clin d\'œil', 'Shoot in a snap'),
          t('Choisissez votre séance, cadrez chaque élève dans le gabarit et envoyez. '
              'Pas de réseau ? La photo part toute seule dès qu\'il revient.',
              'Pick your session, frame each student in the guide and send. '
              'No network? The photo goes out on its own as soon as it\'s back.')
        ),
        (
          t('Validez en toute confiance', 'Approve with confidence'),
          t('Les photos sont recadrées automatiquement. L\'opérateur valide ou '
              'rejette avec un motif : l\'élève est alors à reprendre.',
              'Photos are cropped automatically. The operator approves or rejects '
              'with a reason: the student is then retaken.')
        ),
        (
          t('Des cartes prêtes à imprimer', 'Cards ready to print'),
          t('Suivez l\'avancement de chaque classe et la production des cartes '
              'en PDF ou PNG, en temps quasi réel.',
              'Follow each class\'s progress and the card production in PDF or PNG, '
              'almost in real time.')
        ),
      ];

  // --- Connexion ---
  String get welcome => t('Bienvenue', 'Welcome');
  String get loginIntro => t('Connectez-vous avec votre compte CartaScol pour accéder à vos séances, validations et suivis.',
      'Sign in with your CartaScol account to access your sessions, approvals and tracking.');
  String get login => t('Se connecter', 'Sign in');
  String get demoBanner => t('Mode démo : aucune connexion réelle n\'est nécessaire.',
      'Demo mode: no real sign-in is needed.');
  String loginFailed(Object e) => t('Connexion impossible : $e', 'Could not sign in: $e');
  String get restoring => t('Reprise de votre session…', 'Restoring your session…');

  // --- Navigation et accueil ---
  String get navHome => t('Accueil', 'Home');
  String get navSessions => t('Séances', 'Sessions');
  String get navReview => t('Validation', 'Review');
  String get navImport => t('Import', 'Import');
  String get navTracking => t('Suivi', 'Tracking');

  String greeting(int hour, String? nom) {
    final moment = hour < 12
        ? t('Bonjour', 'Good morning')
        : hour < 18
            ? t('Bon après-midi', 'Good afternoon')
            : t('Bonsoir', 'Good evening');
    return nom == null || nom.isEmpty ? moment : '$moment, $nom';
  }

  String homeSubtitle(Set<String> roles) {
    if (roles.contains(Roles.photographe)) {
      return t('Prêt pour la prochaine séance photo ?', 'Ready for the next photo session?');
    }
    if (roles.contains(Roles.operateur)) {
      return t('Des photos attendent votre regard.', 'Some photos are waiting for your review.');
    }
    return t('Voici l\'essentiel de votre journée.', 'Here\'s your day at a glance.');
  }

  String get quickActions => t('Actions rapides', 'Quick actions');
  String get tipTitle => t('Astuce', 'Tip');
  String get tipPhotographe => t(
      'Placez le visage dans l\'ovale, épaules visibles, face à la lumière : c\'est la meilleure garantie d\'une photo validée du premier coup.',
      'Place the face inside the oval, shoulders visible, facing the light: the best way to get a photo approved first time.');
  String get tipOperateur => t(
      'Rejetez avec un motif précis (flou, yeux fermés…) : le photographe saura quoi corriger.',
      'Reject with a precise reason (blurry, eyes closed…): the photographer will know what to fix.');
  String get tipGestionnaire => t(
      'Importez la liste des élèves d\'abord : les classes sont créées automatiquement par l\'import.',
      'Import the student list first: classes are created automatically by the import.');
  String statSessions(int n) => t('$n séance${n > 1 ? 's' : ''}', '$n session${n > 1 ? 's' : ''}');
  String get statSessionsLabel => t('Mes séances', 'My sessions');
  String get statPending => t('Photos en attente d\'envoi', 'Photos waiting to upload');
  String get statToReview => t('Photos à valider', 'Photos to review');
  String get nextSession => t('Prochaine séance', 'Next session');
  String get noSessionYet => t('Aucune séance planifiée pour le moment.', 'No session planned yet.');
  String get openSessions => t('Voir mes séances', 'View my sessions');
  String get openReview => t('Ouvrir la validation', 'Open review');
  String get openImport => t('Importer des élèves', 'Import students');
  String get openTracking => t('Suivre l\'avancement', 'Track progress');

  // --- Séances ---
  String get sessionsEmptyTitle => t('Aucune séance', 'No sessions');
  String get sessionsEmpty => t(
      'Aucune séance ne vous est assignée pour l\'instant. Votre gestionnaire doit en planifier une.',
      'No session is assigned to you yet. Your manager needs to plan one.');
  String classe(String? libelle) =>
      libelle == null ? t('Classe…', 'Class…') : t('Classe $libelle', 'Class $libelle');
  String get fabNextSession => t('Commencer', 'Start');
  String get fabNextStudent => t('Photographier le suivant', 'Shoot next student');
  String get searchStudent => t('Rechercher un élève', 'Search a student');
  String get filterToShoot => t('À photographier', 'To shoot');
  String shotCount(int faites, int total) =>
      t('$faites / $total élèves photographiés', '$faites / $total students photographed');
  String get allDone => t('Bravo, toute la classe est photographiée !', 'Well done, the whole class is photographed!');
  String get waitingUpload => t('En attente d\'envoi…', 'Waiting to upload…');
  String rejectedReason(String? m) => t('À reprendre : ${m ?? 'photo refusée'}', 'Retake: ${m ?? 'photo rejected'}');
  String photoRefused(String e) => t('Photo refusée : $e', 'Photo refused: $e');
  String get queueTitle => t('File d\'envoi', 'Upload queue');
  String get queueEmpty => t('Toutes les photos sont envoyées.', 'All photos are uploaded.');
  String get queueRetryNow => t('Relancer maintenant', 'Retry now');
  String get delete => t('Supprimer', 'Delete');
  String queueRetrying(int n, String e) =>
      t('Nouvelle tentative (échec n°$n) : $e', 'Retrying (failure #$n): $e');
  String queueRefused(String e) =>
      t('Refusée par le serveur : $e. Reprenez la photo.', 'Refused by the server: $e. Please retake the photo.');
  String get queueWaiting => t('En attente d\'envoi', 'Waiting to upload');

  // --- Caméra ---
  String get cameraHint => t('Visage centré dans l\'ovale, épaules visibles', 'Face centered in the oval, shoulders visible');
  String cameraUnavailable(Object e) => t('Caméra indisponible : $e', 'Camera unavailable: $e');
  String get retake => t('Reprendre', 'Retake');
  String get send => t('Envoyer', 'Send');
  String get sendAnyway => t('Envoyer quand même', 'Send anyway');
  String get qualityOk => t('Qualité correcte', 'Good quality');
  String problemeTexte(Probleme p) => switch (p.type) {
        TypeProbleme.illisible => t('Image illisible', 'Unreadable image'),
        TypeProbleme.resolution =>
          t('Résolution trop faible (${p.detail}, minimum 300×400)', 'Resolution too low (${p.detail}, minimum 300×400)'),
        TypeProbleme.lourd => t('Fichier trop lourd (8 Mo maximum)', 'File too large (8 MB maximum)'),
        TypeProbleme.flou => t('Photo floue', 'Blurry photo'),
        TypeProbleme.sombre => t('Trop sombre', 'Too dark'),
        TypeProbleme.claire => t('Trop claire', 'Too bright'),
      };

  // --- Validation ---
  String get reviewEmptyTitle => t('Tout est à jour', 'All caught up');
  String get reviewEmpty => t('Aucune photo en attente de validation.', 'No photos waiting for review.');
  String get approve => t('Valider', 'Approve');
  String get reject => t('Rejeter', 'Reject');
  String get rejectTitle => t('Motif du rejet', 'Reason for rejection');
  String get rejectHint => t('Ex. photo floue, yeux fermés…', 'E.g. blurry, eyes closed…');
  String get rejectConfirm => t('Rejeter la photo', 'Reject photo');
  String get approved => t('Photo validée', 'Photo approved');
  String get rejected => t('Photo rejetée : l\'élève sera à rephotographier', 'Photo rejected: the student will be retaken');
  String get scoreUnknown => t('Score de qualité indisponible', 'Quality score unavailable');
  String score(int pct) => t('Qualité $pct %', 'Quality $pct%');
  String get noPhotoYet => t('Pas encore de photo', 'No photo yet');
  String get photoProcessing => t('Photo en cours de traitement…', 'Photo is being processed…');

  // --- Import ---
  String get importTitle => t('Importer des élèves', 'Import students');
  String get importIntro => t(
      'Envoyez un fichier CSV (séparateur « ; ») ou Excel (.xlsx) de 10 Mo maximum. Les classes sont créées automatiquement.',
      'Upload a CSV file (« ; » separator) or an Excel file (.xlsx), 10 MB max. Classes are created automatically.');
  String get importColumns => t('Colonnes attendues', 'Expected columns');
  String get importColumnsList => 'matricule · nom · prenom · date_naissance (jj/mm/aaaa) · sexe · classe · niveau ('
      '${t('facultatif', 'optional')})';
  String get fabImport => t('Choisir un fichier', 'Choose a file');
  String get pickEtablissementFirst => t('Choisissez d\'abord un établissement.', 'Pick a school first.');
  String get linesLabel => t('Lignes', 'Rows');
  String get importedLabel => t('Importés', 'Imported');
  String get refusedLabel => t('Refusées', 'Rejected');
  String get importAllGood => t('Tous les élèves ont été importés.', 'All students were imported.');
  String line(int n, String? champ) => t('Ligne $n', 'Row $n') + (champ == null ? '' : ' · $champ');
  String statutImport(StatutImport s) => switch (s) {
        StatutImport.enCours => t('Import en cours…', 'Importing…'),
        StatutImport.termine => t('Import terminé', 'Import complete'),
        StatutImport.termineAvecErreurs => t('Terminé avec des lignes refusées', 'Done, some rows were rejected'),
        StatutImport.echec => t('Échec de l\'import', 'Import failed'),
      };

  // --- Suivi ---
  String get trackPhotos => t('Photos', 'Photos');
  String get trackCards => t('Cartes', 'Cards');
  String get pickSchool => t('Choisissez un établissement.', 'Pick a school.');
  String get school => t('Établissement', 'School');
  String get noSchool => t('Aucun établissement. Un administrateur doit d\'abord en créer un.',
      'No school yet. An administrator must create one first.');
  String get noClass => t('Aucune classe : importez d\'abord la liste des élèves.', 'No class: import the student list first.');
  String get loadFailedRetry => t('Chargement impossible, réessayer', 'Could not load, try again');
  String validatedPct(int pct, int total) =>
      t('$pct % de photos validées · $total élèves', '$pct% of photos approved · $total students');
  String get noLots => t('Aucun lot de cartes pour cet établissement.', 'No card batch for this school.');
  String lotTitle(int n, String format) => t('$n cartes · $format', '$n cards · $format');
  String requestedOn(String d) => t('Demandé le $d', 'Requested on $d');
  String lotState(Lot l) => switch (l.statut) {
        StatutLot.enAttente => t('Lot accepté, en file de production', 'Batch accepted, waiting in the queue'),
        StatutLot.enCours => t('${l.nbCartesTraitees} / ${l.nbCartes} cartes produites', '${l.nbCartesTraitees} / ${l.nbCartes} cards produced'),
        StatutLot.genere => t('Fichier prêt (${l.nbCartes} cartes)', 'File ready (${l.nbCartes} cards)'),
        StatutLot.echec => t('Aucune carte n\'a pu être produite', 'No card could be produced'),
      };
  String statutLot(StatutLot s) => switch (s) {
        StatutLot.enAttente => t('En attente', 'Queued'),
        StatutLot.enCours => t('En production', 'In production'),
        StatutLot.genere => t('Fichier prêt', 'File ready'),
        StatutLot.echec => t('Échec', 'Failed'),
      };

  // --- Nouveau lot de cartes ---
  String get fabNewLot => t('Nouveau lot', 'New batch');
  String get newLotTitle => t('Nouveau lot de cartes', 'New card batch');
  String get newLotIntro => t(
      'Seuls les élèves dont la photo est validée reçoivent une carte. Choisissez les classes à produire.',
      'Only students whose photo is approved get a card. Pick the classes to produce.');
  String get classesLabel => t('Classes', 'Classes');
  String approvedCount(int n) => t('$n photo${n > 1 ? 's' : ''} validée${n > 1 ? 's' : ''}', '$n approved photo${n > 1 ? 's' : ''}');
  String get noApprovedPhoto => t('Aucune photo validée pour l\'instant', 'No approved photo yet');
  String get formatLabel => t('Format du fichier', 'File format');
  String get formatPdfHelp => t('PDF : une carte par page, au format carte bancaire (85,6 × 54 mm).',
      'PDF: one card per page, credit-card size (85.6 × 54 mm).');
  String get formatPngHelp => t('PNG : une archive ZIP avec une image par carte.', 'PNG: a ZIP archive with one image per card.');
  String get yearLabel => t('Année scolaire', 'School year');
  String get mixedYears => t('Ces classes n\'ont pas la même année scolaire : choisissez des classes d\'une seule année.',
      'These classes have different school years: pick classes from a single year.');
  String cardsToProduce(int n) => t('$n carte${n > 1 ? 's' : ''} à produire', '$n card${n > 1 ? 's' : ''} to produce');
  String get createLot => t('Lancer la production', 'Start production');
  String get lotAccepted => t('Lot accepté : la production démarre.', 'Batch accepted: production is starting.');
  String get download => t('Télécharger / partager', 'Download / share');
  String get downloading => t('Téléchargement…', 'Downloading…');
  String get fileHintPdf => t('Fichier PDF prêt à imprimer', 'Print-ready PDF file');
  String get fileHintZip => t('Archive ZIP d\'images PNG', 'ZIP archive of PNG images');

  // --- Statuts ---
  String statutPrise(StatutPrise s) => switch (s) {
        StatutPrise.enAttente => t('À photographier', 'To shoot'),
        StatutPrise.chargee => t('En traitement', 'Processing'),
        StatutPrise.aValider => t('À valider', 'To review'),
        StatutPrise.validee => t('Validée', 'Approved'),
        StatutPrise.rejetee => t('À reprendre', 'To retake'),
      };
  String statutSeance(StatutSeance s) => switch (s) {
        StatutSeance.planifiee => t('Planifiée', 'Planned'),
        StatutSeance.enCours => t('En cours', 'In progress'),
        StatutSeance.terminee => t('Terminée', 'Done'),
        StatutSeance.annulee => t('Annulée', 'Cancelled'),
      };

  // --- Réglages ---
  String get language => t('Langue', 'Language');
  String get langSystem => t('Auto', 'Auto');
  String get theme => t('Thème', 'Theme');
  String get themeSystem => t('Auto', 'Auto');
  String get themeLight => t('Clair', 'Light');
  String get themeDark => t('Sombre', 'Dark');
  String get account => t('Compte', 'Account');
  String get roles => t('Rôles', 'Roles');
  String get about => t('À propos', 'About');
  String get version => t('Version', 'Version');
  String get demoMode => t('Mode démo (données simulées)', 'Demo mode (simulated data)');
  String get liveMode => t('Connecté à CartaScol', 'Connected to CartaScol');
  String get logout => t('Se déconnecter', 'Sign out');
  String get noRole => t('Aucun écran mobile pour les rôles de ce compte (photographe, opérateur ou gestionnaire attendus).',
      'No mobile screen for this account\'s roles (photographer, operator or manager expected).');
  String role(String r) => switch (r) {
        Roles.admin => t('Administrateur', 'Administrator'),
        Roles.gestionnaire => t('Gestionnaire', 'Manager'),
        Roles.photographe => t('Photographe', 'Photographer'),
        Roles.operateur => t('Opérateur', 'Operator'),
        Roles.imprimeur => t('Imprimeur', 'Printer'),
        _ => r,
      };

  // --- Erreurs API (section 4 d'API-front.md) ---
  String erreurApi(ErreurApi e) {
    switch (e.code) {
      case 400:
        return e.detail ?? t('Donnée invalide. Vérifiez les informations saisies.', 'Invalid data. Check the information entered.');
      case 401:
        return t('Session expirée. Veuillez vous reconnecter.', 'Session expired. Please sign in again.');
      case 403:
        return t('Accès refusé : votre rôle ne permet pas cette action.', 'Access denied: your role does not allow this action.');
      case 404:
        return e.detail ?? t('Élément introuvable, ou fichier pas encore prêt.', 'Item not found, or file not ready yet.');
      case 409:
        return e.detail ?? t('Action impossible dans l\'état actuel. Actualisez la liste puis réessayez.', 'Action not possible in the current state. Refresh the list and try again.');
      case 413:
        return t('Fichier trop volumineux.', 'File too large.');
      case -1:
        return t('Une erreur inattendue est survenue.', 'An unexpected error occurred.');
      case null:
        return e.delai
            ? t('Le serveur met trop de temps à répondre. Réessayez.', 'The server is taking too long to respond. Try again.')
            : t('Serveur injoignable. Vérifiez votre connexion réseau.', 'Server unreachable. Check your network connection.');
      default:
        return e.code! >= 500
            ? t('Erreur du serveur (code ${e.code}). Réessayez dans un instant.', 'Server error (code ${e.code}). Try again in a moment.')
            : t('Erreur inattendue (code ${e.code}).', 'Unexpected error (code ${e.code}).');
    }
  }
}

extension SContext on BuildContext {
  S get s => S.of(this);

  /// Message d'erreur API lisible dans la langue courante.
  String erreur(Object e) => s.erreurApi(analyserErreur(e));
}
