import { createRouter, createWebHistory } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import { useAuthStore } from '@/stores/auth'

const WEB_ROLES = ['ADMIN', 'GESTIONNAIRE', 'OPERATEUR', 'IMPRIMEUR']

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: AppLayout,
      meta: { requiresAuth: true },
      children: [
        {
          path: '',
          name: 'accueil',
          component: () => import('@/views/AccueilView.vue'),
          meta: {
            requiresAuth: true,
            roles: WEB_ROLES
          }
        },
        {
          path: 'etablissements',
          name: 'etablissements',
          component: () => import('@/views/EtablissementsView.vue'),
          meta: {
            requiresAuth: true,
            roles: ['ADMIN']
          }
        },
        {
          path: 'import-eleves',
          name: 'import-eleves',
          component: () => import('@/views/ImportElevesView.vue'),
          meta: {
            requiresAuth: true,
            roles: ['ADMIN', 'GESTIONNAIRE']
          }
        },
        {
          path: 'eleves',
          name: 'eleves',
          component: () => import('@/views/ClassesElevesView.vue'),
          meta: {
            requiresAuth: true,
            roles: ['ADMIN', 'GESTIONNAIRE']
          }
        },
        {
          path: 'seances/planifier',
          name: 'planifier-seance',
          component: () => import('@/views/PlanifierSeanceView.vue'),
          meta: {
            requiresAuth: true,
            roles: ['ADMIN', 'GESTIONNAIRE']
          }
        },
        {
          path: 'avancement',
          name: 'avancement',
          component: () => import('@/views/AvancementView.vue'),
          meta: {
            requiresAuth: true,
            roles: ['ADMIN', 'GESTIONNAIRE']
          }
        }
      ]
    },
    {
      path: '/acces-refuse',
      name: 'acces-refuse',
      component: () => import('@/views/AccesRefuseView.vue'),
      meta: { requiresAuth: true }
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore()

  if (!authStore.initialized) {
    await authStore.init()
  }

  if (to.meta.requiresAuth && !authStore.authenticated) {
    if (authStore.error) {
      return true
    }
    await authStore.login()
    return false
  }

  if (to.meta.roles && !authStore.hasAnyRole(to.meta.roles)) {
    return { name: 'acces-refuse' }
  }

  return true
})

export default router
