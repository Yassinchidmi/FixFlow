import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from './stores/auth'
import SignIn from './pages/SignIn.vue'
import Booking from './pages/Booking.vue'
import DispatchBoard from './pages/DispatchBoard.vue'
import TicketDetail from './pages/TicketDetail.vue'
import ExceptionQueue from './pages/ExceptionQueue.vue'

const routes = [
  { path: '/sign-in', name: 'sign-in', component: SignIn, meta: { guest: true } },
  { path: '/', redirect: () => ['DISPATCHER','ADMIN','TECHNICIAN'].includes(useAuthStore().user?.role) ? '/dispatch' : '/booking' },
  { path: '/booking', name: 'booking', component: Booking, meta: { roles: ['CUSTOMER','PROPERTY_MANAGER','DISPATCHER','ADMIN'] } },
  { path: '/dispatch', name: 'dispatch', component: DispatchBoard, meta: { roles: ['DISPATCHER','ADMIN','TECHNICIAN','CUSTOMER','PROPERTY_MANAGER'] } },
  { path: '/tickets/:id', name: 'ticket', component: TicketDetail, props: true },
  { path: '/exceptions', name: 'exceptions', component: ExceptionQueue, meta: { roles: ['DISPATCHER','ADMIN'] } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]
const router = createRouter({ history: createWebHistory(), routes })
router.beforeEach(to => {
  const auth = useAuthStore()
  if (!localStorage.getItem('fixflow.token') && auth.signedIn) auth.signOut()
  if (to.meta.guest) return auth.signedIn ? (['DISPATCHER','ADMIN','TECHNICIAN'].includes(auth.user?.role) ? '/dispatch' : '/booking') : true
  if (!auth.signedIn) return { name: 'sign-in', query: { next: to.fullPath } }
  if (to.meta.roles && !to.meta.roles.includes(auth.user?.role)) return ['DISPATCHER','ADMIN','TECHNICIAN'].includes(auth.user?.role) ? '/dispatch' : '/booking'
  return true
})
export default router

