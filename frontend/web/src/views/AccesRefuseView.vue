<script setup>
import Button from 'primevue/button'
import { useAuthStore } from '@/stores/auth'

const authStore = useAuthStore()
</script>

<template>
  <section class="acces-refuse">
    <div class="acces-refuse-card">
      <h1>Accès refusé</h1>
      <p>Votre compte ne dispose pas des droits requis pour accéder à cette page.</p>
      <Button label="Se déconnecter" severity="secondary" outlined @click="authStore.logout()" />
    </div>
  </section>
</template>

<style scoped>
.acces-refuse {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f8f9fa;
  padding: 1.5rem;
}

.acces-refuse-card {
  max-width: 420px;
  width: 100%;
  background-color: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 6px;
  padding: 1.5rem;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
  align-items: flex-start;
}

.acces-refuse-card h1 {
  margin: 0;
  font-size: 1.25rem;
  font-weight: 600;
}

.acces-refuse-card p {
  margin: 0;
  font-size: 0.875rem;
  color: #495057;
}
</style>
