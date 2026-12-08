<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import Button from 'primevue/button'
import Column from 'primevue/column'
import DataTable from 'primevue/datatable'
import Dialog from 'primevue/dialog'
import InputText from 'primevue/inputtext'
import Message from 'primevue/message'
import StatutPhotoBadge from '@/components/StatutPhotoBadge.vue'
import { extraireMessageErreur } from '@/api/client'
import {
  listerElevesClasse,
  listerToutesLesClasses,
  modifierEleve
} from '@/api/etablissement'

const classes = ref([])
const chargementClasses = ref(false)
const erreurClasses = ref('')
const classeSelectionnee = ref(null)

const eleves = ref([])
const totalEleves = ref(0)
const chargementEleves = ref(false)
const erreurEleves = ref('')

const recherche = ref('')
const page = ref(0)
const taillePage = ref(5)
const first = computed(() => page.value * taillePage.value)
let rechercheTimer = null

const dialogueVisible = ref(false)
const enregistrementEnCours = ref(false)
const erreurEdition = ref('')
const formulaire = reactive({
  id: null,
  matricule: '',
  nom: '',
  prenom: '',
  dateNaissance: ''
})
const erreursChamp = reactive({
  matricule: '',
  nom: '',
  prenom: '',
  dateNaissance: ''
})

async function chargerClasses() {
  chargementClasses.value = true
  erreurClasses.value = ''
  try {
    classes.value = await listerToutesLesClasses()
    if (classes.value.length > 0 && !classeSelectionnee.value) {
      await selectionnerClasse(classes.value[0])
    }
  } catch (err) {
    erreurClasses.value = extraireMessageErreur(err, 'Impossible de charger les classes.')
  } finally {
    chargementClasses.value = false
  }
}

async function chargerEleves() {
  if (!classeSelectionnee.value) {
    eleves.value = []
    totalEleves.value = 0
    return
  }

  chargementEleves.value = true
  erreurEleves.value = ''
  try {
    const resultat = await listerElevesClasse(classeSelectionnee.value.id, {
      page: page.value,
      taille: taillePage.value,
      recherche: recherche.value
    })
    eleves.value = resultat.contenu || []
    totalEleves.value = resultat.total ?? eleves.value.length
  } catch (err) {
    erreurEleves.value = extraireMessageErreur(err, 'Impossible de charger les élèves.')
  } finally {
    chargementEleves.value = false
  }
}

async function selectionnerClasse(classe) {
  classeSelectionnee.value = classe
  page.value = 0
  await chargerEleves()
}

function onRechercheInput() {
  clearTimeout(rechercheTimer)
  rechercheTimer = setTimeout(() => {
    page.value = 0
    chargerEleves()
  }, 200)
}

function onPage(event) {
  page.value = event.page
  taillePage.value = event.rows
  chargerEleves()
}

function formaterDate(dateIso) {
  if (!dateIso) return '—'
  const parties = dateIso.split('-')
  if (parties.length !== 3) return dateIso
  return `${parties[2]}/${parties[1]}/${parties[0]}`
}

function ouvrirEdition(eleve) {
  formulaire.id = eleve.id
  formulaire.matricule = eleve.matricule || ''
  formulaire.nom = eleve.nom || ''
  formulaire.prenom = eleve.prenom || ''
  formulaire.dateNaissance = eleve.dateNaissance || ''

  erreursChamp.matricule = ''
  erreursChamp.nom = ''
  erreursChamp.prenom = ''
  erreursChamp.dateNaissance = ''
  erreurEdition.value = ''
  dialogueVisible.value = true
}

function effacerErreurChamp(champ) {
  erreursChamp[champ] = ''
  erreurEdition.value = ''
}

function validerEdition() {
  erreursChamp.matricule = ''
  erreursChamp.nom = ''
  erreursChamp.prenom = ''
  erreursChamp.dateNaissance = ''

  if (!formulaire.matricule.trim()) {
    erreursChamp.matricule = 'Le matricule est obligatoire.'
  }
  if (!formulaire.nom.trim()) {
    erreursChamp.nom = 'Le nom est obligatoire.'
  }
  if (!formulaire.prenom.trim()) {
    erreursChamp.prenom = 'Le prénom est obligatoire.'
  }
  if (!formulaire.dateNaissance.trim()) {
    erreursChamp.dateNaissance = 'La date de naissance est obligatoire.'
  } else if (!/^\d{4}-\d{2}-\d{2}$/.test(formulaire.dateNaissance.trim())) {
    erreursChamp.dateNaissance = 'Format attendu : AAAA-MM-JJ.'
  }

  return (
    !erreursChamp.matricule &&
    !erreursChamp.nom &&
    !erreursChamp.prenom &&
    !erreursChamp.dateNaissance
  )
}

async function enregistrerEdition() {
  erreurEdition.value = ''
  if (!validerEdition()) {
    return
  }

  enregistrementEnCours.value = true
  try {
    const misAJour = await modifierEleve(formulaire.id, {
      matricule: formulaire.matricule,
      nom: formulaire.nom,
      prenom: formulaire.prenom,
      dateNaissance: formulaire.dateNaissance
    })
    eleves.value = eleves.value.map((e) => (e.id === misAJour.id ? misAJour : e))
    dialogueVisible.value = false
  } catch (err) {
    erreurEdition.value = extraireMessageErreur(err, 'Impossible de modifier l’élève.')
  } finally {
    enregistrementEnCours.value = false
  }
}

onMounted(chargerClasses)
</script>

<template>
  <section class="page-eleves">
    <h1 class="page-titre">Classes et élèves</h1>

    <div class="disposition">
      <aside class="carte panneau-classes">
        <h2 class="carte-titre">Classes</h2>

        <Message v-if="erreurClasses" severity="error" :closable="false">
          {{ erreurClasses }}
        </Message>

        <p v-else-if="chargementClasses" class="texte-secondaire">Chargement...</p>

        <p v-else-if="classes.length === 0" class="texte-secondaire">Aucune classe disponible.</p>

        <ul v-else class="liste-classes">
          <li v-for="classe in classes" :key="classe.id">
            <button
              type="button"
              class="classe-bouton"
              :class="{ 'classe-active': classeSelectionnee?.id === classe.id }"
              @click="selectionnerClasse(classe)"
            >
              <span class="classe-libelle">{{ classe.libelle }}</span>
              <span class="classe-details">
                {{ classe.niveau }}
                <template v-if="classe.etablissementNom">
                  — {{ classe.etablissementNom }}
                </template>
              </span>
            </button>
          </li>
        </ul>
      </aside>

      <div class="carte panneau-eleves">
        <div class="eleves-entete">
          <div>
            <h2 class="carte-titre">
              {{ classeSelectionnee ? classeSelectionnee.libelle : 'Élèves' }}
            </h2>
            <p v-if="classeSelectionnee" class="texte-secondaire">
              {{ totalEleves }} élève{{ totalEleves > 1 ? 's' : '' }}
            </p>
          </div>

          <InputText
            v-model="recherche"
            placeholder="Rechercher par nom ou matricule"
            class="champ-recherche"
            @input="onRechercheInput"
          />
        </div>

        <Message v-if="erreurEleves" severity="error" :closable="false">
          {{ erreurEleves }}
        </Message>

        <DataTable
          :value="eleves"
          :loading="chargementEleves"
          lazy
          paginator
          :first="first"
          :rows="taillePage"
          :rowsPerPageOptions="[5, 10, 25]"
          :totalRecords="totalEleves"
          dataKey="id"
          size="small"
          @page="onPage"
        >
          <template #empty>Aucun élève trouvé.</template>
          <Column field="matricule" header="Matricule" style="width: 9rem" />
          <Column field="nom" header="Nom" />
          <Column field="prenom" header="Prénom" />
          <Column field="dateNaissance" header="Date de naissance" style="width: 10rem">
            <template #body="{ data }">
              {{ formaterDate(data.dateNaissance) }}
            </template>
          </Column>
          <Column field="statutPhoto" header="Statut photo" style="width: 9rem">
            <template #body="{ data }">
              <StatutPhotoBadge :statut="data.statutPhoto" />
            </template>
          </Column>
          <Column header="Actions" style="width: 8rem">
            <template #body="{ data }">
              <Button
                label="Modifier"
                severity="secondary"
                outlined
                size="small"
                @click="ouvrirEdition(data)"
              />
            </template>
          </Column>
        </DataTable>
      </div>
    </div>

    <Dialog
      v-model:visible="dialogueVisible"
      modal
      header="Modifier l’élève"
      :style="{ width: '28rem' }"
    >
      <form class="formulaire-edition" novalidate @submit.prevent="enregistrerEdition">
        <Message v-if="erreurEdition" severity="error" :closable="false">
          {{ erreurEdition }}
        </Message>

        <div class="champ">
          <label for="eleve-matricule">Matricule *</label>
          <InputText
            id="eleve-matricule"
            v-model="formulaire.matricule"
            :invalid="Boolean(erreursChamp.matricule)"
            @input="effacerErreurChamp('matricule')"
          />
          <small v-if="erreursChamp.matricule" class="erreur-champ">
            {{ erreursChamp.matricule }}
          </small>
        </div>

        <div class="champ">
          <label for="eleve-nom">Nom *</label>
          <InputText
            id="eleve-nom"
            v-model="formulaire.nom"
            :invalid="Boolean(erreursChamp.nom)"
            @input="effacerErreurChamp('nom')"
          />
          <small v-if="erreursChamp.nom" class="erreur-champ">{{ erreursChamp.nom }}</small>
        </div>

        <div class="champ">
          <label for="eleve-prenom">Prénom *</label>
          <InputText
            id="eleve-prenom"
            v-model="formulaire.prenom"
            :invalid="Boolean(erreursChamp.prenom)"
            @input="effacerErreurChamp('prenom')"
          />
          <small v-if="erreursChamp.prenom" class="erreur-champ">{{ erreursChamp.prenom }}</small>
        </div>

        <div class="champ">
          <label for="eleve-naissance">Date de naissance *</label>
          <InputText
            id="eleve-naissance"
            v-model="formulaire.dateNaissance"
            type="date"
            :invalid="Boolean(erreursChamp.dateNaissance)"
            @input="effacerErreurChamp('dateNaissance')"
          />
          <small v-if="erreursChamp.dateNaissance" class="erreur-champ">
            {{ erreursChamp.dateNaissance }}
          </small>
        </div>

        <div class="dialogue-actions">
          <Button
            type="button"
            label="Annuler"
            severity="secondary"
            outlined
            :disabled="enregistrementEnCours"
            @click="dialogueVisible = false"
          />
          <Button
            type="submit"
            label="Enregistrer"
            :loading="enregistrementEnCours"
            :disabled="enregistrementEnCours"
          />
        </div>
      </form>
    </Dialog>
  </section>
</template>

<style scoped>
.page-eleves {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.page-titre {
  margin: 0;
  font-size: 1.375rem;
  font-weight: 600;
}

.disposition {
  display: grid;
  grid-template-columns: 270px 1fr;
  gap: 1.25rem;
  align-items: start;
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

.texte-secondaire {
  margin: 0;
  font-size: 0.8125rem;
  color: #6c757d;
}

.liste-classes {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.375rem;
}

.classe-bouton {
  width: 100%;
  text-align: left;
  background-color: #ffffff;
  border: 1px solid #dee2e6;
  border-radius: 4px;
  padding: 0.625rem 0.75rem;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 0.125rem;
  font: inherit;
  color: #212529;
}

.classe-bouton:hover {
  background-color: #f8f9fa;
}

.classe-active {
  border-color: #2563eb;
  background-color: #f0f9ff;
}

.classe-libelle {
  font-size: 0.875rem;
  font-weight: 600;
}

.classe-details {
  font-size: 0.75rem;
  color: #6c757d;
}

.eleves-entete {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  flex-wrap: wrap;
}

.champ-recherche {
  width: 260px;
}

.formulaire-edition {
  display: flex;
  flex-direction: column;
  gap: 0.875rem;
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

.dialogue-actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.5rem;
  margin-top: 0.5rem;
}

@media (max-width: 900px) {
  .disposition {
    grid-template-columns: 1fr;
  }

  .champ-recherche {
    width: 100%;
  }
}
</style>
