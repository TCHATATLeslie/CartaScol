<script setup>
import { onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import ProgressBar from 'primevue/progressbar'
import Tag from 'primevue/tag'
import { extraireMessageErreur } from '@/api/client'
import { listerToutesLesClasses } from '@/api/etablissement'
import { listerAvancementsClasses } from '@/api/shooting'

const avancements = ref([])
const chargement = ref(false)
const erreur = ref('')

async function chargerAvancements() {
  chargement.value = true
  erreur.value = ''
  try {
    const classes = await listerToutesLesClasses()
    avancements.value = await listerAvancementsClasses(classes)
  } catch (err) {
    erreur.value = extraireMessageErreur(
      err,
      'Impossible de charger l’avancement des classes.'
    )
  } finally {
    chargement.value = false
  }
}

onMounted(chargerAvancements)
</script>

<template>
  <section class="page-avancement">
    <div class="entete-page">
      <h1 class="page-titre">Avancement</h1>
      <Button
        label="Actualiser"
        severity="secondary"
        outlined
        size="small"
        :loading="chargement"
        @click="chargerAvancements"
      />
    </div>

    <div class="carte">
      <Message v-if="erreur" severity="error" :closable="false">
        {{ erreur }}
      </Message>

      <DataTable :value="avancements" :loading="chargement" dataKey="classeId" size="small">
        <template #empty>Aucune classe trouvée.</template>

        <Column header="Classe">
          <template #body="{ data }">
            <div class="classe-cellule">
              <span class="classe-nom">{{ data.classeLibelle }}</span>
              <span v-if="data.etablissementNom" class="classe-etab">
                {{ data.etablissementNom }}
              </span>
            </div>
          </template>
        </Column>

        <Column header="En attente" style="width: 8rem">
          <template #body="{ data }">
            <Tag :value="String(data.parStatut?.EN_ATTENTE ?? 0)" severity="secondary" />
          </template>
        </Column>

        <Column header="À valider" style="width: 8rem">
          <template #body="{ data }">
            <Tag :value="String(data.parStatut?.A_VALIDER ?? 0)" severity="warn" />
          </template>
        </Column>

        <Column header="Validées" style="width: 8rem">
          <template #body="{ data }">
            <Tag :value="String(data.parStatut?.VALIDEE ?? 0)" severity="success" />
          </template>
        </Column>

        <Column field="total" header="Total" style="width: 6rem" />

        <Column header="Progression" style="width: 16rem">
          <template #body="{ data }">
            <div class="progression-cellule">
              <ProgressBar :value="data.pourcentageValide" :showValue="true" />
            </div>
          </template>
        </Column>
      </DataTable>
    </div>
  </section>
</template>

<style scoped>
.page-avancement {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.entete-page {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.page-titre {
  margin: 0;
  font-size: 1.375rem;
  font-weight: 600;
}

.carte {
  background-color: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 6px;
  padding: 1.25rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.classe-cellule {
  display: flex;
  flex-direction: column;
  gap: 0.125rem;
}

.classe-nom {
  font-weight: 600;
}

.classe-etab {
  font-size: 0.75rem;
  color: #6c757d;
}

.progression-cellule {
  min-width: 12rem;
}
</style>
