<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import Select from 'primevue/select'
import Tag from 'primevue/tag'
import { extraireMessageErreur } from '@/api/client'
import { listerToutesLesClasses } from '@/api/etablissement'
import { listerPhotographes, listerSeances, planifierSeance } from '@/api/shooting'

const STATUT_LIBELLES = {
  PLANIFIEE: 'Planifiée',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
  ANNULEE: 'Annulée'
}

const STATUT_SEVERITES = {
  PLANIFIEE: 'secondary',
  EN_COURS: 'warn',
  TERMINEE: 'success',
  ANNULEE: 'danger'
}

const classes = ref([])
const photographes = ref([])
const seances = ref([])
const chargement = ref(false)
const erreurChargement = ref('')

const formulaire = reactive({
  classeId: null,
  datePrevue: '',
  photographeId: null
})

const erreursChamp = reactive({
  classeId: '',
  datePrevue: '',
  photographeId: ''
})

const envoiEnCours = ref(false)
const erreurEnvoi = ref('')
const succesEnvoi = ref('')

const classesOptions = computed(() =>
  classes.value.map((c) => ({
    ...c,
    libelleComplet: c.etablissementNom ? `${c.libelle} (${c.etablissementNom})` : c.libelle
  }))
)

const classesParId = computed(() =>
  Object.fromEntries(classesOptions.value.map((c) => [c.id, c]))
)

const photographesParId = computed(() =>
  Object.fromEntries(photographes.value.map((p) => [p.id, p]))
)

async function chargerDonnees() {
  chargement.value = true
  erreurChargement.value = ''
  try {
    const [listeClasses, listePhotographes, listeSeances] = await Promise.all([
      listerToutesLesClasses(),
      listerPhotographes(),
      listerSeances()
    ])
    classes.value = listeClasses
    photographes.value = listePhotographes
    seances.value = listeSeances
  } catch (err) {
    erreurChargement.value = extraireMessageErreur(
      err,
      'Impossible de charger les données de planification.'
    )
  } finally {
    chargement.value = false
  }
}

function effacerErreurChamp(champ) {
  erreursChamp[champ] = ''
  erreurEnvoi.value = ''
  succesEnvoi.value = ''
}

function validerFormulaire() {
  erreursChamp.classeId = ''
  erreursChamp.datePrevue = ''
  erreursChamp.photographeId = ''

  if (!formulaire.classeId) {
    erreursChamp.classeId = 'La classe est obligatoire.'
  }
  if (!formulaire.datePrevue.trim()) {
    erreursChamp.datePrevue = 'La date prévue est obligatoire.'
  } else if (!/^\d{4}-\d{2}-\d{2}$/.test(formulaire.datePrevue.trim())) {
    erreursChamp.datePrevue = 'Format de date invalide.'
  }
  if (!formulaire.photographeId) {
    erreursChamp.photographeId = 'Le photographe est obligatoire.'
  }

  return !erreursChamp.classeId && !erreursChamp.datePrevue && !erreursChamp.photographeId
}

function formaterDate(dateIso) {
  if (!dateIso) return '—'
  const parties = dateIso.split('-')
  if (parties.length !== 3) return dateIso
  return `${parties[2]}/${parties[1]}/${parties[0]}`
}

async function soumettre() {
  erreurEnvoi.value = ''
  succesEnvoi.value = ''

  if (!validerFormulaire()) {
    return
  }

  const classe = classesParId.value[formulaire.classeId]
  if (!classe) {
    erreurEnvoi.value = 'Classe sélectionnée introuvable.'
    return
  }

  envoiEnCours.value = true
  try {
    const cree = await planifierSeance({
      etablissementId: classe.etablissementId,
      classeId: classe.id,
      photographeId: formulaire.photographeId,
      datePrevue: formulaire.datePrevue
    })
    seances.value = [cree, ...seances.value]
    succesEnvoi.value = `Séance planifiée pour ${classe.libelle} le ${formaterDate(cree.datePrevue)}.`
    formulaire.classeId = null
    formulaire.datePrevue = ''
    formulaire.photographeId = null
  } catch (err) {
    erreurEnvoi.value = extraireMessageErreur(err, 'Impossible de planifier la séance.')
  } finally {
    envoiEnCours.value = false
  }
}

onMounted(chargerDonnees)
</script>

<template>
  <section class="page-seances">
    <h1 class="page-titre">Planifier une séance</h1>

    <div class="carte">
      <h2 class="carte-titre">Nouvelle séance photo</h2>

      <Message v-if="erreurChargement" severity="error" :closable="false">
        {{ erreurChargement }}
      </Message>
      <Message v-if="erreurEnvoi" severity="error" :closable="false">
        {{ erreurEnvoi }}
      </Message>
      <Message v-if="succesEnvoi" severity="success" :closable="false">
        {{ succesEnvoi }}
      </Message>

      <form class="formulaire-grille" novalidate @submit.prevent="soumettre">
        <div class="champ">
          <label for="seance-classe">Classe *</label>
          <Select
            inputId="seance-classe"
            v-model="formulaire.classeId"
            :options="classesOptions"
            optionLabel="libelleComplet"
            optionValue="id"
            placeholder="Choisir une classe"
            :loading="chargement"
            :invalid="Boolean(erreursChamp.classeId)"
            @change="effacerErreurChamp('classeId')"
          />
          <small v-if="erreursChamp.classeId" class="erreur-champ">
            {{ erreursChamp.classeId }}
          </small>
        </div>

        <div class="champ">
          <label for="seance-date">Date *</label>
          <InputText
            id="seance-date"
            v-model="formulaire.datePrevue"
            type="date"
            :invalid="Boolean(erreursChamp.datePrevue)"
            @input="effacerErreurChamp('datePrevue')"
          />
          <small v-if="erreursChamp.datePrevue" class="erreur-champ">
            {{ erreursChamp.datePrevue }}
          </small>
        </div>

        <div class="champ">
          <label for="seance-photographe">Photographe *</label>
          <Select
            inputId="seance-photographe"
            v-model="formulaire.photographeId"
            :options="photographes"
            optionLabel="nomComplet"
            optionValue="id"
            placeholder="Choisir un photographe"
            :loading="chargement"
            :invalid="Boolean(erreursChamp.photographeId)"
            @change="effacerErreurChamp('photographeId')"
          />
          <small v-if="erreursChamp.photographeId" class="erreur-champ">
            {{ erreursChamp.photographeId }}
          </small>
        </div>

        <div class="actions-formulaire">
          <Button
            type="submit"
            label="Planifier"
            :loading="envoiEnCours"
            :disabled="envoiEnCours"
          />
        </div>
      </form>
    </div>

    <div class="carte">
      <h2 class="carte-titre">Séances planifiées</h2>

      <DataTable :value="seances" :loading="chargement" dataKey="id" size="small">
        <template #empty>Aucune séance planifiée.</template>
        <Column field="datePrevue" header="Date" style="width: 9rem">
          <template #body="{ data }">
            {{ formaterDate(data.datePrevue) }}
          </template>
        </Column>
        <Column field="classeId" header="Classe">
          <template #body="{ data }">
            {{ classesParId[data.classeId]?.libelleComplet || data.classeId }}
          </template>
        </Column>
        <Column field="photographeId" header="Photographe">
          <template #body="{ data }">
            {{ photographesParId[data.photographeId]?.nomComplet || data.photographeId }}
          </template>
        </Column>
        <Column field="statut" header="Statut" style="width: 9rem">
          <template #body="{ data }">
            <Tag
              :value="STATUT_LIBELLES[data.statut] || data.statut"
              :severity="STATUT_SEVERITES[data.statut] || 'secondary'"
            />
          </template>
        </Column>
      </DataTable>
    </div>
  </section>
</template>

<style scoped>
.page-seances {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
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

.carte-titre {
  margin: 0;
  font-size: 1rem;
  font-weight: 600;
}

.formulaire-grille {
  display: grid;
  grid-template-columns: repeat(3, minmax(200px, 1fr));
  gap: 1rem;
  align-items: start;
}

.champ {
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.champ label {
  font-size: 0.875rem;
  font-weight: 500;
}

.erreur-champ {
  color: #dc2626;
  font-size: 0.8125rem;
}

.actions-formulaire {
  grid-column: 1 / -1;
  display: flex;
  justify-content: flex-start;
}

@media (max-width: 900px) {
  .formulaire-grille {
    grid-template-columns: 1fr;
  }
}
</style>
