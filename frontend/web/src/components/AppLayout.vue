<script setup>
import { computed } from 'vue'
import Button from 'primevue/button'
import AppSidebar from '@/components/AppSidebar.vue'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

const userDisplay = computed(() => authStore.user?.fullName || authStore.user?.username || 'Utilisateur')
const roleDisplay = computed(() => {
  const appRoles = ['ADMIN', 'GESTIONNAIRE', 'OPERATEUR', 'IMPRIMEUR', 'PHOTOGRAPHE']
  return authStore.roles.find((role) => appRoles.includes(role)) || ''
})
</script>

<template>
  <div class="app-layout">
    <aside class="app-sidebar">
      <div class="sidebar-header">
        <span class="app-title">CartaScol</span>
      </div>

      <nav class="sidebar-nav" aria-label="Menu principal">
        <AppSidebar />
      </nav>

      <div class="sidebar-footer">
        <div class="user-info">
          <span class="user-name">{{ userDisplay }}</span>
          <span v-if="roleDisplay" class="user-role">{{ roleDisplay }}</span>
        </div>
        <Button
          label="Déconnexion"
          severity="secondary"
          outlined
          size="small"
          class="logout-button"
          @click="authStore.logout()"
        />
      </div>
    </aside>

    <main class="app-main">
      <RouterView />
    </main>
  </div>
</template>

<style scoped>
.app-layout {
  display: flex;
  min-height: 100vh;
  background-color: #f8f9fa;
  color: #212529;
}

.app-sidebar {
  width: 240px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
  border-right: 1px solid #dee2e6;
}

.sidebar-header {
  padding: 1rem 1.25rem;
  border-bottom: 1px solid #dee2e6;
}

.app-title {
  font-size: 1.125rem;
  font-weight: 600;
  color: #212529;
}

.sidebar-nav {
  flex: 1;
  padding: 0.75rem 0.5rem;
  overflow-y: auto;
}

.sidebar-footer {
  padding: 1rem;
  border-top: 1px solid #dee2e6;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 0.125rem;
}

.user-name {
  font-size: 0.875rem;
  font-weight: 600;
}

.user-role {
  font-size: 0.75rem;
  color: #6c757d;
}

.logout-button {
  width: 100%;
}

.app-main {
  flex: 1;
  padding: 1.5rem;
  min-width: 0;
}
</style>
