import axios from 'axios'
import { useAuthStore } from '@/stores/auth'

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
  headers: {
    'Content-Type': 'application/json'
  }
})

apiClient.interceptors.request.use(
  async (config) => {
    const authStore = useAuthStore()
    const token = (await authStore.ensureFreshToken()) || authStore.token

    if (token) {
      config.headers = config.headers || {}
      config.headers.Authorization = `Bearer ${token}`
    }

    return config
  },
  (error) => Promise.reject(error)
)

export function extraireMessageErreur(err, defaut = 'Une erreur est survenue.') {
  if (!err) {
    return defaut
  }

  const data = err.response?.data
  if (typeof data?.detail === 'string' && data.detail.trim()) {
    return data.detail
  }
  if (typeof data?.message === 'string' && data.message.trim()) {
    return data.message
  }

  const status = err.response?.status
  if (status === 400) return 'Données saisies invalides.'
  if (status === 401) return 'Session expirée, veuillez vous reconnecter.'
  if (status === 403) return 'Vous n’avez pas les droits requis pour cette action.'
  if (status === 404) return 'Ressource introuvable.'
  if (status === 409) return 'Un enregistrement identique existe déjà.'
  if (status >= 500) return 'Le serveur est momentanément indisponible.'

  if (err.code === 'ERR_NETWORK') {
    return 'Impossible de joindre le serveur.'
  }

  return err.message || defaut
}

export { apiClient }
export default apiClient
