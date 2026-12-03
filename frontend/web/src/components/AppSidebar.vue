<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import Menu from 'primevue/menu'
import { MENU_ITEMS } from '@/config/navigation'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const authStore = useAuthStore()

const filteredItems = computed(() =>
  MENU_ITEMS.filter((item) => authStore.hasAnyRole(item.roles)).map((item) => ({
    label: item.label,
    disabled: !item.to,
    command: item.to ? () => router.push(item.to) : undefined
  }))
)
</script>

<template>
  <Menu :model="filteredItems" class="sidebar-menu" />
</template>

<style scoped>
.sidebar-menu {
  width: 100%;
  border: none;
  background: transparent;
}
</style>
