import apiClient from '@/api/client'
import etablissementsMock from '@/mocks/etablissements.json'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'
const BASE_PATH = '/api/etablissement/v1/etablissements'

const mockEtablissements = [...etablissementsMock]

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
