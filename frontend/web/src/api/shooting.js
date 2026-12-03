import apiClient from '@/api/client'
import avancementsMock from '@/mocks/avancements.json'
import photographesMock from '@/mocks/photographes.json'
import seancesMock from '@/mocks/seances.json'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const API_PREFIX = '/api/shooting/v1'

const mockSeances = seancesMock.map((seance) => ({ ...seance }))
const mockAvancements = avancementsMock.map((avancement) => ({
  ...avancement,
  parStatut: { ...avancement.parStatut }
}))

export async function listerPhotographes() {
  return photographesMock.map((p) => ({ ...p }))
}

export async function listerSeances(photographeId) {
  if (USE_MOCK) {
    return mockSeances
      .filter((s) => !photographeId || s.photographeId === photographeId)
      .map((s) => ({ ...s }))
  }

  const params = photographeId ? { photographeId } : undefined
  const { data } = await apiClient.get(`${API_PREFIX}/seances`, { params })
  return data
}

export async function planifierSeance({ etablissementId, classeId, photographeId, datePrevue }) {
  const payload = {
    etablissementId,
    classeId,
    photographeId,
    datePrevue: datePrevue ? datePrevue.trim() : ''
  }

  if (USE_MOCK) {
    if (!payload.etablissementId || !payload.classeId) {
      throw new Error('La classe est obligatoire.')
    }
    if (!payload.photographeId) {
      throw new Error('Le photographe est obligatoire.')
    }
    if (!payload.datePrevue) {
      throw new Error('La date prévue est obligatoire.')
    }

    const cree = {
      id: crypto.randomUUID(),
      ...payload,
      statut: 'PLANIFIEE'
    }
    mockSeances.unshift(cree)
    return { ...cree }
  }

  const { data } = await apiClient.post(`${API_PREFIX}/seances`, payload)
  return data
}

export async function obtenirAvancementClasse(classeId) {
  if (!classeId) {
    throw new Error('Identifiant de classe manquant.')
  }

  if (USE_MOCK) {
    const trouve = mockAvancements.find((a) => a.classeId === classeId)
    if (trouve) {
      return {
        ...trouve,
        parStatut: { ...trouve.parStatut }
      }
    }
    return {
      classeId,
      parStatut: {
        EN_ATTENTE: 0,
        CHARGEE: 0,
        A_VALIDER: 0,
        VALIDEE: 0,
        REJETEE: 0
      },
      total: 0,
      pourcentageValide: 0
    }
  }

  const { data } = await apiClient.get(
    `${API_PREFIX}/classes/${encodeURIComponent(classeId)}/avancement`
  )
  return data
}

export async function listerAvancementsClasses(classes) {
  return Promise.all(
    classes.map(async (classe) => {
      const avancement = await obtenirAvancementClasse(classe.id)
      return {
        classeId: classe.id,
        classeLibelle: classe.libelle,
        classeNiveau: classe.niveau,
        etablissementNom: classe.etablissementNom || '',
        ...avancement
      }
    })
  )
}
