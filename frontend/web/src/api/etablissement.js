import apiClient from '@/api/client'
import etablissementsMock from '@/mocks/etablissements.json'
import rapportImportMock from '@/mocks/rapport-import.json'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const API_PREFIX = '/api/etablissement/v1'
const BASE_PATH = `${API_PREFIX}/etablissements`

const mockEtablissements = [...etablissementsMock]
const mockRapports = new Map()

export async function listerEtablissements() {
  if (USE_MOCK) {
    return mockEtablissements.map((etab) => ({ ...etab }))
  }

  const { data } = await apiClient.get(BASE_PATH)
  return data
}

export async function creerEtablissement({ nom, codeUai, adresse }) {
  const payload = {
    nom: nom.trim(),
    codeUai: codeUai.trim().toUpperCase(),
    adresse: adresse && adresse.trim() ? adresse.trim() : null
  }

  if (USE_MOCK) {
    if (!payload.nom) {
      throw new Error('Le nom de l’établissement est obligatoire.')
    }
    if (!payload.codeUai) {
      throw new Error('Le code UAI est obligatoire.')
    }
    if (payload.codeUai.length > 20) {
      throw new Error('Le code UAI ne doit pas dépasser 20 caractères.')
    }
    if (mockEtablissements.some((e) => e.codeUai.toUpperCase() === payload.codeUai)) {
      throw new Error(`Un établissement avec le code UAI ${payload.codeUai} existe déjà.`)
    }

    const cree = {
      id: crypto.randomUUID(),
      ...payload
    }
    mockEtablissements.push(cree)
    return { ...cree }
  }

  const { data } = await apiClient.post(BASE_PATH, payload)
  return data
}

export async function importerEleves(etablissementId, fichier, onProgress) {
  if (!etablissementId) {
    throw new Error('Veuillez sélectionner un établissement.')
  }
  if (!fichier) {
    throw new Error('Veuillez sélectionner un fichier .xlsx ou .csv.')
  }

  if (USE_MOCK) {
    for (const pourcent of [30, 70, 100]) {
      onProgress?.(pourcent)
      await new Promise((resolve) => setTimeout(resolve, 120))
    }

    const rapport = {
      ...rapportImportMock,
      id: `imp-${Date.now()}`,
      etablissementId,
      fichier: fichier.name,
      creeLe: new Date().toISOString(),
      erreurs: rapportImportMock.erreurs.map((erreur) => ({ ...erreur }))
    }
    mockRapports.set(rapport.id, rapport)
    return { ...rapport }
  }

  const formData = new FormData()
  formData.append('fichier', fichier)

  const { data } = await apiClient.post(
    `${BASE_PATH}/${encodeURIComponent(etablissementId)}/imports`,
    formData,
    {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      onUploadProgress: (event) => {
        if (event.total && onProgress) {
          onProgress(Math.round((event.loaded * 100) / event.total))
        }
      }
    }
  )

  return data
}

export async function obtenirRapportImport(importId) {
  if (!importId) {
    throw new Error('Identifiant de rapport manquant.')
  }

  if (USE_MOCK) {
    const trouve = mockRapports.get(importId) || rapportImportMock
    return {
      ...trouve,
      erreurs: (trouve.erreurs || []).map((erreur) => ({ ...erreur }))
    }
  }

  const { data } = await apiClient.get(`${API_PREFIX}/imports/${encodeURIComponent(importId)}`)
  return data
}
