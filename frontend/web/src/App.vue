<script setup>
import Button from 'primevue/button'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()

async function retryInit() {
  authStore.initialized = false
  await authStore.init()
}
</script>

<template>
  <div v-if="!authStore.initialized" class="app-status">
    <p>Chargement...</p>
  </div>

  <div v-else-if="authStore.error" class="app-status">
    <div class="status-box">
      <p>Impossible de contacter le service d'authentification.</p>
      <Button label="Réessayer" size="small" @click="retryInit" />
    </div>
  </div>

  <RouterView v-else />
</template>

<style scoped>
.app-status {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f8f9fa;
  color: #212529;
  padding: 1.5rem;
}

.status-box {
  background-color: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 6px;
  padding: 1.5rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  align-items: flex-start;
}

.status-box p {
  margin: 0;
  font-size: 0.875rem;
}
</style>
