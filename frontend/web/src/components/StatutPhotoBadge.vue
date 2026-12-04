<script setup>
import { computed } from 'vue'
import Tag from 'primevue/tag'

const props = defineProps({
  statut: {
    type: String,
    default: 'EN_ATTENTE'
  }
})

const STATUTS = {
  VALIDEE: { label: 'Validée', severity: 'success' },
  A_VALIDER: { label: 'À valider', severity: 'warn' },
  CHARGEE: { label: 'Chargée', severity: 'info' },
  REJETEE: { label: 'Rejetée', severity: 'danger' },
  EN_ATTENTE: { label: 'En attente', severity: 'secondary' }
}

const config = computed(() => STATUTS[props.statut] || { label: props.statut, severity: 'secondary' })
</script>

<template>
  <Tag :value="config.label" :severity="config.severity" />
</template>
