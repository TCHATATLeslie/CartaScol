export const MENU_ITEMS = [
  {
    label: 'Accueil',
    to: '/',
    roles: ['ADMIN', 'GESTIONNAIRE', 'OPERATEUR', 'IMPRIMEUR']
  },
  {
    label: 'Établissements',
    to: '/etablissements',
    roles: ['ADMIN']
  },
  {
    label: 'Import des élèves',
    to: '/import-eleves',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Classes et élèves',
    to: '/eleves',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Planifier une séance',
    to: '/seances/planifier',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Avancement',
    to: '/avancement',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Contrôle qualité',
    roles: ['ADMIN', 'OPERATEUR']
  },
  {
    label: 'Modèles de cartes',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Impression',
    roles: ['ADMIN', 'IMPRIMEUR']
  },
  {
    label: 'Administration',
    roles: ['ADMIN']
  }
]
