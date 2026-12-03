<script setup>
import { onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import { extraireMessageErreur } from '@/api/client'
import { creerEtablissement, listerEtablissements } from '@/api/etablissement'

const etablissements = ref([])
const chargement = ref(false)
const erreurChargement = ref('')

const formulaire = reactive({
  nom: '',
  codeUai: '',
  adresse: ''
})

const erreursChamp = reactive({
  nom: '',
  codeUai: '',
  adresse: ''
})

const creationEnCours = ref(false)
const erreurCreation = ref('')
const succesCreation = ref('')

async function chargerEtablissements() {
  chargement.value = true
  erreurChargement.value = ''
  try {
    etablissements.value = await listerEtablissements()
  } catch (err) {
    erreurChargement.value = extraireMessageErreur(
      err,
      'Impossible de charger la liste des établissements.'
    )
  } finally {
    chargement.value = false
  }
}

function effacerErreurChamp(champ) {
  erreursChamp[champ] = ''
  erreurCreation.value = ''
  succesCreation.value = ''
}

function validerFormulaire() {
  erreursChamp.nom = ''
  erreursChamp.codeUai = ''
  erreursChamp.adresse = ''

  const nom = formulaire.nom.trim()
  const codeUai = formulaire.codeUai.trim()
  const adresse = formulaire.adresse.trim()

  if (!nom) {
    erreursChamp.nom = 'Le nom est obligatoire.'
  } else if (nom.length > 150) {
    erreursChamp.nom = 'Le nom ne doit pas dépasser 150 caractères.'
  }

  if (!codeUai) {
    erreursChamp.codeUai = 'Le code UAI est obligatoire.'
  } else if (codeUai.length > 20) {
    erreursChamp.codeUai = 'Le code UAI ne doit pas dépasser 20 caractères.'
  } else if (!/^[A-Za-z0-9]+$/.test(codeUai)) {
    erreursChamp.codeUai = 'Le code UAI ne doit contenir que des lettres et des chiffres.'
  }

  if (adresse.length > 255) {
    erreursChamp.adresse = 'L’adresse ne doit pas dépasser 255 caractères.'
  }

  return !erreursChamp.nom && !erreursChamp.codeUai && !erreursChamp.adresse
}

async function soumettre() {
  erreurCreation.value = ''
  succesCreation.value = ''

  if (!validerFormulaire()) {
    return
  }

  creationEnCours.value = true
  try {
    const cree = await creerEtablissement({
      nom: formulaire.nom,
      codeUai: formulaire.codeUai,
      adresse: formulaire.adresse
    })
    etablissements.value = [...etablissements.value, cree]
    formulaire.nom = ''
    formulaire.codeUai = ''
    formulaire.adresse = ''
    succesCreation.value = `Établissement « ${cree.nom} » ajouté.`
  } catch (err) {
    erreurCreation.value = extraireMessageErreur(
      err,
      'Impossible de créer l’établissement.'
    )
  } finally {
    creationEnCours.value = false
  }
}

onMounted(chargerEtablissements)
</script>

<template>
  <section class="page-etablissements">
    <h1 class="page-titre">Établissements</h1>

    <div class="carte">
      <h2 class="carte-titre">Nouvel établissement</h2>

      <Message v-if="erreurCreation" severity="error" :closable="false">
        {{ erreurCreation }}
      </Message>
      <Message v-if="succesCreation" severity="success" :closable="false">
        {{ succesCreation }}
      </Message>

      <form class="formulaire-grille" novalidate @submit.prevent="soumettre">
        <div class="champ">
          <label for="etab-nom">Nom *</label>
          <InputText
            id="etab-nom"
            v-model="formulaire.nom"
            :invalid="Boolean(erreursChamp.nom)"
            placeholder="Lycée Jean Monnet"
            @input="effacerErreurChamp('nom')"
          />
          <small v-if="erreursChamp.nom" class="erreur-champ">{{ erreursChamp.nom }}</small>
        </div>

        <div class="champ">
          <label for="etab-uai">Code UAI *</label>
          <InputText
            id="etab-uai"
            v-model="formulaire.codeUai"
            :invalid="Boolean(erreursChamp.codeUai)"
            placeholder="0750654A"
            maxlength="20"
            @input="effacerErreurChamp('codeUai')"
          />
          <small v-if="erreursChamp.codeUai" class="erreur-champ">{{ erreursChamp.codeUai }}</small>
        </div>

        <div class="champ champ-large">
          <label for="etab-adresse">Adresse</label>
          <InputText
            id="etab-adresse"
            v-model="formulaire.adresse"
            :invalid="Boolean(erreursChamp.adresse)"
            placeholder="12 rue des Écoles, 75005 Paris"
            @input="effacerErreurChamp('adresse')"
          />
          <small v-if="erreursChamp.adresse" class="erreur-champ">{{ erreursChamp.adresse }}</small>
        </div>

        <div class="actions-formulaire">
          <Button
            type="submit"
            label="Ajouter"
            :loading="creationEnCours"
            :disabled="creationEnCours"
          />
        </div>
      </form>
    </div>

    <div class="carte">
      <h2 class="carte-titre">Liste des établissements</h2>

      <Message v-if="erreurChargement" severity="error" :closable="false">
        {{ erreurChargement }}
      </Message>

      <DataTable
        :value="etablissements"
        :loading="chargement"
        dataKey="id"
        size="small"
      >
        <template #empty>Aucun établissement enregistré.</template>
        <Column field="codeUai" header="Code UAI" style="width: 10rem" />
        <Column field="nom" header="Nom" />
        <Column field="adresse" header="Adresse">
          <template #body="{ data }">
            {{ data.adresse || '—' }}
          </template>
        </Column>
      </DataTable>
    </div>
  </section>
</template>

<style scoped>
.page-etablissements {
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
  grid-template-columns: repeat(2, minmax(220px, 1fr));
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

.champ-large {
  grid-column: 1 / -1;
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

@media (max-width: 720px) {
  .formulaire-grille {
    grid-template-columns: 1fr;
  }
}
</style>
