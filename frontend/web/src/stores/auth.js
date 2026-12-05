import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import Keycloak from 'keycloak-js'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'cartascol',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'cartascol-web'
})

let initPromise = null

export const useAuthStore = defineStore('auth', () => {
  const initialized = ref(false)
  const authenticated = ref(false)
  const token = ref(null)
  const user = ref(null)
  const roles = ref([])
  const error = ref(null)

  const syncFromKeycloak = () => {
    authenticated.value = Boolean(keycloak.authenticated)
    token.value = keycloak.token || null

    const parsed = keycloak.tokenParsed || {}
    user.value = authenticated.value
      ? {
          username: parsed.preferred_username || '',
          fullName: parsed.name || parsed.preferred_username || '',
          email: parsed.email || ''
        }
      : null

    roles.value = parsed.realm_access?.roles || keycloak.realmAccess?.roles || []
  }

  keycloak.onAuthSuccess = syncFromKeycloak
  keycloak.onAuthRefreshSuccess = syncFromKeycloak
  keycloak.onAuthLogout = syncFromKeycloak
  keycloak.onTokenExpired = async () => {
    try {
      await keycloak.updateToken(30)
      syncFromKeycloak()
    } catch {
      authenticated.value = false
      token.value = null
    }
  }

  async function init() {
    if (initialized.value) {
      return authenticated.value
    }
    if (initPromise) {
      return initPromise
    }

    initPromise = (async () => {
      try {
        error.value = null
        await keycloak.init({
          onLoad: 'login-required',
          pkceMethod: 'S256',
          checkLoginIframe: false
        })
        syncFromKeycloak()
      } catch (err) {
        error.value = err instanceof Error ? err.message : 'Erreur d’authentification Keycloak'
        authenticated.value = false
        token.value = null
        user.value = null
        roles.value = []
      } finally {
        initialized.value = true
        if (!authenticated.value) {
          initPromise = null
        }
      }
      return authenticated.value
    })()

    return initPromise
  }

  async function ensureFreshToken() {
    if (!authenticated.value) {
      return null
    }
    try {
      await keycloak.updateToken(30)
      syncFromKeycloak()
    } catch {
      await login()
      return null
    }
    return token.value
  }

  function login() {
    return keycloak.login()
  }

  function logout() {
    return keycloak.logout({
      redirectUri: window.location.origin
    })
  }

  const hasRole = computed(() => (role) => roles.value.includes(role))

  function hasAnyRole(allowedRoles) {
    if (!allowedRoles || allowedRoles.length === 0) {
      return true
    }
    return allowedRoles.some((role) => roles.value.includes(role))
  }

  return {
    initialized,
    authenticated,
    token,
    user,
    roles,
    error,
    init,
    ensureFreshToken,
    login,
    logout,
    hasRole,
    hasAnyRole
  }
})
