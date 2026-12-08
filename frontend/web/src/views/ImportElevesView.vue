<script setup>
import { computed, onMounted, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Message from 'primevue/message'
import ProgressBar from 'primevue/progressbar'
import Select from 'primevue/select'
import Tag from 'primevue/tag'
import { extraireMessageErreur } from '@/api/client'
import {
  importerEleves,
  listerEtablissements,
  obtenirRapportImport
} from '@/api/etablissement'

const STATUT_LIBELLES = {
  EN_COURS: 'En cours',
  TERMINE: 'Terminé',
  TERMINE_AVEC_ERREURS: 'Terminé avec erreurs',
  ECHEC: 'Échec'
}

const STATUT_SEVERITES = {
  EN_COURS: 'secondary',
  TERMINE: 'success',
  TERMINE_AVEC_ERREURS: 'warn',
  ECHEC: 'danger'
}

const etablissements = ref([])
const chargementEtablissements = ref(false)
const etablissementId = ref(null)

const fichierSelectionne = ref(null)
const inputFichier = ref(null)
const survolZone = ref(false)

const erreurChargement = ref('')
const erreurValidation = ref('')
const erreurEnvoi = ref('')

const envoiEnCours = ref(false)
const progression = ref(0)
const rapport = ref(null)

const libelleImportes = computed(() => {
  if (!rapport.value) return ''
  const n = rapport.value.nbImportes
  return n === 1 ? '1 élève importé' : `${n} élèves importés`
})

const lignesRapport = computed(() => {
  if (!rapport.value) return []
  return rapport.value.erreurs || []
})

async function chargerEtablissements() {
  chargementEtablissements.value = true
  erreurChargement.value = ''
  try {
    etablissements.value = await listerEtablissements()
  } catch (err) {
    erreurChargement.value = extraireMessageErreur(
      err,
      'Impossible de charger les établissements.'
    )
  } finally {
    chargementEtablissements.value = false
  }
}

function selectionnerFichier(file) {
  erreurValidation.value = ''
  erreurEnvoi.value = ''

  if (!file) {
    return
  }

  const nomValide = /\.(csv|xlsx)$/i.test(file.name)
  if (!nomValide) {
    fichierSelectionne.value = null
    erreurValidation.value = 'Format non pris en charge. Utilisez un fichier .xlsx ou .csv.'
    return
  }

  if (file.size === 0) {
    fichierSelectionne.value = null
    erreurValidation.value = 'Le fichier sélectionné est vide.'
    return
  }

  fichierSelectionne.value = file
}

function onFileInputChange(event) {
  const [file] = event.target.files || []
  selectionnerFichier(file)
  event.target.value = ''
}

function onDrop(event) {
  survolZone.value = false
  const [file] = event.dataTransfer?.files || []
  selectionnerFichier(file)
}

function retirerFichier() {
  fichierSelectionne.value = null
  erreurValidation.value = ''
}

function formaterTaille(octets) {
  if (octets < 1024) return `${octets} o`
  if (octets < 1024 * 1024) return `${Math.round(octets / 1024)} Ko`
  return `${(octets / (1024 * 1024)).toFixed(1)} Mo`
}

async function lancerImport() {
  erreurValidation.value = ''
  erreurEnvoi.value = ''

  if (!etablissementId.value) {
    erreurValidation.value = 'Veuillez sélectionner un établissement.'
    return
  }
  if (!fichierSelectionne.value) {
    erreurValidation.value = 'Veuillez déposer ou choisir un fichier .xlsx ou .csv.'
    return
  }

  envoiEnCours.value = true
  progression.value = 0
  rapport.value = null

  try {
    const reponseInitiale = await importerEleves(
      etablissementId.value,
      fichierSelectionne.value,
      (pourcent) => {
        progression.value = pourcent
      }
    )
    progression.value = 100
    rapport.value = await obtenirRapportImport(reponseInitiale.id)
  } catch (err) {
    erreurEnvoi.value = extraireMessageErreur(
      err,
      'Échec lors de l’envoi du fichier d’import.'
    )
  } finally {
    envoiEnCours.value = false
  }
}

onMounted(chargerEtablissements)
</script>

<template>
  <section class="page-import">
    <h1 class="page-titre">Import des élèves</h1>

    <div class="carte">
      <h2 class="carte-titre">Envoi du fichier</h2>

      <Message v-if="erreurChargement" severity="error" :closable="false">
        {{ erreurChargement }}
      </Message>
      <Message v-if="erreurValidation" severity="error" :closable="false">
        {{ erreurValidation }}
      </Message>
      <Message v-if="erreurEnvoi" severity="error" :closable="false">
        {{ erreurEnvoi }}
      </Message>

      <div class="champ">
        <label for="import-etablissement">Établissement *</label>
        <Select
          inputId="import-etablissement"
          v-model="etablissementId"
          :options="etablissements"
          optionLabel="nom"
          optionValue="id"
          placeholder="Choisir un établissement"
          :loading="chargementEtablissements"
          class="select-etablissement"
        />
      </div>

      <div
        class="zone-depot"
        :class="{ 'zone-depot-active': survolZone }"
        @dragenter.prevent="survolZone = true"
        @dragover.prevent="survolZone = true"
        @dragleave.prevent="survolZone = false"
        @drop.prevent="onDrop"
      >
        <input
          ref="inputFichier"
          type="file"
          accept=".csv,.xlsx"
          class="input-cache"
          @change="onFileInputChange"
        />

        <template v-if="fichierSelectionne">
          <p class="fichier-nom">{{ fichierSelectionne.name }}</p>
          <p class="fichier-info">{{ formaterTaille(fichierSelectionne.size) }}</p>
          <div class="zone-actions">
            <Button
              type="button"
              label="Changer de fichier"
              severity="secondary"
              outlined
              size="small"
              :disabled="envoiEnCours"
              @click="inputFichier?.click()"
            />
            <Button
              type="button"
              label="Retirer"
              severity="secondary"
              text
              size="small"
              :disabled="envoiEnCours"
              @click="retirerFichier"
            />
          </div>
        </template>

        <template v-else>
          <p class="depot-texte">Glissez-déposez un fichier .xlsx ou .csv ici</p>
          <Button
            type="button"
            label="Parcourir"
            severity="secondary"
            outlined
            size="small"
            :disabled="envoiEnCours"
            @click="inputFichier?.click()"
          />
        </template>
      </div>

      <div v-if="envoiEnCours || progression > 0" class="barre-envoi">
        <ProgressBar :value="progression" />
      </div>

      <div class="actions-envoi">
        <Button
          type="button"
          label="Importer"
          :loading="envoiEnCours"
          :disabled="envoiEnCours"
          @click="lancerImport"
        />
      </div>
    </div>

    <div v-if="rapport" class="carte">
      <div class="rapport-entete">
        <h2 class="carte-titre">Rapport d’import</h2>
        <Tag
          :value="STATUT_LIBELLES[rapport.statut] || rapport.statut"
          :severity="STATUT_SEVERITES[rapport.statut] || 'secondary'"
        />
      </div>

      <div class="rapport-resume">
        <div class="resume-item">
          <span class="resume-libelle">Résultat</span>
          <span class="resume-valeur resume-ok">{{ libelleImportes }}</span>
        </div>
        <div class="resume-item">
          <span class="resume-libelle">Lignes OK</span>
          <span class="resume-valeur">{{ rapport.nbImportes }} / {{ rapport.nbLignes }}</span>
        </div>
        <div class="resume-item">
          <span class="resume-libelle">Erreurs</span>
          <span class="resume-valeur" :class="{ 'texte-erreur': rapport.nbErreurs > 0 }">
            {{ rapport.nbErreurs }}
          </span>
        </div>
      </div>

      <DataTable :value="lignesRapport" size="small">
        <template #empty>Aucune erreur détectée.</template>
        <Column field="numLigne" header="Ligne" style="width: 8rem">
          <template #body="{ data }">
            <span class="ligne-erreur">Ligne {{ data.numLigne }}</span>
          </template>
        </Column>
        <Column field="champ" header="Champ" style="width: 12rem" />
        <Column field="message" header="Erreur">
          <template #body="{ data }">
            <span class="texte-erreur">{{ data.message }}</span>
          </template>
        </Column>
      </DataTable>
    </div>
  </section>
</template>

<style scoped>
.page-import {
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

.champ {
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
  max-width: 420px;
}

.champ label {
  font-size: 0.875rem;
  font-weight: 500;
}

.select-etablissement {
  width: 100%;
}

.zone-depot {
  border: 1px dashed #dee2e6;
  border-radius: 6px;
  background-color: #f8f9fa;
  padding: 1.75rem 1.25rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.625rem;
  text-align: center;
}

.zone-depot-active {
  border-color: #2563eb;
  background-color: #f0f9ff;
}

.input-cache {
  display: none;
}

.depot-texte,
.fichier-nom,
.fichier-info {
  margin: 0;
  font-size: 0.875rem;
}

.fichier-nom {
  font-weight: 600;
}

.fichier-info {
  color: #6c757d;
}

.zone-actions {
  display: flex;
  gap: 0.5rem;
}

.barre-envoi {
  width: 100%;
}

.actions-envoi {
  display: flex;
  justify-content: flex-start;
}

.rapport-entete {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}

.rapport-resume {
  display: flex;
  flex-wrap: wrap;
  gap: 1.5rem;
  padding: 0.75rem 1rem;
  background-color: #f8f9fa;
  border: 1px solid #dee2e6;
  border-radius: 4px;
}

.resume-item {
  display: flex;
  flex-direction: column;
  gap: 0.125rem;
}

.resume-libelle {
  font-size: 0.75rem;
  color: #6c757d;
}

.resume-valeur {
  font-size: 0.9375rem;
  font-weight: 600;
}

.resume-ok {
  color: #15803d;
}

.ligne-erreur,
.texte-erreur {
  color: #dc2626;
}

.ligne-erreur {
  font-weight: 600;
}
</style>
