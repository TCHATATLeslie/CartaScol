export const MENU_ITEMS = [
  {
    label: 'Accueil',
    to: '/',
    roles: ['ADMIN', 'GESTIONNAIRE', 'OPERATEUR', 'IMPRIMEUR']
  },
  {
    label: 'Établissements',
    roles: ['ADMIN', 'GESTIONNAIRE']
  },
  {
    label: 'Séances photo',
    roles: ['ADMIN', 'GESTIONNAIRE', 'OPERATEUR']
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
